package me.aap.fermata.addon.web;

import static me.aap.fermata.BuildConfig.AUTO;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Process;
import android.os.SystemClock;
import android.provider.Settings;
import android.support.v4.media.session.PlaybackStateCompat;
import android.util.Base64;
import android.webkit.WebView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import me.aap.fermata.ui.view.VedatOffline;
import me.aap.fermata.media.lib.M3uTrackItem;
import me.aap.fermata.media.lib.MediaLib.BrowsableItem;
import me.aap.fermata.media.engine.MediaEngine;
import me.aap.fermata.media.lib.MediaLib.PlayableItem;
import me.aap.fermata.media.pref.BrowsableItemPrefs;
import me.aap.fermata.media.pref.MediaLibPrefs;
import me.aap.fermata.media.service.MediaSessionCallback;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.activity.MainActivityPrefs;
import me.aap.fermata.ui.fragment.NavBarMediator;
import me.aap.fermata.ui.view.BodyLayout;
import me.aap.fermata.ui.view.VedatTheme;
import me.aap.utils.async.Completed;
import me.aap.utils.log.Log;
import me.aap.utils.ui.view.NavBarView;

/**
 * Commands of the Vedat home screen (vedat:// links). Only the home page may use them.
 */
class VedatBridge {
	private static final int QUEUE_SIZE = 3;
	private static final ExecutorService INFO = Executors.newSingleThreadExecutor();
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
			case "youtube" -> a.showFragment(me.aap.fermata.R.id.youtube_fragment);
			case "media" -> a.showFragment(me.aap.fermata.R.id.folders_fragment);
			case "list" -> sendList(view, a, uri.getQueryParameter("k"),
					uri.getQueryParameter("r") != null);
			case "open" -> {
				List<PlayableItem> l = lists.get(uri.getQueryParameter("k"));
				int idx = number(uri.getQueryParameter("i"), -1);
				if ((l != null) && (idx >= 0) && (idx < l.size())) {
					PlayableItem item = l.get(idx);
					if (item.isVideo()) {
						// the radio of our page must not be heard behind the video
						view.evaluateJavascript("window.vedatPause && vedatPause()", null);
						a.getBody().setMode(BodyLayout.Mode.VIDEO);
						a.getBody().playItem(item);
						// the picture size is often known only after a moment
						for (int delay : new int[]{700, 2000, 5000}) {
							view.postDelayed(() -> {
								MediaEngine eng = cb.getEngine();
								if ((eng != null) && a.getBody().isVideoMode())
									a.getBody().getVideoView().setSurfaceSize(eng);
							}, delay);
						}
					} else {
						cb.playItem(item, 0);
					}
				}
			}
			case "state" -> {
				// Our page has its own player. When the page is not on screen (the app goes to the background,
				// a video covers it) nothing changes here: the panel would show up beside our player on return.
				if (view.isShown() && !a.getBody().isVideoMode()) a.getControlPanel().setSuppressed(true);
				sendState(view, a);
			}
			case "page" -> {
				String p = uri.getQueryParameter("p");
				if (view.isShown() && (p != null)) NavBarMediator.highlight(a, p);
			}
			case "addfolder" -> addFolder(view, a);
			case "bars" -> {
				if (view.isShown() && !a.getBody().isVideoMode()) a.setBarsHidden("1".equals(uri.getQueryParameter("h")));
			}
			case "drive" -> VedatDrive.run(view, a, "1".equals(uri.getQueryParameter("on")) && view.isShown());
			case "net" -> VedatDrive.request(view, uri);
			case "say" -> VedatVoice.say(view, cb, uri.getQueryParameter("t"),
					number(uri.getQueryParameter("v"), 100));
			case "hush" -> VedatVoice.hush();
			case "off" -> VedatOffline.handle(view.getContext(), uri, js -> {
				// only our own page may receive the list
				String url = view.getUrl();
				if ((url != null) && url.startsWith(WebBrowserAddon.HOME_URL)) view.evaluateJavascript(js, null);
			});
			case "map" -> VedatDrive.map(view, uri);
			case "cam" -> VedatDrive.camera(view, uri);
			case "seek" -> cb.onSeekTo(number(uri.getQueryParameter("p"), 0));
			case "info" -> sendInfo(view, uri.getQueryParameter("k"), uri.getQueryParameter("i"));
			case "play" -> {
				if (cb.isPlaying()) cb.onPause();
				else cb.onPlay();
			}
			case "shuffle" -> {
				PlayableItem cur = a.getCurrentPlayable();
				if (cur == null) return;
				cb.onSetShuffleMode(cur.getParent().getPrefs().getShufflePref() ?
						PlaybackStateCompat.SHUFFLE_MODE_NONE : PlaybackStateCompat.SHUFFLE_MODE_ALL);
			}
			case "repeat" -> {
				PlayableItem cur = a.getCurrentPlayable();
				if (cur == null) return;
				// off, then the whole list, then only this song
				int mode = repeatMode(cur);
				cb.onSetRepeatMode((mode == 0) ? PlaybackStateCompat.REPEAT_MODE_ALL :
						(mode == 2) ? PlaybackStateCompat.REPEAT_MODE_ONE :
								PlaybackStateCompat.REPEAT_MODE_NONE);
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
			case "autostart" -> setAutoStart(view, a, "1".equals(uri.getQueryParameter("on")));
			case "navsize" -> {
				// phone and car keep their own bottom menu size
				var pref = (AUTO && "car".equals(uri.getQueryParameter("s"))) ?
						MainActivityPrefs.NAV_BAR_SIZE_AA : MainActivityPrefs.NAV_BAR_SIZE;
				float size = a.getPrefs().getFloatPref(pref) + 0.15f * number(uri.getQueryParameter("d"), 0);
				a.getPrefs().applyFloatPref(pref, Math.max(1f, Math.min(2.2f, size)));
			}
			case "navpos" -> {
				var pref = (AUTO && "car".equals(uri.getQueryParameter("s"))) ?
						MainActivityPrefs.NAV_BAR_POS_AA : MainActivityPrefs.NAV_BAR_POS;
				a.getPrefs().applyIntPref(pref, "bottom".equals(uri.getQueryParameter("p")) ?
						NavBarView.POSITION_BOTTOM : NavBarView.POSITION_LEFT);
			}
			case "color" -> {
				String c = uri.getQueryParameter("c");
				if ((c == null) || !c.matches("[0-9a-fA-F]{6}")) return;
				a.getPrefs().applyIntPref(MainActivityPrefs.VEDAT_ACCENT,
						0xFF000000 | Integer.parseInt(c, 16));
				a.getPrefs().applyIntPref(MainActivityPrefs.VEDAT_TINT,
						Math.max(0, Math.min(30, number(uri.getQueryParameter("t"), 0))));
				VedatTheme.apply(a);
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

	// The car is noticed by its Bluetooth connection, which needs a permission given on the phone
	private static void setAutoStart(WebView view, MainActivityDelegate a, boolean on) {
		a.getLib().getPrefs().applyBooleanPref(MediaLibPrefs.VEDAT_AUTO_START, on);
		if (!on || !AUTO || (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) ||
				(view.getContext().checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
						PackageManager.PERMISSION_GRANTED)) return;
		if (a.isCarActivityNotMirror()) {
			Toast.makeText(view.getContext(),
					"Telefonda Vedat için Yakındaki cihazlar iznini verin", Toast.LENGTH_LONG).show();
		} else {
			a.getAppActivity().checkPermissions(Manifest.permission.BLUETOOTH_CONNECT);
		}
	}

	// Android's own folder chooser, then the music list is read again
	private static void addFolder(WebView view, MainActivityDelegate a) {
		if (a.isCarActivityNotMirror()) {
			Toast.makeText(view.getContext(), "Klasörü telefondan ekleyin", Toast.LENGTH_LONG).show();
			return;
		}
		a.startActivityForResult(() -> new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)).onSuccess(data -> {
			Uri uri = (data == null) ? null : data.getData();
			if (uri == null) return;
			view.getContext().getContentResolver()
					.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
			a.getLib().getFolders().addItem(uri).main()
					.thenRun(() -> sendList(view, a, "music", true));
		});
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
			send(view, a, null, false, null, 0, 0);
			return;
		}

		boolean playing = a.getMediaSessionCallback().isPlaying();
		MediaEngine eng = a.getMediaSessionCallback().getEngine();

		cur.getParent().getPlayableChildren(false).main().onSuccess(list -> {
			if (eng == null) {
				send(view, a, cur, playing, list, 0, 0);
				return;
			}
			eng.getDuration().main()
					.onSuccess(dur -> eng.getPosition().main()
							.onSuccess(pos -> send(view, a, cur, playing, list, pos, dur))
							.onFailure(err -> send(view, a, cur, playing, list, 0, dur)))
					.onFailure(err -> send(view, a, cur, playing, list, 0, 0));
		}).onFailure(err -> send(view, a, cur, playing, null, 0, 0));
	}

