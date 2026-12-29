package me.aap.fermata.ui.view;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.core.view.GestureDetectorCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.core.widget.TextViewCompat;

import me.aap.fermata.R;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.utils.ui.view.NavButtonView;
import me.aap.utils.ui.view.GestureListener;
import me.aap.utils.ui.view.NavBarView;

/**
 * @author Andrey Pavlenko
 */
public class FermataNavBarView extends NavBarView implements GestureListener {
	private final GestureDetectorCompat gestureDetector;

	public FermataNavBarView(@NonNull Context context, @Nullable AttributeSet attrs) {
		super(context, attrs);
		gestureDetector = new GestureDetectorCompat(context, this);
	}

	public FermataNavBarView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
		super(context, attrs, defStyleAttr);
		gestureDetector = new GestureDetectorCompat(context, this);
	}

	// Vedat: navy bar with an outline in the chosen colour; icons always at full strength
	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		post(() -> {
			VedatTheme.paintBar(this, getMainActivity());
			VedatTheme.paintWindow(this, getMainActivity());
		});
		getViewTreeObserver().addOnPreDrawListener(() -> {
			for (int i = 0; i < getChildCount(); i++) {
				if ((getChildAt(i) instanceof NavButtonView b) && (b.getIcon().getAlpha() != 1f)) {
					b.getIcon().setAlpha(1f);
				}
			}
			return true;
		});
	}

	@Override
	public void onViewAdded(View child) {
		super.onViewAdded(child);
		if (!(child instanceof NavButtonView b)) return;
		child.post(() -> style(b));
	}

	// Vedat: the side menu is wide enough for a name beside every icon
	@Override
	public void setSize(float scale) {
		super.setSize(scale);
		widen(scale);
	}

	private void widen(float scale) {
		ViewGroup.LayoutParams lp = getLayoutParams();
		if ((lp == null) || isBottom()) return;
		int width = dp(Math.max(118f, Math.min(170f, 90f * scale)));
		if (lp.width == width) return;
		lp.width = width;
		setLayoutParams(lp);
	}

	void style(View child) {
		if (!(child instanceof NavButtonView b)) return;
		int accent = VedatTheme.accent(getMainActivity());
		boolean side = !isBottom();
		ImageView icon = b.getIcon();
		ImageViewCompat.setImageTintList(icon, null);
		// YouTube keeps its own red
		icon.setColorFilter(child.getId() == R.id.youtube_fragment ? null :
				VedatTheme.iconFilter(accent));
		child.setBackgroundTintList(null);

		if (!side && (child.getId() == R.id.vedat_voice)) {
			child.setBackground(new VedatCircle(accent));
		} else {
			child.setBackground(VedatTheme.itemBackground(accent, dp(14), dp(1.5f)));
		}

		// the bottom bar holds nine buttons, their names need all the width there is
		if (side) child.setPadding(dp(8), dp(4), dp(4), dp(4));
		else child.setPadding(dp(1), dp(3), dp(1), dp(3));
		label(b, side);
		if (side) widen(getMainActivity().getNavBarSize());
	}

	// Vedat: a name beside (side menu) or under (bottom bar) every icon. The label is the third
	// child on purpose: with two children the base class treats the second one as its own text
	// and hides it on every selection.
	private void label(NavButtonView b, boolean side) {
		int id = b.getId();
		int text = (id == R.id.web_browser_fragment) ? R.string.vedat_home :
				(id == R.id.vedat_music) ? R.string.vedat_music :
				(id == R.id.folders_fragment) ? R.string.vedat_media :
				(id == R.id.youtube_fragment) ? R.string.vedat_youtube :
				(id == R.id.tv_fragment) ? R.string.vedat_tv :
				(id == R.id.vedat_radio) ? R.string.vedat_radio :
				(id == R.id.vedat_web) ? R.string.vedat_web :
				(id == R.id.settings_fragment) ? R.string.settings :
				(id == R.id.vedat_voice) ? R.string.vedat_voice : 0;
		if (text == 0) return;
		TextView t = b.findViewWithTag("vedatLabel");

		if (t == null) {
			while (b.getChildCount() < 2) {
				b.addView(new View(getContext()), new LinearLayoutCompat.LayoutParams(0, 0));
			}
			t = new TextView(getContext());
			t.setTag("vedatLabel");
			t.setText(text);
			t.setTextColor(0xFFFFFFFF);
			t.setMaxLines(1);
			t.setEllipsize(TextUtils.TruncateAt.END);
			b.addView(t, new LinearLayoutCompat.LayoutParams(0, 0));
		}

		// long names get smaller instead of being cut off
		TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(t, 6, side ? 13 : 9, 1,
				TypedValue.COMPLEX_UNIT_SP);
		t.setTypeface(Typeface.DEFAULT_BOLD);

		if (!side) {
			t.setGravity(Gravity.CENTER);
			t.setLayoutParams(new LinearLayoutCompat.LayoutParams(
					LinearLayoutCompat.LayoutParams.MATCH_PARENT,
					dp(14)));
			return;
		}

		b.setOrientation(LinearLayoutCompat.HORIZONTAL);
		b.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayoutCompat.LayoutParams il = new LinearLayoutCompat.LayoutParams(dp(26), dp(26));
		il.gravity = Gravity.CENTER_VERTICAL;
		b.getIcon().setLayoutParams(il);
		LinearLayoutCompat.LayoutParams tl = new LinearLayoutCompat.LayoutParams(0, dp(22), 1f);
		t.setGravity(Gravity.CENTER_VERTICAL);
		tl.gravity = Gravity.CENTER_VERTICAL;
		tl.setMarginStart(dp(8));
		t.setLayoutParams(tl);
	}

	private int dp(float v) {
		return Math.round(v * getResources().getDisplayMetrics().density);
	}

	protected boolean interceptTouchEvent(MotionEvent e) {
		gestureDetector.onTouchEvent(e);
		return super.onTouchEvent(e);
	}

	@Override
	protected MainActivityDelegate getActivity() {
		return MainActivityDelegate.get(getContext());
	}

	@Override
	public boolean onSwipeLeft(MotionEvent e1, MotionEvent e2) {
		return getMainActivity().getControlPanel().onSwipeLeft(e1, e2);
	}

	@Override
	public boolean onSwipeRight(MotionEvent e1, MotionEvent e2) {
		return getMainActivity().getControlPanel().onSwipeRight(e1, e2);
	}

	@Override
	public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
		return getMainActivity().getControlPanel().onScroll(e1, e2, distanceX, distanceY);
	}

	private MainActivityDelegate getMainActivity() {
		return MainActivityDelegate.get(getContext());
	}
}
