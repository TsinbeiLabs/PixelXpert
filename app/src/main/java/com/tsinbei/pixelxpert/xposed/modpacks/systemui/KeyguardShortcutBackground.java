/* Adapted from PixelInjector HideShortcutCircles.kt (GPL-3.0-only).
 * See META-INF/licenses/Community-NOTICE.txt. */
package com.tsinbei.pixelxpert.xposed.modpacks.systemui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;

import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.xposed.annotations.SystemUIModPack;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;
import io.github.libxposed.api.XposedModuleInterface;

import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;
import static com.tsinbei.pixelxpert.xposed.utils.SystemUtils.idOf;

@SystemUIModPack
public class KeyguardShortcutBackground extends XposedModPack {
	private static final String PROVIDER = "com.android.systemui.keyguard.ui.composable.elements.ShortcutElementProvider";
	private final Handler main = new Handler(Looper.getMainLooper());
	private final Map<ImageView, HiddenCircle> buttons = new WeakHashMap<>();
	private final ThreadLocal<Long> composingColor = new ThreadLocal<>();
	private volatile boolean enabled;
	private Object refreshState;
	private Method getStateValue, setStateValue;

	public KeyguardShortcutBackground(Context context) { super(context); }

	@Override public void onPreferenceUpdated(String... keys) {
		boolean previous = enabled;
		enabled = Xprefs.getBoolean("KeyguardBottomButtonsTransparent", false);
		if (previous == enabled) return;
		main.post(() -> {
			for (ImageView button : new ArrayList<>(buttons.keySet())) {
				if (button.getBackground() instanceof HiddenCircle circle) circle.update();
			}
			if (refreshState != null) try {
				setStateValue.invoke(refreshState, (Integer) getStateValue.invoke(refreshState) + 1);
			} catch (ReflectiveOperationException failure) { log("Shortcut background: recompose failed", failure); }
		});
	}

	@Override public void onPackageLoaded(XposedModuleInterface.PackageReadyParam param) {
		ReflectedClass.of("com.android.systemui.shade.NotificationShadeWindowView")
				.after("onAttachedToWindow").run(p -> registerIn((View) p.thisObject));
		ReflectedClass.of("com.android.systemui.keyguard.ui.view.layout.sections.DefaultShortcutsSection")
				.after("addViews").run(p -> { if (p.args[0] instanceof View root) registerIn(root); });
		ReflectedClass.of("com.android.systemui.keyguard.ui.binder.KeyguardQuickAffordanceViewBinder")
				.after("bind").run(p -> { if (p.args[0] instanceof ImageView button) register(button); });
		ReflectedClass view = ReflectedClass.of("com.android.systemui.keyguard.ui.view.KeyguardQuickAffordanceView");
		view.afterConstruction().run(p -> register((ImageView) p.thisObject));
		// setBackground is inherited from View, so a subclass-only hook cannot observe replacements.
		ReflectedClass.of(View.class).after("setBackgroundDrawable").run(p -> {
			if (p.thisObject instanceof ImageView button && buttons.containsKey(button)) register(button);
		});
		try { installCompose(); }
		catch (ReflectiveOperationException | RuntimeException failure) {
			log("Shortcut background: supported Compose target unavailable; retaining native rendering", failure);
		}
	}

	private void registerIn(View root) {
		for (String name : new String[]{"start_button", "end_button"}) {
			View button = root.findViewById(idOf(name));
			if (button instanceof ImageView image) register(image);
		}
	}
	private void register(ImageView button) {
		if (!buttons.containsKey(button)) buttons.put(button, null);
		button.post(() -> {
			Drawable background = button.getBackground();
			HiddenCircle previous = buttons.get(button);
			if (previous != null && previous != background) previous.restoreIcon();
			if (background == null) { buttons.put(button, null); return; }
			HiddenCircle circle;
			if (background instanceof HiddenCircle existing) circle = existing;
			else { circle = new HiddenCircle(background, button); button.setBackground(circle); }
			buttons.put(button, circle);
			circle.update();
		});
	}

	@SuppressWarnings("DiscouragedApi")
	private Integer iconColor(Context context) {
		int attr = context.getResources().getIdentifier("wallpaperTextColorAccent", "attr", context.getPackageName());
		if (attr == 0) return null;
		try (android.content.res.TypedArray values = context.obtainStyledAttributes(new int[]{attr})) {
			return values.hasValue(0) ? values.getColor(0, 0) : null;
		}
	}

