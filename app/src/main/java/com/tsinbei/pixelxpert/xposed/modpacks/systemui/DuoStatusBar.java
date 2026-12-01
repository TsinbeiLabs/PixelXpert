/* Duo ring presentation and PHDP protocol adapted from kvmy666/duoStatusBar
 * (GPL-3.0). See META-INF/licenses/Community-NOTICE.txt. */
package com.tsinbei.pixelxpert.xposed.modpacks.systemui;

import android.content.BroadcastReceiver;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.telephony.ServiceState;
import android.telephony.SignalStrength;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.R;
import com.tsinbei.pixelxpert.xposed.XPLauncher;
import com.tsinbei.pixelxpert.xposed.annotations.SystemUIModPack;
import com.tsinbei.pixelxpert.xposed.utils.StatusbarTint;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;
import io.github.libxposed.api.XposedModuleInterface;
import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;
import static com.tsinbei.pixelxpert.xposed.utils.SystemUtils.idOf;

/** One owner for the replaced icon views and event-driven ring state. */
@SystemUIModPack
public class DuoStatusBar extends XposedModPack {
	private static final String DOWNLOAD = "io.github.kvmy666.duostatusbar.action.DOWNLOAD";
	private final Handler main = new Handler(Looper.getMainLooper());
	private final List<Cell> cells = new ArrayList<>();
	private final Map<View, Integer> replaced = new LinkedHashMap<>();
	private ViewGroup bar;
	private RingView ring;
	private boolean enabled, listening;
	private int size = 32, level, wifiLevel = -1, tint = Color.WHITE;
	private boolean charging, saver, airplane, wifiValidated;
	private float download = -1;
	private boolean phdpEnabled;
	private SubscriptionManager subscriptions;
	private ConnectivityManager connectivity;
	private StatusbarTint tintReceiver;
	private final SubscriptionManager.OnSubscriptionsChangedListener subscriptionListener =
			new SubscriptionManager.OnSubscriptionsChangedListener() {
				@Override public void onSubscriptionsChanged() {
					try { updateSubscriptions(); }
					catch (RuntimeException failure) { log("DuoStatusBar: subscription update failed", failure); detach(); }
				}
			};
	private final ConnectivityManager.NetworkCallback networkCallback = new ConnectivityManager.NetworkCallback() {
		@Override public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) { main.post(DuoStatusBar.this::readWifi); }
		@Override public void onLost(Network network) { main.post(DuoStatusBar.this::readWifi); }
	};
	private final BroadcastReceiver receiver = new BroadcastReceiver() {
		@Override public void onReceive(Context context, Intent intent) {
			if (!listening) return;
			if (DOWNLOAD.equals(intent.getAction())) {
				download = phdpEnabled && intent.getBooleanExtra("active", false)
						? Math.max(0, Math.min(100, intent.getIntExtra("progress", 0))) : -1;
			} else {
				if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
					int scale = Math.max(1, intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
					level = Math.max(0, Math.min(100, intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / scale));
					charging = intent.getIntExtra(BatteryManager.EXTRA_STATUS, 0) == BatteryManager.BATTERY_STATUS_CHARGING;
				}
				airplane = Settings.Global.getInt(mContext.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) != 0;
				saver = mContext.getSystemService(PowerManager.class).isPowerSaveMode();
				readWifi();
			}
			redraw();
		}
	};

	public DuoStatusBar(Context context) { super(context); }
	@Override public void onPreferenceUpdated(String... keys) {
		enabled = Xprefs.getBoolean("DuoStatusBar", false);
		size = Math.max(24, Math.min(48, Xprefs.getSliderInt("DuoStatusBarSize", 32)));
		phdpEnabled = Xprefs.getBoolean("DuoDownloadProgress", false);
		if (!phdpEnabled) download = -1;
		main.post(this::apply);
	}
	@Override public void onPackageLoaded(XposedModuleInterface.PackageReadyParam param) {
		ReflectedClass.of(View.class).before("setVisibility").run(p -> {
			View view = (View) p.thisObject;
			if (replaced.containsKey(view)) {
				replaced.put(view, (Integer) p.args[0]);
				p.args[0] = View.GONE;
			}
		});
		ReflectedClass.of("com.android.systemui.statusbar.phone.PhoneStatusBarView")
				.after("onAttachedToWindow").run(p -> {
					ViewGroup root = (ViewGroup) p.thisObject;
					main.post(() -> attach(root));
				});
		ReflectedClass.of("com.android.systemui.statusbar.phone.PhoneStatusBarView")
				.after("onDetachedFromWindow").run(p -> {
					ViewGroup detached = (ViewGroup) p.thisObject;
					main.post(() -> { if (bar == detached) { detach(); bar = null; } });
				});
	}
	private void attach(ViewGroup root) {
		if (bar != root) detach();
		bar = root;
		apply();
	}
	private void apply() {
		if (!enabled || bar == null || !bar.isAttachedToWindow()) { detach(); return; }
		if (ring == null) {
			ViewGroup end = bar.findViewById(idOf("status_bar_end_side_content"));
			if (end == null) return;
			// SystemUI keeps both legacy and Compose indicators inside system_icons.
			// Its identity remains stable when a generic Compose clock moves to this side.
			View cluster = end.findViewById(idOf("system_icons"));
			if (cluster == null) cluster = findIconCluster(end);
			if (cluster != null) remember(cluster);
			else {
				View icons = end.findViewById(idOf("statusIcons"));
				View battery = end.findViewById(idOf("battery"));
				if (icons == null || battery == null) {
					log("DuoStatusBar: no supported native or typed Compose icon host; retaining stock icons");
					return;
				}
				// The legacy status container also owns secondary system icons.
				remember(icons);
				remember(battery);
			}
			ring = new RingView(end.getContext());
			end.addView(ring);
			try {
				tintReceiver = new StatusbarTint(ring, color -> { tint = color; redraw(); });
				startListening();
			}
			catch (Throwable t) { log("DuoStatusBar: state listeners unavailable", t); detach(); return; }
		}
		ViewGroup.LayoutParams lp = ring.getLayoutParams();
		lp.width = dp(size);
		lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
		if (lp instanceof LinearLayout.LayoutParams linear) linear.gravity = Gravity.CENTER_VERTICAL;
		if (lp instanceof FrameLayout.LayoutParams frame) frame.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
		ring.setLayoutParams(lp);
		if (phdpEnabled) mContext.sendBroadcast(new Intent("io.github.kvmy666.duostatusbar.action.DOWNLOAD_QUERY").setPackage(mContext.getPackageName()));
		redraw();
	}
	private View findIconCluster(View view) {
		if (view.getClass().getSimpleName().contains("StatusBarComposeIconView")) return view;
		if (view instanceof ViewGroup group) for (int i = 0; i < group.getChildCount(); i++) {
			View found = findIconCluster(group.getChildAt(i));
			if (found != null) return found;
		}
		return null;
	}
	private void remember(View view) {
		int visibility = view.getVisibility();
		view.setVisibility(View.GONE);
		replaced.put(view, visibility);
	}
	private int dp(int value) { return Math.round(value * mContext.getResources().getDisplayMetrics().density); }
	private void startListening() {
		listening = true;
		subscriptions = mContext.getSystemService(SubscriptionManager.class);
		connectivity = mContext.getSystemService(ConnectivityManager.class);
		IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
		filter.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED);
		filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
		filter.addAction(WifiManager.RSSI_CHANGED_ACTION);
		filter.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
		filter.addAction(DOWNLOAD);
		mContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
		subscriptions.addOnSubscriptionsChangedListener(main::post, subscriptionListener);
		connectivity.registerNetworkCallback(new NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), networkCallback);
		updateSubscriptions();
		readWifi();
	}
	private void updateSubscriptions() {
		if (!listening) return;
		clearCells();
		List<SubscriptionInfo> active = subscriptions.getActiveSubscriptionInfoList();
		if (active != null) {
			active = new ArrayList<>(active);
			active.sort(java.util.Comparator.comparingInt(SubscriptionInfo::getSimSlotIndex));
			for (SubscriptionInfo info : active) {
				if (cells.size() == 2) break;
				Cell cell = new Cell(mContext.getSystemService(TelephonyManager.class).createForSubscriptionId(info.getSubscriptionId()), info.getSimSlotIndex());
				cells.add(cell);
				cell.manager.registerTelephonyCallback(main::post, cell);
			}
		}
		redraw();
	}
	private void clearCells() {
		for (Cell cell : cells) {
			try { cell.manager.unregisterTelephonyCallback(cell); } catch (Throwable t) { log("DuoStatusBar: cell listener cleanup failed", t); }
		}
		cells.clear();
	}
	@SuppressWarnings("deprecation")
	private void readWifi() {
		if (!listening) return;
		wifiLevel = -1;
		wifiValidated = false;
		for (Network network : connectivity.getAllNetworks()) {
			NetworkCapabilities caps = connectivity.getNetworkCapabilities(network);
			if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
			WifiInfo info = caps.getTransportInfo() instanceof WifiInfo wifi ? wifi
					: mContext.getSystemService(WifiManager.class).getConnectionInfo();
			if (info != null && info.getNetworkId() >= 0) wifiLevel = WifiManager.calculateSignalLevel(info.getRssi(), 4);
			wifiValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
		}
		redraw();
	}
	private void detach() {
		if (listening) {
			listening = false;
			try { mContext.unregisterReceiver(receiver); } catch (Throwable t) { log("DuoStatusBar: receiver cleanup failed", t); }
			if (subscriptions != null) try { subscriptions.removeOnSubscriptionsChangedListener(subscriptionListener); }
			catch (RuntimeException failure) { log("DuoStatusBar: subscription listener cleanup failed", failure); }
			if (connectivity != null) try { connectivity.unregisterNetworkCallback(networkCallback); } catch (Throwable t) { log("DuoStatusBar: network cleanup failed", t); }
			clearCells();
		}
		if (tintReceiver != null) { tintReceiver.close(); tintReceiver = null; }
		if (ring != null && ring.getParent() instanceof ViewGroup parent) parent.removeView(ring);
		ring = null;
		Map<View, Integer> restore = new LinkedHashMap<>(replaced);
		replaced.clear();
		for (Map.Entry<View, Integer> entry : restore.entrySet()) entry.getKey().setVisibility(entry.getValue());
		download = -1;
	}
	private void redraw() {
		if (ring == null) return;
		android.content.res.Resources resources = XPLauncher.moduleResources;
		List<String> description = new ArrayList<>();
		description.add(resources.getString(R.string.duo_battery_description, level));
		if (charging) description.add(resources.getString(R.string.duo_charging_description));
		if (saver) description.add(resources.getString(R.string.duo_saver_description));
		if (download >= 0) description.add(resources.getString(R.string.duo_progress_description, Math.round(download)));
		if (airplane) description.add(resources.getString(R.string.duo_airplane_description));
		else for (Cell cell : cells) description.add(cell.service
				? resources.getString(R.string.duo_signal_description, cell.slot + 1, cell.signal)
				: resources.getString(R.string.duo_no_service_description, cell.slot + 1));
		if (wifiLevel >= 0) description.add(resources.getString(wifiValidated
				? R.string.duo_wifi_description : R.string.duo_wifi_no_internet_description));
		String text = android.text.TextUtils.join(", ", description);
		if (!android.text.TextUtils.equals(ring.getContentDescription(), text)) ring.setContentDescription(text);
		ring.updateProgress(download >= 0 ? download : level, download >= 0);
		ring.invalidate();
	}
	private final class Cell extends TelephonyCallback implements TelephonyCallback.SignalStrengthsListener, TelephonyCallback.ServiceStateListener {
		final TelephonyManager manager;
		final int slot;
		int signal;
		boolean service;
		Cell(TelephonyManager manager, int slot) { this.manager = manager; this.slot = slot; }
		@Override public void onSignalStrengthsChanged(SignalStrength strength) { signal = strength.getLevel(); redraw(); }
		@Override public void onServiceStateChanged(ServiceState state) { service = state.getState() == ServiceState.STATE_IN_SERVICE; redraw(); }
	}
	private final class RingView extends View {
		final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		final RectF bounds = new RectF();
		private ValueAnimator animator;
		private float displayedProgress, targetProgress = -1;
		private boolean showingDownload;
		RingView(Context context) { super(context); }
		void updateProgress(float target, boolean isDownload) {
			if (target == targetProgress && showingDownload == isDownload) return;
			boolean sameSource = targetProgress >= 0 && showingDownload == isDownload;
			if (animator != null) { animator.cancel(); animator = null; }
			targetProgress = target; showingDownload = isDownload;
			if (!sameSource || !isShown() || !ValueAnimator.areAnimatorsEnabled()) {
				displayedProgress = target; return;
			}
			animator = ValueAnimator.ofFloat(displayedProgress, target);
			animator.setDuration(220);
			animator.addUpdateListener(animation -> {
				displayedProgress = (float) animation.getAnimatedValue(); invalidate();
			});
			animator.start();
		}
		@Override protected void onDetachedFromWindow() {
			if (animator != null) { animator.cancel(); animator = null; }
			super.onDetachedFromWindow();
		}
		@Override protected void onVisibilityChanged(View changedView, int visibility) {
			super.onVisibilityChanged(changedView, visibility);
			if (!isShown() && animator != null) {
				animator.cancel(); animator = null; displayedProgress = targetProgress;
			}
		}
		@Override protected void onDraw(Canvas canvas) {
			float side = Math.min(getWidth(), getHeight()) - dp(3);
			if (side <= 0) return;
			float cx = getWidth() / 2f, cy = getHeight() / 2f, radius = side / 2;
			bounds.set(cx - radius, cy - radius, cx + radius, cy + radius);
			paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setStrokeCap(Paint.Cap.ROUND);
			paint.setColor(tint); paint.setAlpha(55);
			canvas.drawArc(bounds, -80, 340, false, paint);
			paint.setAlpha(255);
			paint.setColor(download >= 0 ? Color.rgb(80, 170, 255) : charging ? Color.rgb(80, 200, 120)
					: level <= 20 ? Color.rgb(240, 80, 80) : saver ? Color.rgb(240, 185, 60) : tint);
			canvas.drawArc(bounds, -80, 340 * displayedProgress / 100f, false, paint);
			paint.setStyle(Paint.Style.FILL); paint.setColor(tint); paint.setTextAlign(Paint.Align.CENTER);
			paint.setTextSize(side * .27f);
			String label = airplane ? "✈" : download >= 0 ? "↓" + Math.round(download) : charging ? "ϟ" : Integer.toString(level);
			canvas.drawText(label, cx, cy - (paint.ascent() + paint.descent()) / 2, paint);
			if (!airplane) {
				int count = Math.min(2, cells.size());
				for (int row = 0; row < count; row++) {
					Cell cell = cells.get(row);
					for (int dot = 0; dot < 4; dot++) {
						paint.setAlpha(cell.service && dot < cell.signal ? 255 : 55);
						canvas.drawCircle(cx + (dot - 1.5f) * side * .15f, cy + side * (.23f + row * .1f), side * .027f, paint);
					}
				}
			}
			if (wifiLevel >= 0) {
				paint.setAlpha(wifiValidated ? 255 : 100); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(1));
				for (int arc = 0; arc <= wifiLevel; arc++) {
					float r = side * (.08f + arc * .065f);
					canvas.drawArc(cx - r, cy - side * .15f - r, cx + r, cy - side * .15f + r, 225, 90, false, paint);
				}
			}
		}
	}
}
