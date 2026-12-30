package me.aap.fermata.ui.view;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.maplibre.android.MapLibre;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.offline.OfflineManager;
import org.maplibre.android.offline.OfflineRegion;
import org.maplibre.android.offline.OfflineRegionError;
import org.maplibre.android.offline.OfflineRegionStatus;
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import me.aap.utils.log.Log;

/**
 * "Çevrimdışı Haritalarım": areas of the OpenFreeMap dark map saved on the device with MapLibre's
 * own offline download.
 * <p>
 * OpenFreeMap's terms (openfreemap.org/tos) allow this for downloads that the user starts, each at
 * most 3000 tiles and 50 MB: one area is downloaded per tap, one at a time, and stopped at a limit.
 * <p>
 * OpenFreeMap publishes new tiles under new addresses. Each area therefore keeps the style and the
 * tile list it was downloaded with, and that saved style draws it while there is no internet.
 */
public final class VedatOffline {
	private static final String STYLE = "https://tiles.openfreemap.org/styles/dark";
	private static final long MAX_TILES = 3000;
	private static final long MAX_BYTES = 50L * 1024 * 1024;
	private static final double MIN_ZOOM = 5;
	private static final double MAX_ZOOM = 14;
	private static final String INDEX = "index.json";
	private static final ExecutorService NET = Executors.newSingleThreadExecutor();
	private static final Handler MAIN = new Handler(Looper.getMainLooper());
	private static Consumer<String> page;
	/** The download in progress: only one at a time. */
	private static OfflineRegion active;
	private static String activeId;
	private static boolean preparing;

	private VedatOffline() {
	}

	private interface Regions {
		void found(List<OfflineRegion> list);
	}

	/** A request of the "Çevrimdışı Haritalarım" page. */
	public static void handle(Context context, Uri uri, Consumer<String> events) {
		Context ctx = context.getApplicationContext();
		page = events;
		String what = uri.getQueryParameter("do");
		String id = uri.getQueryParameter("id");
		if (what == null) return;

		try {
			MapLibre.getInstance(ctx);

			switch (what) {
				case "list" -> list(ctx);
				case "start", "update" ->
						start(ctx, id, uri.getQueryParameter("name"), uri.getQueryParameter("b"),
								"update".equals(what));
				case "pause" -> pause(ctx);
				case "resume" -> resume(ctx, id);
				case "delete" -> delete(ctx, id);
				default -> {}
			}
		} catch (Throwable ex) {
			Log.e(ex, "Offline map failed: ", what);
			preparing = false;
			error("Çevrimdışı harita bu cihazda kullanılamadı");
		}
	}

	private static void send(String function, String argument) {
		if (page != null) page.accept("window." + function + "&&" + function + "(" + argument + ")");
	}

	private static void error(String message) {
		send("vedatOfflineError", JSONObject.quote(message));
	}

	private static void regions(Context ctx, Regions then) {
		OfflineManager.getInstance(ctx).listOfflineRegions(new OfflineManager.ListOfflineRegionsCallback() {
			@Override
			public void onList(OfflineRegion[] found) {
				List<OfflineRegion> list = new ArrayList<>();
				if (found != null) {
					for (OfflineRegion r : found) {
						if (!meta(r).optString("id").isEmpty()) list.add(r);
					}
				}
				then.found(list);
			}

			@Override
			public void onError(@NonNull String message) {
				Log.e("Offline regions: ", message);
				error("İndirilen haritalar okunamadı");
			}
		});
	}

	private static JSONObject meta(OfflineRegion r) {
		try {
			return new JSONObject(new String(r.getMetadata(), StandardCharsets.UTF_8));
		} catch (JSONException ex) {
			return new JSONObject();
		}
	}

