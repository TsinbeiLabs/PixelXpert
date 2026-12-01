/* Adapted from hxreborn/PixelInjector NowPlayingChip, DownloadChip and
 * StatusBarChip (GPL-3.0-only). See META-INF/licenses/Community-NOTICE.txt. */
package com.tsinbei.pixelxpert.xposed.modpacks.systemui;

import android.app.KeyguardManager;
import android.app.Notification;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.lang.reflect.Proxy;

import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.xposed.annotations.SystemUIModPack;
import com.tsinbei.pixelxpert.xposed.utils.StatusbarTint;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;
import io.github.libxposed.api.XposedModuleInterface;
import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;
import static com.tsinbei.pixelxpert.xposed.utils.SystemUtils.idOf;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.callMethod;

/** Event-driven media and notification-progress chips. Native icons/chips are untouched. */
@SystemUIModPack
public class StatusbarChips extends XposedModPack {
	private final Handler main = new Handler(Looper.getMainLooper());
	private final Map<MediaController, MediaController.Callback> controllers = new LinkedHashMap<>();
	private final MediaSessionManager.OnActiveSessionsChangedListener sessionsChanged = this::replaceSessions;
	private ViewGroup bar;
	private LinearLayout row;
	private TextView music, progress;
	private boolean musicEnabled, progressEnabled, sessionsListening;
	private MediaSessionManager sessionManager;
	private NotificationListenerService notificationListener;
	private Object headsUpManager;
	private Object headsUpListener;
	private String progressKey;
	private int tint = Color.WHITE;
	private StatusbarTint tintReceiver;

