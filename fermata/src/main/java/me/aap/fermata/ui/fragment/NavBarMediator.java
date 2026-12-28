package me.aap.fermata.ui.fragment;

import static android.view.View.FOCUS_DOWN;
import static android.view.View.FOCUS_LEFT;
import static android.view.View.FOCUS_RIGHT;
import static android.view.View.FOCUS_UP;
import static me.aap.fermata.BuildConfig.VERSION_CODE;
import static me.aap.fermata.BuildConfig.VERSION_NAME;
import static me.aap.utils.ui.UiUtils.isVisible;
import static me.aap.utils.ui.UiUtils.showInfo;
import static me.aap.utils.ui.view.NavBarItem.create;
import static me.aap.utils.ui.view.NavBarView.POSITION_LEFT;
import static me.aap.utils.ui.view.NavBarView.POSITION_RIGHT;

import static me.aap.utils.ui.UiUtils.ID_NULL;

import android.content.Context;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.core.text.HtmlCompat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import me.aap.fermata.FermataApplication;
import me.aap.fermata.R;
import me.aap.fermata.addon.AddonInfo;
import me.aap.fermata.addon.AddonManager;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.view.BodyLayout;
import me.aap.fermata.ui.view.ControlPanelView;
import me.aap.fermata.ui.view.MediaItemListView;
import me.aap.fermata.util.Utils;
import me.aap.utils.function.Supplier;
import me.aap.utils.pref.PreferenceStore;
import me.aap.utils.pref.PreferenceStore.Pref;
import me.aap.utils.ui.UiUtils;
import me.aap.utils.ui.activity.ActivityDelegate;
import android.widget.Toast;
import java.util.Locale;
import me.aap.fermata.media.service.MediaSessionCallback;
import me.aap.utils.ui.fragment.ActivityFragment;
import me.aap.utils.ui.fragment.GenericFragment;
import me.aap.utils.ui.menu.OverlayMenu;
import me.aap.utils.ui.menu.OverlayMenuItem;
import me.aap.utils.ui.view.NavBarItem;
import me.aap.utils.ui.view.NavBarView;
import me.aap.utils.ui.view.NavButtonView;
import me.aap.utils.ui.view.PrefNavBarMediator;
import me.aap.utils.ui.view.ScalableTextView;
import me.aap.utils.ui.view.ToolBarView;

/**
 * @author Andrey Pavlenko
 */