	private static void list(Context ctx) {
		regions(ctx, found -> {
			JSONArray out = new JSONArray();
			int[] left = {found.size()};
			if (found.isEmpty()) sendList(ctx, out);

			for (OfflineRegion r : found) {
				r.getStatus(new OfflineRegion.OfflineRegionStatusCallback() {
					@Override
					public void onStatus(OfflineRegionStatus s) {
						if (s != null) out.put(describe(r, s));
						if (--left[0] == 0) sendList(ctx, out);
					}

					@Override
					public void onError(String message) {
						if (--left[0] == 0) sendList(ctx, out);
					}
				});
			}
		});
	}

	private static JSONObject describe(OfflineRegion r, OfflineRegionStatus s) {
		JSONObject m = meta(r);
		JSONObject o = new JSONObject();
		try {
			long required = s.getRequiredResourceCount();
			long percent = (required > 0) ? Math.min(100, s.getCompletedResourceCount() * 100 / required) : 0;
			// the total is not known before the lists of the map have arrived
			if (!s.isRequiredResourceCountPrecise()) percent = Math.min(percent, 5);
			o.put("id", m.optString("id")).put("name", m.optString("name")).put("at", m.optLong("at"))
					.put("done", s.isComplete()).put("percent", s.isComplete() ? 100 : percent)
					.put("bytes", s.getCompletedResourceSize()).put("tiles", s.getCompletedTileCount())
					.put("running", (active != null) && (active.getId() == r.getId()));
		} catch (JSONException ex) {
			Log.e(ex);
		}
		return o;
	}

	private static void sendList(Context ctx, JSONArray regions) {
		try {
			StatFs fs = new StatFs(ctx.getFilesDir().getPath());
			send("vedatOffline", new JSONObject().put("regions", regions).put("free", fs.getAvailableBytes())
					.put("online", isOnline(ctx)).put("busy", preparing || (active != null)).toString());
		} catch (JSONException | RuntimeException ex) {
			Log.e(ex);
		}
	}

	private static void start(Context ctx, String id, String name, String rect, boolean update) {
		double[] b = bounds(rect);
		if ((id == null) || (name == null) || (b == null)) return;

		if (preparing || (active != null)) {
			error("Önce süren indirmeyi bitirin veya duraklatın");
			return;
		}
		if (!isOnline(ctx)) {
			error("İndirmek için internet gerekli");
			return;
		}

		regions(ctx, found -> {
			if (!update) {
				for (OfflineRegion r : found) {
					// the same area again: go on with it instead of a second copy
					if (id.equals(meta(r).optString("id"))) {
						resume(ctx, id);
						return;
					}
				}
			}
			prepare(ctx, id, name, b);
		});
	}

	/** Fetches the style and its tile lists, which the saved area is tied to. */
	private static void prepare(Context ctx, String id, String name, double[] b) {
		preparing = true;
		list(ctx);
		NET.execute(() -> {
			try {
				String ua = userAgent(ctx);
				String style = get(STYLE, ua);
				JSONObject pinned = new JSONObject(style);
				JSONObject sources = pinned.getJSONObject("sources");
				JSONArray lists = new JSONArray();

				for (java.util.Iterator<String> i = sources.keys(); i.hasNext(); ) {
					JSONObject source = sources.getJSONObject(i.next());
					String url = source.optString("url");
					// only the provider's own lists change their tile addresses
					if (!url.startsWith("https://tiles.openfreemap.org/")) continue;
					String text = get(url, ua);
					JSONObject tiles = new JSONObject(text);
					lists.put(new JSONObject().put("url", url).put("body", text));
					source.remove("url");
					for (String k : new String[]{"tiles", "minzoom", "maxzoom", "bounds", "attribution"}) {
						if (tiles.has(k)) source.put(k, tiles.get(k));
					}
				}

				JSONObject saved = new JSONObject().put("style", style).put("lists", lists);
				MAIN.post(() -> create(ctx, id, name, b, saved.toString(), pinned.toString()));
			} catch (IOException | JSONException | RuntimeException ex) {
				Log.e(ex, "Failed to prepare the offline map");
				MAIN.post(() -> {
					preparing = false;
					error("Harita sunucusuna ulaşılamadı, sonra yeniden deneyin");
					list(ctx);
				});
			}
		});
	}

