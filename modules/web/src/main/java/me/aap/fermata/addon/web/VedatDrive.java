package me.aap.fermata.addon.web;

import static android.content.pm.PackageManager.PERMISSION_GRANTED;

import android.Manifest;
import android.content.Context;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.LocationRequest;
import android.location.altitude.AltitudeConverter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.webkit.WebView;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.view.VedatMap;
import me.aap.utils.log.Log;

/**
 * The Vedat map and dials: GPS, compass, accelerometer and barometer of the phone, and the place
 * search and route requests. Everything runs only while the page asks for it: the page repeats its
 * request every second and the sensors are released a few seconds after it stops.
 */
class VedatDrive implements SensorEventListener, LocationListener {
	private static final ExecutorService NET = Executors.newSingleThreadExecutor();
	private static final Pattern POINTS =
			Pattern.compile("-?\\d{1,3}\\.\\d+,-?\\d{1,2}\\.\\d+;-?\\d{1,3}\\.\\d+,-?\\d{1,2}\\.\\d+");
	private static final int MAX_REPLY = 4 * 1024 * 1024;
	private static VedatDrive current;
	private static boolean asked;
	private static long lastRequest;
	/** The lines of the last routes, for the map to draw. */
	private static final Map<String, String> ROUTES = new LinkedHashMap<>();

	private final Handler handler = new Handler(Looper.getMainLooper());
	private final WebView view;
	private final Context ctx;
	private final SensorManager sensors;
	private final LocationManager locations;
	private final float[] linear = new float[3];
	private final float[] gravity = new float[3];
	private final float[] rotation = new float[9];
	private final boolean hasAccel;
	private final boolean hasCompass;
	private final boolean hasBaro;
	private boolean running;
	private VedatMap map;
	private String fitted;
	private boolean located;
	private boolean linearSeen;
	private boolean gravitySeen;
	private boolean compassUnreliable;
	private boolean geoidRequested;
	private long beat;
	private long motionSent;
	private long lastGps;
	private int satsSeen = -1;
	private int satsUsed;
	private float heading = Float.NaN;
	private float declination;
	private double geoid = Double.NaN;
	private double baro = Double.NaN;
	private double baroOffset = Double.NaN;

	private final Runnable watch = new Runnable() {
		@Override
		public void run() {
			if (!running) return;
			// the page is gone, hidden or no longer on the map or the dials
			if ((SystemClock.elapsedRealtime() - beat > 5000) || !view.isAttachedToWindow()) {
				stop();
			} else {
				handler.postDelayed(this, 1000);
			}
		}
	};

	// how many satellites the GPS receiver hears, shown while it is searching
	private final GnssStatus.Callback satellites = new GnssStatus.Callback() {
		@Override
		public void onSatelliteStatusChanged(@NonNull GnssStatus s) {
			int used = 0;
			for (int i = 0; i < s.getSatelliteCount(); i++) {
				if (s.usedInFix(i)) used++;
			}
			satsSeen = s.getSatelliteCount();
			satsUsed = used;
		}
	};

