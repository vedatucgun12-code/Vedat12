package me.aap.fermata.ui.view;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.view.View;

import androidx.core.graphics.ColorUtils;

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
		if (nav != null) {
			paintBar(nav, a);
			paintWindow(nav, a);
		}
		a.getControlPanel().applyAccent();
	}

	private static final int DEFAULT_ACCENT = 0xFF2F8CFF;

	/** A colour designed for the navy look, turned to the hue of the chosen one. */
	static int shade(int accent, int navy) {
		if (accent == DEFAULT_ACCENT) return navy;
		float[] a = new float[3];
		float[] def = new float[3];
		float[] c = new float[3];
		ColorUtils.colorToHSL(accent, a);
		ColorUtils.colorToHSL(DEFAULT_ACCENT, def);
		ColorUtils.colorToHSL(navy, c);
		c[0] = (c[0] + a[0] - def[0] + 360) % 360;
		c[1] *= a[1];
		return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(c), Color.alpha(navy));
	}

	/** Turns the blue shades of the menu icons to the chosen colour, white stays white. */
	static ColorFilter iconFilter(int accent) {
		if (accent == DEFAULT_ACCENT) return null;
		float[] a = new float[3];
		float[] def = new float[3];
		ColorUtils.colorToHSL(accent, a);
		ColorUtils.colorToHSL(DEFAULT_ACCENT, def);
		double r = Math.toRadians(a[0] - def[0]);
		float cos = (float) Math.cos(r);
		float sin = (float) Math.sin(r);
		float lr = 0.213f, lg = 0.715f, lb = 0.072f;
		ColorMatrix hue = new ColorMatrix(new float[]{
				lr + cos * (1 - lr) - sin * lr, lg - cos * lg - sin * lg, lb - cos * lb + sin * (1 - lb), 0, 0,
				lr - cos * lr + sin * 0.143f, lg + cos * (1 - lg) + sin * 0.140f, lb - cos * lb - sin * 0.283f, 0, 0,
				lr - cos * lr - sin * (1 - lr), lg - cos * lg + sin * lg, lb + cos * (1 - lb) + sin * lb, 0, 0,
				0, 0, 0, 1, 0});
		ColorMatrix sat = new ColorMatrix();
		sat.setSaturation(a[1]);
		hue.postConcat(sat);
		return new ColorMatrixColorFilter(hue);
	}

	/** The background around the menus, and the phone's own bars. */
	@SuppressWarnings("deprecation")
	static void paintWindow(View v, MainActivityDelegate a) {
		int bg = shade(accent(a), 0xFF030712);
		v.getRootView().setBackgroundColor(bg);
		if (a.getAppActivity() instanceof Activity activity) {
			activity.getWindow().setStatusBarColor(bg);
			activity.getWindow().setNavigationBarColor(bg);
		}
	}

	/** Navy bar with an outline in the chosen colour. */
	static void paintBar(View bar, MainActivityDelegate a) {
		if (!(bar.getBackground() instanceof GradientDrawable bg)) return;
		bg.mutate();
		bg.setColors(new int[]{shade(accent(a), 0xFF050B1C), surface(a)});
		bg.setStroke(Math.round(1.5f * bar.getResources().getDisplayMetrics().density), accent(a));
	}

	/** A glowing tab behind the selected menu entry. */
	static Drawable itemBackground(int accent, int radius, int stroke) {
		// the names on top are white: a light colour is darkened behind them
		int end = accent;
		while (ColorUtils.calculateLuminance(end) > 0.3) end = blend(end, 0xFF000000, 0.9f);
		GradientDrawable on = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{blend(accent, 0xFF000000, 0.45f), end});
		on.setCornerRadius(radius);
		on.setStroke(stroke, blend(accent, 0xFFFFFFFF, 0.55f));
		GradientDrawable focus = new GradientDrawable();
		focus.setColor(shade(accent, 0xFF22345F));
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
		int base = shade(c, 0xFF0A1430);
		return Color.rgb(mix(Color.red(c), Color.red(base), t), mix(Color.green(c), Color.green(base), t),
				mix(Color.blue(c), Color.blue(base), t));
	}

	private static int mix(int color, int base, float t) {
		return Math.round(color * t + base * (1 - t));
	}

	/** The outline, and the fill if given, of a shape from a drawable resource. */
	static void paintShape(View v, Integer fill, int stroke, float width) {
		if ((v == null) || (v.getBackground() == null)) return;
		Drawable d = v.getBackground().mutate();
		if (d instanceof LayerDrawable l) d = l.getDrawable(0);
		if (!(d instanceof GradientDrawable g)) return;
		if (fill != null) g.setColor(fill);
		g.setStroke(Math.round(width * v.getResources().getDisplayMetrics().density), stroke);
	}

	static ColorStateList tint(int color) {
		return ColorStateList.valueOf(color);
	}


	static void setBackgroundTint(View v, ColorStateList c) {
		if (v != null) v.setBackgroundTintList(c);
	}
}