public class NavBarMediator extends PrefNavBarMediator
		implements AddonManager.Listener, OverlayMenu.SelectionHandler {
	private static final Pref<Supplier<String[]>> PREF_B =
			Pref.sa("NAV_BAR_ITEMS_B", (String[]) null);
	private static final Pref<Supplier<String[]>> PREF_L =
			Pref.sa("NAV_BAR_ITEMS_L", (String[]) null);
	private static final Pref<Supplier<String[]>> PREF_R =
			Pref.sa("NAV_BAR_ITEMS_R", (String[]) null);

	// Vedat: one fixed menu: home, music, video, YouTube, TV, radio, web, settings and microphone
	@Override
	protected Collection<NavBarItem> getItems(NavBarView nb) {
		List<NavBarItem> items = new ArrayList<>(8);
		AddonManager amgr = getAddonManager();
		Context ctx = nb.getContext();
		boolean web = amgr.hasAddon(R.id.web_browser_fragment);
		boolean yt = amgr.hasAddon(R.id.youtube_fragment);

		if (web) items.add(create(ctx, R.id.web_browser_fragment, R.drawable.vedat_nav_home,
				R.string.vedat_home, true));
		if (web && yt) items.add(create(ctx, R.id.vedat_music, R.drawable.vedat_nav_music,
				R.string.vedat_music, true));
		items.add(create(ctx, R.id.folders_fragment, R.drawable.vedat_nav_media, R.string.vedat_media,
				true));
		if (yt) items.add(create(ctx, R.id.youtube_fragment, R.drawable.vedat_nav_youtube,
				R.string.vedat_youtube, true));
		if (amgr.hasAddon(R.id.tv_fragment))
			items.add(create(ctx, R.id.tv_fragment, R.drawable.vedat_nav_tv, R.string.vedat_tv, true));
		if (web) items.add(create(ctx, R.id.vedat_radio, R.drawable.vedat_nav_radio,
				R.string.vedat_radio, true));
		if (web) items.add(create(ctx, R.id.vedat_web, R.drawable.vedat_nav_web, R.string.vedat_web,
				true));
		items.add(create(ctx, R.id.settings_fragment, R.drawable.vedat_nav_settings, R.string.settings,
				true));
		items.add(create(ctx, R.id.vedat_voice, R.drawable.vedat_nav_mic, R.string.vedat_voice, true));
		return items;
	}

	@Override
	protected boolean canSwap(NavBarView nb) {
		return false;
	}

	@Override
	public void enable(NavBarView nb, ActivityFragment f) {
		ActivityDelegate a = ActivityDelegate.get(nb.getContext());
		int nav = a.getActiveNavItemId();
		super.enable(nb, f);
		// adding the buttons may move the selection to home: keep the page that is on screen
		View cur = (nav == ID_NULL) ? null : nb.findViewById(nav);
		if (cur != null) select(nb, a, nav);
		FermataApplication.get().getAddonManager().addBroadcastListener(this);
	}

	@Override
	public void disable(NavBarView nb) {
		super.disable(nb);
		FermataApplication.get().getAddonManager().removeBroadcastListener(this);
	}

	@Override
	public void onAddonChanged(AddonManager mgr, AddonInfo info, boolean installed) {
		NavBarView nb = navBar;
		if (nb != null) reload(nb);
	}

	@Override
	protected PreferenceStore getPreferenceStore(NavBarView nb) {
		return MainActivityDelegate.get(nb.getContext()).getPrefs();
	}

	@Override
	protected Pref<Supplier<String[]>> getPref(NavBarView nb) {
		switch (nb.getPosition()) {
			default:
				return PREF_B;
			case POSITION_LEFT:
				return PREF_L;
			case POSITION_RIGHT:
				return PREF_R;
		}
	}

	@Override
	public void itemSelected(View item, int id, ActivityDelegate a) {
		if (id == R.id.menu) {
			showMenu(MainActivityDelegate.get(item.getContext()));
		} else if ((id == R.id.settings_fragment) &&
				getAddonManager().hasAddon(R.id.web_browser_fragment)) {
			openPage((MainActivityDelegate) a, "vedat:settings");
		} else if (id == R.id.vedat_voice) {
			listen((MainActivityDelegate) a);
		} else if ((id == R.id.youtube_fragment) &&
				getAddonManager().hasAddon(R.id.web_browser_fragment)) {
			openPage((MainActivityDelegate) a, "vedat:youtube");
		} else if (id == R.id.vedat_music) {
			openPage((MainActivityDelegate) a, "vedat:music");
		} else if ((id == R.id.folders_fragment) &&
				getAddonManager().hasAddon(R.id.web_browser_fragment)) {
			openPage((MainActivityDelegate) a, "vedat:videos");
		} else if ((id == R.id.tv_fragment) &&
				getAddonManager().hasAddon(R.id.web_browser_fragment)) {
			openPage((MainActivityDelegate) a, "vedat:tv");
		} else if (id == R.id.vedat_radio) {
			openPage((MainActivityDelegate) a, "vedat:radio");
		} else if (id == R.id.vedat_web) {
			openWeb((MainActivityDelegate) a);
		} else {
			super.itemSelected(item, id, a);
			if (id == R.id.web_browser_fragment) {
				((MainActivityDelegate) a).getMediaSessionCallback().resumeInterrupted();
				BodyLayout body = ((MainActivityDelegate) a).getBody();
				if (body.isVideoMode()) body.setMode(BodyLayout.Mode.FRAME);
				goHome(a);
			}
		}
	}

	private static void openPage(MainActivityDelegate a, String page) {
		a.getMediaSessionCallback().resumeInterrupted();
		if (a.getBody().isVideoMode()) a.getBody().setMode(BodyLayout.Mode.FRAME);
		a.showFragment(R.id.web_browser_fragment).setInput(page);
		// after the fragment change, which lights up the home button on its own
		a.post(() -> highlight(a, page.substring(page.indexOf(':') + 1)));
	}

	/** Opens the home page. */
	public static void openHome(MainActivityDelegate a) {
		openPage(a, "vedat:home");
	}

	private static void openWeb(MainActivityDelegate a) {
		a.getMediaSessionCallback().resumeInterrupted();
		if (a.getBody().isVideoMode()) a.getBody().setMode(BodyLayout.Mode.FRAME);
		a.showFragment(R.id.web_browser_fragment).setInput("https://www.google.com");
		// after the fragment change has lit up its own button
		a.post(() -> select(a, R.id.vedat_web));
	}

	/** Lights up the bottom button of the page on screen. */
	public static void highlight(MainActivityDelegate a, String page) {
		int id;
		if ("music".equals(page)) id = R.id.vedat_music;
		else if ("radio".equals(page)) id = R.id.vedat_radio;
		else if ("videos".equals(page)) id = R.id.folders_fragment;
		else if ("tv".equals(page)) id = R.id.tv_fragment;
		else if ("youtube".equals(page)) id = R.id.youtube_fragment;
		else if ("settings".equals(page) || "homestyle".equals(page) || "color".equals(page) ||
				"screen".equals(page) || "weather".equals(page)) id = R.id.settings_fragment;
		else id = R.id.web_browser_fragment;

		select(a, id);
	}

	/** Lights up exactly one button. */
	public static void select(MainActivityDelegate a, int id) {
		select(a.getNavBar(), a, id);
	}

	private static void select(NavBarView nb, ActivityDelegate a, int id) {
		View v = nb.findViewById(id);
		if (v == null) return;
		for (int i = 0, n = nb.getChildCount(); i < n; i++) {
			View c = nb.getChildAt(i);
			c.setSelected(c == v);
		}
		a.setActiveNavItemId(id);
	}

	// Vedat: Turkish voice commands for our own screens
	private void listen(MainActivityDelegate a) {
		a.startSpeechRecognizer("tr-TR", false).onSuccess(q -> {
			if (q.isEmpty()) return;
			String s = q.get(0).toLowerCase(new Locale("tr", "TR"));
			MediaSessionCallback cb = a.getMediaSessionCallback();
			if (s.contains("durdur") || s.equals("dur")) cb.onPause();
			else if (s.contains("sonraki")) cb.onSkipToNext();
			else if (s.contains("önceki")) cb.onSkipToPrevious();
			else if (s.contains("devam") || s.equals("çal") || s.equals("oynat")) cb.onPlay();
			else if (s.contains("youtube")) {
				a.showFragment(R.id.youtube_fragment);
			} else if (s.contains("müzik") || s.contains("şarkı")) openPage(a, "vedat:music");
			else if (s.contains("radyo")) openPage(a, "vedat:radio");
			else if (s.contains("tv") || s.contains("televizyon")) openPage(a, "vedat:tv");
			else if (s.contains("video")) openPage(a, "vedat:videos");
			else if (s.contains("ayar")) openPage(a, "vedat:settings");
			else if (s.contains("ana sayfa")) openPage(a, "vedat:home");
			else Toast.makeText(a.getContext(), "Anlaşılmadı: " + s, Toast.LENGTH_LONG).show();
		});
	}

	private static void goHome(ActivityDelegate a) {
		ActivityFragment f = a.getActiveFragment();
		if ((f != null) && (f.getFragmentId() == R.id.web_browser_fragment)) f.setInput("vedat:home");
	}

	@Override
	protected boolean extItemSelected(OverlayMenuItem item) {
		if (item.getItemId() == R.id.menu) {
			NavButtonView.Ext ext = getExtButton();

			if ((ext != null) && !ext.isSelected()) {
				NavBarItem i = item.getData();
				setExtButton(null, i);
			}

			showMenu(MainActivityDelegate.get(item.getContext()));
			return true;
		} else {
			return super.extItemSelected(item);
		}
	}

	@Override
	public void itemReselected(View item, int id, ActivityDelegate a) {
		BodyLayout b = ((MainActivityDelegate) a).getBody();
		boolean own = (id == R.id.web_browser_fragment) || (id == R.id.settings_fragment) ||
				(id == R.id.vedat_radio) || (id == R.id.vedat_music) || (id == R.id.vedat_web) ||
				(id == R.id.folders_fragment) || (id == R.id.tv_fragment);
		if (b.isVideoMode() && !own) b.setMode(BodyLayout.Mode.BOTH);
		else if (own || (id == R.id.vedat_voice))
			itemSelected(item, id, a);
		else super.itemReselected(item, id, a);
	}

	@Nullable
	@Override
	public View focusSearch(NavBarView nb, View focused, int direction) {
		if (direction == FOCUS_UP) {
			if (!nb.isBottom()) return null;
			Context ctx = nb.getContext();
			ControlPanelView p = MainActivityDelegate.get(ctx).getControlPanel();
			return isVisible(p) ? p.focusSearch() : MediaItemListView.focusSearchLast(ctx, focused);
		} else if (direction == FOCUS_DOWN) {
			if (!nb.isBottom()) return null;
			Context ctx = nb.getContext();
			ToolBarView tb = MainActivityDelegate.get(ctx).getToolBar();
			if (isVisible(tb)) return tb.focusSearch();
		} else if (direction == FOCUS_RIGHT) {
			if (nb.isLeft()) return MediaItemListView.focusSearchActive(nb.getContext(), focused);
		} else if (direction == FOCUS_LEFT) {
			if (nb.isRight()) return MediaItemListView.focusSearchActive(nb.getContext(), focused);
		}

		return null;
	}

	@Override
	public void showMenu(NavBarView nb) {
		showMenu(MainActivityDelegate.get(nb.getContext()));
	}

	public void showMenu(MainActivityDelegate a) {
		OverlayMenu menu = a.findViewById(R.id.nav_menu_view);
		menu.show(b -> {
			b.setSelectionHandler(this);

			if (a.hasCurrent())
				b.addItem(R.id.nav_got_to_current, R.drawable.go_to_current, R.string.got_to_current);

			ActivityFragment f = a.getActiveFragment();
			if (f instanceof MainActivityFragment) ((MainActivityFragment) f).contributeToNavBarMenu(b);

			b.addItem(R.id.nav_about, R.drawable.about, R.string.about);
			b.addItem(R.id.settings_fragment, R.drawable.settings, R.string.settings);
			b.addItem(R.id.nav_exit, R.drawable.exit, a.isCarActivityNotMirror() ? R.string.restart : R.string.exit);
		});
	}

	@Override
	public boolean menuItemSelected(OverlayMenuItem item) {
		int itemId = item.getItemId();
		if (itemId == R.id.nav_got_to_current) {
			MainActivityDelegate.get(item.getContext()).goToCurrent();
			return true;
		} else if (itemId == R.id.nav_about) {
			MainActivityDelegate a = MainActivityDelegate.get(item.getContext());
			if (!(a.showFragment(me.aap.utils.R.id.generic_fragment) instanceof GenericFragment f))
				return false;
			f.setTitle(item.getContext().getString(R.string.about));
			f.setContentProvider(g -> {
				Context ctx = g.getContext();
				ScalableTextView v = new ScalableTextView(ctx);
				String url = "https://github.com/AndreyPavlenko/Fermata";
				String html = ctx.getString(R.string.about_html, VERSION_NAME, VERSION_CODE, url);
				int pad = UiUtils.toIntPx(ctx, 10);
				v.setPadding(pad, pad, pad, pad);
				v.setText(HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY));
				v.setOnClickListener(t -> openUrl(t.getContext(), url));
				g.addView(v);
			});
			return true;
		} else if (itemId == R.id.settings_fragment) {
			MainActivityDelegate.get(item.getContext()).showFragment(R.id.settings_fragment);
			return true;
		} else if (itemId == R.id.nav_exit) {
			MainActivityDelegate a = MainActivityDelegate.get(item.getContext());
			if (a.isCarActivityNotMirror()) a.restart();
			else a.finish();
			return true;
		}
		return false;
	}

	private static void openUrl(Context ctx, String url) {
		if (!Utils.openUrl(ctx, url)) showInfo(ctx, R.string.use_phone_for_donation);
	}

	private static AddonManager getAddonManager() {
		return FermataApplication.get().getAddonManager();
	}
}
