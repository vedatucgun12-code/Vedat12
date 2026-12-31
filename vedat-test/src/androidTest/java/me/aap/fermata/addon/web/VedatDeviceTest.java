package me.aap.fermata.addon.web;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.RectF;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.util.Base64;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.maplibre.android.MapLibre;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.Style;
import org.maplibre.android.offline.OfflineManager;
import org.maplibre.android.offline.OfflineRegion;
import org.maplibre.android.offline.OfflineRegionStatus;
import org.maplibre.android.style.layers.Layer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.SymbolLayer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs on an Android emulator against the real MapLibre, the real OpenFreeMap server and the real
 * WebView. phase1 has internet, phase2 runs in a new process with all networks off.
 */
@RunWith(AndroidJUnit4.class)
public class VedatDeviceTest {
	private static final double TOWN_LAT = 37.9293;
	private static final double TOWN_LON = 41.9420;
	private final Instrumentation in = InstrumentationRegistry.getInstrumentation();
	private final Context ctx = in.getTargetContext();
	private final List<String> failed = new ArrayList<>();
	private HarnessActivity activity;
	private volatile double lat;
	private volatile double lon;
	private volatile boolean gps;

	private static void log(String s) {
		Log.i("VEDATTEST", s);
	}

	private void check(String name, boolean ok, Object detail) {
		log((ok ? "GECTI " : "KALDI ") + name + " | " + detail);
		if (!ok) failed.add(name);
	}

	// --- phase 1: internet ---

