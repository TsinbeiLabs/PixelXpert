/* Adapted from PixelInjector DialerDechip.kt (GPL-3.0-only).
 * See META-INF/licenses/Community-NOTICE.txt. */
package com.tsinbei.pixelxpert.xposed.modpacks.dialer;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.xposed.annotations.DialerModPack;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;
import io.github.libxposed.api.XposedModuleInterface;
import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;

@DialerModPack
public class DialerFeedback extends XposedModPack {
	private volatile boolean enabled;
	public DialerFeedback(Context context) { super(context); }
	@Override public void onPreferenceUpdated(String... keys) {
		enabled = Xprefs.getBoolean("DialerHideFeedback", false);
	}
	@Override public void onPackageLoaded(XposedModuleInterface.PackageReadyParam param) throws Throwable {
		if (!enabled) return;
		ReflectedClass.of(NotificationManager.class)
				.before(NotificationManager.class.getDeclaredMethod("notify", String.class, int.class, Notification.class))
				.run(p -> {
					if (enabled && p.args[2] instanceof Notification notification
							&& "phone_feedback".equals(notification.getChannelId())) p.setResult(null);
				});
		Thread resolver = new Thread(() -> {
			try {
				for (java.lang.reflect.Method adapter : DialerFeedbackResolver.resolve(param.getClassLoader())) {
					ReflectedClass.of(adapter.getDeclaringClass()).after(adapter).run(p -> {
						Object model = p.getResult();
						if (enabled && model != null) try { DialerFeedbackResolver.removeFeedback(model); }
						catch (ReflectiveOperationException | RuntimeException failure) { log("Dialer feedback: filtering failed", failure); }
					});
				}
			} catch (Throwable failure) { log("Dialer feedback: adapter unavailable", failure); }
		}, "PixelXpert-DialerFeedback");
		resolver.start();
	}
}
