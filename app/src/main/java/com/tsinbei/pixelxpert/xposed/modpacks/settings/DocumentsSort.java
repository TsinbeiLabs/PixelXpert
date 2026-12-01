/* Adapted from hxreborn/PixelInjector FilesSortByDate (GPL-3.0-only). */
package com.tsinbei.pixelxpert.xposed.modpacks.settings;

import android.content.Context;
import com.tsinbei.pixelxpert.xposed.XposedModPack;
import com.tsinbei.pixelxpert.xposed.annotations.DocumentsModPack;
import com.tsinbei.pixelxpert.xposed.utils.reflection.ReflectedClass;
import io.github.libxposed.api.XposedModuleInterface;
import static com.tsinbei.pixelxpert.xposed.XPrefs.Xprefs;
import static com.tsinbei.pixelxpert.xposed.utils.reflection.XposedCompat.getStaticObjectField;

@DocumentsModPack
public class DocumentsSort extends XposedModPack {
	private boolean enabled;
	public DocumentsSort(Context context) { super(context); }
	@Override public void onPreferenceUpdated(String... keys) { enabled = Xprefs.getBoolean("DocumentsSortByDate", false); }
	@Override public void onPackageLoaded(XposedModuleInterface.PackageReadyParam param) {
		ReflectedClass model = ReflectedClass.of("com.android.documentsui.sorting.SortModel");
		int rawId = (int) getStaticObjectField(model.getClazz(), "SORT_DIMENSION_ID_DATE");
		ReflectedClass config = ReflectedClass.ofIfPossible("com.android.documentsui.util.Material3Config");
		int dateId = config.getClazz() == null ? rawId : (int) config.callStaticMethod("getRes", rawId);
		model.before("setDefaultDimension").run(p -> { if (enabled) p.args[0] = dateId; });
	}
}