	@Test
	public void phase1() throws Exception {
		start();
		check("internet var", online(), "");
		String districts = js("(function(){var n=0,max=0,split=0,bad=0,q=function(){return " +
				"document.querySelectorAll('#offpick .offgrid button')};for(var i=0;i<81;i++){q()[i].click();" +
				"var m=q().length;for(var j=0;j<m;j++){q()[j].click();var t=[].slice.call(document.querySelectorAll(" +
				"'#offchosen .offbox small')).map(function(e){var r=/([0-9]+) döşeme/.exec(e.textContent);return r?+r[1]:0})" +
				".filter(Boolean);n++;if(!t.length)bad++;if(t.length>1)split++;max=Math.max(max,Math.max.apply(null,t));" +
				"q()[j].click()}document.querySelector('#offpick > button').click()}return n+' '+max+' '+split+' '+bad})()",
				"#offline");
		String[] d = districts.replace("\"", "").split(" ");
		check("parcalama: 973 ilcenin her parcasi en fazla 2000 doseme (tahmin)",
				d.length == 4 && d[0].equals("973") && Integer.parseInt(d[1]) <= 2000 && d[3].equals("0"),
				"ilce, en buyuk parca, bolunen ilce, bos = " + districts);

		// the stop at the limit, with the limit made very small for this once
		setLimit(20);
		pick("Eruh");
		wait(90, () -> text("#offmsg").contains("sınırını"));
		sleep(3000);
		check("sinir asilinca indirme durur ve yarim bolge silinir (sinir testte 20 doseme)",
				text("#offmsg").contains("sınırını") && regions().isEmpty(),
				text("#offmsg") + " bolge=" + regions().size());
		setLimit(3000);
		js("(function(){var b=[].slice.call(document.querySelectorAll('#offchosen button')).filter(function(b){" +
				"return b.textContent==='Seçimi temizle'})[0];if(b)b.click();var i=document.querySelector('#offpick > button');" +
				"if(i)i.click()})()", null);

		// a real district, the way the user does it
		pick("Siirt Merkez");
		log("tahmin | " + text("#offchosen .offbox"));
		boolean paused = false;
		long end = SystemClock.elapsedRealtime() + 120000;
		while (SystemClock.elapsedRealtime() < end) {
			List<OfflineRegion> r = regions();
			if (!r.isEmpty()) {
				OfflineRegionStatus s = status(r.get(0));
				if (s.isComplete()) break;
				if (s.getCompletedTileCount() >= 140 && click("#offlist", "Duraklat")) {
					paused = true;
					break;
				}
			}
			sleep(100);
		}
		if (paused) {
			sleep(4000);
			long a = status(regions().get(0)).getCompletedResourceCount();
			check("duraklat: inen kisim cihazda kalir", a > 0, a);
			sleep(5000);
			OfflineRegionStatus s = status(regions().get(0));
			check("duraklat: indirme durur", s.getDownloadState() == OfflineRegion.STATE_INACTIVE &&
					s.getCompletedResourceCount() == a && !s.isComplete(), a + " -> " + s.getCompletedResourceCount());
			check("devam dugmesi calisir", click("#offlist", "Devam et"), text("#offlist"));
		} else {
			log("BILGI duraklatma denenemedi: indirme cok hizli bitti");
		}
		check("indirme tamamlanir", wait(240, this::complete), text("#offlist") + " " + text("#offmsg"));
		List<OfflineRegion> r = regions();
		check("tek bolge kaydi", r.size() == 1, r.size());
		OfflineRegionStatus s = status(r.get(0));
		log("indirilen | kaynak=" + s.getCompletedResourceCount() + " doseme=" + s.getCompletedTileCount() +
				" doseme_bayt=" + s.getCompletedTileSize() + " toplam_bayt=" + s.getCompletedResourceSize());
		check("gercek doseme indi", s.getCompletedTileCount() > 0 && s.getCompletedTileSize() > 0,
				s.getCompletedTileCount());
		check("indirme saglayici sinirlari icinde (3000 doseme, 50 MB)",
				s.getCompletedTileCount() <= 3000 && s.getCompletedResourceSize() <= 50L * 1024 * 1024,
				s.getCompletedTileCount() + " / " + s.getCompletedResourceSize());
		File db = new File(ctx.getFilesDir(), "mbgl-offline.db");
		File index = new File(ctx.getFilesDir(), "vedat-offline/index.json");
		check("veri kalici depolamada", db.length() > 100000 && index.isFile(),
				db + " " + db.length() + " bayt; " + read(index));

		String id = meta(r.get(0)).getString("id");
		js("send('off?do=start&id='+encodeURIComponent('" + id + "')+'&name=x&b=42.0,37.9,42.1,38.0');0", null);
		sleep(5000);
		check("ayni bolge tekrar istenince kopya olusmaz", regions().size() == 1, regions().size());

		String key = meta(r.get(0)).getString("key");
		check("guncelle dugmesi", click("#offlist", "Güncelle"), text("#offlist"));
		sleep(3000);
		boolean updated = wait(240, () -> {
			List<OfflineRegion> l = regions();
			return l.size() == 1 && !meta(l.get(0)).optString("key").equals(key) && status(l.get(0)).isComplete();
		});
		check("guncelleme: yeni kopya gelir, eskisi silinir", updated, regions().size() + " " + read(index));

		// only the downloaded region may serve phase 2, not what the map viewing remembered
		final double[] b = box(regions().get(0));
		check("Siirt sehir merkezi indirilen alanin icinde", b[0] < TOWN_LON && TOWN_LON < b[2] &&
				b[1] < TOWN_LAT && TOWN_LAT < b[3], java.util.Arrays.toString(b));
		lat = TOWN_LAT;
		lon = TOWN_LON;
		startGps();
		drive("online");
		int[] o = rendered();
		check("cevrimici: yollar ciziliyor", o[0] > 0, "yol parcasi=" + o[0] + " isim=" + o[1] + " " + names);
		check("cevrimici: konum oku ciziliyor", o[2] > 0, o[2]);
		save(snapshot(), "online.png");
		image("harita-online", snapshot());
		// the car screen's large position arrow, and the phone's small one again after it
		ui("ok-telefon");
		js("document.body.classList.add('car');0", null);
		sleep(6000);
		check("araba: buyuk konum oku", Boolean.TRUE.equals(field(vedatMap(), "bigArrow")) && rendered()[2] > 0,
				field(vedatMap(), "bigArrow"));
		ui("ok-araba");
		// the two arrow pictures as Android itself draws them, at their real size on a dark ground
		{
			Object m = vedatMap();
			java.lang.reflect.Method draw = m.getClass().getDeclaredMethod("arrow");
			draw.setAccessible(true);
			java.lang.reflect.Field big = m.getClass().getDeclaredField("bigArrow");
			big.setAccessible(true);
			Bitmap large = (Bitmap) draw.invoke(m);
			big.set(m, false);
			Bitmap small = (Bitmap) draw.invoke(m);
			big.set(m, true);
			Bitmap both = Bitmap.createBitmap(540, large.getHeight() + 20, Bitmap.Config.ARGB_8888);
			android.graphics.Canvas c = new android.graphics.Canvas(both);
			c.drawColor(0xff0c0e11);
			c.drawBitmap(small, 135 - small.getWidth() / 2f, (both.getHeight() - small.getHeight()) / 2f, null);
			c.drawBitmap(large, 405 - large.getWidth() / 2f, 10, null);
			image("ok-cizim", both);
			log("ok boyutu | eski=" + small.getWidth() + " yeni=" + large.getWidth());
		}
		js("location.hash='#dials';0", null);
		sleep(3000);
		click("#dtiles", "Harita");
		sleep(12000);
		ui("ok-kadran-araba");
		js("document.body.classList.remove('car');0", null);
		sleep(6000);
		check("telefon: ok eski boyutunda", Boolean.FALSE.equals(field(vedatMap(), "bigArrow")),
				field(vedatMap(), "bigArrow"));
		clearAmbient();
		check("onbellek temizlendikten sonra bolge duruyor", complete(), "");
		voice();
		finish();
	}

