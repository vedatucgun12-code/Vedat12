package me.aap.fermata.ui.view;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;

import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.activity.MainActivityPrefs;

/** Vedat: the colour chosen in settings, applied to the native buttons. */
public class VedatTheme {

	public static int accent(MainActivityDelegate a) {
		return a.getPrefs().getIntPref(MainActivityPrefs.VEDAT_ACCENT);
	}

	public static void apply(MainActivityDelegate a) {
		FermataNavBarView nav = (a.getNavBar() instanceof FermataNavBarView n) ? n : null;
		if (nav != null) {
			for (int i = 0; i < nav.getChildCount(); i++) nav.style(nav.getChildAt(i));
		}
		if (nav != null) setBackgroundTint(nav, tint(surface(a)));
		a.getControlPanel().applyAccent();
	}

	/** Dark bar colour, shaded towards the chosen colour. */
	static int surface(MainActivityDelegate a) {
		int c = accent(a);
		float t = a.getPrefs().getIntPref(MainActivityPrefs.VEDAT_TINT) / 100f;
		return Color.rgb(mix(Color.red(c), 0x1C, t), mix(Color.green(c), 0x1C, t),
				mix(Color.blue(c), 0x1E, t));
	}

	private static int mix(int color, int base, float t) {
		return Math.round(color * t + base * (1 - t));
	}

	static ColorStateList tint(int color) {
		return ColorStateList.valueOf(color);
	}

	static ColorStateList itemTint(int color) {
		return new ColorStateList(new int[][]{{android.R.attr.state_selected},
				{android.R.attr.state_focused}, {}}, new int[]{color, 0xFF343438, 0});
	}

	static void setBackgroundTint(View v, ColorStateList c) {
		if (v != null) v.setBackgroundTintList(c);
	}
}
