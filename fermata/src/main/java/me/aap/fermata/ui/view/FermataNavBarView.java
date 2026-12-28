package me.aap.fermata.ui.view;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.core.view.GestureDetectorCompat;
import androidx.core.widget.ImageViewCompat;

import me.aap.fermata.R;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.utils.ui.UiUtils;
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

	// Vedat: the bar takes the chosen colour as soon as it is shown
	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		post(() -> VedatTheme.setBackgroundTint(this, VedatTheme.tint(VedatTheme.surface(getMainActivity()))));
	}

	// Vedat: rounded bar, highlighted active button and a round microphone button
	@Override
	public void onViewAdded(View child) {
		super.onViewAdded(child);
		if (!(child instanceof NavButtonView b)) return;
		child.post(() -> style(b));
	}

	void style(View child) {
		if (!(child instanceof NavButtonView b)) return;
		int accent = VedatTheme.accent(getMainActivity());
		ImageView icon = b.getIcon();
		int pad = UiUtils.toIntPx(getContext(), 9);
		if (child.getId() == R.id.vedat_voice) {
			child.setBackground(new VedatCircle(accent));
			ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(0xFFFFFFFF));
			icon.setAlpha(1f);
		} else {
			child.setBackgroundResource(R.drawable.vedat_item_bg);
			VedatTheme.setBackgroundTint(child, VedatTheme.itemTint(accent));
			ImageViewCompat.setImageTintList(icon, new ColorStateList(
					new int[][]{{android.R.attr.state_selected}, {}},
					new int[]{0xFFFFFFFF, 0xFFD5E0F5}));
		}
		child.setPadding(pad, pad / 2, pad, pad / 2);
		label(b);
	}

	// Vedat: a name under every button. The label is the third child on purpose: with two children
	// the base class treats the second one as its own text and hides it on every selection.
	private void label(NavButtonView b) {
		if (b.findViewWithTag("vedatLabel") != null) return;
		int id = b.getId();
		int text = (id == R.id.web_browser_fragment) ? R.string.vedat_home :
				(id == R.id.vedat_music) ? R.string.vedat_music :
				(id == R.id.folders_fragment) ? R.string.vedat_media :
				(id == R.id.youtube_fragment) ? R.string.vedat_youtube :
				(id == R.id.tv_fragment) ? R.string.vedat_tv :
				(id == R.id.vedat_radio) ? R.string.vedat_radio :
				(id == R.id.settings_fragment) ? R.string.settings :
				(id == R.id.vedat_voice) ? R.string.vedat_voice : 0;
		if (text == 0) return;
		while (b.getChildCount() < 2) b.addView(new View(getContext()), new LinearLayoutCompat.LayoutParams(0, 0));
		TextView t = new TextView(getContext());
		t.setTag("vedatLabel");
		t.setText(text);
		t.setTextColor(0xFFFFFFFF);
		t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
		t.setSingleLine(true);
		t.setGravity(Gravity.CENTER);
		b.addView(t, LinearLayoutCompat.LayoutParams.MATCH_PARENT,
				LinearLayoutCompat.LayoutParams.WRAP_CONTENT);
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
