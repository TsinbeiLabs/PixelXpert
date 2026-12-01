package com.tsinbei.pixelxpert.xposed.modpacks.android;

import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.callMethod;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getBooleanField;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getIntField;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getLongField;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getObjectField;
import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;

import android.content.Context;
import android.hardware.SensorEvent;
import android.os.SystemClock;
import android.util.SparseArray;

import java.time.Duration;

import io.github.libxposed.api.XposedModuleInterface;
import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.xposed.annotations.FrameworkModPack;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;

/** @noinspection RedundantThrows*/
//located in services.jar
@FrameworkModPack
public class FaceUpScreenSleep extends XposedModPack {
	public static final float FACE_UP_Z_THRESHOLD = 9f;
	public static final int DEFAULT_DISPLAY_GROUP = 0;
	public static final int GO_TO_SLEEP_REASON_TIMEOUT = 2;
	static final int WAKE_LOCK_STAY_AWAKE = 1 << 5;
	long mFirstStableMillis = 0;
	private Object mPowerManagerServiceInstance;
	long mLastSleepOrderMillis = 0;
	private static boolean SleepOnFlatScreen = false;
	public static long FlatStandbyTimeMillis = 5000;
	private static boolean SleepOnFlatRespectWakeLock = true;
	private Object mGroupIDs;

	public FaceUpScreenSleep(Context context) {
		super(context);
	}

	@Override
	public void onPreferenceUpdated(String... Key) {
		SleepOnFlatScreen = Xprefs.getBoolean("SleepOnFlatScreen", false);
		FlatStandbyTimeMillis = Xprefs.getSliderInt("FlatStandbyTime", 5) * 1000L;
		SleepOnFlatRespectWakeLock = Xprefs.getBoolean("SleepOnFlatRespectWakeLock", true);
		mFirstStableMillis = 0;
		if (mPowerManagerServiceInstance != null) {
			try {
				Object detector = getObjectField(mPowerManagerServiceInstance, "mFaceDownDetector");
				callMethod(detector, "readValuesFromDeviceConfig");
				callMethod(detector, "updateActiveState");
			} catch (Throwable t) {
				log("FaceUpScreenSleep: detector update unavailable", t);
			}
		}
	}

	@Override
	public void onPackageLoaded(XposedModuleInterface.PackageReadyParam PRParam) throws Throwable {
		ReflectedClass FaceDownDetectorClass = ReflectedClass.of("com.android.server.power.FaceDownDetector");
		ReflectedClass PowerManagerServiceClass = ReflectedClass.of("com.android.server.power.PowerManagerService");

		PowerManagerServiceClass
				.after("updatePowerStateLocked")
				.run(param -> {
					mPowerManagerServiceInstance = param.thisObject;
				});
		FaceDownDetectorClass.before("isEnabled").run(param -> {
			if (SleepOnFlatScreen) param.setResult(true);
		});

		FaceDownDetectorClass
				.after("onSensorChanged")
				.run(param -> {
					//noinspection ConstantValue
					if (!SleepOnFlatScreen || mPowerManagerServiceInstance == null
							|| getBooleanField(param.thisObject, "mFaceDown")) {
						mFirstStableMillis = 0;
						return;
					}

					SensorEvent event = (SensorEvent) param.args[0];
					long currentTimeNanos = event.timestamp;
					long currentTimeMillis = currentTimeNanos / 1_000_000L;

					Object mPowerGroups = getObjectField(mPowerManagerServiceInstance, "mPowerGroups");
					Object defaultPowerGroup = callMethod(mPowerGroups, "get", DEFAULT_DISPLAY_GROUP);

					if(!(event.values[2] > FACE_UP_Z_THRESHOLD))
					{
						mFirstStableMillis = 0;
						return; //not facing up
					}

					long lastUserActivityMillis = (long) callMethod(defaultPowerGroup, "getLastUserActivityTimeLocked");

					if(SystemClock.uptimeMillis() - lastUserActivityMillis < FlatStandbyTimeMillis) {
						mFirstStableMillis = 0;
						return; //user is touching the screen
					}

					Duration mTimeThreshold = (Duration) getObjectField(param.thisObject, "mTimeThreshold");

					boolean moving = currentTimeNanos - getLongField(param.thisObject, "mPrevAccelerationTime") <= mTimeThreshold.toNanos();

					if (moving) {
						mFirstStableMillis = 0;
						return; //not stationary enough
					}
					if (mFirstStableMillis == 0) mFirstStableMillis = currentTimeMillis;
					if (currentTimeMillis - mFirstStableMillis < FlatStandbyTimeMillis) return;

					if(SleepOnFlatRespectWakeLock)
					{
						int wakeLockSummary = getIntField(mPowerManagerServiceInstance, "mWakeLockSummary");
						int groupSummary = (int) callMethod(defaultPowerGroup, "getWakeLockSummaryLocked");
						if (((wakeLockSummary | groupSummary) & WAKE_LOCK_STAY_AWAKE) != 0) {
							mFirstStableMillis = 0;
							return; //wake lock detected
						}
					}

					if((currentTimeMillis - mLastSleepOrderMillis) > 5000) { //avoid multiple sleep orders
						mLastSleepOrderMillis = currentTimeMillis;
						callMethod(mContext.getSystemService(Context.POWER_SERVICE), "goToSleep",
								SystemClock.uptimeMillis(), GO_TO_SLEEP_REASON_TIMEOUT, 0);
					}
				});
	}

	private Object getPowerGroupIDs() throws Throwable {
		if(mGroupIDs != null)
			return mGroupIDs;

		ReflectedClass IntArrayClass = ReflectedClass.of("android.util.IntArray");
		mGroupIDs = IntArrayClass.getClazz().getConstructor().newInstance();

		SparseArray<?> mPowerGroups = (SparseArray<?>) getObjectField(mPowerManagerServiceInstance, "mPowerGroups");
		for(int i = 0; i < mPowerGroups.size(); i++)
		{
			if((boolean) callMethod(mPowerGroups.valueAt(i), "isDefaultOrAdjacentGroup"))
			{
				callMethod(mGroupIDs, "add", callMethod(mPowerGroups.valueAt(i), "getGroupId"));
			}
		}
		return mGroupIDs;
	}
}
