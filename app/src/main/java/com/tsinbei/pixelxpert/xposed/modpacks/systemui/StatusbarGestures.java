package com.tsinbei.pixelxpert.xposed.modpacks.systemui;

import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.callMethod;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getObjectField;
import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.libxposed.api.XposedModuleInterface;
import com.tsinbei.pixelxpert.Constants;
import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.xposed.annotations.SystemUIModPack;
import com.tsinbei.pixelxpert.xposed.utils.SystemUtils;
import com.tsinbei.pixelxpert.xposed.utils.reflection.HookHelper;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;

@SuppressWarnings("RedundantThrows")
@SystemUIModPack
public class StatusbarGestures extends XposedModPack {
	private static final int PULLDOWN_SIDE_RIGHT = 1;
	@SuppressWarnings("unused")
	private static final int PULLDOWN_SIDE_LEFT = 2;
	private static final int STATUSBAR_MODE_SHADE = 0;
	private static final int STATUSBAR_MODE_KEYGUARD = 1;
	/**
	 * @noinspection unused
	 */
	private static final int STATUSBAR_MODE_SHADE_LOCKED = 2;

	private static int pullDownSide = PULLDOWN_SIDE_RIGHT;
	private static boolean oneFingerPulldownEnabled = false;
	private boolean oneFingerPullupEnabled = false;
	private static float statusbarPortion = 0.25f; // now set to 25% of the screen. it can be anything between 0 to 100%
	private Object NotificationPanelViewController;
	GestureDetector mGestureDetector;
	private boolean StatusbarLongpressAppSwitch = false;
	private MotionEvent mDownEvent;
	@SuppressLint("StaticFieldLeak")
	private static StatusbarGestures instance;
	private Object mShadeInteractor;
	private long mPulldownDownTime = -1;
	private long mLastPulldownTime = -1;
	private boolean mHandedOffToScene;

	public StatusbarGestures(Context context) {
		super(context);
		instance = this;
	}

	@Override
	public void onPreferenceUpdated(String... Key) {
		if (Xprefs == null) return;
		oneFingerPulldownEnabled = Xprefs.getBoolean("QSPullodwnEnabled", false);
		oneFingerPullupEnabled = oneFingerPulldownEnabled && Xprefs.getBoolean("oneFingerPullupEnabled", false);
		statusbarPortion = Xprefs.getSliderInt("QSPulldownPercent", 25) / 100f;
		pullDownSide = Integer.parseInt(Xprefs.getString("QSPulldownSide", "1"));

		StatusbarLongpressAppSwitch = Xprefs.getBoolean("StatusbarLongpressAppSwitch", false);
	}

	public static void collapseQSPanel()
	{
		if(instance != null)
		{
			instance.collapseQS();
		}
	}