	private VedatDrive(WebView view) {
		this.view = view;
		ctx = view.getContext().getApplicationContext();
		sensors = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE);
		locations = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
		hasAccel = has(Sensor.TYPE_LINEAR_ACCELERATION) && has(Sensor.TYPE_GRAVITY);
		hasCompass = has(Sensor.TYPE_ROTATION_VECTOR) && has(Sensor.TYPE_MAGNETIC_FIELD);
		hasBaro = has(Sensor.TYPE_PRESSURE);
	}

	private boolean has(int type) {
		return (sensors != null) && (sensors.getDefaultSensor(type) != null);
	}

	/** Called every second by the page while the map or the dials are on screen. */
	static void run(WebView view, MainActivityDelegate a, boolean on) {
		// a phone app in the background must not keep the GPS on
		if (!on || (!a.isCarActivityNotMirror() && (view.getWindowVisibility() != View.VISIBLE))) {
			if (current != null) current.stop();
			return;
		}
		if ((current != null) && (current.view != view)) current.stop();
		if ((current == null) || (current.view != view)) current = new VedatDrive(view);
		current.beat(a);
	}

	private void beat(MainActivityDelegate a) {
		beat = SystemClock.elapsedRealtime();

		if (!running) {
			running = true;
			// the screen must not turn off while it is used for driving
			view.setKeepScreenOn(true);
			if (hasAccel) {
				listen(Sensor.TYPE_LINEAR_ACCELERATION);
				listen(Sensor.TYPE_GRAVITY);
			}
			if (hasCompass) listen(Sensor.TYPE_ROTATION_VECTOR);
			if (hasBaro) listen(Sensor.TYPE_PRESSURE);
			handler.postDelayed(watch, 1000);
		}

		if (!located) startLocation(a);
		sendStatus();
	}

	private void listen(int type) {
		sensors.registerListener(this, sensors.getDefaultSensor(type), SensorManager.SENSOR_DELAY_UI);
	}

	private boolean granted(String permission) {
		return ctx.checkSelfPermission(permission) == PERMISSION_GRANTED;
	}

	private void startLocation(MainActivityDelegate a) {
		if (locations == null) return;

		if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)) {
			// Android Auto can't ask for permissions; the phone asks once
			if (!asked && !a.isCarActivityNotMirror()) {
				asked = true;
				a.getAppActivity().checkPermissions(Manifest.permission.ACCESS_COARSE_LOCATION,
						Manifest.permission.ACCESS_FINE_LOCATION);
			}
			return;
		}

		try {
			boolean any = false;
			boolean fused = false;

			// the position that other map apps use: satellites, Wi-Fi, cells and motion together
			if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) &&
					locations.getAllProviders().contains(LocationManager.FUSED_PROVIDER)) {
				LocationRequest r = new LocationRequest.Builder(1000L)
						.setQuality(LocationRequest.QUALITY_HIGH_ACCURACY).build();
				locations.requestLocationUpdates(LocationManager.FUSED_PROVIDER, r, ctx.getMainExecutor(),
						this);
				any = fused = true;
			}

			if (locations.getAllProviders().contains(LocationManager.GPS_PROVIDER)) {
				// the only source of the speed
				locations.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this,
						Looper.getMainLooper());
				locations.registerGnssStatusCallback(satellites, handler);
				any = true;
			}

			if (!fused && locations.getAllProviders().contains(LocationManager.NETWORK_PROVIDER)) {
				locations.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000L, 0f, this,
						Looper.getMainLooper());
				any = true;
			}

			located = any;
		} catch (RuntimeException ex) {
			Log.e(ex, "Failed to request location updates");
		}
	}

	private void stop() {
		if (!running) return;
		running = false;
		handler.removeCallbacks(watch);
		view.setKeepScreenOn(false);
		if (map != null) map.hide();
		if (sensors != null) sensors.unregisterListener(this);
		if (located) {
			locations.removeUpdates(this);
			locations.unregisterGnssStatusCallback(satellites);
		}
		lastGps = 0;
		satsSeen = -1;
		located = linearSeen = gravitySeen = false;
		heading = Float.NaN;
		baro = baroOffset = Double.NaN;
	}

	private void sendStatus() {
		try {
			String loc = "ok";
			if (!granted(Manifest.permission.ACCESS_FINE_LOCATION))
				loc = granted(Manifest.permission.ACCESS_COARSE_LOCATION) ? "coarse" : "perm";
			else if ((locations == null) ||
					!locations.getAllProviders().contains(LocationManager.GPS_PROVIDER)) loc = "none";
			else if (!locations.isProviderEnabled(LocationManager.GPS_PROVIDER)) loc = "off";

			JSONObject o = new JSONObject().put("loc", loc).put("acc", hasAccel)
					.put("compass", hasCompass).put("baro", hasBaro).put("unreliable", compassUnreliable);
			if (satsSeen >= 0) o.put("seen", satsSeen).put("used", satsUsed);
			send("vedatStatus", o.toString());
		} catch (JSONException ex) {
			Log.e(ex);
		}
	}

	// Only our own page may receive the position, not a web site opened in the same view
	private void send(String function, String argument) {
		String url = view.getUrl();
		if ((url == null) || !url.startsWith(WebBrowserAddon.HOME_URL)) {
			stop();
			return;
		}
		view.evaluateJavascript("window." + function + "&&" + function + "(" + argument + ")", null);
	}

	@Override
	public void onSensorChanged(SensorEvent e) {
		if (!running) return;

		switch (e.sensor.getType()) {
			case Sensor.TYPE_LINEAR_ACCELERATION -> {
				System.arraycopy(e.values, 0, linear, 0, 3);
				linearSeen = true;
			}
			case Sensor.TYPE_GRAVITY -> {
				System.arraycopy(e.values, 0, gravity, 0, 3);
				gravitySeen = true;
			}
			case Sensor.TYPE_ROTATION_VECTOR -> {
				SensorManager.getRotationMatrixFromVector(rotation, e.values);
				// where the back of the upright phone points; lying flat, where its top points
				float east = -rotation[2];
				float north = -rotation[5];
				if (Math.hypot(east, north) < 0.45) {
					east = rotation[1];
					north = rotation[4];
				}
				heading = (float) ((Math.toDegrees(Math.atan2(east, north)) + declination + 360) % 360);
			}
			case Sensor.TYPE_PRESSURE -> {
				double alt = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE,
						e.values[0]);
				baro = Double.isNaN(baro) ? alt : baro + (alt - baro) * 0.1;
			}
			default -> {}
		}

		long now = SystemClock.elapsedRealtime();
		if (now - motionSent < 100) return;
		motionSent = now;

		try {
			JSONObject o = new JSONObject();
			if (linearSeen && gravitySeen) o.put("a", array(linear)).put("g", array(gravity));
			if (!Float.isNaN(heading) && !compassUnreliable) o.put("h", Math.round(heading));
			send("vedatSensor", o.toString());
		} catch (JSONException ex) {
			Log.e(ex);
		}
	}

	private static JSONArray array(float[] v) throws JSONException {
		return new JSONArray().put(v[0]).put(v[1]).put(v[2]);
	}

	@Override
	public void onAccuracyChanged(Sensor sensor, int accuracy) {
		if (sensor.getType() == Sensor.TYPE_ROTATION_VECTOR)
			compassUnreliable = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE;
	}

	@Override
	public void onLocationChanged(@NonNull Location l) {
		if (!running) return;
		// a remembered old position is not where the car is now
		if (SystemClock.elapsedRealtimeNanos() - l.getElapsedRealtimeNanos() > 10_000_000_000L) return;
		boolean gps = LocationManager.GPS_PROVIDER.equals(l.getProvider());
		long now = SystemClock.elapsedRealtime();
		if (gps) lastGps = now;
		// the other sources only fill in while the satellites give no position
		else if ((lastGps != 0) && (now - lastGps < 10000)) return;

		try {
			JSONObject o = new JSONObject().put("lat", l.getLatitude()).put("lon", l.getLongitude())
					.put("acc", l.hasAccuracy() ? l.getAccuracy() : 1000).put("net", !gps);
			if (gps && l.hasSpeed()) o.put("spd", l.getSpeed());
			if (gps && l.hasBearing()) o.put("crs", l.getBearing());

			if (gps && l.hasAltitude()) {
				declination = new GeomagneticField((float) l.getLatitude(), (float) l.getLongitude(),
						(float) l.getAltitude(), System.currentTimeMillis()).getDeclination();
				double alt = seaLevel(l);

				if (!Double.isNaN(alt)) {
					// the barometer is steadier than GPS, GPS tells it where zero is
					if (!Double.isNaN(baro) &&
							(!l.hasVerticalAccuracy() || (l.getVerticalAccuracyMeters() < 30))) {
						double d = alt - baro;
						baroOffset = Double.isNaN(baroOffset) ? d : baroOffset + (d - baroOffset) * 0.05;
					}
					boolean useBaro = !Double.isNaN(baro) && !Double.isNaN(baroOffset);
					o.put("alt", Math.round(useBaro ? baro + baroOffset : alt)).put("baro", useBaro);
				}
			}

			send("vedatFix", o.toString());
		} catch (JSONException ex) {
			Log.e(ex);
		}
	}

	// GPS measures the height above the ellipsoid; the difference to sea level is looked up once
	private double seaLevel(Location l) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return l.getAltitude();
		if (!Double.isNaN(geoid)) return l.getAltitude() - geoid;

		if (!geoidRequested) {
			geoidRequested = true;
			Location copy = new Location(l);
			NET.execute(() -> {
				double diff = 0;
				try {
					new AltitudeConverter().addMslAltitudeToLocation(ctx, copy);
					if (copy.hasMslAltitude()) diff = copy.getAltitude() - copy.getMslAltitudeMeters();
				} catch (IOException | RuntimeException ex) {
					Log.e(ex, "No sea level altitude");
				}
				double result = diff;
				handler.post(() -> geoid = result);
			});
		}

		return Double.NaN;
	}

	// Needed before Android 11, where these have no default
	@Override
	public void onStatusChanged(String provider, int status, Bundle extras) {
	}

	@Override
	public void onProviderEnabled(@NonNull String provider) {
	}

	@Override
	public void onProviderDisabled(@NonNull String provider) {
	}

	static boolean onScreen(WebView view) {
		return (current != null) && (current.view == view) && current.running;
	}

	/** Shows or hides the native map behind the page, with its route and the page's buttons. */
	static void map(WebView view, Uri uri) {
		if (!onScreen(view)) return;
		VedatDrive d = current;

		if (!"1".equals(uri.getQueryParameter("s"))) {
			if (d.map != null) d.map.hide();
			return;
		}

		if (d.map == null) {
			d.map = new VedatMap(view, js -> {
				String page = view.getUrl();
				if ((page != null) && page.startsWith(WebBrowserAddon.HOME_URL))
					view.evaluateJavascript(js, null);
			});
		}

		if ("1".equals(uri.getQueryParameter("retry"))) d.map.load();
		d.map.show("1".equals(uri.getQueryParameter("pan")));
		// the arranged home screen shows the map in a part of the page, the other screens on all of it
		d.map.setBounds(uri.getQueryParameter("b"), number(uri.getQueryParameter("vw"), 0));
		d.map.setButtons(uri.getQueryParameter("r"), number(uri.getQueryParameter("vw"), 0));
		int color = 0xff2f8cff;
		String c = uri.getQueryParameter("c");
		if ((c != null) && c.matches("[0-9a-fA-F]{6}")) color = 0xff000000 | Integer.parseInt(c, 16);
		String id = uri.getQueryParameter("route");
		String line = (id == null) ? null : ROUTES.get(id);
		d.map.setRoute(line, color);
		String fit = uri.getQueryParameter("fit");

		if ((line != null) && (fit != null) && !fit.equals(d.fitted)) {
			d.fitted = fit;
			d.map.fit();
		}
	}

	static void camera(WebView view, Uri uri) {
		if (!onScreen(view) || (current.map == null)) return;
		double lat = number(uri.getQueryParameter("lat"), Double.NaN);
		double lon = number(uri.getQueryParameter("lon"), Double.NaN);
		if (Double.isNaN(lat) || Double.isNaN(lon)) return;
		double[] padding = new double[4];
		String p = uri.getQueryParameter("p");

		if (p != null) {
			String[] v = p.split(",");
			for (int i = 0; (i < v.length) && (i < 4); i++) padding[i] = number(v[i], 0);
		}

		current.map.setBigArrow("1".equals(uri.getQueryParameter("big")));
		current.map.camera(lat, lon, number(uri.getQueryParameter("h"), Double.NaN),
				number(uri.getQueryParameter("acc"), 0), "1".equals(uri.getQueryParameter("n")),
				number(uri.getQueryParameter("z"), 16.6), number(uri.getQueryParameter("t"), 55), padding,
				number(uri.getQueryParameter("vw"), 0), "1".equals(uri.getQueryParameter("f")), "1".equals(uri.getQueryParameter("j")));
	}

	private static double number(String s, double def) {
		if (s == null) return def;
		try {
			return Double.parseDouble(s);
		} catch (NumberFormatException ex) {
			return def;
		}
	}

	private static void keepRoute(String id, String body) {
		try {
			ROUTES.put(id, new JSONObject(body).getJSONArray("routes").getJSONObject(0)
					.getJSONObject("geometry").toString());
			if (ROUTES.size() > 4) ROUTES.remove(ROUTES.keySet().iterator().next());
		} catch (JSONException ex) {
			Log.d(ex, "No route in the reply");
		}
	}

	/**
	 * Place search (Photon) and route (OSRM). Done here rather than in the page to tell the free
	 * servers who is asking and to keep to one request a second, as their rules require.
	 */
	static void request(WebView view, Uri uri) {
		String id = uri.getQueryParameter("id");
		String kind = uri.getQueryParameter("k");
		if ((id == null) || !id.matches("\\d{1,9}")) return;
		String url = null;

		if ("search".equals(kind)) {
			String q = uri.getQueryParameter("q");
			if ((q != null) && (q.length() <= 200)) {
				url = "https://photon.komoot.io/api/?limit=6&q=" + Uri.encode(q) +
						coordinate("lat", uri.getQueryParameter("lat")) +
						coordinate("lon", uri.getQueryParameter("lon"));
			}
		} else if ("route".equals(kind)) {
			String c = uri.getQueryParameter("c");
			if ((c != null) && POINTS.matcher(c).matches()) {
				url = "https://router.project-osrm.org/route/v1/driving/" + c +
						"?overview=full&geometries=geojson&steps=true";
			}
		}

		if (url == null) return;
		String address = url;
		boolean isRoute = "route".equals(kind);

		NET.execute(() -> {
			String body = fetch(address);
			view.post(() -> {
				if (isRoute && (body != null)) keepRoute(id, body);
				String page = view.getUrl();
				if ((page == null) || !page.startsWith(WebBrowserAddon.HOME_URL)) return;
				view.evaluateJavascript("window.vedatNet&&vedatNet(" + id + "," +
						((body == null) ? "null" : JSONObject.quote(body)) + ")", null);
			});
		});
	}

	private static String coordinate(String name, String value) {
		if ((value == null) || !value.matches("-?\\d{1,3}(\\.\\d+)?")) return "";
		return "&" + name + "=" + value;
	}

	private static String fetch(String address) {
		HttpURLConnection c = null;

		try {
			long wait = lastRequest + 1100 - SystemClock.elapsedRealtime();
			if (wait > 0) Thread.sleep(wait);
			lastRequest = SystemClock.elapsedRealtime();
			c = (HttpURLConnection) new URL(address).openConnection();
			c.setConnectTimeout(8000);
			c.setReadTimeout(12000);
			c.setRequestProperty("User-Agent", "Vedat12 (+https://github.com/vedatucgun12-code/Vedat12)");
			// OSRM answers "no route" with an error status and a JSON body
			InputStream in = (c.getResponseCode() < 400) ? c.getInputStream() : c.getErrorStream();
			if (in == null) return null;

			try (InputStream s = in) {
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				byte[] buf = new byte[16384];
				for (int n = s.read(buf); n != -1; n = s.read(buf)) {
					out.write(buf, 0, n);
					if (out.size() > MAX_REPLY) return null;
				}
				return out.toString("UTF-8");
			}
		} catch (IOException ex) {
			Log.d(ex, "Request failed: ", address);
			return null;
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			return null;
		} finally {
			if (c != null) c.disconnect();
		}
	}
}
