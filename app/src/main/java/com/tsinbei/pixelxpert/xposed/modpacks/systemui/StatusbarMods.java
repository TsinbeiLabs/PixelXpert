package com.tsinbei.pixelxpert.xposed.modpacks.systemui;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static android.widget.LinearLayout.VERTICAL;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.callMethod;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getAdditionalInstanceField;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getBooleanField;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getObjectField;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getStaticObjectField;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.setAdditionalInstanceField;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.setObjectField;
import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;
import static com.tsinbei.pixelxpert.xposed.utils.SystemUtils.dimenIdOf;
import static com.tsinbei.pixelxpert.xposed.utils.SystemUtils.idOf;
import static com.tsinbei.pixelxpert.xposed.utils.SystemUtils.resourceIdOf;
import static com.tsinbei.pixelxpert.xposed.utils.toolkit.ObjectTools.getStateFlowImplOf;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectionTools.reAddView;

import android.animation.LayoutTransition;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.UserHandle;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.provider.Settings;
import android.telephony.ServiceState;
import android.telephony.TelephonyCallback;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.CharacterStyle;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.Display;
import android.view.Surface;
import android.view.WindowInsets;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.objenesis.ObjenesisHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.Executor;

import javax.security.auth.callback.Callback;

import io.github.libxposed.api.XposedModuleInterface;
import com.tsinbei.pixelxpert.BuildConfig;
import com.tsinbei.pixelxpert.R;
import com.tsinbei.pixelxpert.Constants;
import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.xposed.annotations.SystemUIModPack;
import com.tsinbei.pixelxpert.xposed.utils.NetworkTraffic;
import com.tsinbei.pixelxpert.xposed.utils.ShyLinearLayout;
import com.tsinbei.pixelxpert.xposed.utils.StringFormatter;
import com.tsinbei.pixelxpert.xposed.utils.StringFormatter.FormattedStringCallback;
import com.tsinbei.pixelxpert.xposed.utils.SystemUtils;
import com.tsinbei.pixelxpert.xposed.utils.batteryStyles.BatteryBarView;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;
import com.tsinbei.pixelxpert.xposed.utils.toolkit.Logger;
import com.tsinbei.pixelxpert.xposed.utils.toolkit.ResourceTools;

/**
 * @noinspection v
 */
@SystemUIModPack
public class StatusbarMods extends XposedModPack {
	//region Clock
	public static final int POSITION_LEFT = 0;
	public static final int POSITION_CENTER = 1;
	public static final int POSITION_RIGHT = 2;
	public static final int POSITION_LEFT_EXTRA_LEVEL = 3;

	private static final int AM_PM_STYLE_SMALL = 1;
	private static final int AM_PM_STYLE_GONE = 2;
	private final int leftClockPadding, rightClockPadding;
	//A17: the clock renders inside a Jetpack Compose view that has to be moved as a whole
	private static boolean isJetpackClock = false;
	public static boolean isMovingClock = false;
	private View mJetpackClockView = null;
	private View mOngoingChipComposeView;
	private Object localViewCompositionLocal;
	private static int clockPosition = POSITION_LEFT;
	private static int mAmPmStyle = AM_PM_STYLE_GONE;
	private static boolean mShowSeconds = false;
	private static String mStringFormatBefore = "", mStringFormatAfter = "";
	private static boolean mBeforeSmall = true, mAfterSmall = true;
	private Integer mBeforeClockColor = null, mAfterClockColor = null, clockColor = null;
	//endregion

	//region network traffic
	private static boolean networkOnSBEnabled = false;
	private static int networkTrafficPosition = POSITION_LEFT;
	private NetworkTraffic networkTrafficSB = null;
	//endregion

	//region battery bar
	private static boolean BBarEnabled;
	private static boolean BBarColorful;
	private static boolean BBOnlyWhileCharging;
	private static boolean BBOnBottom;
	private static boolean BBSetCentered;
	private static int BBOpacity = 100;
	private static int BBarHeight = 10;
	private static List<Float> batteryLevels = Arrays.asList(20f, 40f);
	private static int[] batteryColors = new int[]{Color.RED, Color.YELLOW};
	private static int chargingColor = Color.WHITE;
	private static int fastChargingColor = Color.WHITE;
	private static int powerSaveColor = Color.parseColor("#FFBF00");
	private static boolean indicateCharging = false;
	private static boolean indicateFastCharging = false;
	private static boolean indicatePowerSave = false;
	private static boolean BBarTransitColors = false;
	private static boolean BBAnimateCharging = false;
	//endregion

	//region privacy chip
	private static boolean HidePrivacyChip = false; //works
	//endregion

	//region general use
	private static final float PADDING_DEFAULT = -0.5f;
	private static final ArrayList<ClockVisibilityCallback> clockVisibilityCallbacks = new ArrayList<>();
	private Object mActivityStarter;
	private static boolean notificationAreaMultiRow = false;
	private static boolean multiRowClockBottom = false;
	private static int NotificationAODIconLimit = 3;
	private static int NotificationIconLimit = 4;
	private Object AODNIC;
	private Object SBNIC;
	private View mAodNicView;
	private ViewGroup mStatusbarStartSide = null;
	private View mCenteredIconArea = null;
	private LinearLayout mSystemIconArea = null;
	private static int currentClockColor = 0;
	private static final ArrayList<StatusbarTextColorCallback> mTextColorCallbacks = new ArrayList<>();
	//    private Object STB = null;

	private TextView mClockView;
	private ViewGroup mNotificationIconContainer = null;
	LinearLayout mNotificationContainerContainer;
	private LinearLayout mLeftVerticalSplitContainer;
	private LinearLayout mLeftExtraRowContainer;
	private static float SBPaddingStart = 0, SBPaddingEnd = 0;
	private static float LandscapeSBPaddingStart = PADDING_DEFAULT, LandscapeSBPaddingEnd = PADDING_DEFAULT;
	private View mShadeHeaderView;
	private FrameLayout mPhoneStatusbarView;

	//endregion

	//region vo_data
	private static final String VO_LTE_SLOT = "volte";
	private static final String VO_WIFI_SLOT = "vowifi";

	private static boolean VolteIconEnabled = false; //works
	private final Executor voDataExec = Runnable::run;

	private Object mStatusBarIconController;

	private ReflectedClass StatusBarIconClass;
	private ReflectedClass StatusBarIconHolderClass;
	private Object volteStatusbarIconHolder;
	private boolean telephonyCallbackRegistered = false;
	private boolean lastVolteAvailable = false;
	private final serverStateCallback voDataCallback = new serverStateCallback();
	//endregion

	private static boolean VowifiIconEnabled = false;
	private Object vowifiStatusbarIconHolder;
	private boolean lastVowifiAvailable = false;
	//endregion

	//region combined signal icons
	private boolean mWifiVisible = false;
	private static boolean CombineSignalIcons = false;
	private static boolean HideRoamingState = false;
	private Object mTunerService;
	public static final String ICON_HIDE_LIST = "icon_blacklist";
	//endregion
	//region app profile switch
	public static final String APP_SWITCH_SLOT = "app_switch";
	private Object mAppSwitchStatusbarIconHolder = null;

	private static boolean StatusbarAppSwitchIconEnabled = false; //works