	private class HiddenCircle extends DrawableWrapper {
		private final WeakReference<ImageView> button;
		private ColorFilter stockFilter;
		private PorterDuffColorFilter appliedFilter;
		private int appliedColor;
		private boolean hidden;
		HiddenCircle(Drawable stock, ImageView view) { super(stock); button = new WeakReference<>(view); }
		void update() {
			ImageView view = button.get();
			if (view == null || view.getBackground() != this) return;
			Integer color = enabled && !view.isActivated() && !view.isSelected() ? iconColor(view.getContext()) : null;
			boolean hide = color != null;
			if (hide) {
				if (view.getColorFilter() != appliedFilter || appliedFilter == null) stockFilter = view.getColorFilter();
				if (appliedFilter == null || appliedColor != color || view.getColorFilter() != appliedFilter) {
					appliedColor = color;
					appliedFilter = new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN); view.setColorFilter(appliedFilter);
				}
			} else restoreIcon();
			if (hidden != hide) { hidden = hide; invalidateSelf(); }
		}
		void restoreIcon() {
			ImageView view = button.get();
			if (appliedFilter != null && view != null && view.getColorFilter() == appliedFilter) view.setColorFilter(stockFilter);
			appliedFilter = null; stockFilter = null;
		}
		@Override public boolean isStateful() { return true; }
		@Override protected boolean onStateChange(int[] state) {
			boolean changed = super.onStateChange(state); update(); return changed;
		}
		@Override public void draw(@NonNull Canvas canvas) {
			update();
			if (!hidden) super.draw(canvas);
		}
	}

	private void installCompose() throws ReflectiveOperationException {
		Class<?> provider = ReflectedClass.of(PROVIDER).getClazz();
		if (provider == null) return;
		ClassLoader loader = provider.getClassLoader();
		Class<?> function3 = loader.loadClass("kotlin.jvm.functions.Function3");
		ArrayList<Class<?>> candidates = new ArrayList<>();
		// These are the synthetic classes in the reviewed SystemUIGoogle builds.
		for (int i = 0; i <= 15; i++) {
			Class<?> candidate = ReflectedClass.ofIfPossible(PROVIDER + "$$ExternalSyntheticLambda" + i).getClazz();
			if (candidate != null && function3.isAssignableFrom(candidate)
					&& Arrays.stream(candidate.getDeclaredFields()).anyMatch(f -> f.getType().getName().equals("androidx.compose.ui.graphics.painter.Painter"))) candidates.add(candidate);
		}
		if (candidates.size() != 1) throw new NoSuchMethodException("Unique shortcut Painter lambda");
		Class<?> content = candidates.get(0);
		Class<?> state = loader.loadClass("androidx.compose.runtime.State");
		Class<?> model = loader.loadClass("com.android.systemui.keyguard.ui.viewmodel.KeyguardQuickAffordanceViewModel");
		Field active = model.getDeclaredField("isActivated"), selected = model.getDeclaredField("isSelected");
		active.setAccessible(true); selected.setAccessible(true);
		Field owner = uniqueField(content, provider);
		Field context = uniqueField(provider, Context.class);
		Field[] states = Arrays.stream(content.getDeclaredFields()).filter(f -> state.isAssignableFrom(f.getType())).toArray(Field[]::new);
		for (Field field : states) field.setAccessible(true);
		if (states.length == 0) throw new NoSuchFieldException("Shortcut model State");
		Method read = state.getMethod("getValue");
		Method background = uniqueMethod(loader.loadClass("androidx.compose.foundation.BackgroundKt"), "background", 3, 1);
		Method icon = Arrays.stream(loader.loadClass("androidx.compose.material3.IconKt").getDeclaredMethods())
				.filter(m -> m.getName().startsWith("Icon") && m.getParameterCount() > 3
						&& m.getParameterTypes()[0].getName().equals("androidx.compose.ui.graphics.painter.Painter")
						&& m.getParameterTypes()[3] == long.class).reduce((a, b) -> { throw new IllegalStateException("Ambiguous Painter Icon"); }).orElseThrow(NoSuchMethodException::new);
		Method newState = Arrays.stream(loader.loadClass("androidx.compose.runtime.SnapshotStateKt").getDeclaredMethods())
				.filter(m -> m.getName().equals("mutableStateOf$default") && m.getParameterCount() == 4)
				.findFirst().orElseThrow(NoSuchMethodException::new);
		getStateValue = read;
		setStateValue = loader.loadClass("androidx.compose.runtime.MutableState").getMethod("setValue", Object.class);
		refreshState = newState.invoke(null, 0, null, 2, null);
		ReflectedClass.of(background.getDeclaringClass()).before(background).run(p -> {
			if (composingColor.get() != null) p.args[1] = 0L;
		});
		ReflectedClass.of(icon.getDeclaringClass()).before(icon).run(p -> {
			Long color = composingColor.get(); if (color != null) p.args[3] = color;
		});
		ReflectedClass.getDefaultXposedInterface().hook(content.getDeclaredMethod("invoke", Object.class, Object.class, Object.class)).intercept(chain -> {
			Long color = null;
			try {
				read.invoke(refreshState); // Observe our preference state in the current composition.
				if (enabled) for (Field field : states) {
					Object holder = field.get(chain.getThisObject());
					Object value = holder == null ? null : read.invoke(holder);
					if (!model.isInstance(value)) continue;
					if (!active.getBoolean(value) && !selected.getBoolean(value)) {
						Integer resolved = iconColor((Context) context.get(owner.get(chain.getThisObject())));
						if (resolved != null) color = (long) resolved << 32;
					}
					break;
				}
			} catch (ReflectiveOperationException | RuntimeException failure) { log("Shortcut background: model unavailable", failure); }
			Long previous = composingColor.get();
			if (color == null) composingColor.remove(); else composingColor.set(color);
			try { return chain.proceed(); }
			finally { if (previous == null) composingColor.remove(); else composingColor.set(previous); }
		});
	}
	private static Field uniqueField(Class<?> owner, Class<?> type) throws NoSuchFieldException {
		Field[] fields = Arrays.stream(owner.getDeclaredFields()).filter(f -> type.isAssignableFrom(f.getType())).toArray(Field[]::new);
		if (fields.length != 1) throw new NoSuchFieldException(owner.getName() + ": unique " + type.getName());
		fields[0].setAccessible(true); return fields[0];
	}
	private static Method uniqueMethod(Class<?> owner, String prefix, int count, int colorIndex) throws NoSuchMethodException {
		Method[] methods = Arrays.stream(owner.getDeclaredMethods()).filter(m -> m.getName().startsWith(prefix)
				&& m.getParameterCount() == count && m.getParameterTypes()[colorIndex] == long.class).toArray(Method[]::new);
		if (methods.length != 1) throw new NoSuchMethodException(owner.getName() + ": unique " + prefix);
		return methods[0];
	}
}