	private static void create(Context ctx, String id, String name, double[] b, String saved,
														 String pinned) {
		try {
			String key = "a" + System.currentTimeMillis();
			write(new File(dir(ctx), key + ".saved"), saved);
			write(new File(dir(ctx), key + ".style"), pinned);
			// the download must take these very lists, not ones remembered from an earlier day
			remember(ctx, saved);
			LatLngBounds area = new LatLngBounds.Builder().include(new LatLng(b[3], b[2]))
					.include(new LatLng(b[1], b[0])).build();
			OfflineTilePyramidRegionDefinition def = new OfflineTilePyramidRegionDefinition(STYLE, area,
					MIN_ZOOM, MAX_ZOOM, ctx.getResources().getDisplayMetrics().density);
			JSONObject m = new JSONObject().put("id", id).put("name", name).put("key", key)
					.put("at", System.currentTimeMillis())
					.put("b", new JSONArray().put(b[0]).put(b[1]).put(b[2]).put(b[3]));
			OfflineManager.getInstance(ctx).createOfflineRegion(def,
					m.toString().getBytes(StandardCharsets.UTF_8),
					new OfflineManager.CreateOfflineRegionCallback() {
						@Override
						public void onCreate(@NonNull OfflineRegion r) {
							preparing = false;
							run(ctx, r);
						}

						@Override
						public void onError(@NonNull String message) {
							preparing = false;
							Log.e("Offline region: ", message);
							error("İndirme başlatılamadı");
							list(ctx);
						}
					});
		} catch (IOException | JSONException | RuntimeException ex) {
			Log.e(ex, "Failed to create the offline region");
			preparing = false;
			error("İndirme başlatılamadı · depolama alanını kontrol edin");
		}
	}

	/** Puts the saved style and tile lists into MapLibre's cache, where the download reads them. */
	private static void remember(Context ctx, String saved) throws JSONException {
		JSONObject o = new JSONObject(saved);
		long now = System.currentTimeMillis() / 1000;
		OfflineManager m = OfflineManager.getInstance(ctx);
		m.putResourceWithUrl(STYLE, o.getString("style").getBytes(StandardCharsets.UTF_8), now, now + 3600,
				null, false);
		JSONArray lists = o.getJSONArray("lists");

		for (int i = 0; i < lists.length(); i++) {
			JSONObject l = lists.getJSONObject(i);
			m.putResourceWithUrl(l.getString("url"), l.getString("body").getBytes(StandardCharsets.UTF_8),
					now, now + 3600, null, false);
		}
	}

	private static void run(Context ctx, OfflineRegion r) {
		String id = meta(r).optString("id");
		active = r;
		activeId = id;
		long[] shown = {0};
		r.setObserver(new OfflineRegion.OfflineRegionObserver() {
			@Override
			public void onStatusChanged(@NonNull OfflineRegionStatus s) {
				if (active != r) return;

				if (s.isComplete()) {
					stop();
					finished(ctx, r);
				} else if ((s.getCompletedTileCount() >= MAX_TILES) ||
						(s.getCompletedResourceSize() >= MAX_BYTES)) {
					// more than the provider allows for one download
					stop();
					send("vedatOfflineLimit", JSONObject.quote(id));
					remove(ctx, r);
				} else if (System.currentTimeMillis() - shown[0] > 700) {
					shown[0] = System.currentTimeMillis();
					send("vedatOfflineProgress", describe(r, s).toString());
				}
			}

			@Override
			public void onError(@NonNull OfflineRegionError e) {
				// MapLibre tries again by itself, the finished part stays
				Log.e("Offline download: ", e.getReason(), " ", e.getMessage());
				if (!isOnline(ctx)) error("İnternet kesildi · bağlantı gelince indirme sürer");
			}

			@Override
			public void mapboxTileCountLimitExceeded(long limit) {
				stop();
				error("Döşeme sınırı aşıldı");
				list(ctx);
			}
		});
		r.setDownloadState(OfflineRegion.STATE_ACTIVE);
		list(ctx);
	}