	@Override
	public void onPackageLoaded(XposedModuleInterface.PackageReadyParam PRParam) throws Throwable {
		ReflectedClass NotificationPanelViewControllerClass = ReflectedClass.ofIfPossible("com.android.systemui.shade.NotificationPanelViewController"); //Pre 17QPR1
		ReflectedClass PhoneStatusBarViewClass = ReflectedClass.of("com.android.systemui.statusbar.phone.PhoneStatusBarView");

		//17QPR1
		ReflectedClass ShadeInteractorSceneContainerImplClass = ReflectedClass.ofIfPossible("com.android.systemui.shade.domain.interactor.ShadeInteractorSceneContainerImpl");
		ReflectedClass ShadeInteractorImplClass = ReflectedClass.ofIfPossible("com.android.systemui.shade.domain.interactor.ShadeInteractorImpl");
		ReflectedClass ShadeSurfaceImplClass = ReflectedClass.ofIfPossible("com.android.systemui.shade.ShadeSurfaceImpl");

		ShadeSurfaceImplClass
				.before("onStatusBarLongPress")
				.run(this::onStatusBarLongPress);

		ShadeInteractorSceneContainerImplClass
				.afterConstruction()
				.run(param -> mShadeInteractor = param.thisObject);
		ShadeInteractorImplClass //CP3A/CP41 renamed the interactor
				.afterConstruction()
				.run(param -> mShadeInteractor = param.thisObject);

		mGestureDetector = new GestureDetector(mContext, getPullDownLPListener());
		ReflectedClass.ofIfPossible("com.android.systemui.scene.ui.view.SceneWindowRootView")
				.after("dispatchTouchEvent")
				.run(param -> {
					if (!oneFingerPulldownEnabled || !(param.args[0] instanceof MotionEvent event)
							|| event.getDownTime() != mPulldownDownTime) return;
					mHandedOffToScene = true;
					int action = event.getActionMasked();
					if (event.getEventTime() > mLastPulldownTime
							|| action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
						mLastPulldownTime = event.getEventTime();
						mGestureDetector.onTouchEvent(event);
					}
				});

		PhoneStatusBarViewClass
				.after("dispatchTouchEvent")
				.run(param -> {
					if (!oneFingerPulldownEnabled) return;

					MotionEvent event =
							param.args[0] instanceof MotionEvent
									? (MotionEvent) param.args[0]
									: (MotionEvent) param.args[1];
					if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
						mPulldownDownTime = event.getDownTime();
						mHandedOffToScene = false;
					} else if (event.getActionMasked() == MotionEvent.ACTION_CANCEL
							&& mHandedOffToScene && event.getDownTime() == mPulldownDownTime) {
						return;
					}
					mLastPulldownTime = event.getEventTime();

					MotionEvent clone = MotionEvent.obtain(event);
					if (clone.getActionMasked() == MotionEvent.ACTION_CANCEL) {
						clone.setAction(MotionEvent.ACTION_UP);
					}
					mGestureDetector.onTouchEvent(clone);
					clone.recycle();
				});

		GestureDetector pullUpDetector = new GestureDetector(mContext, getPullUpListener());

		final long[] lastPullupTouchTime = {0};

		NotificationPanelViewControllerClass //Pre 17QPR1
				.before("onStatusBarLongPress")
				.run(this::onStatusBarLongPress);