	// --- phase 2: a new process, no network ---

	@Test
	public void phase2() throws Exception {
		check("internet kapali", !online(), "");
		start();
		js("0", "#offline");
		sleep(4000);
		check("uygulama yeniden acilinca kayit duruyor", regions().size() == 1 && complete() &&
				text("#offlist").contains("İndirildi"), text("#offlist"));
		double[] b = box(regions().get(0));
		lat = TOWN_LAT;
		lon = TOWN_LON;
		startGps();
		drive("offline");
		Object vm = vedatMap();
		check("internetsiz: indirilen stil yuklu", field(vm, "offline") != null && field(vm, "style") != null,
				field(vm, "offline"));
		int[] n = rendered();
		check("internetsiz: yollar ciziliyor", n[0] > 0, "yol parcasi=" + n[0]);
		check("internetsiz: yol/sokak isimleri ciziliyor", n[1] > 0, "isim=" + n[1] + " ornek=" + names);
		check("internetsiz: konum oku ciziliyor", n[2] > 0, n[2]);
		Bitmap now = snapshot();
		image("harita-internetsiz", now);
		Bitmap before = BitmapFactory.decodeFile(new File(ctx.getFilesDir(), "online.png").getPath());
		double[] cmp = compare(before, now);
		check("internetsiz harita cevrimici ile ayni gorunum (farkli piksel < %10)", cmp[0] < 0.10,
				String.format("farkli=%.2f%% parlaklik=%.0f/255", cmp[0] * 100, cmp[1]));
		check("koyu tema", cmp[1] < 60, cmp[1]);
		check("kapsanan bolgede bilgi dogru", text("#dmsg").isEmpty() ||
				text("#dmsg").contains("indirilen harita"), text("#dmsg"));

		cockpit("internetsiz");
		js("location.hash='#map';0", null);
		sleep(8000);

		lat = 39.93;
		lon = 32.85;
		sleep(8000);
		check("indirilmemis bolgede kullaniciya bilgi", text("#dmsg").contains("indirilmemiş"), text("#dmsg"));
		lat = TOWN_LAT;
		lon = TOWN_LON;

		// the network comes back
		shell("cmd connectivity airplane-mode disable");
		shell("svc wifi enable");
		shell("svc data enable");
		boolean back = wait(90, this::online);
		sleep(12000);
		check("internet gelince cevrimici haritaya gecis", back && field(vm, "offline") == null &&
				field(vedatMap(), "style") != null, "online=" + back + " offline=" + field(vm, "offline"));

		js("location.hash='#offline';0", null);
		sleep(3000);
		check("sil dugmesi iki dokunus ister", click("#offlist", "Sil") && regions().size() == 1,
				text("#offlist"));
		click("#offlist", "Silmek için tekrar dokunun");
		sleep(5000);
		String[] left = new File(ctx.getFilesDir(), "vedat-offline").list((dir, f) -> f.endsWith(".style"));
		check("silme: bolge ve dosyalari gider", regions().isEmpty() && left != null && left.length == 0,
				regions().size());
		gps = false;
		finish();
	}