	private static void sendInfo(WebView view, String kind, String ids) {
		List<PlayableItem> list = lists.get(kind);
		if ((list == null) || (ids == null)) return;
		Context ctx = view.getContext().getApplicationContext();
		boolean video = "video".equals(kind);

		for (String s : ids.split(",")) {
			int idx = number(s, -1);
			if ((idx < 0) || (idx >= list.size())) continue;
			Uri file = list.get(idx).getResource().getRid().toAndroidUri();
			INFO.execute(() -> {
				JSONObject o = readInfo(ctx, file, video);
				if (o == null) return;
				view.post(() -> view.evaluateJavascript("window.vedatInfo&&vedatInfo(" +
						JSONObject.quote(kind) + "," + idx + "," + o + ")", null));
			});
		}
	}

	// Title, artist, length and a small cover picture, read from the file itself
	private static JSONObject readInfo(Context ctx, Uri file, boolean video) {
		MediaMetadataRetriever r = new MediaMetadataRetriever();

		try {
			r.setDataSource(ctx, file);
			JSONObject o = new JSONObject();
			o.put("a", r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST));
			o.put("d", number(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION), 0));
			Bitmap bm;

			if (video) {
				bm = r.getFrameAtTime();
			} else {
				byte[] pic = r.getEmbeddedPicture();
				bm = (pic == null) ? null : BitmapFactory.decodeByteArray(pic, 0, pic.length);
			}