	private static void stop() {
		OfflineRegion r = active;
		active = null;
		activeId = null;
		if (r != null) r.setDownloadState(OfflineRegion.STATE_INACTIVE);
	}

	/** The area is complete: it may draw the map now, and replaces an older copy of itself. */
	private static void finished(Context ctx, OfflineRegion done) {
		String id = meta(done).optString("id");
		regions(ctx, found -> {
			for (OfflineRegion r : found) {
				if ((r.getId() != done.getId()) && id.equals(meta(r).optString("id"))) remove(ctx, r);
			}

			JSONObject m = meta(done);
			try {
				JSONArray index = without(index(ctx), id);
				index.put(new JSONObject().put("id", id).put("key", m.getString("key")).put("b",
						m.getJSONArray("b")));
				write(new File(dir(ctx), INDEX), index.toString());
			} catch (IOException | JSONException ex) {
				Log.e(ex, "Failed to save the offline map");
				error("Harita kaydedilemedi · depolama alanını kontrol edin");
			}
			list(ctx);
		});
	}

	private static void pause(Context ctx) {
		stop();
		list(ctx);
	}

	private static void resume(Context ctx, String id) {
		if ((active != null) && !activeId.equals(id)) {
			error("Önce süren indirmeyi bitirin veya duraklatın");
			return;
		}
		if ((active != null) || preparing) return;

		regions(ctx, found -> {
			OfflineRegion newest = null;

			for (OfflineRegion r : found) {
				if (!id.equals(meta(r).optString("id"))) continue;
				if ((newest == null) || (meta(r).optLong("at") > meta(newest).optLong("at"))) newest = r;
			}

			if (newest == null) return;
			try {
				remember(ctx, read(new File(dir(ctx), meta(newest).getString("key") + ".saved").getPath()));
			} catch (JSONException | RuntimeException ex) {
				Log.e(ex, "No saved lists for the offline map");
			}
			run(ctx, newest);
		});
	}

	private static void delete(Context ctx, String id) {
		if (id == null) return;
		if (id.equals(activeId)) stop();

		try {
			write(new File(dir(ctx), INDEX), without(index(ctx), id).toString());
		} catch (IOException ex) {
			Log.e(ex);
		}

		regions(ctx, found -> {
			boolean any = false;

			for (OfflineRegion r : found) {
				if (!id.equals(meta(r).optString("id"))) continue;
				any = true;
				remove(ctx, r);
			}

			if (!any) list(ctx);
		});
	}

	private static void remove(Context ctx, OfflineRegion r) {
		String key = meta(r).optString("key");
		r.delete(new OfflineRegion.OfflineRegionDeleteCallback() {
			@Override
			public void onDelete() {
				if (!key.isEmpty()) {
					//noinspection ResultOfMethodCallIgnored
					new File(dir(ctx), key + ".saved").delete();
					//noinspection ResultOfMethodCallIgnored
					new File(dir(ctx), key + ".style").delete();
				}
				list(ctx);
			}

			@Override
			public void onError(@NonNull String message) {
				Log.e("Offline delete: ", message);
				error("Silinemedi");
			}
		});
	}

	// --- what the map asks ---

	static boolean isOnline(Context ctx) {
		ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
		if (cm == null) return true;
		Network n = cm.getActiveNetwork();
		NetworkCapabilities c = (n == null) ? null : cm.getNetworkCapabilities(n);
		return (c != null) && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
				c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
	}

	static boolean covers(Context ctx, double lat, double lon) {
		return areaAt(index(ctx.getApplicationContext()), lat, lon) != null;
	}