	// --- the map and dials screens with a GPS speed of 17 km/h and a correction of +3 ---

	private void drive(String tag) throws Exception {
		js("localStorage.setItem('cal','3');localStorage.setItem('mapok','true');location.hash='';location.reload();0",
				null);
		sleep(5000);
		log("hiz ana sayfa (" + tag + ") | " + text("#kmh"));
		js("location.hash='#map';0", null);
		sleep(25000);
		String info = text("#dinfo");
		check(tag + ": Harita hizi 17+3=20", info.contains("20 km/s"), info);
		String raw = js("JSON.stringify(vedatData())", null);
		check(tag + ": ham GPS verisi 17 olarak kalir", raw.contains("\\\"raw\\\":17"), raw);
		String home = text("#kmh");
		log("hiz ana sayfa (" + tag + ", surus sirasinda) | " + home);
		ui("ekran-harita-" + tag);
		Object vm = vedatMap();
		check(tag + ": harita yuklu", vm != null && field(vm, "style") != null, "");
	}

	/** Spoken guidance along a real OSRM route, driven with the mock GPS. */
	private void voice() throws Exception {
		js("location.hash='';0", null);
		sleep(1000);
		lat = TOWN_LAT;
		lon = TOWN_LON;
		js("location.hash='#map';0", null);
		sleep(8000);
		js("window.__said=[];var s0=send;send=function(c){if(/^(say|hush)/.test(c))" +
				"__said.push(decodeURIComponent(c.replace(/^say\\?v=\\d+&t=/,'')));s0(c)};" +
				"var n0=vedatNet;vedatNet=function(i,b){if(b&&b.indexOf('\"routes\"')>0)window.__route=b;n0(i,b)};0",
				null);
		js("vedatMapLong(" + (TOWN_LON + 0.011) + "," + (TOWN_LAT + 0.009) + ");0", null);
		boolean got = wait(40, () -> "true".equals(js("!!window.__route", null)));
		check("sesli: OSRM rotasi alindi", got, text("#dturn"));
		if (!got) return;
		String raw = (String) new org.json.JSONTokener(js("__route", null)).nextValue();
		JSONObject route = new JSONObject(raw).getJSONArray("routes").getJSONObject(0);
		org.json.JSONArray line = route.getJSONObject("geometry").getJSONArray("coordinates");
		org.json.JSONArray steps = route.getJSONArray("legs").getJSONObject(0).getJSONArray("steps");
		for (int i = 0; i < steps.length(); i++) {
			JSONObject s = steps.getJSONObject(i);
			log("ROTA " + s.getJSONObject("maneuver").getString("type") + " " +
					s.getJSONObject("maneuver").optString("modifier") + " " + s.optInt("distance") + " m");
		}
		log("rota uzunlugu | " + route.optInt("distance") + " m");
		ui("ses-rota-telefon");
		int half = line.length() / 2;
		walk(line, 0, half);
		ui("ses-donus-telefon");
		// the home screen: the route goes on speaking
		int before = Integer.parseInt(js("__said.length", null));
		js("location.hash='';0", null);
		sleep(2000);
		walk(line, half, line.length());
		sleep(3000);
		String said = js("__said.join('\\n')", null);
		said = (String) new org.json.JSONTokener(said).nextValue();
		for (String s : said.split("\n")) log("SOYLENDI " + s);
		check("sesli: rota basinda bildirim", said.contains("Rota oluşturuldu"), "");
		check("sesli: mesafeli donus talimati", said.matches("(?s).*(metre|kilometre) sonra .*"), "");
		check("sesli: varis bildirimi", said.contains("Hedefinize vardınız"), "");
		check("sesli: ana sayfada da konusmaya devam eder",
				Integer.parseInt(js("__said.length", null)) > before, before);
		String[] all = said.split("\n");
		boolean repeated = false;
		for (int i = 1; i < all.length; i++) repeated |= all[i].equals(all[i - 1]);
		check("sesli: ayni talimat ust uste okunmaz", !repeated, all.length);

		java.lang.reflect.Field vi = VedatVoice.class.getDeclaredField("instance");
		vi.setAccessible(true);
		Object v = vi.get(null);
		Object state = v == null ? null : field(v, "state");
		log("TTS durumu | " + state + " | okunan " + (v == null ? 0 : field(v, "count")));
		check("sesli: telefonun Turkce sesi calisiyor", "ok".equals(state), state);
		log("muzik kisma sayisi | " + activity.player.engine.ducks);
		check("sesli: muzik kisilir", activity.player.engine.ducks > 0, activity.player.engine.ducks);
		check("sesli: konusma bitince muzik eski seviyede",
				wait(30, () -> !activity.player.engine.ducked), "");

		// the car screen with the settings of the voice, then switched off: nothing is spoken
		js("location.hash='#map';document.body.classList.add('car');0", null);
		sleep(6000);
		js("document.getElementById('drive').classList.remove('idle');" +
				"document.getElementById('dsound').click();0", null);
		sleep(2000);
		ui("ses-ayar-araba");
		js("document.getElementById('dvon').click();__said.length=0;document.getElementById('dvtest').click();0",
				null);
		sleep(1500);
		check("sesli: kapaliyken okumaz", js("__said.filter(function(x){return x!=='hush'}).length", null)
				.equals("0"), js("__said.join()", null));
		js("document.getElementById('dvon').click();document.getElementById('dvclose').click();__said.length=0;0",
				null);

		// leaving the route: recalculation is announced
		lat = TOWN_LAT;
		lon = TOWN_LON;
		sleep(4000);
		js("window.__route=null;vedatMapLong(" + (TOWN_LON + 0.011) + "," + (TOWN_LAT + 0.009) + ");0", null);
		wait(40, () -> "true".equals(js("!!window.__route", null)));
		sleep(5000);
		ui("ses-rota-araba");
		lat = TOWN_LAT - 0.004;
		lon = TOWN_LON - 0.004;
		boolean again = wait(40, () -> js("__said.join()", null).contains("Yeni rota hazır"));
		check("sesli: rotadan cikinca yeniden hesaplanir", again &&
				js("__said.join()", null).contains("yeniden hesaplanıyor"), js("__said.join()", null));
		js("document.getElementById('dclear').click();document.body.classList.remove('car');0", null);
		lat = TOWN_LAT;
		lon = TOWN_LON;
	}

