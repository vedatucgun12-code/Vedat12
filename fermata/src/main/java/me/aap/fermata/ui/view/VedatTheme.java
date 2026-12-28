package me.aap.fermata.ui.view;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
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
		if (nav != null) paintBar(nav, a);
		a.getControlPanel().applyAccent();
	}

	/** Navy bar with an outline in the chosen colour. */
	static void paintBar(View bar, MainActivityDelegate a) {
		if (!(bar.getBackground() instanceof GradientDrawable bg)) return;
		bg.mutate();
		bg.setColors(new int[]{0xFF050B1C, surface(a)});
		bg.setStroke(Math.round(1.5f * bar.getResources().getDisplayMetrics().density), accent(a));
	}

	/** A glowing tab behind the selected menu entry. */
	static Drawable itemBackground(int accent, int radius, int stroke) {
		GradientDrawable on = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{blend(accent, 0xFF000000, 0.45f), accent});
		on.setCornerRadius(radius);
		on.setStroke(stroke, blend(accent, 0xFFFFFFFF, 0.55f));
		GradientDrawable focus = new GradientDrawable();
		focus.setColor(0xFF22345F);
		focus.setCornerRadius(radius);
		StateListDrawable d = new StateListDrawable();
		d.addState(new int[]{android.R.attr.state_selected}, on);
		d.addState(new int[]{android.R.attr.state_focused}, focus);
		d.addState(new int[]{}, new ColorDrawable(0));
		return d;
	}

	private static int blend(int a, int b, float t) {
		return Color.rgb(mix(Color.red(b), Color.red(a), t), mix(Color.green(b), Color.green(a), t),
				mix(Color.blue(b), Color.blue(a), t));
	}

	/** Dark bar colour, shaded towards the chosen colour. */
	static int surface(MainActivityDelegate a) {
		int c = accent(a);
		float t = a.getPrefs().getIntPref(MainActivityPrefs.VEDAT_TINT) / 100f;
		return Color.rgb(mix(Color.red(c), 0x0A, t), mix(Color.green(c), 0x14, t),
				mix(Color.blue(c), 0x30, t));
	}

	private static int mix(int color, int base, float t) {
		return Math.round(color * t + base * (1 - t));
	}

	static ColorStateList tint(int color) {
		return ColorStateList.valueOf(color);
	}


	static void setBackgroundTint(View v, ColorStateList c) {
		if (v != null) v.setBackgroundTintList(c);
	}
}