	private final BroadcastReceiver mAppProfileSwitchReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			if (Constants.ACTION_PROFILE_SWITCH_AVAILABLE.equals(intent.getAction())) {
				boolean isAvailable = intent.getBooleanExtra("available", false);
				if (isAvailable
						&& StatusbarAppSwitchIconEnabled
						&& mStatusBarIconController != null) {
					callMethod(mStatusBarIconController, "setIcon", APP_SWITCH_SLOT, mAppSwitchStatusbarIconHolder);
				} else {
					removeSBIconSlot(APP_SWITCH_SLOT);
				}
			}
		}
	};
	//endregion

	@SuppressLint("DiscouragedApi")
	public StatusbarMods(Context context) {
		super(context);
		rightClockPadding = mContext.getResources().getDimensionPixelSize(dimenIdOf("status_bar_clock_starting_padding"));
		leftClockPadding = mContext.getResources().getDimensionPixelSize(dimenIdOf("status_bar_left_clock_end_padding"));
	}

	private void initSwitchIcon() {
		try {
			Icon appSwitchIcon = Icon.createWithResource(BuildConfig.APPLICATION_ID, R.drawable.ic_app_switch);

			Object appSwitchStatusbarIcon = getStatusbarIconFor(appSwitchIcon, APP_SWITCH_SLOT);

			mAppSwitchStatusbarIconHolder = getStatusbarIconHolderFor(appSwitchStatusbarIcon);
		} catch (Throwable ignored) {
		}
	}

	public void onPreferenceUpdated(String... Key) {
		if (Xprefs == null) return;

		StatusbarAppSwitchIconEnabled = Xprefs.getBoolean("StatusbarAppSwitchIconEnabled", false);

		HidePrivacyChip = Xprefs.getBoolean("HidePrivacyChip", false);

		HideRoamingState = Xprefs.getBoolean("HideRoamingState", false);

		CombineSignalIcons = Xprefs.getBoolean("combinedSignalEnabled", false);
		wifiVisibleChanged();

		if (Key.length > 0 && Key[0].equals("notificationAreaMultiRow")) { //WHY we check the old value? because if prefs is empty it will fill it up and count an unwanted change
			boolean newnotificationAreaMultiRow = Xprefs.getBoolean("notificationAreaMultiRow", false);
			if (newnotificationAreaMultiRow != notificationAreaMultiRow) {
				SystemUtils.killSelf();
			}
		}
		if (Key.length > 0 && Key[0].equals("multiRowClockBottom")) {
			boolean newMultiRowClockBottom = Xprefs.getBoolean("multiRowClockBottom", false);
			if (newMultiRowClockBottom != multiRowClockBottom) {
				SystemUtils.killSelf();
			}
		}
		notificationAreaMultiRow = Xprefs.getBoolean("notificationAreaMultiRow", false);
		multiRowClockBottom = Xprefs.getBoolean("multiRowClockBottom", false);

		try {
			NotificationIconLimit = Integer.parseInt(Xprefs.getString("NotificationIconLimit", "").trim());
		} catch (Throwable ignored) {
			NotificationIconLimit = getIntegerResource("max_notif_static_icons", 4);
		}


		try {
			NotificationAODIconLimit = Integer.parseInt(Xprefs.getString("NotificationAODIconLimit", "").trim());
		} catch (Throwable ignored) {
			NotificationAODIconLimit = getIntegerResource("max_notif_icons_on_aod", 3);
		}

		if (AODNIC != null) {
			setObjectField(AODNIC, "maxIcons", aodIconLimit());
		}
		if (SBNIC != null) {
			setObjectField(SBNIC, "maxIcons", NotificationIconLimit);
		}
		if (mAodNicView != null) {
			mAodNicView.post(() -> {
				setObjectField(mAodNicView, "mMaxIcons", aodIconLimit());
				mAodNicView.requestLayout();
			});
		}

		List<Float> paddings = Xprefs.getSliderValues("statusbarPaddings", 0);

		if (paddings.size() > 1) {
			SBPaddingStart = paddings.get(0);
			SBPaddingEnd = 100f - paddings.get(1);
		}
		List<Float> landscapePaddings = Xprefs.getSliderValues("qsStatusbarPaddings", 0);
		if (landscapePaddings.size() > 1) {
			LandscapeSBPaddingStart = landscapePaddings.get(0);
			LandscapeSBPaddingEnd = 100f - landscapePaddings.get(1);
		}

		//region BatteryBar Settings
		BBarEnabled = Xprefs.getBoolean("BBarEnabled", false);
		BBarColorful = Xprefs.getBoolean("BBarColorful", false);
		BBOnlyWhileCharging = Xprefs.getBoolean("BBOnlyWhileCharging", false);
		BBOnBottom = Xprefs.getBoolean("BBOnBottom", false);
		BBSetCentered = Xprefs.getBoolean("BBSetCentered", false);
		BBOpacity = Xprefs.getSliderInt("BBOpacity", 100);
		BBarHeight = Xprefs.getSliderInt("BBarHeight", 50);
		BBarTransitColors = Xprefs.getBoolean("BBarTransitColors", false);
		BBAnimateCharging = Xprefs.getBoolean("BBAnimateCharging", false);

		batteryLevels = Xprefs.getSliderValues("batteryWarningRange", 0);

		batteryColors = new int[]{
				Xprefs.getInt("batteryCriticalColor", Color.RED),
				Xprefs.getInt("batteryWarningColor", Color.YELLOW)};


		indicateFastCharging = Xprefs.getBoolean("indicateFastCharging", false);
		indicatePowerSave = Xprefs.getBoolean("indicatePowerSave", false);
		indicateCharging = Xprefs.getBoolean("indicateCharging", true);

		chargingColor = Xprefs.getInt("batteryChargingColor", Color.GREEN);
		fastChargingColor = Xprefs.getInt("batteryFastChargingColor", Color.BLUE);
		powerSaveColor = Xprefs.getInt("batteryPowerSaveColor", Color.parseColor("#FFBF00"));

		if (BBarEnabled) {
			placeBatteryBar();
		}

		if (BatteryBarView.hasInstance()) {
			refreshBatteryBar(BatteryBarView.getInstance());
		}
		//endregion BatteryBar Settings


		//region network Traffic settings
		networkOnSBEnabled = Xprefs.getBoolean("networkOnSBEnabled", false);
		String networkTrafficModeStr = Xprefs.getString("networkTrafficMode", "0");
		int networkTrafficMode = Integer.parseInt(networkTrafficModeStr);

		boolean networkTrafficRXTop = Xprefs.getBoolean("networkTrafficRXTop", true);
		int networkTrafficDLColor = Xprefs.getInt("networkTrafficDLColor", Color.GREEN);
		int networkTrafficULColor = Xprefs.getInt("networkTrafficULColor", Color.RED);
		int networkTrafficOpacity = Xprefs.getSliderInt("networkTrafficOpacity", 100);
		int networkTrafficInterval = Xprefs.getSliderInt("networkTrafficInterval", 1);
		boolean networkTrafficColorful = Xprefs.getBoolean("networkTrafficColorful", false);
		boolean networkTrafficShowIcons = Xprefs.getBoolean("networkTrafficShowIcons", true);
		boolean networkTrafficShowInBits = Xprefs.getBoolean("networkTrafficShowInBits", false);

		if (networkOnSBEnabled) {
			networkTrafficPosition = Integer.parseInt(Xprefs.getString("networkTrafficPosition", String.valueOf(POSITION_RIGHT)));
			if (networkTrafficPosition == POSITION_LEFT_EXTRA_LEVEL) {
				Xprefs.edit().putString("networkTrafficPosition", String.valueOf(POSITION_LEFT)).apply();
				networkTrafficPosition = POSITION_LEFT;
			}

			String thresholdText = Xprefs.getString("networkTrafficThreshold", "10");

			int networkTrafficThreshold;
			try {
				networkTrafficThreshold = Math.round(Float.parseFloat(thresholdText));
			} catch (Exception ignored) {
				networkTrafficThreshold = 10;
			}
			NetworkTraffic.setConstants(networkTrafficInterval, networkTrafficThreshold, networkTrafficMode, networkTrafficRXTop, networkTrafficColorful, networkTrafficDLColor, networkTrafficULColor, networkTrafficOpacity, networkTrafficShowIcons, networkTrafficShowInBits);

		}
		if (networkOnSBEnabled) {
			networkTrafficSB = NetworkTraffic.getInstance(mContext, true);
			networkTrafficSB.update();
		}
		placeNTSB();

		//endregion network settings

		//region clock settings
		clockPosition = Integer.parseInt(Xprefs.getString("SBClockLoc", String.valueOf(POSITION_LEFT)));
		if (clockPosition == POSITION_LEFT_EXTRA_LEVEL) {
			Xprefs.edit().putString("SBClockLoc", String.valueOf(POSITION_LEFT)).apply();
			clockPosition = POSITION_LEFT;
		}

		mShowSeconds = Xprefs.getBoolean("SBCShowSeconds", false);
		mAmPmStyle = Integer.parseInt(Xprefs.getString("SBCAmPmStyle", String.valueOf(AM_PM_STYLE_GONE)));

		mStringFormatBefore = Xprefs.getString("DateFormatBeforeSBC", "");
		mStringFormatAfter = Xprefs.getString("DateFormatAfterSBC", "");
		mBeforeSmall = Xprefs.getBoolean("BeforeSBCSmall", true);
		mAfterSmall = Xprefs.getBoolean("AfterSBCSmall", true);

		if (Xprefs.getBoolean("SBCClockColorful", false)) {
			clockColor = Xprefs.getInt("SBCClockColor", Color.WHITE);
			mBeforeClockColor = Xprefs.getInt("SBCBeforeClockColor", Color.WHITE);
			mAfterClockColor = Xprefs.getInt("SBCAfterClockColor", Color.WHITE);
		} else {
			clockColor
					= mBeforeClockColor
					= mAfterClockColor
					= null;
		}

		if ((mStringFormatBefore + mStringFormatAfter).trim().isEmpty()) {
			int SBCDayOfWeekMode = Integer.parseInt(Xprefs.getString("SBCDayOfWeekMode", "0"));

			switch (SBCDayOfWeekMode) {
				case 0:
					mStringFormatAfter = mStringFormatBefore = "";
					break;
				case 1:
					mStringFormatBefore = "$GEEE ";
					mStringFormatAfter = "";
					mBeforeSmall = false;
					break;
				case 2:
					mStringFormatBefore = "$GEEE ";
					mStringFormatAfter = "";
					mBeforeSmall = true;
					break;
				case 3:
					mStringFormatBefore = "";
					mStringFormatAfter = " $GEEE";
					mAfterSmall = false;
					break;
				case 4:
					mStringFormatBefore = "";
					mStringFormatAfter = " $GEEE";
					mAfterSmall = true;
					break;
			}
		}

		//A17 Jetpack clock reads the seconds setting from SysUI Tuner's secure setting
		if (mContext != null && isJetpackClock) {
			try {
				int current = android.provider.Settings.Secure.getInt(mContext.getContentResolver(), "clock_seconds", 0);
				int desired = mShowSeconds ? 1 : 0;
				if (current != desired) {
					android.provider.Settings.Secure.putInt(mContext.getContentResolver(), "clock_seconds", desired);
				}
			} catch (Throwable ignored) {
			}
		}

		try {
			placeClock();
			updateClock();
		} catch (Throwable ignored) {}
		//endregion clock settings

		//region vo_data
		VolteIconEnabled = Xprefs.getBoolean("VolteIconEnabled", false);
		VowifiIconEnabled = Xprefs.getBoolean("VowifiIconEnabled", false);
		//endregion

		if (Key.length > 0) {
			switch (Key[0]) {
				case "statusbarPaddings":
					updateStatusbarHeight();
					break;
				case "qsStatusbarPaddings":
					applyLandscapePadding();
					updateStatusbarHeight();
					break;
				case "VolteIconEnabled":
				case "VowifiIconEnabled":
					if (VolteIconEnabled || VowifiIconEnabled) {
						initVoData();

						if (!VolteIconEnabled) removeSBIconSlot(VO_LTE_SLOT);
						if (!VowifiIconEnabled) removeSBIconSlot(VO_WIFI_SLOT);
					} else
						removeVoDataCallback();
					break;
			}
		}
	}

	@SuppressLint("DiscouragedApi")
	private int getIntegerResource(String resourceName, int defaultValue) {
		try {
			return mContext.getResources().getInteger(resourceIdOf(resourceName, "integer"));
		} catch (Throwable ignored) {
			return defaultValue;
		}
	}

	private void updateClock() {
		try {
			mClockView.post(() -> { //the builtin update method doesn't care about the format. Just the text sadly
				callMethod(getObjectField(mClockView, "mCalendar"), "setTimeInMillis", System.currentTimeMillis());

				mClockView.setText((CharSequence) callMethod(mClockView, "getSmallTime"));
			});
		} catch (Throwable ignored) {
		}
	}

	@SuppressLint("DiscouragedApi")
	@Override
	public void onPackageLoaded(XposedModuleInterface.PackageReadyParam PRParam) throws Throwable {
		IntentFilter filter = new IntentFilter();
		filter.addAction(Constants.ACTION_PROFILE_SWITCH_AVAILABLE);
		mContext.registerReceiver(mAppProfileSwitchReceiver, filter, Context.RECEIVER_EXPORTED);

		//region needed classes
		ReflectedClass ClockClass = ReflectedClass.of("com.android.systemui.statusbar.policy.Clock");
		ReflectedClass PhoneStatusBarViewClass = ReflectedClass.of("com.android.systemui.statusbar.phone.PhoneStatusBarView");
		ReflectedClass NotificationIconContainerClass = ReflectedClass.of("com.android.systemui.statusbar.phone.NotificationIconContainer");
		ReflectedClass TunerServiceImplClass = ReflectedClass.of("com.android.systemui.tuner.TunerServiceImpl");

		//A17: reparenting a ComposeView disposes its composition and blanks the clock.
		//Suppress disposal only while we are the ones moving it.
		try {
			ReflectedClass AbstractComposeViewClass = ReflectedClass.of("androidx.compose.ui.platform.AbstractComposeView");
			AbstractComposeViewClass.before("disposeComposition").run(param -> {
				if (isMovingClock) {
					param.setResult(null);
				}
			});
		} catch (Throwable ignored) {}

		ReflectedClass ConnectivityCallbackHandlerClass = ReflectedClass.of("com.android.systemui.statusbar.connectivity.CallbackHandler");
		ReflectedClass NotificationIconContainerAlwaysOnDisplayViewModelClass = ReflectedClass.ofIfPossible("com.android.systemui.statusbar.notification.icon.ui.viewmodel.NotificationIconContainerAlwaysOnDisplayViewModel");
		ReflectedClass NotificationIconContainerStatusBarViewModelClass = ReflectedClass.ofIfPossible("com.android.systemui.statusbar.notification.icon.ui.viewmodel.NotificationIconContainerStatusBarViewModel");
		StatusBarIconClass = ReflectedClass.of("com.android.internal.statusbar.StatusBarIcon");
		StatusBarIconHolderClass = ReflectedClass.of("com.android.systemui.statusbar.phone.StatusBarIconHolder");
		ReflectedClass PrivacyItemClass = ReflectedClass.of("com.android.systemui.privacy.PrivacyItem");
		ReflectedClass PhoneStatusBarViewControllerClass = ReflectedClass.of("com.android.systemui.statusbar.phone.PhoneStatusBarViewController");
		ReflectedClass KeyguardStateControllerImplClass = ReflectedClass.of("com.android.systemui.statusbar.policy.KeyguardStateControllerImpl");
		ReflectedClass StatusBarIconControllerImplClass = ReflectedClass.of("com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl");
		ReflectedClass ShadeHeaderControllerClass = ReflectedClass.of("com.android.systemui.shade.ShadeHeaderController");
		ReflectedClass ActivityStarterImplClass = ReflectedClass.of("com.android.systemui.statusbar.phone.ActivityStarterImpl");
		//endregion


		KeyguardStateControllerImplClass
				.after("notifyKeyguardState")
				.run(param -> {
					Object mKeyguardUpdateMonitor = getObjectField(param.thisObject, "mKeyguardUpdateMonitor");
					boolean keyguardShowing = (boolean) getObjectField(mKeyguardUpdateMonitor, "mKeyguardShowing");
					for (ClockVisibilityCallback c : clockVisibilityCallbacks)
					{
						try {
							c.OnVisibilityChanged(!keyguardShowing);
						} catch (Throwable ignored) {}
					}
				});

		StatusBarIconControllerImplClass
				.afterConstruction()
				.run(param -> mStatusBarIconController = param.thisObject);


		if (NotificationIconContainerAlwaysOnDisplayViewModelClass.getClazz() != null) //Viewbinder implementation of the notification icon container
		{
			NotificationIconContainerAlwaysOnDisplayViewModelClass
					.afterConstruction()
					.run(param -> {
						AODNIC = param.thisObject;
						setObjectField(AODNIC, "maxIcons", aodIconLimit());
					});

			NotificationIconContainerStatusBarViewModelClass
					.afterConstruction()
					.run(param -> {
						SBNIC = param.thisObject;
						setObjectField(SBNIC, "maxIcons", NotificationIconLimit);
					});
		}

		ReflectedClass.ofIfPossible("com.android.systemui.statusbar.notification.icon.ui.viewbinder.NotificationIconContainerViewBinder$bind$4")
				.afterConstruction().run(param -> {
					try {
						Object model = getObjectField(param.thisObject, "$viewModel");
						View view = (View) getObjectField(param.thisObject, "$view");
						AODNIC = model;
						mAodNicView = view;
						setObjectField(model, "maxIcons", aodIconLimit());
						setObjectField(view, "mMaxIcons", aodIconLimit());
						view.post(view::requestLayout);
					} catch (Throwable t) {
						Logger.log("AOD notification icon binder unavailable", t);
					}
				});
		initSwitchIcon();

		//forcing a refresh on statusbar once the charging chip goes away to avoid layout issues
		//only needed if chip is shown on lockscreen and device is unlocked quickly afterwards


		//region combined signal icons
		TunerServiceImplClass
				.afterConstruction()
				.run(param -> {
					mTunerService = param.thisObject;
					ReflectedClass.of(getObjectField(param.thisObject, "mObserver").getClass())
							.after("onChange")
							.run(param2 -> wifiVisibleChanged());
				});

		TunerServiceImplClass
				.after("addTunable")
				.run(param -> {
					if (param.args[1].getClass().equals(String[].class)
							&& Arrays.asList((String[]) param.args[1]).contains(ICON_HIDE_LIST)) {
						wifiVisibleChanged();
					} else if (ICON_HIDE_LIST.equals(param.args[1])) {
						wifiVisibleChanged();
					}
				});

		ConnectivityCallbackHandlerClass
				.after("setWifiIndicators")
				.run(param -> {
					boolean wifiVisible = getBooleanField(getObjectField(param.args[0], "statusIcon"), "visible");
					if (wifiVisible != mWifiVisible) {
						mWifiVisible = wifiVisible;
						if (CombineSignalIcons) {
							wifiVisibleChanged();
						}
					}
				});
		//endregion

		//region privacy chip
		PrivacyItemClass //A16 //qpr2b2 has removed the constructor, but it does do a distinct thing before using them. (Sunglass + roll emoji goes here)
				.before("hashCode")
				.run(param -> {
					if(HidePrivacyChip)
					{
						setObjectField(param.thisObject, "paused", true);
					}
				});
		//endregion

		//region SB Padding
		PhoneStatusBarViewClass
				.afterConstruction()
				.run(param -> mPhoneStatusbarView = (FrameLayout) param.thisObject);

		PhoneStatusBarViewClass
				.after("updateStatusBarHeight")
				.run(param -> {
					@SuppressLint("DiscouragedApi")
					View sbContentsView = ((View) param.thisObject).findViewById(idOf("status_bar_contents"));

					applyStatusbarPadding(sbContentsView);
				});
		//endregion

		//region multi row statusbar
		//bypassing the max icon limit during measurement
		NotificationIconContainerClass
				.before("onMeasure")
				.run(param -> {
					if (param.thisObject == mNotificationIconContainer
							|| (mNotificationIconContainer == null && ((View) param.thisObject).getId() == idOf("notificationIcons"))) {
						setAdditionalInstanceField(param.thisObject, "pxOriginalStaticLayout", getObjectField(param.thisObject, "mIsStaticLayout"));
						setObjectField(param.thisObject, "mIsStaticLayout", false);
					}
				});

		NotificationIconContainerClass
				.after("onMeasure")
				.run(param -> {
					Object original = getAdditionalInstanceField(param.thisObject, "pxOriginalStaticLayout");
					if (original != null) setObjectField(param.thisObject, "mIsStaticLayout", original);
				});
		NotificationIconContainerClass.before("isOverflowing").run(param -> {
			if (aodIconLimit() <= 0) return;
			try {
				if (param.thisObject == mAodNicView || "aod".equals(getObjectField(param.thisObject, "mLogTag"))) {
					param.setResult(false);
				}
			} catch (Throwable ignored) {}
		});

		//endregion

		//update statusbar
		PhoneStatusBarViewClass
				.after("onConfigurationChanged")
				.run(param -> new Timer().schedule(new TimerTask() {
					@Override
					public void run() {
						if (BatteryBarView.hasInstance()) {
							BatteryBarView.getInstance().post(() -> refreshBatteryBar(BatteryBarView.getInstance()));
						}
					}
				}, 2000));

		//stealing a working activity starter
		ActivityStarterImplClass
				.afterConstruction()
				.run(param -> {
					if(mActivityStarter == null)
						mActivityStarter = param.thisObject;
				});

		final ClickListener clickListener = new ClickListener();

		ShadeHeaderControllerClass
				.after("onInit")
				.run(param -> {
					//A17: the root header view field was renamed from mView; use the
					//clock/date views directly instead of looking them up by id.
					View clock = (View) getObjectField(param.thisObject, "clock");
					View date = (View) getObjectField(param.thisObject, "date");
					try {
						Object header = getObjectField(param.thisObject, "mView");
						if (header instanceof View) mShadeHeaderView = (View) header;
						else if (clock.getParent() instanceof View) mShadeHeaderView = (View) clock.getParent();
						applyLandscapePadding();
					} catch (Throwable ignored) { }

					clock.setOnClickListener(clickListener);
					clock.setOnLongClickListener(clickListener);

					date.setOnClickListener(clickListener);
					date.setOnLongClickListener(clickListener);
				});

		//modding clock, adding additional objects,
		PhoneStatusBarViewControllerClass
				.after("onViewAttached")
				.run(param -> {
					mClockView = mPhoneStatusbarView.findViewById(idOf("clock"));
					updateClockColor();

					mPhoneStatusbarView.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> setHeights());

					mStatusbarStartSide = mPhoneStatusbarView.findViewById(idOf("status_bar_start_side_except_heads_up"));

					mSystemIconArea = mPhoneStatusbarView.findViewById(idOf("statusIcons"));

					createCenterIconArea();

					makeLeftSplitArea();

					if (BBarEnabled) //in case we got the config but view wasn't ready yet
					{
						placeBatteryBar();
					}

					if (VolteIconEnabled || VowifiIconEnabled) //in case we got the config but context wasn't ready yet
					{
						initVoData();
					}

					if (networkOnSBEnabled) {
						networkTrafficSB = NetworkTraffic.getInstance(mContext, true);
						placeNTSB();
					}


					if (mNotificationIconContainer.getChildCount() == 0) {
						mNotificationContainerContainer.setVisibility(GONE);
					}
					setHeights();

					placeClock();
				});

		//clock mods
		//A17: the statusbar clock is composed by Jetpack Compose. Formats come from
		//ClockInteractor instead of the legacy Clock view, so hook it when present.
		try {
			ReflectedClass clockInteractorClass = ReflectedClass.of("com.android.systemui.clock.domain.interactor.ClockInteractor");
			java.util.Set<?> clockFormatHooks = clockInteractorClass.after("getClockTextFormatString").run(param -> {
				String orig = (String) param.getResult();
				String customFormat = orig;

				// Force leading zero for 24-hour format (e.g. 00:23 instead of 0:23)
				customFormat = customFormat.replaceAll("(?<!H)H(?!H)", "HH");

				// apply am/pm (Since Compose renders as String, this will be 100% size)
				if (mAmPmStyle != AM_PM_STYLE_GONE && !customFormat.contains("a")) {
					customFormat = customFormat + "\u202fa";
				} else if (mAmPmStyle == AM_PM_STYLE_GONE && customFormat.contains("a")) {
					customFormat = customFormat.replace("\u202fa", "").replace(" a", "").replace("a", "");
				}

				// Fix native SystemUI bug: remove trailing spaces left over from removing seconds or AM/PM
				customFormat = customFormat.trim();

				// custom text before / after
				java.util.function.Function<String, String> escapeAll = (input) -> {
					if (input == null || input.isEmpty()) return "";
					return "'" + input.replace("'", "''") + "'";
				};

				if (!mStringFormatBefore.isEmpty()) {
					customFormat = escapeAll.apply(mStringFormatBefore.trim()) + "\u202f" + customFormat;
				}
				if (!mStringFormatAfter.isEmpty()) {
					customFormat = customFormat + "\u202f" + escapeAll.apply(mStringFormatAfter.trim());
				}
				param.setResult(customFormat);
			});

			clockInteractorClass.after("createFormatters").run(param -> {
				Object formatters = param.getResult();
				if (formatters == null) return;

				java.text.SimpleDateFormat amPmShown = (java.text.SimpleDateFormat) getObjectField(formatters, "clockTextAmPmShown");
				java.text.SimpleDateFormat amPmGone = (java.text.SimpleDateFormat) getObjectField(formatters, "clockTextAmPmGone");

				//route the composed clock text through our formatter so custom
				//variables (temperature, date, network stats...) keep working
				class PXClockFormatter extends java.text.SimpleDateFormat {
					public PXClockFormatter(String pattern) {
						super(pattern);
					}

					@Override
					public StringBuffer format(java.util.Date date, StringBuffer toAppendTo, java.text.FieldPosition pos) {
						StringBuffer original = super.format(date, new StringBuffer(), pos);
						CharSequence formatted = stringFormatter.formatString(original.toString());
						toAppendTo.append(formatted);
						return toAppendTo;
					}
				}

				setObjectField(formatters, "clockTextAmPmShown", new PXClockFormatter(amPmShown.toPattern()));
				setObjectField(formatters, "clockTextAmPmGone", new PXClockFormatter(amPmGone.toPattern()));
			});
		isJetpackClock = (clockFormatHooks != null && !clockFormatHooks.isEmpty());
		} catch (Throwable t) {
			Logger.log("ClockInteractor not found, skipping Android 17 Compose clock hooks.", t);
		}

		if (isJetpackClock) {
			ReflectedClass.of("androidx.compose.ui.platform.ComposeView").after("setContent").run(param -> {
				if (param.thisObject == mJetpackClockView) setupOngoingChipComposeView();
			});
			ReflectedClass.ofIfPossible("com.android.systemui.statusbar.chips.ui.compose.OngoingActivityChipsKt")
					.before("OngoingActivityChips").run(param -> {
						if (mOngoingChipComposeView != null && getHostComposeView(param.args) == mJetpackClockView) param.setResult(null);
					});
			ReflectedClass.ofIfPossible("com.android.systemui.clock.ui.composable.ClockKt")
					.before(java.util.regex.Pattern.compile("Clock.*")).run(param -> {
						if (mOngoingChipComposeView != null && getHostComposeView(param.args) == mOngoingChipComposeView) param.setResult(null);
					});
		}

		ClockClass
				.before("getSmallTime")
				.run(param -> {
					setObjectField(param.thisObject, "mAmPmStyle", AM_PM_STYLE_GONE);
					setObjectField(param.thisObject, "mShowSeconds", mShowSeconds);
				});

		ClockClass
				.after("getSmallTime")
				.run(param -> {
					if (param.thisObject != mClockView)
						return; //We don't want custom format in QS header. do we?

					SpannableStringBuilder result = new SpannableStringBuilder();
					result.append(getFormattedString(mStringFormatBefore, mBeforeSmall, mBeforeClockColor)); //before clock
					SpannableStringBuilder clockText = SpannableStringBuilder.valueOf((CharSequence) param.getResult()); //THE clock
					if (clockColor != null) {
						clockText.setSpan(new NetworkTraffic.TrafficStyle(clockColor), 0, (clockText).length(),
								Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
					}
					result.append(clockText);
					if (mAmPmStyle != AM_PM_STYLE_GONE) {
						result.append(getFormattedString("$Ga", mAmPmStyle == AM_PM_STYLE_SMALL, clockColor));
					}
					result.append(getFormattedString(mStringFormatAfter, mAfterSmall, mAfterClockColor)); //after clock

					if (getAdditionalInstanceField(param.thisObject, "stringFormatCallBack") == null) {
						FormattedStringCallback callback = () -> {
							if (!mShowSeconds) //don't update again if it's going to do it every second anyway
								updateClock();
						};

						stringFormatter.registerCallback(callback);
						setAdditionalInstanceField(param.thisObject, "stringFormatCallBack", callback);
					}
					param.setResult(result);
				});

		//using clock colors for network traffic and battery bar
		ClockClass
				.after("onDarkChanged")
				.run(param -> {
					if (param.thisObject != mClockView)
						return; //We don't want colors of QS header. only statusbar

					updateClockColor();
					if (BatteryBarView.hasInstance()) {
						refreshBatteryBar(BatteryBarView.getInstance());
					}
				});

		//region mobile roaming
		ReflectedClass MobileIconsInteractorImplClass = ReflectedClass.of("com.android.systemui.statusbar.pipeline.mobile.domain.interactor.MobileIconsInteractorImpl");

		//we must use the classes defined in the apk. using our own will fail
		ReflectedClass ReadonlyStateFlowClass = ReflectedClass.of("kotlinx.coroutines.flow.ReadonlyStateFlow");

		MobileIconsInteractorImplClass
				.after("getMobileConnectionInteractorForSubId")
				.run(param -> {
					if (HideRoamingState) {
						setObjectField(param.getResult(), "isRoaming", ReadonlyStateFlowClass.getClazz().getConstructors()[0].newInstance(getStateFlowImplOf(false)));
					}
				});
		//endregion
	}

	private void applyStatusbarPadding(View view) {
		if (view == null) return;
		int rotation = view.getDisplay() == null ? Surface.ROTATION_0 : view.getDisplay().getRotation();
		boolean landscape = rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270;
		float start = landscape ? LandscapeSBPaddingStart : SBPaddingStart;
		float end = landscape ? LandscapeSBPaddingEnd : SBPaddingEnd;
		if (start == PADDING_DEFAULT && end == PADDING_DEFAULT) return;
		int width = view.getResources().getDisplayMetrics().widthPixels;
		int paddingStart = start == PADDING_DEFAULT ? view.getPaddingStart() : Math.round(start * width / 100f);
		int paddingEnd = end == PADDING_DEFAULT ? view.getPaddingEnd() : Math.round(end * width / 100f);
		view.setPaddingRelative(paddingStart, view.getPaddingTop(), paddingEnd, view.getPaddingBottom());
	}

	private void applyLandscapePadding() {
		View header = mShadeHeaderView;
		if (header == null) return;
		int rotation = header.getDisplay() == null ? Surface.ROTATION_0 : header.getDisplay().getRotation();
		if (rotation != Surface.ROTATION_90 && rotation != Surface.ROTATION_270) return;
		int width = header.getResources().getDisplayMetrics().widthPixels;
		int start = LandscapeSBPaddingStart == PADDING_DEFAULT ? header.getPaddingStart()
				: Math.round(LandscapeSBPaddingStart * width / 100f);
		int end = LandscapeSBPaddingEnd == PADDING_DEFAULT ? header.getPaddingEnd()
				: Math.round(LandscapeSBPaddingEnd * width / 100f);
		header.setPaddingRelative(start, header.getPaddingTop(), end, header.getPaddingBottom());
		header.requestLayout();
	}

	private void createCenterIconArea() {
		mCenteredIconArea = new LinearLayout(mContext);
		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT);
		lp.gravity = Gravity.CENTER;
		mCenteredIconArea.setLayoutParams(lp);
		mPhoneStatusbarView.addView(mCenteredIconArea);
	}

	private void updateClockColor() {
		if(mClockView == null) return;

		currentClockColor = mClockView.getTextColors().getDefaultColor();

		for (StatusbarTextColorCallback callback : mTextColorCallbacks) {
			callback.onTextColorChanged(currentClockColor);
		}
	}

	public static @ColorInt int getCurrentClockColor() {
		return currentClockColor;
	}

	public static int registerTextColorCallback(StatusbarTextColorCallback callback) {
		mTextColorCallbacks.add(callback);
		return currentClockColor;
	}

	private void updateStatusbarHeight() {
		try {
			callMethod(mPhoneStatusbarView, "updateStatusBarHeight");
		} catch (Throwable ignored) {
			

		}
	}

	//region double row left area
	@SuppressLint("DiscouragedApi")
	private void makeLeftSplitArea() {
		mNotificationIconContainer = mPhoneStatusbarView.findViewById(idOf("notificationIcons"));

		mNotificationContainerContainer = new LinearLayout(mContext);
		mNotificationContainerContainer.setClipChildren(false); //allowing headsup icon to go beyond

		if (mLeftVerticalSplitContainer == null) {
			mLeftVerticalSplitContainer = new LinearLayout(mContext);
			mLeftVerticalSplitContainer.setClipChildren(false); //allowing headsup icon to go beyond
		} else {
			mLeftVerticalSplitContainer.removeAllViews();
			if (mLeftVerticalSplitContainer.getParent() != null)
				((ViewGroup) mLeftVerticalSplitContainer.getParent()).removeView(mLeftVerticalSplitContainer);
		}

		mLeftVerticalSplitContainer.setOrientation(VERTICAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
		int margin = ResourceTools.dpToPx(mContext, 4);
		lp.topMargin = margin;
		lp.bottomMargin = margin;

		mLeftVerticalSplitContainer.setLayoutParams(lp);
		mLeftVerticalSplitContainer.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> setHeights());

		LayoutTransition layoutTransition = new LayoutTransition();
		layoutTransition.enableTransitionType(LayoutTransition.CHANGING);
		layoutTransition.setDuration(200);
		mLeftVerticalSplitContainer.setLayoutTransition(layoutTransition);

		mLeftExtraRowContainer = new ShyLinearLayout(mContext);
		if (!multiRowClockBottom) {
			mLeftVerticalSplitContainer.addView(mLeftExtraRowContainer, 0);
		}

		ViewGroup parent = (ViewGroup) mNotificationIconContainer.getParent();

		parent.addView(mLeftVerticalSplitContainer, parent.indexOfChild(mNotificationIconContainer));
		parent.removeView(mNotificationIconContainer);
		mLeftVerticalSplitContainer.addView(mNotificationContainerContainer);

		if (multiRowClockBottom) {
			mLeftVerticalSplitContainer.addView(mLeftExtraRowContainer);
		}

		repositionOngoingChip();

		mNotificationContainerContainer.addView(mNotificationIconContainer);

		((LinearLayout.LayoutParams) mNotificationIconContainer.getLayoutParams()).weight = 100;
		mNotificationIconContainer.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
			@Override
			public void onChildViewAdded(View parent, View child) {
				mNotificationContainerContainer.setVisibility(VISIBLE);
				setHeights();
			}

			@Override
			public void onChildViewRemoved(View parent, View child) {
				if (mNotificationIconContainer.getChildCount() == 0) {
					mNotificationContainerContainer.setVisibility(GONE);
					setHeights();
				}
			}
		});

		((View) mStatusbarStartSide.getParent()).getLayoutParams().height = MATCH_PARENT;
		mStatusbarStartSide.getLayoutParams().height = MATCH_PARENT;
		mLeftVerticalSplitContainer.getLayoutParams().height = MATCH_PARENT;
	}

	private void repositionOngoingChip() {
		if (isJetpackClock) {
			placeOngoingChip();
			return;
		}
		View ongoingChipComposeView = findComposeView(mPhoneStatusbarView.findViewById(idOf("status_bar_start_side_except_heads_up")));
		reAddView(mNotificationContainerContainer, ongoingChipComposeView);
	}

	private View findComposeView(ViewGroup parent) {
		if (parent == null) return null;
		for(int i = 0; i < parent.getChildCount(); i++)
		{
			View child = parent.getChildAt(i);
			if(child != null && child != mOngoingChipComposeView && child.getClass().getName().endsWith("ComposeView"))
				return child;
		}
		return null;
	}


	private void setHeights() {
		@SuppressLint("DiscouragedApi") int statusbarHeight = mPhoneStatusbarView.getLayoutParams().height
				- mContext.getResources().getDimensionPixelSize(dimenIdOf("status_bar_padding_top"));

		mNotificationContainerContainer.getLayoutParams().height = (mLeftExtraRowContainer.getVisibility() == VISIBLE) ? statusbarHeight / 2 : MATCH_PARENT;
		mLeftExtraRowContainer.getLayoutParams().height = ((mNotificationContainerContainer.getVisibility() == VISIBLE) ? statusbarHeight / 2 : MATCH_PARENT);
		if (networkOnSBEnabled) {
			networkTrafficSB.getLayoutParams().height = statusbarHeight / ((networkTrafficPosition == POSITION_LEFT && notificationAreaMultiRow) ? 2 : 1);
		}
	}
	//endregion

	//region battery bar related
	private void refreshBatteryBar(BatteryBarView instance) {
		BatteryBarView.setStaticColor(batteryLevels, batteryColors, indicateCharging, chargingColor, indicateFastCharging, fastChargingColor, indicatePowerSave, powerSaveColor, BBarTransitColors, BBAnimateCharging);
		instance.setVisibility((BBarEnabled) ? VISIBLE : GONE);
		instance.setColorful(BBarColorful);
		instance.setOnlyWhileCharging(BBOnlyWhileCharging);
		instance.setOnTop(!BBOnBottom);
		instance.setAlphaPct(BBOpacity);
		instance.setBarHeight(Math.round(BBarHeight / 10f) + 5);
		instance.setCenterBased(BBSetCentered);
		instance.refreshLayout();
	}

	private void placeBatteryBar() {
		try {
			BatteryBarView batteryBarView = BatteryBarView.getInstance(mContext);
			try {
				((ViewGroup) batteryBarView.getParent()).removeView(batteryBarView);
			} catch (Throwable ignored) {}
			mPhoneStatusbarView.addView(batteryBarView);
			refreshBatteryBar(BatteryBarView.getInstance());
		} catch (Throwable ignored) {}
	}
	//endregion

	//region statusbar icon holder
	private Object getStatusbarIconFor(Icon icon, String slotName) {
		try {
			Object statusbarIcon = ObjenesisHelper.newInstance(StatusBarIconClass.getClazz());

			setObjectField(statusbarIcon, "visible", true);

			//noinspection JavaReflectionMemberAccess
			setObjectField(statusbarIcon, "user", UserHandle.class.getDeclaredConstructor(int.class).newInstance(0));
			setObjectField(statusbarIcon, "pkg", BuildConfig.APPLICATION_ID);
			setObjectField(statusbarIcon, "icon", icon);
			setObjectField(statusbarIcon, "iconLevel", 0);
			setObjectField(statusbarIcon, "number", 0);
			setObjectField(statusbarIcon, "contentDescription", slotName);

			return statusbarIcon;
		} catch (Throwable ignored) {
			return null;
		}
	}

	private Object getStatusbarIconHolderFor(Object statusbarIcon) {
		Object holder = ObjenesisHelper.newInstance(StatusBarIconHolderClass.getClazz());
		String[] iconFiled = new String[1];
		Arrays.stream(StatusBarIconHolderClass.getClazz().getFields()).forEach(field ->
		{
			if (field.getName().toLowerCase().contains("icon"))
				iconFiled[0] = field.getName();
		});

		setObjectField(holder, iconFiled[0], statusbarIcon);

		return holder;
	}

	//endregion

	//region vo_data related
	private void initVoData() {
		try {
			if (!telephonyCallbackRegistered) {

				Icon volteIcon = Icon.createWithResource(BuildConfig.APPLICATION_ID, R.drawable.ic_volte);
				Object volteStatusbarIcon = getStatusbarIconFor(volteIcon, VO_LTE_SLOT);
				volteStatusbarIconHolder = getStatusbarIconHolderFor(volteStatusbarIcon);

				Icon vowifiIcon = Icon.createWithResource(BuildConfig.APPLICATION_ID, R.drawable.ic_vowifi);
				Object vowifiStatusbarIcon = getStatusbarIconFor(vowifiIcon, VO_WIFI_SLOT);
				vowifiStatusbarIconHolder = getStatusbarIconHolderFor(vowifiStatusbarIcon);

				//noinspection DataFlowIssue
				SystemUtils.TelephonyManager().registerTelephonyCallback(voDataExec, voDataCallback);
				telephonyCallbackRegistered = true;
			}
		} catch (Exception ignored) {						

		}

		updateVoData(true);
	}

	private void removeVoDataCallback() {
		try {
			//noinspection DataFlowIssue
			SystemUtils.TelephonyManager().unregisterTelephonyCallback(voDataCallback);
			telephonyCallbackRegistered = false;
		} catch (Exception ignored) {						

		}
		removeSBIconSlot(VO_LTE_SLOT);
		removeSBIconSlot(VO_WIFI_SLOT);
	}

	private class serverStateCallback extends TelephonyCallback implements
			TelephonyCallback.ServiceStateListener {
		@Override
		public void onServiceStateChanged(@NonNull ServiceState serviceState) {
			updateVoData(false);
		}
	}

	private void updateVoData(boolean force) {
		boolean voWifiAvailable = (Boolean) callMethod(SystemUtils.TelephonyManager(), "isWifiCallingAvailable");
		boolean volteStateAvailable = (Boolean) callMethod(SystemUtils.TelephonyManager(), "isVolteAvailable");

		if (lastVolteAvailable != volteStateAvailable || force) {
			lastVolteAvailable = volteStateAvailable;
			if (volteStateAvailable && VolteIconEnabled) {
				mPhoneStatusbarView.post(() -> {
					try {
						callMethod(mStatusBarIconController, "setIcon", VO_LTE_SLOT, volteStatusbarIconHolder);
					} catch (Exception ignored) {}
				});
			} else {
				removeSBIconSlot(VO_LTE_SLOT);
			}
		}

		if (lastVowifiAvailable != voWifiAvailable || force) {
			lastVowifiAvailable = voWifiAvailable;
			if (voWifiAvailable && VowifiIconEnabled) {
				mPhoneStatusbarView.post(() -> {
					try {
						callMethod(mStatusBarIconController, "setIcon", VO_WIFI_SLOT, vowifiStatusbarIconHolder);
					} catch (Exception ignored) {						

					}
				});
			} else {
				removeSBIconSlot(VO_WIFI_SLOT);
			}
		}
	}

	private void removeSBIconSlot(String slot) {
		if (mPhoneStatusbarView == null) return; //probably it's too soon to have a statusbar

		mPhoneStatusbarView.post(() -> {
			try {
				callMethod(mStatusBarIconController, "removeAllIconsForSlot", slot, false);
			} catch (Throwable ignored) {						

			}
		});
	}
	//endregion

	//region network traffic related
	private void placeNTSB() {
		if (networkTrafficSB == null) {
			return;
		}
		try {
			((ViewGroup) networkTrafficSB.getParent()).removeView(networkTrafficSB);
		} catch (Exception ignored) {
		}
		if (!networkOnSBEnabled) return;

		try {
			LinearLayout.LayoutParams ntsbLayoutP;
			switch (networkTrafficPosition) {
				case POSITION_RIGHT:
					ViewGroup systemIcons = mSystemIconArea == null ? null : (ViewGroup) mSystemIconArea.getParent();
					ViewGroup endSideContent = mPhoneStatusbarView.findViewById(idOf("status_bar_end_side_content"));
					if (endSideContent == null && systemIcons != null) {
						endSideContent = (ViewGroup) systemIcons.getParent();
					}
					if (endSideContent == null) return;
					int insertIndex = endSideContent.indexOfChild(systemIcons);
					if (insertIndex == -1) insertIndex = 0;
					endSideContent.addView(networkTrafficSB, insertIndex);
					networkTrafficSB.setPadding(rightClockPadding, 0, leftClockPadding, 0);
					break;
				case POSITION_LEFT:
					if (notificationAreaMultiRow) {
						mLeftExtraRowContainer.addView(networkTrafficSB, mLeftExtraRowContainer.getChildCount());
					} else {
						mStatusbarStartSide.addView(networkTrafficSB, 1);
					}
					networkTrafficSB.setPadding(0, 0, leftClockPadding, 0);
					break;
				case POSITION_CENTER:
					mStatusbarStartSide.addView(networkTrafficSB);
					networkTrafficSB.setPadding(rightClockPadding, 0, leftClockPadding, 0);
					break;
			}
			ntsbLayoutP = (LinearLayout.LayoutParams) networkTrafficSB.getLayoutParams();
			ntsbLayoutP.gravity = Gravity.CENTER_VERTICAL;
			networkTrafficSB.setLayoutParams(ntsbLayoutP);
		} catch (Throwable ignored) {}
	}
	//endregion

	//region icon tap related
	class ClickListener implements View.OnClickListener, View.OnLongClickListener {
		@Override
		public void onClick(View v) {
			String name = mContext.getResources().getResourceName(v.getId());

			if (name.endsWith("clock")) {
				callMethod(mActivityStarter, "postStartActivityDismissingKeyguard", new Intent(AlarmClock.ACTION_SHOW_ALARMS), 0);
			} else if (name.endsWith("date")) {
				Uri.Builder builder = CalendarContract.CONTENT_URI.buildUpon();
				builder.appendPath("time");
				builder.appendPath(Long.toString(System.currentTimeMillis()));
				Intent todayIntent = new Intent(Intent.ACTION_VIEW, builder.build());
				callMethod(mActivityStarter, "postStartActivityDismissingKeyguard", todayIntent, 0);
			}
		}

		@Override
		public boolean onLongClick(View v) {
			String name = mContext.getResources().getResourceName(v.getId());

			if (name.endsWith("clock") || name.endsWith("date")) {
				Intent mIntent = new Intent(Intent.ACTION_MAIN);
				mIntent.setClassName("com.android.settings",
						"com.android.settings.Settings$DateTimeSettingsActivity");
				callMethod(mActivityStarter, "startActivity", mIntent, true /* dismissShade */);
				return true;
			}
			return false;
		}
	}
	//endregion

	//region clock and date related
	private View getHostComposeView(Object[] args) {
		try {
			Class<?> composerClass = ReflectedClass.ofIfPossible("androidx.compose.runtime.Composer").getClazz();
			if (composerClass == null) return null;
			if (localViewCompositionLocal == null) {
				Class<?> locals = ReflectedClass.of("androidx.compose.ui.platform.AndroidCompositionLocals_androidKt").getClazz();
				localViewCompositionLocal = getStaticObjectField(locals, "LocalView");
			}
			for (Object arg : args) {
				if (!composerClass.isInstance(arg)) continue;
				View view = (View) callMethod(arg, "consume", localViewCompositionLocal);
				while (view != null && view != mJetpackClockView && view != mOngoingChipComposeView) {
					view = view.getParent() instanceof View ? (View) view.getParent() : null;
				}
				return view;
			}
		} catch (Throwable ignored) {}
		return null;
	}

	private void setupOngoingChipComposeView() {
		if (mJetpackClockView == null) return;
		try {
			Object content = callMethod(getObjectField(mJetpackClockView, "content"), "getValue");
			if (content == null) return;
			View chip = mOngoingChipComposeView;
			if (chip == null) chip = (View) mJetpackClockView.getClass()
					.getConstructor(Context.class, android.util.AttributeSet.class, int.class)
					.newInstance(mJetpackClockView.getContext(), null, 0);
			mOngoingChipComposeView = chip;
			callMethod(chip, "setContent", content);
			placeOngoingChip();
		} catch (Throwable t) {
			Logger.log("Compose ongoing activity chip setup unavailable", t);
		}
	}

	private void placeOngoingChip() {
		if (mOngoingChipComposeView == null || mStatusbarStartSide == null) return;
		ViewGroup target = clockPosition == POSITION_LEFT && notificationAreaMultiRow
				? mLeftExtraRowContainer : mStatusbarStartSide;
		if (target == null || mOngoingChipComposeView.getParent() == target) return;
		isMovingClock = true;
		try {
			if (mOngoingChipComposeView.getParent() instanceof ViewGroup parent) parent.removeView(mOngoingChipComposeView);
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT);
			lp.gravity = Gravity.CENTER_VERTICAL;
			int clockIndex = target.indexOfChild(mJetpackClockView);
			target.addView(mOngoingChipComposeView, Math.min(clockIndex >= 0 ? clockIndex + 1 : 1, target.getChildCount()), lp);
		} finally {
			isMovingClock = false;
		}
	}

	private int aodIconLimit() {
		return NotificationAODIconLimit > 0 ? NotificationAODIconLimit + 1 : 0;
	}

	private void placeClock() {
		//A17: the legacy Clock view no longer renders the statusbar time; the whole
		//ComposeView that hosts it has to be moved instead.
		View viewToMove = mClockView;
		if (isJetpackClock) {
			if (mJetpackClockView != null && mJetpackClockView.getParent() == null) {
				mJetpackClockView = null; // View is detached or destroyed, find it again
			}
			if (mJetpackClockView == null) {
				// The clock is natively created in mStatusbarStartSide, search there.
				// If it's already moved, mJetpackClockView would not be null.
				// We don't search the right side to avoid accidentally matching the battery ComposeView.
				mJetpackClockView = findComposeView(mStatusbarStartSide);
			}
			if (mJetpackClockView != null) {
				setupOngoingChipComposeView();
				viewToMove = mJetpackClockView;
			}
		}

		if (viewToMove == null) return;
		ViewGroup parent = (ViewGroup) viewToMove.getParent();
		ViewGroup targetArea = null;
		Integer index = null;

		switch (clockPosition) {
			case POSITION_LEFT:
				if (notificationAreaMultiRow) {
					targetArea = mLeftExtraRowContainer;
					index = 0;
				} else {
					targetArea = mStatusbarStartSide;
					index = 1;
				}
				viewToMove.setPadding(0, 0, leftClockPadding, 0);
				break;
			case POSITION_CENTER:
				targetArea = (ViewGroup) mCenteredIconArea;
				viewToMove.setPadding(rightClockPadding, 0, rightClockPadding, 0);
				break;
			case POSITION_RIGHT:
				viewToMove.setPadding(rightClockPadding, 0, 0, 0);
				ViewGroup systemIcons = mSystemIconArea == null ? null : (ViewGroup) mSystemIconArea.getParent();
				ViewGroup endSideContent = mPhoneStatusbarView.findViewById(idOf("status_bar_end_side_content"));
				if (endSideContent == null && systemIcons != null) {
					endSideContent = (ViewGroup) systemIcons.getParent();
				}
				// PixelXpert-Next e1c9a403: Compose renders the end-side icons
				// outside system_icons, which SystemUI sets GONE in this pipeline.
				targetArea = systemIcons != null && systemIcons.getVisibility() != GONE
						&& (endSideContent == null || findComposeView(endSideContent) == null)
						? systemIcons : endSideContent;
				// Leaving index as null appends it to the very end (right-most element)
				break;
		}

		if (targetArea == null || targetArea == parent) return;

		if (isJetpackClock) {
			isMovingClock = true;
		}
		try {
			if (parent != null) parent.removeView(viewToMove);

			if (isJetpackClock && viewToMove == mJetpackClockView) {
				ViewGroup.LayoutParams lp = viewToMove.getLayoutParams();
				if (lp != null) {
					if (clockPosition == POSITION_RIGHT) {
						lp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
					} else {
						lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
					}
					viewToMove.setLayoutParams(lp);
				}
			}

			if (clockPosition == POSITION_RIGHT) {
				LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
						ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
				lp.gravity = Gravity.CENTER_VERTICAL;
				viewToMove.setLayoutParams(lp);
			}

			if (index != null && index <= targetArea.getChildCount()) {
				targetArea.addView(viewToMove, index);
			} else {
				targetArea.addView(viewToMove);
			}
			targetArea.requestLayout();
		} finally {
			isMovingClock = false;
		}
		if (isJetpackClock) placeOngoingChip();
	}

	private final StringFormatter stringFormatter = new StringFormatter();

	private CharSequence getFormattedString(String dateFormat, boolean small, @Nullable @ColorInt Integer textColor) {
		if (dateFormat.isEmpty()) return "";

		//There's some format to work on
		SpannableStringBuilder formatted = new SpannableStringBuilder(stringFormatter.formatString(dateFormat));

		if (small) {
			//small size requested
			CharacterStyle style = new RelativeSizeSpan(0.7f);
			formatted.setSpan(style, 0, formatted.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
		}
		if (textColor != null) {
			formatted.setSpan(new NetworkTraffic.TrafficStyle(textColor), 0, (formatted).length(),
					Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		}

		return formatted;
	}

	//endregion
	//region callbacks
	public static void registerClockVisibilityCallback(ClockVisibilityCallback callback) {
		clockVisibilityCallbacks.add(callback);
	}

	@SuppressWarnings("unused")
	public static void unRegisterClockVisibilityCallback(ClockVisibilityCallback callback) {
		clockVisibilityCallbacks.remove(callback);
	}

	public interface ClockVisibilityCallback extends Callback {
		void OnVisibilityChanged(boolean isVisible);
	}
	//endregion

	//region combined signal icons
	private void wifiVisibleChanged() {
		try { //don't crash the system if failed
			//inspired from from TunerServiceImpl#reloadAll
			String hideListString = Settings.Secure.getString(
					(ContentResolver) getObjectField(mTunerService, "mContentResolver")
					, ICON_HIDE_LIST);

			if (CombineSignalIcons && mWifiVisible) {
				if (hideListString == null || hideListString.isEmpty()) {
					hideListString = "mobile";
				} else if (!hideListString.contains("mobile")) {
					hideListString = hideListString + ",mobile";
				}
			}
			@SuppressWarnings("unchecked")
			Set<Object> tunables = (Set<Object>) callMethod(getObjectField(mTunerService, "mTunableLookup"), "get", ICON_HIDE_LIST);

			String finalHideListString = hideListString;
			mPhoneStatusbarView.post(() -> {
				for (Object tunable : tunables) {
					callMethod(tunable, "onTuningChanged", ICON_HIDE_LIST, finalHideListString);
				}
			});
		} catch (Throwable ignored) {}
	}
	//endregion

	public interface StatusbarTextColorCallback {
		void onTextColorChanged(int textColor);
	}
}