	/** Moves the mock GPS along the line in steps of about 25 m, one a second. */
	private void walk(org.json.JSONArray line, int from, int to) throws Exception {
		for (int i = Math.max(1, from); i < to; i++) {
			double x0 = line.getJSONArray(i - 1).getDouble(0), y0 = line.getJSONArray(i - 1).getDouble(1);
			double x1 = line.getJSONArray(i).getDouble(0), y1 = line.getJSONArray(i).getDouble(1);
			float[] d = new float[1];
			Location.distanceBetween(y0, x0, y1, x1, d);
			int n = Math.max(1, (int) (d[0] / 25));
			for (int k = 1; k <= n; k++) {
				lat = y0 + (y1 - y0) * k / n;
				lon = x0 + (x1 - x0) * k / n;
				sleep(n == 1 && d[0] < 10 ? 300 : 1100);
			}
		}
	}

	private void cockpit(String tag) throws Exception {
		js("location.hash='';0", null);
		sleep(1000);
		js("location.hash='#dials';0", null);
		sleep(1500);
		js("(function(){[].slice.call(document.querySelectorAll('#dpick button')).filter(function(b){" +
				"return /Kokpit/.test(b.textContent)})[0].click()})()", null);
		sleep(1000);
		js("window.__t=[];var f=CanvasRenderingContext2D.prototype.fillText;" +
				"CanvasRenderingContext2D.prototype.fillText=function(t){__t.push(String(t));" +
				"if(__t.length>200)__t.shift();return f.apply(this,arguments)};0", null);
		sleep(5000);
		String t = js("__t.filter(function(x){return x==='17'||x==='20'}).join(',')", null).replace("\"", "");
		check(tag + ": Kokpit hizi 20", t.contains("20") && !t.contains("17"),
				t.length() > 40 ? t.substring(t.length() - 40) : t);
		ui("ekran-kokpit-" + tag);
	}

