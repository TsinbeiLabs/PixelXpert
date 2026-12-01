// Original gesture credits: nijel8 @XDA. Adapted from PixelXpert-Next (GPL-3.0).
package com.tsinbei.pixelxpert.xposed.modpacks.systemui;

import static android.os.SystemClock.uptimeMillis;
import static android.os.VibrationAttributes.USAGE_ACCESSIBILITY;
import static android.os.VibrationEffect.EFFECT_TICK;
import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.callMethod;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getObjectField;

import android.app.KeyguardManager;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import java.lang.reflect.Method;
import java.util.regex.Pattern;

import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.xposed.annotations.SystemUIModPack;
import com.tsinbei.pixelxpert.xposed.utils.SystemUtils;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;
import io.github.libxposed.api.XposedModuleInterface;

/** A single window-root gesture session for both Scene and view-based keyguard. */
@SystemUIModPack
public class ScreenGestures extends XposedModPack {
	private static final long HOLD_DURATION = 500;
	private static final int REASON_SENSOR_TAP = 9;
	private static final int REASON_SENSOR_PICKUP = 3;
	public static boolean doubleTapToSleepStatusbarEnabled;
	private boolean sleepOnLockscreen, doubleTapToWake, holdTorch, tapAmbient, pickAmbient, disablePill;
	private final Handler main = new Handler(Looper.getMainLooper());
	private Object panel, statusController, keyguardInteractor, shadeInteractor, dozeTriggers, tapSensor;
	private GestureDetector lockscreenDetector, statusbarDetector;
	private boolean secondTapHeld, torchOwned, sensorTapPending, touchConsumed;
	private float downX, downY;
	private int touchSlop;
	private final Runnable sensorSingleTap = () -> {
		sensorTapPending = false;
		if (tapAmbient) showAmbientDisplay();
	};
	private final Runnable ambientSingleTap = this::showAmbientDisplay;
	private final Runnable lightTorch = () -> {
		if (!secondTapHeld || !holdTorch || !keyguardGestureAllowed() || SystemUtils.isFlashOn()) return;
		torchOwned = true;
		callMethod(SystemUtils.PowerManager(), "wakeUp", uptimeMillis());
		SystemUtils.setFlash(true, false);
		SystemUtils.vibrate(EFFECT_TICK, USAGE_ACCESSIBILITY);
	};

	public ScreenGestures(Context context) { super(context); }

	@Override public void onPreferenceUpdated(String... keys) {
		doubleTapToSleepStatusbarEnabled = Xprefs.getBoolean("DoubleTapSleep", false);
		sleepOnLockscreen = Xprefs.getBoolean("DoubleTapSleepLockscreen", false);
		doubleTapToWake = Xprefs.getBoolean("doubleTapToWake", false);
		holdTorch = Xprefs.getBoolean("holdScreenTorchEnabled", false);
		tapAmbient = Xprefs.getBoolean("TapToShowAmbient", false);
		pickAmbient = Xprefs.getBoolean("PickToShowAmbient", false);
		disablePill = Xprefs.getBoolean("DisableLockScreenPill", false);
		main.post(() -> {
			finishTouch();
			main.removeCallbacks(sensorSingleTap);
			main.removeCallbacks(ambientSingleTap);
			sensorTapPending = false;
		});
	}

