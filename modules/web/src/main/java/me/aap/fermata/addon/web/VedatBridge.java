package me.aap.fermata.addon.web;

import static me.aap.fermata.BuildConfig.AUTO;

import android.content.Intent;
import android.net.Uri;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import me.aap.fermata.media.lib.M3uTrackItem;
import me.aap.fermata.media.lib.MediaLib.BrowsableItem;
import me.aap.fermata.media.lib.MediaLib.PlayableItem;
import me.aap.fermata.media.service.MediaSessionCallback;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.activity.MainActivityPrefs;
import me.aap.utils.async.Completed;
import me.aap.utils.log.Log;

/**
 * Commands of the Vedat home screen (vedat:// links). Only the home page may use them.
 */
class VedatBridge {
	private static final int QUEUE_SIZE = 3;
	private static final int LIST_SIZE = 600;
	private static final Map<String, List<PlayableItem>> lists = new HashMap<>();

	static void handle(WebView view, Uri uri) {
		String cmd = uri.getHost();
		if (cmd == null) return;
		MainActivityDelegate.getActivityDelegate(view.getContext()).onSuccess(a -> {
			try {
				run(view, a, cmd, uri);
			} catch (RuntimeException ex) {
				Log.e(ex, "Failed to run: ", uri);
			}
		});
	}

	private static void run(WebView view, MainActivityDelegate a, String cmd, Uri uri) {
		MediaSessionCallback cb = a.getMediaSessionCallback();

		switch (cmd) {
			case "settings" -> a.showFragment(me.aap.fermata.R.id.settings_fragment);
			case "tv" -> a.showFragment(me.aap.fermata.R.id.tv_fragment);
			case "media" -> a.showFragment(me.aap.fermata.R.id.folders_fragment);
			case "list" -> sendList(view, a, uri.getQueryParameter("k"),
					uri.getQueryParameter("r") != null);
			case "open" -> {
				List<PlayableItem> l = lists.get(uri.getQueryParameter("k"));
				int idx = number(uri.getQueryParameter("i"), -1);
				if ((l != null) && (idx >= 0) && (idx < l.size())) cb.playItem(l.get(idx), 0);
			}
			case "state" -> sendState(view, a);
			case "play" -> {
				if (cb.isPlaying()) cb.onPause();
				else cb.onPlay();
			}
			case "prev" -> cb.onSkipToPrevious();
			case "next" -> cb.onSkipToNext();
			case "pick" -> {
				PlayableItem cur = a.getCurrentPlayable();
				if (cur == null) return;
				int idx = number(uri.getQueryParameter("i"), -1);
				BrowsableItem p = cur.getParent();
				p.getPlayableChildren(false).main().onSuccess(list -> {
					if ((idx >= 0) && (idx < list.size())) cb.playItem(list.get(idx), 0);
				});
			}
			case "navsize" -> {
				float size = a.getNavBarSize() + 0.15f * number(uri.getQueryParameter("d"), 0);
				size = Math.max(1f, Math.min(2.2f, size));
				a.getPrefs().applyFloatPref((AUTO && a.isCarActivity()) ?
						MainActivityPrefs.NAV_BAR_SIZE_AA : MainActivityPrefs.NAV_BAR_SIZE, size);
			}
			case "nav" -> {
				String q = uri.getQueryParameter("q");
				if (q == null) return;
				Intent i = new Intent(Intent.ACTION_VIEW,
						Uri.parse("google.navigation:q=" + Uri.encode(q)));
				i.setPackage("com.google.android.apps.maps");
				i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				view.getContext().getApplicationContext().startActivity(i);
			}
			default -> Log.d("Unknown command: ", uri);
		}
	}

	private static void sendList(WebView view, MainActivityDelegate a, String kind, boolean reload) {
		if (kind == null) return;
		if (kind.equals("tv")) {
			a.getLib().getItem("TV").main().onSuccess(root -> {
				if (root instanceof BrowsableItem tv) collect(view, tv, kind, reload);
				else sendItems(view, kind, Collections.emptyList());
			}).onFailure(err -> sendItems(view, kind, Collections.emptyList()));
		} else {
			collect(view, a.getLib().getFolders(), kind, reload);
		}
	}

	private static void collect(WebView view, BrowsableItem root, String kind, boolean reload) {
		(reload ? root.refresh() : Completed.completedVoid())
				.then(v -> root.getPlayableChildren(true, false))
				.main()
				.onSuccess(all -> {
					List<PlayableItem> list = new ArrayList<>(all.size());
					for (PlayableItem i : all) {
						if (kind.equals("tv") || (i.isVideo() == kind.equals("video"))) list.add(i);
						if (list.size() == LIST_SIZE) break;
					}
					lists.put(kind, list);
					sendItems(view, kind, list);
				})
				.onFailure(err -> {
					Log.e(err, "Failed to list: ", kind);
					sendItems(view, kind, Collections.emptyList());
				});
	}

	private static void sendItems(WebView view, String kind, List<PlayableItem> list) {
		try {
			JSONArray items = new JSONArray();

			for (int i = 0; i < list.size(); i++) {
				PlayableItem p = list.get(i);
				JSONObject o = new JSONObject().put("i", i).put("t", p.getName())
						.put("f", p.getParent().getName());
				if (p instanceof M3uTrackItem t) o.put("l", t.getLogo());
				items.put(o);
			}

			view.evaluateJavascript("window.vedatList&&vedatList(" + JSONObject.quote(kind) + "," +
					items + ")", null);
		} catch (JSONException ex) {
			Log.e(ex);
		}
	}

	private static void sendState(WebView view, MainActivityDelegate a) {
		PlayableItem cur = a.getCurrentPlayable();

		if (cur == null) {
			send(view, a, null, false, null);
			return;
		}

		boolean playing = a.getMediaSessionCallback().isPlaying();
		cur.getParent().getPlayableChildren(false).main()
				.onSuccess(list -> send(view, a, cur, playing, list))
				.onFailure(err -> send(view, a, cur, playing, null));
	}

	private static void send(WebView view, MainActivityDelegate a, PlayableItem cur, boolean playing,
													 List<PlayableItem> list) {
		try {
			JSONObject o = new JSONObject();
			JSONArray queue = new JSONArray();
			o.put("nav", Math.round(a.getNavBarSize() * 100));
			o.put("playing", playing);

			if (cur != null) {
				o.put("title", cur.getName());
				o.put("folder", cur.getParent().getName());

				if (list != null) {
					int idx = 0;
					while ((idx < list.size()) && !list.get(idx).getId().equals(cur.getId())) idx++;

					for (int i = idx + 1; (i < list.size()) && (queue.length() < QUEUE_SIZE); i++) {
						queue.put(new JSONObject().put("i", i).put("t", list.get(i).getName()));
					}
				}
			}

			o.put("queue", queue);
			view.evaluateJavascript("window.vedatState&&vedatState(" + o + ")", null);
		} catch (JSONException ex) {
			Log.e(ex);
		}
	}

	private static int number(String s, int def) {
		if (s == null) return def;
		try {
			return Integer.parseInt(s);
		} catch (NumberFormatException ex) {
			return def;
		}
	}
}
