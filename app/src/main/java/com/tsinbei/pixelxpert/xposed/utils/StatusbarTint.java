package com.tsinbei.pixelxpert.xposed.utils;

import android.view.View;
import java.lang.reflect.Proxy;
import java.util.function.IntConsumer;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.callMethod;

/** Own a native DarkReceiver instead of borrowing an unrelated icon's color. */
public final class StatusbarTint implements AutoCloseable {
	private static final String DISPATCHER = "com.android.systemui.plugins.DarkIconDispatcher";
	private final View view;
	private final Object dispatcher, receiver;
	private final View.OnLayoutChangeListener layoutListener;

	public StatusbarTint(View view, IntConsumer onColor) {
		this.view = view;
		dispatcher = SystemUIDependencyProvider.get(DISPATCHER);
		if (dispatcher == null) throw new IllegalStateException("DarkIconDispatcher unavailable");
		ReflectedClass receiverClass = ReflectedClass.of(DISPATCHER + "$DarkReceiver");
		Class<?> type = receiverClass.getClazz();
		if (type == null) throw new IllegalStateException("DarkReceiver unavailable");
		receiver = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
			if (method.getDeclaringClass() == Object.class) {
				return switch (method.getName()) {
					case "hashCode" -> System.identityHashCode(proxy);
					case "equals" -> proxy == args[0];
					case "toString" -> "PixelXpertDarkReceiver";
					default -> null;
				};
			}
			if (method.getName().equals("onDarkChanged") && args != null && args.length >= 3) {
				int color = (int) ReflectedClass.of(DISPATCHER).callStaticMethod("getTint", args[0], view, args[2]);
				onColor.accept(color);
			}
			return null;
		});
		layoutListener = (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> callMethod(dispatcher, "applyDark", receiver);
		try { callMethod(dispatcher, "addDarkReceiver", receiver); }
		catch (RuntimeException failure) {
			// Registration dispatches an initial color synchronously; a callback can fail after insertion.
			try { callMethod(dispatcher, "removeDarkReceiver", receiver); }
			catch (RuntimeException cleanup) { failure.addSuppressed(cleanup); }
			throw failure;
		}
		view.addOnLayoutChangeListener(layoutListener);
	}
	@Override public void close() {
		view.removeOnLayoutChangeListener(layoutListener);
		callMethod(dispatcher, "removeDarkReceiver", receiver);
	}
}