	@Override public void onPackageLoaded(XposedModuleInterface.PackageReadyParam param) {
		touchSlop = ViewConfiguration.get(mContext).getScaledTouchSlop();
		lockscreenDetector = new GestureDetector(mContext, new GestureDetector.SimpleOnGestureListener() {
			@Override public boolean onDown(MotionEvent e) { return true; }
			@Override public boolean onDoubleTap(MotionEvent e) {
				if (!keyguardGestureAllowed()) return false;
				secondTapHeld = true;
				downX = e.getX(); downY = e.getY();
				if (holdTorch) main.postDelayed(lightTorch, HOLD_DURATION);
				return true;
			}
			@Override public boolean onDoubleTapEvent(MotionEvent e) {
				if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); }
				if (e.getActionMasked() == MotionEvent.ACTION_MOVE
						&& Math.hypot(e.getX() - downX, e.getY() - downY) > touchSlop) finishTouch();
				if (e.getActionMasked() == MotionEvent.ACTION_UP) {
					if (secondTapHeld && !torchOwned && sleepOnLockscreen && keyguardGestureAllowed() && !isDozing()) {
						touchConsumed = true;
						SystemUtils.sleep();
					}
					finishTouch();
				}
				return true;
			}
		}, main);
		lockscreenDetector.setIsLongpressEnabled(false);
		statusbarDetector = new GestureDetector(mContext, new GestureDetector.SimpleOnGestureListener() {
			@Override public boolean onDown(MotionEvent e) { return true; }
			@Override public boolean onDoubleTap(MotionEvent e) {
				if (doubleTapToSleepStatusbarEnabled && statusbarGestureAllowed()) SystemUtils.sleep();
				return true;
			}
		}, main);

		ReflectedClass.of("com.android.systemui.statusbar.StatusBarStateControllerImpl")
				.afterConstruction().run(p -> statusController = p.thisObject);
		ReflectedClass.of("com.android.systemui.keyguard.domain.interactor.KeyguardInteractor")
				.afterConstruction().run(p -> keyguardInteractor = p.thisObject);
		ReflectedClass.of("com.android.systemui.shade.domain.interactor.ShadeInteractorSceneContainerImpl")
				.afterConstruction().run(p -> shadeInteractor = p.thisObject);
		ReflectedClass panelClass = ReflectedClass.of("com.android.systemui.shade.NotificationPanelViewController");
		panelClass.afterConstruction().run(p -> panel = p.thisObject);
		panelClass.after("createTouchHandler").run(p -> panel = p.thisObject);

		// Both classes can ship in one SystemUI. The outermost active root owns each sequence.
		ReflectedClass[] roots = {
				ReflectedClass.of("com.android.systemui.scene.ui.view.SceneWindowRootView"),
				ReflectedClass.of("com.android.systemui.shade.NotificationShadeWindowView")
		};
		for (ReflectedClass root : roots) {
			if (root.getClazz() == null) continue;
			for (Method dispatch : root.findMethods(Pattern.compile("dispatchTouchEvent"))) {
				ReflectedClass.getDefaultXposedInterface().hook(dispatch).intercept(chain -> {
					android.view.ViewParent parent = ((android.view.View) chain.getThisObject()).getParent();
					while (parent != null) {
						for (ReflectedClass candidate : roots) {
							if (candidate.getClazz() != null && candidate.getClazz().isInstance(parent)) return chain.proceed();
						}
						parent = parent.getParent();
					}
					MotionEvent event = (MotionEvent) chain.getArg(0);
					if (!handleTouch(event)) return chain.proceed();
					// Cancel the native touch sequence once our action owns it, without changing the caller's event.
					MotionEvent cancel = MotionEvent.obtain(event);
					cancel.setAction(MotionEvent.ACTION_CANCEL);
					try { chain.proceed(new Object[]{cancel}); return true; }
					finally { cancel.recycle(); }
				});
			}
			root.after("onDetachedFromWindow").run(p -> finishTouch());
		}
		ReflectedClass.of("com.android.systemui.statusbar.phone.PhoneStatusBarView")
				.before("onTouchEvent").run(p -> {
					if (doubleTapToSleepStatusbarEnabled && statusbarGestureAllowed()) statusbarDetector.onTouchEvent(p.getArg(0));
				});
		// State transitions end an owned torch session even when the window receives no ACTION_UP.
		ReflectedClass.of("com.android.systemui.statusbar.phone.StatusBarKeyguardViewManager")
				.after("hide").run(p -> finishTouch());
		ReflectedClass.of("com.android.systemui.statusbar.phone.StatusBarKeyguardViewManager")
				.after("showPrimaryBouncer").run(p -> finishTouch());
		ReflectedClass.of("com.android.systemui.statusbar.StatusBarStateControllerImpl")
				.after("setState").run(p -> { if (!keyguardGestureAllowed()) finishTouch(); });

		ReflectedClass pulsing = ReflectedClass.of("com.android.systemui.shade.PulsingGestureListener");
		pulsing.afterConstruction().run(p -> {
			if (statusController == null) statusController = getObjectField(p.thisObject, "statusBarStateController");
		});
		// The MotionEvent overload delegates to x/y; hooking only its terminal overload avoids double scheduling.
		if (pulsing.getClazz() != null) {
			boolean coordinateOverload = false;
			for (Method method : pulsing.getClazz().getDeclaredMethods()) {
				if (method.getName().equals("onSingleTapUp") && method.getParameterCount() == 2) coordinateOverload = true;
			}
			final boolean useCoordinates = coordinateOverload;
			pulsing.before("onSingleTapUp").run(p -> {
				if (useCoordinates != (p.args.length == 2) || !isDozing() || (!doubleTapToWake && !tapAmbient)) return;
				p.setResult(false);
				if (tapAmbient && ambientTapAllowed(p.thisObject)) {
					main.removeCallbacks(ambientSingleTap);
					main.postDelayed(ambientSingleTap, doubleTapToWake ? 400 : 0);
				}
			});
		}
		pulsing.before("onDoubleTapEvent").run(p -> {
			main.removeCallbacks(ambientSingleTap);
			// Leave wake handling, including native proximity/falsing checks, to SystemUI.
		});

		ReflectedClass.of("com.android.systemui.doze.DozeSensors$TriggerSensor")
				.afterConstruction().run(p -> {
					if (((Number) getObjectField(p.thisObject, "mPulseReason")).intValue() == REASON_SENSOR_TAP) tapSensor = p.thisObject;
				});
		ReflectedClass doze = ReflectedClass.of("com.android.systemui.doze.DozeTriggers");
		doze.afterConstruction().run(p -> dozeTriggers = p.thisObject);
		doze.before("onSensor").run(p -> {
			dozeTriggers = p.thisObject;
			int reason = ((Number) p.args[0]).intValue();
			if ((reason == REASON_SENSOR_PICKUP && pickAmbient)
					|| (reason == REASON_SENSOR_TAP && tapAmbient && !doubleTapToWake)) {
				showAmbientDisplay(); p.setResult(null); return;
			}
			if (reason != REASON_SENSOR_TAP || !doubleTapToWake) return;
			main.removeCallbacks(sensorSingleTap);
			if (sensorTapPending) { sensorTapPending = false; return; }
			sensorTapPending = true;
			if (tapSensor != null) callMethod(tapSensor, "updateListening");
			main.postDelayed(sensorSingleTap, 400);
			p.setResult(null);
		});
		ReflectedClass.of("com.android.systemui.keyguard.ui.view.layout.sections.DefaultSettingsPopupMenuSection")
				.before("bindData").run(p -> { if (disablePill) p.setResult(null); });
		ReflectedClass.of("com.android.systemui.keyguard.ui.composable.elements.SettingsMenuElementProvider")
				.before("SettingsMenu").run(p -> { if (disablePill) p.setResult(null); });
	}

	private boolean handleTouch(MotionEvent event) {
		boolean ownedTorch = torchOwned;
		touchConsumed = false;
		if ((!sleepOnLockscreen && !holdTorch) || !keyguardGestureAllowed() || event.getPointerCount() != 1) {
			cancelGesture(event); return ownedTorch;
		}
		lockscreenDetector.onTouchEvent(event);
		if (event.getActionMasked() == MotionEvent.ACTION_CANCEL || event.getActionMasked() == MotionEvent.ACTION_UP) finishTouch();
		return ownedTorch || touchConsumed;
	}
	private void cancelGesture(MotionEvent event) {
		MotionEvent cancel = MotionEvent.obtain(event);
		cancel.setAction(MotionEvent.ACTION_CANCEL);
		lockscreenDetector.onTouchEvent(cancel);
		cancel.recycle();
		finishTouch();
	}
	private void finishTouch() {
		secondTapHeld = false;
		main.removeCallbacks(lightTorch);
		if (torchOwned) { torchOwned = false; SystemUtils.setFlash(false, false); }
	}
	private void showAmbientDisplay() {
		if (dozeTriggers == null || sensorTapPending || !isDozing()) return;
		main.post(() -> {
			if (dozeTriggers != null && isDozing()) callMethod(dozeTriggers, "requestPulse", 0, false, null);
		});
	}
	private boolean ambientTapAllowed(Object listener) {
		try {
			Object falsing = getObjectField(listener, "falsingManager");
			return !Boolean.TRUE.equals(callMethod(falsing, "isProximityNear"))
					&& !Boolean.TRUE.equals(callMethod(falsing, "isFalseTap", 1));
		} catch (Throwable unavailable) { return false; }
	}
	private Boolean fieldBoolean(Object owner, String field) {
		try { return (Boolean) getObjectField(owner, field); } catch (Throwable unavailable) { return null; }
	}
	private Boolean flowBoolean(Object owner, String field) {
		try { return (Boolean) callMethod(getObjectField(owner, field), "getValue"); } catch (Throwable unavailable) { return null; }
	}
	private boolean isDozing() {
		if (statusController != null) return Boolean.TRUE.equals(callMethod(statusController, "isDozing"));
		return Boolean.TRUE.equals(fieldBoolean(panel, "mDozing"));
	}
	private boolean keyguardGestureAllowed() {
		Boolean showing = flowBoolean(keyguardInteractor, "isKeyguardShowing");
		if (showing == null) {
			KeyguardManager manager = mContext.getSystemService(KeyguardManager.class);
			showing = manager != null && manager.isKeyguardLocked();
		}
		if (!showing || Boolean.TRUE.equals(flowBoolean(keyguardInteractor, "primaryBouncerShowing"))
				|| Boolean.TRUE.equals(fieldBoolean(panel, "mBouncerShowing"))) return false;
		if (shadeInteractor != null) {
			try { return Boolean.FALSE.equals(callMethod(callMethod(shadeInteractor, "isAnyExpanded"), "getValue")); }
			catch (Throwable unavailable) { return false; }
		}
		// A locked device alone does not distinguish the bouncer from the lock screen.
		if (panel == null) return false;
		try { return Boolean.FALSE.equals(callMethod(panel, "isShadeFullyExpanded"))
				&& Boolean.FALSE.equals(fieldBoolean(panel, "mBouncerShowing")); }
		catch (Throwable unavailable) { return false; }
	}
	private boolean statusbarGestureAllowed() {
		if (isDozing()) return false;
		KeyguardManager manager = mContext.getSystemService(KeyguardManager.class);
		if (manager == null || manager.isKeyguardLocked()) return false;
		if (shadeInteractor != null) {
			try { return Boolean.FALSE.equals(callMethod(callMethod(shadeInteractor, "isAnyExpanded"), "getValue")); }
			catch (Throwable unavailable) { return false; }
		}
		try { return panel != null && Boolean.TRUE.equals(callMethod(panel, "isFullyCollapsed")); }
		catch (Throwable unavailable) { return false; }
	}
}