	/**
	 * The saved style to draw with without internet: of the area around the position, else of the
	 * last downloaded one; null if nothing is downloaded.
	 */
	static String styleAt(Context ctx, double lat, double lon) {
		Context app = ctx.getApplicationContext();
		JSONArray index = index(app);
		JSONObject a = areaAt(index, lat, lon);
		if (a == null) a = index.optJSONObject(index.length() - 1);
		if (a == null) return null;
		File f = new File(dir(app), a.optString("key") + ".style");
		return f.isFile() ? f.getPath() : null;
	}

	private static JSONObject areaAt(JSONArray index, double lat, double lon) {
		for (int i = index.length() - 1; i >= 0; i--) {
			JSONObject a = index.optJSONObject(i);
			JSONArray b = (a == null) ? null : a.optJSONArray("b");
			if ((b != null) && (lon >= b.optDouble(0)) && (lat >= b.optDouble(1)) &&
					(lon <= b.optDouble(2)) && (lat <= b.optDouble(3))) return a;
		}
		return null;
	}

	// --- files ---

	private static File dir(Context ctx) {
		File d = new File(ctx.getFilesDir(), "vedat-offline");
		//noinspection ResultOfMethodCallIgnored
		d.mkdirs();
		return d;
	}

	private static JSONArray index(Context ctx) {
		String text = read(new File(dir(ctx), INDEX).getPath());
		try {
			return (text == null) ? new JSONArray() : new JSONArray(text);
		} catch (JSONException ex) {
			return new JSONArray();
		}
	}

	private static JSONArray without(JSONArray index, String id) {
		JSONArray out = new JSONArray();
		for (int i = 0; i < index.length(); i++) {
			JSONObject a = index.optJSONObject(i);
			if ((a != null) && !id.equals(a.optString("id"))) out.put(a);
		}
		return out;
	}

	static String read(String path) {
		File f = new File(path);
		if (!f.isFile()) return null;
		try (InputStream in = new FileInputStream(f)) {
			return new String(readAll(in), StandardCharsets.UTF_8);
		} catch (IOException ex) {
			Log.e(ex);
			return null;
		}
	}

	private static byte[] readAll(InputStream in) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buf = new byte[8192];
		for (int n = in.read(buf); n >= 0; n = in.read(buf)) {
			out.write(buf, 0, n);
			if (out.size() > 4 * 1024 * 1024) throw new IOException("Too large");
		}
		return out.toByteArray();
	}

	// written aside first: a half written file must never replace a good one
	private static void write(File file, String text) throws IOException {
		File tmp = new File(file.getPath() + ".tmp");
		try (FileOutputStream out = new FileOutputStream(tmp)) {
			out.write(text.getBytes(StandardCharsets.UTF_8));
		}
		if (!tmp.renameTo(file)) throw new IOException("Failed to save " + file);
	}

	// --- network ---

	private static String userAgent(Context ctx) {
		try {
			PackageInfo p = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
			return ctx.getPackageName() + '/' + p.versionName;
		} catch (Exception ex) {
			return ctx.getPackageName();
		}
	}

	private static String get(String url, String userAgent) throws IOException {
		if (!url.startsWith("https://tiles.openfreemap.org/")) throw new IOException("Unexpected: " + url);
		HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
		c.setConnectTimeout(15000);
		c.setReadTimeout(20000);
		c.setRequestProperty("User-Agent", userAgent);
		try (InputStream in = c.getInputStream()) {
			return new String(readAll(in), StandardCharsets.UTF_8);
		} finally {
			c.disconnect();
		}
	}

	private static double[] bounds(String rect) {
		String[] v = (rect == null) ? null : rect.split(",");
		if ((v == null) || (v.length != 4)) return null;
		try {
			double[] b = new double[4];
			for (int i = 0; i < 4; i++) b[i] = Double.parseDouble(v[i]);
			boolean ok = (b[0] < b[2]) && (b[1] < b[3]) && (b[0] >= -180) && (b[2] <= 180) &&
					(b[1] >= -85) && (b[3] <= 85);
			return ok ? b : null;
		} catch (NumberFormatException ex) {
			return null;
		}
	}
}