	// --- helpers ---

	private void start() throws Exception {
		in.runOnMainSync(() -> MapLibre.getInstance(ctx));
		Intent i = new Intent(ctx, HarnessActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		activity = (HarnessActivity) in.startActivitySync(i);
		sleep(6000);
	}

	private void finish() throws Exception {
		if (gps) {
			cockpit("cevrimici");
			gps = false;
		}
		js("location.hash='';0", null);
		sleep(2000);
		activity.finish();
		Assert.assertTrue("KALAN TESTLER: " + failed, failed.isEmpty());
	}

	private void startGps() {
		LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
		String p = LocationManager.GPS_PROVIDER;
		lm.addTestProvider(p, false, false, false, false, true, true, true, Criteria.POWER_LOW,
				Criteria.ACCURACY_FINE);
		lm.setTestProviderEnabled(p, true);
		gps = true;
		new Thread(() -> {
			while (gps) {
				Location l = new Location(p);
				l.setLatitude(lat);
				l.setLongitude(lon);
				l.setSpeed(17 / 3.6f);
				l.setBearing(45);
				l.setAccuracy(5);
				l.setTime(System.currentTimeMillis());
				l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
				lm.setTestProviderLocation(p, l);
				sleep(1000);
			}
		}).start();
	}

	private void pick(String district) throws Exception {
		js("location.hash='#offline';0", null);
		sleep(2500);
		check("il secimi Siirt", click("#offpick", "Siirt"), "");
		check("ilce secimi " + district, click("#offpick", district), "");
		check("indir dugmesi", click("#offchosen", "İndir"), text("#offchosen"));
		check("onay dugmesi", click("#offchosen", "İndirmeyi onayla"), text("#offchosen"));
	}

	private boolean click(String where, String label) throws Exception {
		return "true".equals(js("(function(){var b=[].slice.call(document.querySelectorAll('" + where +
				" button')).filter(function(b){return b.textContent===" + JSONObject.quote(label) +
				"&&!b.disabled})[0];if(!b)return false;b.click();return true})()", null));
	}

	private String text(String selector) throws Exception {
		String v = js("(function(){var e=document.querySelector('" + selector +
				"');return e?e.innerText.replace(/\\n/g,' '):''})()", null);
		return v.length() < 2 ? v : v.substring(1, v.length() - 1);
	}

	/** Runs JavaScript in the page, after opening a screen of it if one is given. */
	private String js(String code, String hash) throws Exception {
		if (hash != null) {
			js("location.hash='" + hash + "';0", null);
			sleep(3000);
		}
		CountDownLatch latch = new CountDownLatch(1);
		AtomicReference<String> out = new AtomicReference<>("");
		in.runOnMainSync(() -> activity.web.evaluateJavascript(code, v -> {
			out.set(v);
			latch.countDown();
		}));
		if (!latch.await(120, TimeUnit.SECONDS)) throw new AssertionError("page does not answer: " + code);
		return out.get();
	}

	private interface Condition {
		boolean met() throws Exception;
	}

	private boolean wait(int seconds, Condition c) throws Exception {
		long end = SystemClock.elapsedRealtime() + seconds * 1000L;
		while (SystemClock.elapsedRealtime() < end) {
			if (c.met()) return true;
			sleep(1000);
		}
		return false;
	}

	private static void sleep(long ms) {
		SystemClock.sleep(ms);
	}

	private List<OfflineRegion> regions() throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		List<OfflineRegion> list = new ArrayList<>();
		in.runOnMainSync(() -> OfflineManager.getInstance(ctx).listOfflineRegions(
				new OfflineManager.ListOfflineRegionsCallback() {
					@Override
					public void onList(OfflineRegion[] r) {
						if (r != null) list.addAll(java.util.Arrays.asList(r));
						latch.countDown();
					}

					@Override
					public void onError(String e) {
						log("list error " + e);
						latch.countDown();
					}
				}));
		latch.await(30, TimeUnit.SECONDS);
		return list;
	}