			if (bm != null) {
				int min = Math.min(bm.getWidth(), bm.getHeight());
				Bitmap square = Bitmap.createBitmap(bm, (bm.getWidth() - min) / 2,
						(bm.getHeight() - min) / 2, min, min);
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				Bitmap.createScaledBitmap(square, 144, 144, true)
						.compress(Bitmap.CompressFormat.JPEG, 75, out);
				o.put("p", "data:image/jpeg;base64," +
						Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP));
			}

			return o;
		} catch (Exception ex) {
			Log.d(ex, "No information for ", file);
			return null;
		} finally {
			try {
				r.release();
			} catch (Exception ignore) {
			}
		}
	}

	private static void send(WebView view, MainActivityDelegate a, PlayableItem cur, boolean playing,
													 List<PlayableItem> list, long pos, long dur) {
		try {
			JSONObject o = new JSONObject();
			JSONArray queue = new JSONArray();
			o.put("car", a.isCarActivity())
					.put("posPhone", a.getPrefs().getIntPref(MainActivityPrefs.NAV_BAR_POS) == NavBarView.POSITION_BOTTOM ? "bottom" : "left")
					.put("posCar", AUTO && (a.getPrefs().getIntPref(MainActivityPrefs.NAV_BAR_POS_AA) == NavBarView.POSITION_BOTTOM) ? "bottom" : "left")
					.put("navPhone", Math.round(100 * a.getPrefs().getFloatPref(MainActivityPrefs.NAV_BAR_SIZE)))
					.put("navCar", AUTO ? Math.round(100 * a.getPrefs().getFloatPref(MainActivityPrefs.NAV_BAR_SIZE_AA)) : 0)
					.put("nav", Math.round(a.getNavBarSize() * 100));
			o.put("playing", playing);
			// when the app was started, for the start time shown in the settings
			o.put("born", System.currentTimeMillis() - SystemClock.elapsedRealtime() +
					Process.getStartElapsedRealtime());
			o.put("autostart", a.getLib().getPrefs().getBooleanPref(MediaLibPrefs.VEDAT_AUTO_START));
			Context ctx = view.getContext();
			ConnectivityManager cm = ctx.getSystemService(ConnectivityManager.class);
			NetworkCapabilities nc = (cm == null) ? null : cm.getNetworkCapabilities(cm.getActiveNetwork());
			o.put("wifi", (nc != null) && nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
			o.put("bt", Settings.Global.getInt(ctx.getContentResolver(), "bluetooth_on", 0) != 0);
			o.put("pos", pos);
			o.put("dur", dur);

			if (cur != null) {
				o.put("title", cur.getName());
				o.put("shuffle", cur.getParent().getPrefs().getShufflePref());
				o.put("repeat", repeatMode(cur));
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

	// 0 off, 1 this song, 2 the whole list
	private static int repeatMode(PlayableItem cur) {
		BrowsableItemPrefs p = cur.getParent().getPrefs();
		if (p.getRepeatPref()) return 2;
		return cur.getId().equals(p.getRepeatItemPref()) ? 1 : 0;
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
