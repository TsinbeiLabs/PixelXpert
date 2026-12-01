package com.tsinbei.pixelxpert.xposed.modpacks.systemui;

import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.ImageView;
import com.tsinbei.pixelxpert.R;
import com.tsinbei.pixelxpert.xposed.XPLauncher;

/** Compact adaptive-brightness control hosted beside the Compose brightness slider. */
final class AutoBrightnessButton extends ImageView {
	private final GradientDrawable backgroundShape = new GradientDrawable();
	private final ContentObserver observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
		@Override public void onChange(boolean selfChange) { apply(false); }
	};
	private boolean active;
	AutoBrightnessButton(Context context) {
		super(context);
		setClickable(true); setFocusable(true); setContentDescription(XPLauncher.moduleResources.getString(R.string.qs_auto_brightness_title));
		setImageResource(R.drawable.ic_brightness_auto_outline);
		setBackground(backgroundShape);
		setOnClickListener(v -> {
			performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
			try { Settings.System.putInt(getContext().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
					active ? Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL : Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC); } catch (Throwable ignored) { }
			apply(true);
		});
		setOnLongClickListener(v -> { try { getContext().startActivity(new android.content.Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) { } return true; });
		apply(false);
	}
	@Override protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		getContext().getContentResolver().registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE), false, observer);
		apply(false);
	}
	@Override protected void onDetachedFromWindow() {
		try { getContext().getContentResolver().unregisterContentObserver(observer); } catch (Throwable ignored) { }
		super.onDetachedFromWindow();
	}
	void sync() { apply(false); }
	private void apply(boolean animate) {
		active = Settings.System.getInt(getContext().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
		backgroundShape.setShape(GradientDrawable.RECTANGLE);
		backgroundShape.setCornerRadius(getResources().getDisplayMetrics().density * (active ? 12 : 22));
		backgroundShape.setColor(resolveColor(active ? "materialColorPrimary" : "materialColorSurfaceContainerHigh", active ? 0xff6750a4 : 0xffe7e0ec));
		setColorFilter(new android.graphics.PorterDuffColorFilter(resolveColor(active ? "materialColorOnPrimary" : "materialColorOnSurface", Color.BLACK), android.graphics.PorterDuff.Mode.SRC_IN));
		setImageResource(active ? R.drawable.ic_brightness_auto : R.drawable.ic_brightness_auto_outline);
	}
	private int resolveColor(String name, int fallback) {
		int id = getResources().getIdentifier(name, "color", "com.android.systemui");
		try { return id == 0 ? fallback : getContext().getColor(id); } catch (Throwable ignored) { return fallback; }
	}
}