	private OfflineRegionStatus status(OfflineRegion r) throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		AtomicReference<OfflineRegionStatus> out = new AtomicReference<>();
		in.runOnMainSync(() -> r.getStatus(new OfflineRegion.OfflineRegionStatusCallback() {
			@Override
			public void onStatus(OfflineRegionStatus s) {
				out.set(s);
				latch.countDown();
			}

			@Override
			public void onError(String e) {
				latch.countDown();
			}
		}));
		latch.await(30, TimeUnit.SECONDS);
		return out.get();
	}

	private boolean complete() throws Exception {
		List<OfflineRegion> r = regions();
		return r.size() == 1 && status(r.get(0)).isComplete() &&
				read(new File(ctx.getFilesDir(), "vedat-offline/index.json")).contains("key");
	}

	private static JSONObject meta(OfflineRegion r) throws Exception {
		return new JSONObject(new String(r.getMetadata(), StandardCharsets.UTF_8));
	}

	private static double[] box(OfflineRegion r) throws Exception {
		org.json.JSONArray a = meta(r).getJSONArray("b");
		return new double[]{a.getDouble(0), a.getDouble(1), a.getDouble(2), a.getDouble(3)};
	}

	private void clearAmbient() throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		in.runOnMainSync(() -> OfflineManager.getInstance(ctx).clearAmbientCache(
				new OfflineManager.FileSourceCallback() {
					@Override
					public void onSuccess() {
						latch.countDown();
					}

					@Override
					public void onError(String e) {
						log("clear error " + e);
						latch.countDown();
					}
				}));
		latch.await(60, TimeUnit.SECONDS);
	}

	private static Object field(Object o, String name) throws Exception {
		if (o == null) return null;
		Field f = o.getClass().getDeclaredField(name);
		f.setAccessible(true);
		return f.get(o);
	}

	private Object vedatMap() throws Exception {
		Field f = VedatDrive.class.getDeclaredField("current");
		f.setAccessible(true);
		return field(f.get(null), "map");
	}

	private static boolean online(Context c) throws Exception {
		Method m = Class.forName("me.aap.fermata.ui.view.VedatOffline")
				.getDeclaredMethod("isOnline", Context.class);
		m.setAccessible(true);
		return (Boolean) m.invoke(null, c);
	}

	private boolean online() throws Exception {
		return online(ctx);
	}

	private static void setLimit(long tiles) throws Exception {
		Field f = Class.forName("me.aap.fermata.ui.view.VedatOffline").getDeclaredField("MAX_TILES");
		f.setAccessible(true);
		f.setLong(null, tiles);
	}

	private String names = "";

	/** How many roads and road names the map really draws. */
	private int[] rendered() throws Exception {
		MapLibreMap map = (MapLibreMap) field(vedatMap(), "map");
		int[] n = {0, 0, 0};
		in.runOnMainSync(() -> {
			Style style = map.getStyle();
			List<String> roads = new ArrayList<>();
			List<String> labels = new ArrayList<>();
			for (Layer l : style.getLayers()) {
				if (l instanceof LineLayer x && "transportation".equals(x.getSourceLayer())) roads.add(l.getId());
				if (l instanceof SymbolLayer x && "transportation_name".equals(x.getSourceLayer()))
					labels.add(l.getId());
			}
			RectF all = new RectF(0, 0, activity.web.getWidth(), activity.web.getHeight());
			n[0] = map.queryRenderedFeatures(all, roads.toArray(new String[0])).size();
			n[2] = map.queryRenderedFeatures(all, "vedat-me").size();
			var found = map.queryRenderedFeatures(all, labels.toArray(new String[0]));
			n[1] = found.size();
			StringBuilder b = new StringBuilder();
			for (int i = 0; i < found.size() && i < 3; i++) {
				if (found.get(i).hasProperty("name")) b.append(found.get(i).getStringProperty("name")).append("; ");
			}
			names = b.toString();
		});
		return n;
	}

	private Bitmap snapshot() throws Exception {
		MapLibreMap map = (MapLibreMap) field(vedatMap(), "map");
		CountDownLatch latch = new CountDownLatch(1);
		AtomicReference<Bitmap> out = new AtomicReference<>();
		in.runOnMainSync(() -> map.snapshot(b -> {
			out.set(b);
			latch.countDown();
		}));
		latch.await(60, TimeUnit.SECONDS);
		return out.get();
	}

	/** Share of pixels that differ clearly, and the mean brightness of the second picture. */
	private static double[] compare(Bitmap a, Bitmap b) {
		if (a == null || b == null || a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight())
			return new double[]{1, 255};
		long differ = 0, total = 0;
		double light = 0;
		for (int y = 0; y < a.getHeight(); y += 2) {
			for (int x = 0; x < a.getWidth(); x += 2) {
				int p = a.getPixel(x, y), q = b.getPixel(x, y);
				if (Math.abs(Color.red(p) - Color.red(q)) > 24 || Math.abs(Color.green(p) - Color.green(q)) > 24 ||
						Math.abs(Color.blue(p) - Color.blue(q)) > 24) differ++;
				light += 0.3 * Color.red(q) + 0.6 * Color.green(q) + 0.1 * Color.blue(q);
				total++;
			}
		}
		return new double[]{(double) differ / total, light / total};
	}

	private void save(Bitmap b, String name) throws Exception {
		try (FileOutputStream out = new FileOutputStream(new File(ctx.getFilesDir(), name))) {
			b.compress(Bitmap.CompressFormat.PNG, 100, out);
		}
	}

	private void ui(String name) {
		Bitmap b = in.getUiAutomation().takeScreenshot();
		if (b != null) image(name, b);
	}

	/** A small picture of the screen, written into the log so it can be looked at. */
	private static void image(String name, Bitmap b) {
		if (b == null) return;
		int w = 270;
		Bitmap small = Bitmap.createScaledBitmap(b.copy(Bitmap.Config.ARGB_8888, false), w,
				b.getHeight() * w / b.getWidth(), true);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		small.compress(Bitmap.CompressFormat.JPEG, 60, out);
		String s = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
		for (int i = 0, n = 0; i < s.length(); i += 2000, n++) {
			log("IMG " + name + " " + n + " " + s.substring(i, Math.min(s.length(), i + 2000)));
			sleep(20);
		}
	}

	private static String read(File f) throws Exception {
		if (!f.isFile()) return "";
		try (FileInputStream in = new FileInputStream(f)) {
			byte[] b = new byte[(int) f.length()];
			int n = in.read(b);
			return new String(b, 0, Math.max(0, n), StandardCharsets.UTF_8);
		}
	}

	private void shell(String cmd) throws Exception {
		try (ParcelFileDescriptor.AutoCloseInputStream s = new ParcelFileDescriptor.AutoCloseInputStream(
				in.getUiAutomation().executeShellCommand(cmd))) {
			while (s.read() >= 0) {
				// wait until it is done
			}
		}
	}
}