	public StatusbarChips(Context context) { super(context); }
	@Override public void onPreferenceUpdated(String... keys) {
		musicEnabled = Xprefs.getBoolean("NowPlayingStatusChip", false);
		progressEnabled = Xprefs.getBoolean("NotificationProgressChip", false);
		main.post(this::apply);
	}
	@Override public void onPackageLoaded(XposedModuleInterface.PackageReadyParam param) {
		ReflectedClass statusbar = ReflectedClass.of("com.android.systemui.statusbar.phone.PhoneStatusBarView");
		statusbar.after("onAttachedToWindow").run(p -> {
			ViewGroup attached = (ViewGroup) p.thisObject;
			main.post(() -> {
				if (bar != attached) detach();
				bar = attached;
				apply();
			});
		});
		statusbar.after("onDetachedFromWindow").run(p -> {
			ViewGroup detached = (ViewGroup) p.thisObject;
			main.post(() -> { if (bar == detached) { detach(); bar = null; } });
		});
		ReflectedClass listener = ReflectedClass.of("com.android.systemui.statusbar.NotificationListener");
		listener.afterConstruction().run(p -> notificationListener = (NotificationListenerService) p.thisObject);
		listener.after("onListenerConnected").run(p -> {
			notificationListener = (NotificationListenerService) p.thisObject;
			main.post(this::refreshProgress);
		});
		listener.after("onListenerDisconnected").run(p -> main.post(() -> {
			if (notificationListener == p.thisObject) {
				notificationListener = null; progressKey = null;
				if (progress != null) progress.setVisibility(View.GONE);
				render();
			}
		}));
		listener.after("onNotificationPosted").run(p -> {
			if (progressEnabled) main.post(this::refreshProgress);
		});
		listener.after("onNotificationRemoved").run(p -> {
			if (progressEnabled) main.post(this::refreshProgress);
		});
		ReflectedClass.of("com.android.systemui.statusbar.policy.KeyguardStateControllerImpl")
				.after("notifyKeyguardState").run(p -> main.post(this::render));
		ReflectedClass headsUp = ReflectedClass.of("com.android.systemui.statusbar.notification.headsup.HeadsUpManagerImpl");
		headsUp.afterConstruction().run(p -> main.post(() -> {
			stopHeadsUp();
			headsUpManager = p.thisObject;
			if (row != null) { startHeadsUp(); render(); }
		}));
	}
	private void apply() {
		if ((!musicEnabled && !progressEnabled) || bar == null || !bar.isAttachedToWindow()) { detach(); return; }
		if (row == null) {
			ViewGroup start = bar.findViewById(idOf("status_bar_start_side_except_heads_up"));
			if (!(start instanceof LinearLayout layout) || layout.getOrientation() != LinearLayout.HORIZONTAL) {
				log("StatusbarChips: supported start-side host unavailable; retaining native layout"); return;
			}
			row = new LinearLayout(start.getContext()) {
				@Override protected void onMeasure(int widthSpec, int heightSpec) {
					int available = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED
							? dp(166) : Math.min(dp(166), MeasureSpec.getSize(widthSpec));
					super.onMeasure(MeasureSpec.makeMeasureSpec(available, MeasureSpec.AT_MOST), heightSpec);
				}
			};
			row.setGravity(Gravity.CENTER_VERTICAL);
			music = makeChip(start.getContext()); progress = makeChip(start.getContext());
			row.addView(music); row.addView(progress);
			// Native clock, ongoing chip and notifications measure first; use only what remains.
			LinearLayout.LayoutParams musicParams = (LinearLayout.LayoutParams) music.getLayoutParams();
			musicParams.weight = 1;
			music.setLayoutParams(musicParams);
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			lp.gravity = Gravity.CENTER_VERTICAL;
			start.addView(row, lp);
			try { tintReceiver = new StatusbarTint(row, color -> { tint = color; applyTint(); }); }
			catch (RuntimeException failure) { log("StatusbarChips: native tint unavailable", failure); detach(); return; }
		}
		startHeadsUp();
		if (musicEnabled && !sessionsListening) startSessions();
		else if (!musicEnabled) stopSessions();
		refreshMusic(); refreshProgress();
	}
	private TextView makeChip(Context context) {
		TextView chip = new TextView(context);
		chip.setTextSize(11); chip.setSingleLine(); chip.setIncludeFontPadding(false);
		chip.setEllipsize(TextUtils.TruncateAt.END); chip.setMaxWidth(dp(80));
		chip.setPadding(dp(4), dp(2), dp(4), dp(2));
		GradientDrawable background = new GradientDrawable();
		background.setCornerRadius(dp(12)); chip.setBackground(background);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.setMarginEnd(dp(3)); chip.setLayoutParams(lp); chip.setVisibility(View.GONE);
		return chip;
	}
	private int dp(int value) { return Math.round(value * mContext.getResources().getDisplayMetrics().density); }
	private void applyTint() {
		if (row == null) return;
		for (TextView chip : new TextView[]{music, progress}) {
			chip.setTextColor(tint);
			((GradientDrawable) chip.getBackground()).setColor((tint & 0xFFFFFF) | 0x33000000);
		}
	}
	private void startSessions() {
		sessionManager = mContext.getSystemService(MediaSessionManager.class);
		try {
			sessionManager.addOnActiveSessionsChangedListener(sessionsChanged, null, main);
			sessionsListening = true;
			replaceSessions(sessionManager.getActiveSessions(null));
		} catch (RuntimeException failure) {
			log("StatusbarChips: media session access unavailable", failure); stopSessions();
		}
	}
	private void replaceSessions(List<MediaController> active) {
		if (!sessionsListening) return;
		clearControllers();
		try {
			if (active != null) for (MediaController controller : active) {
				MediaController.Callback callback = new MediaController.Callback() {
					@Override public void onMetadataChanged(MediaMetadata metadata) { if (controllers.containsKey(controller)) refreshMusic(); }
					@Override public void onPlaybackStateChanged(PlaybackState state) { if (controllers.containsKey(controller)) refreshMusic(); }
					@Override public void onSessionDestroyed() {
						MediaController.Callback removed = controllers.remove(controller);
						if (removed != null) controller.unregisterCallback(removed);
						refreshMusic();
					}
				};
				controllers.put(controller, callback); controller.registerCallback(callback, main);
			}
			refreshMusic();
		} catch (RuntimeException failure) { log("StatusbarChips: media callback failed", failure); stopSessions(); }
	}
	private void clearControllers() {
		for (Map.Entry<MediaController, MediaController.Callback> entry : controllers.entrySet()) {
			try { entry.getKey().unregisterCallback(entry.getValue()); }
			catch (RuntimeException failure) { log("StatusbarChips: media callback cleanup failed", failure); }
		}
		controllers.clear();
	}
	private void stopSessions() {
		if (sessionsListening) {
			sessionsListening = false;
			try { sessionManager.removeOnActiveSessionsChangedListener(sessionsChanged); }
			catch (RuntimeException failure) { log("StatusbarChips: session listener cleanup failed", failure); }
		}
		clearControllers();
		if (music != null) music.setVisibility(View.GONE);
	}
	private void refreshMusic() {
		if (music == null) return;
		CharSequence title = null;
		if (musicEnabled && sessionsListening) for (MediaController controller : controllers.keySet()) {
			PlaybackState state = controller.getPlaybackState(); MediaMetadata metadata = controller.getMetadata();
			if (state == null || state.getState() != PlaybackState.STATE_PLAYING || metadata == null) continue;
			title = metadata.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
			if (TextUtils.isEmpty(title)) title = metadata.getText(MediaMetadata.METADATA_KEY_TITLE);
			if (!TextUtils.isEmpty(title)) break;
		}
		if (!TextUtils.equals(music.getText(), title)) music.setText(title);
		music.setContentDescription(title); music.setVisibility(TextUtils.isEmpty(title) ? View.GONE : View.VISIBLE);
		render();
	}
	private void refreshProgress() {
		if (progress == null) return;
		StatusBarNotification selected = null;
		try {
			if (progressEnabled && notificationListener != null) {
				StatusBarNotification[] active = notificationListener.getActiveNotifications();
				if (active != null) for (StatusBarNotification candidate : active) {
					Notification notification = candidate.getNotification();
					int max = notification.extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0);
					int value = notification.extras.getInt(Notification.EXTRA_PROGRESS, -1);
					if (max <= 0 || value < 0 || value >= max || notification.extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) continue;
					if (Objects.equals(candidate.getKey(), progressKey)) { selected = candidate; break; }
					if (selected == null || candidate.getPostTime() < selected.getPostTime()) selected = candidate;
				}
			}
		} catch (RuntimeException failure) { log("StatusbarChips: notification snapshot unavailable", failure); }
		progressKey = selected == null ? null : selected.getKey();
		if (selected != null) {
			Notification notification = selected.getNotification();
			int percent = (int) (100L * notification.extras.getInt(Notification.EXTRA_PROGRESS) / notification.extras.getInt(Notification.EXTRA_PROGRESS_MAX));
			String label = percent + "%";
			if (!TextUtils.equals(progress.getText(), label)) progress.setText(label);
			progress.setContentDescription(TextUtils.concat(notification.extras.getCharSequence(Notification.EXTRA_TITLE, ""), " ", label));
		}
		progress.setVisibility(selected == null ? View.GONE : View.VISIBLE); render();
	}
	private void render() {
		if (row == null) return;
		KeyguardManager keyguard = mContext.getSystemService(KeyguardManager.class);
		boolean hidden = keyguard == null || keyguard.isKeyguardLocked() || headsUpListener == null;
		if (headsUpManager != null) {
			try { hidden |= Boolean.TRUE.equals(callMethod(headsUpManager, "hasPinnedHeadsUp")); }
			catch (RuntimeException unavailable) { hidden = true; }
		}
		boolean hasContent = music.getVisibility() == View.VISIBLE || progress.getVisibility() == View.VISIBLE;
		row.setVisibility(!hidden && hasContent ? View.VISIBLE : View.GONE);
	}
	private void startHeadsUp() {
		if (headsUpManager == null || headsUpListener != null) return;
		Class<?> type = ReflectedClass.of("com.android.systemui.statusbar.notification.headsup.OnHeadsUpChangedListener").getClazz();
		if (type == null) { log("StatusbarChips: heads-up listener unavailable; chips remain hidden"); return; }
		Object listener = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
			if (method.getDeclaringClass() == Object.class) return switch (method.getName()) {
				case "hashCode" -> System.identityHashCode(proxy);
				case "equals" -> proxy == args[0];
				case "toString" -> "PixelXpertHeadsUpListener";
				default -> null;
			};
			main.post(this::render);
			return null;
		});
		try { callMethod(headsUpManager, "addListener", listener); headsUpListener = listener; }
		catch (RuntimeException failure) { log("StatusbarChips: heads-up registration failed", failure); }
	}
	private void stopHeadsUp() {
		if (headsUpListener == null) return;
		try { callMethod(headsUpManager, "removeListener", headsUpListener); }
		catch (RuntimeException failure) { log("StatusbarChips: heads-up cleanup failed", failure); }
		finally { headsUpListener = null; }
	}
	private void detach() {
		stopHeadsUp(); stopSessions(); progressKey = null;
		if (tintReceiver != null) { tintReceiver.close(); tintReceiver = null; }
		if (row != null && row.getParent() instanceof ViewGroup parent) parent.removeView(row);
		row = null; music = null; progress = null;
	}
}
