package me.aap.fermata.addon.web;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.LEFT;
import static java.util.Objects.requireNonNull;
import static me.aap.fermata.util.Utils.dynCtx;

import android.view.View;

import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.utils.ui.fragment.ActivityFragment;
import me.aap.utils.ui.view.ToolBarView;

/**
 * @author Andrey Pavlenko
 */
public class WebToolBarMediator implements ToolBarView.Mediator {
	private static final WebToolBarMediator instance = new WebToolBarMediator();

	public static WebToolBarMediator getInstance() {
		return instance;
	}

	@Override
	public void enable(ToolBarView tb, ActivityFragment f) {
		dynCtx(f.requireContext());
		WebBrowserFragment b = (WebBrowserFragment) f;
		// Vedat: top URL address bar is removed completely; only compact nav icons appear on external sites.
		addButton(tb, R.drawable.home, v -> b.loadUrl(WebBrowserAddon.HOME_URL), R.id.browser_home, LEFT);
		addButton(tb, R.drawable.forward, v -> {
			FermataWebView wv = b.getWebView();
			if (wv != null) wv.goForward();
		}, R.id.browser_forward, LEFT);
		addButton(tb, me.aap.utils.R.drawable.back, v -> {
			FermataWebView wv = b.getWebView();
			if (wv != null) wv.goBack();
		}, me.aap.utils.R.id.tool_bar_back_button, LEFT);
		addButton(tb, me.aap.fermata.R.drawable.refresh, v -> {
			FermataWebView wv = b.getWebView();
			if (wv != null) wv.reload();
		}, me.aap.fermata.R.id.refresh);
		addButton(tb, me.aap.fermata.R.drawable.bookmark_filled, v ->
				onBookmarksButtonClick(b), me.aap.fermata.R.id.bookmarks);
		FermataWebView wv = b.getWebView();
		setButtonsVisibility(tb, (wv != null) && wv.canGoBack(), (wv != null) && wv.canGoForward());
		MainActivityDelegate a = MainActivityDelegate.getActivityDelegate(tb.getContext()).peek();
		boolean show = !b.isVedatPage() && ((a == null) || !a.isBarsHidden());
		tb.setVisibility(show ? VISIBLE : GONE);
	}

	private void onBookmarksButtonClick(WebBrowserFragment f) {
		f.getActivityDelegate().getToolBarMenu().show(f::bookmarksMenu);
	}

	public void setAddress(ToolBarView tb, String addr) {
		// Address bar intentionally removed for standalone Vedat app experience.
	}

	public void setButtonsVisibility(ToolBarView tb, boolean back, boolean forward) {
		View backBtn = tb.findViewById(me.aap.utils.R.id.tool_bar_back_button);
		View fwdBtn = tb.findViewById(R.id.browser_forward);
		if (backBtn != null) backBtn.setVisibility(back ? VISIBLE : GONE);
		if (fwdBtn != null) fwdBtn.setVisibility(forward ? VISIBLE : GONE);
	}
}