		NotificationPanelViewControllerClass //Pre 17QPR1
				.afterConstruction()
				.run(param -> {
					NotificationPanelViewController = param.thisObject;
					Object mTouchHandler = getObjectField(param.thisObject, "mTouchHandler");
					ReflectedClass.of(mTouchHandler.getClass())
							.before("onTouchEvent")
							.run(param2 -> {
								if (!(param2.args[0] instanceof MotionEvent)) return;
								MotionEvent motionEvent = (MotionEvent) param2.args[0];

								if (oneFingerPullupEnabled
										&& !isKeyguard(NotificationPanelViewController)) {
									switch (motionEvent.getActionMasked()) {
										case MotionEvent.ACTION_OUTSIDE:
											//Never rewrite ACTION_OUTSIDE into a pull-up gesture
											return;
										case MotionEvent.ACTION_DOWN:
										case MotionEvent.ACTION_MOVE:
											if (SystemClock.uptimeMillis() - lastPullupTouchTime[0] > 1000)
											{
												motionEvent.setAction(MotionEvent.ACTION_DOWN);
												lastPullupTouchTime[0] = SystemClock.uptimeMillis();
												if (mDownEvent != null) mDownEvent.recycle();
												mDownEvent = MotionEvent.obtain(motionEvent);
												return;
											}
											break;
										case MotionEvent.ACTION_UP:
										case MotionEvent.ACTION_CANCEL:
											lastPullupTouchTime[0] = 0;
											break;
									}
									pullUpDetector.onTouchEvent(motionEvent);
								}
							});
				});
	}

	private void onStatusBarLongPress(HookHelper.RunParam param) {
		if (StatusbarLongpressAppSwitch) {
			sendAppSwitchBroadcast();
			param.setResult(null);
		}
	}

	//speedfactor & heightfactor are based on display height
	private boolean isValidFling(MotionEvent e1, MotionEvent e2, float velocityY, float speedFactor, float heightFactor) {
		//noinspection DataFlowIssue
		Rect displayBounds = SystemUtils.WindowManager().getCurrentWindowMetrics().getBounds();
		try {
			return ((e2.getY() - e1.getY()) / heightFactor) > displayBounds.height() //enough travel in right direction
					&& isTouchInRegion(e1, displayBounds.width()) //start point in hot zone
					&& (velocityY / speedFactor > displayBounds.height()); //enough speed in right direction
		} catch (Throwable ignored) {
			return false;
		}
	}

	private boolean isTouchInRegion(MotionEvent motionEvent, float width) {
		float x = motionEvent.getX();
		float region = width * statusbarPortion;

		return (pullDownSide == PULLDOWN_SIDE_RIGHT)
				? width - region < x
				: x < region;
	}

	private void sendAppSwitchBroadcast() {
		new Thread(() -> mContext.sendBroadcast(Constants.getAppProfileSwitchIntent())).start();
	}

	private GestureDetector.OnGestureListener getPullDownLPListener() {
		return new GestureListener() {
			@Override
			public boolean onFling(@Nullable MotionEvent e1, @NonNull MotionEvent e2, float velocityX, float velocityY) {
				if (isStatusbarClosed()
						&& isValidFling(e1, e2, velocityY, .15f, 0.01f)) {
					try {
						if(NotificationPanelViewController != null && hasMethod(NotificationPanelViewController.getClass(), "expandToQs")) { //Pre 17QPR1
							callMethod(NotificationPanelViewController, "expandToQs");
						} else if (mShadeInteractor != null) {
							callMethod(mShadeInteractor, "expandQuickSettingsShade", "asdf", null);
						}
					} catch (Throwable ignored) { }
					return true;
				}
				return false;
			}
		};
	}

	private boolean isKeyguard(Object controller) {
		try {
			return STATUSBAR_MODE_KEYGUARD == (int) getObjectField(controller, "mBarState");
		} catch (Throwable t) {
			return false; // Fallback for CP3A/CP41 where mBarState is gone
		}
	}

	private boolean hasMethod(Class<?> clazz, String methodName) {
		try {
			for (java.lang.reflect.Method m : clazz.getMethods()) {
				if (m.getName().equals(methodName)) return true;
			}
		} catch (Throwable ignored) { }
		return false;
	}

	@SuppressWarnings("ConstantValue")
	private boolean isStatusbarClosed()
	{
		boolean isShade = false;
		if (NotificationPanelViewController != null) {
			try {
				isShade = (STATUSBAR_MODE_SHADE == (int) getObjectField(NotificationPanelViewController, "mBarState"));
			} catch (Throwable t) {
				isShade = true; // Fallback for CP3A/CP41
			}
		}
		return (isShade || mShadeInteractor != null); //touch only gets here if statusbar is closed
	}

	private GestureDetector.OnGestureListener getPullUpListener() {
		return new GestureListener() {
			@Override
			public boolean onFling(@Nullable MotionEvent e1, @NonNull MotionEvent e2, float velocityX, float velocityY) {
				if (isValidFling(mDownEvent, e2, velocityY, -.15f, -.06f)) {
					collapseQS();
					return true;
				}
				return false;
			}
		};
	}

	private void collapseQS() { //for now only used on pre 17QPR1
		try
		{
			callMethod(NotificationPanelViewController, "collapse", true, 1f);
		}
		catch (Throwable ignored) {
			try { //A17: collapse() was removed
				callMethod(NotificationPanelViewController, "collapse", 1f, true);
			} catch (Throwable ignored2) {}
		}
	}

	private static class GestureListener implements GestureDetector.OnGestureListener {
		@Override
		public boolean onDown(@NonNull MotionEvent e) {
			return false;
		}

		@Override
		public void onShowPress(@NonNull MotionEvent e) {
		}

		@Override
		public boolean onSingleTapUp(@NonNull MotionEvent e) {
			return false;
		}

		@Override
		public boolean onScroll(@Nullable MotionEvent e1, @NonNull MotionEvent e2, float distanceX, float distanceY) {
			return false;
		}

		@Override
		public void onLongPress(@NonNull MotionEvent e) {}

		@Override
		public boolean onFling(@Nullable MotionEvent e1, @NonNull MotionEvent e2, float velocityX, float velocityY) {
			return false;
		}
	}
}
