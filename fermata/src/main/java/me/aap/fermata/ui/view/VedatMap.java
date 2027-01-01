package me.aap.fermata.ui.view;

import static org.maplibre.android.style.layers.PropertyFactory.backgroundColor;
import static org.maplibre.android.style.layers.PropertyFactory.fillColor;
import static org.maplibre.android.style.layers.PropertyFactory.fillOpacity;
import static org.maplibre.android.style.layers.PropertyFactory.fillOutlineColor;
import static org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap;
import static org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement;
import static org.maplibre.android.style.layers.PropertyFactory.iconImage;
import static org.maplibre.android.style.layers.PropertyFactory.iconOpacity;
import static org.maplibre.android.style.layers.PropertyFactory.iconPitchAlignment;
import static org.maplibre.android.style.layers.PropertyFactory.iconRotate;
import static org.maplibre.android.style.layers.PropertyFactory.iconRotationAlignment;
import static org.maplibre.android.style.layers.PropertyFactory.lineCap;
import static org.maplibre.android.style.layers.PropertyFactory.lineColor;
import static org.maplibre.android.style.layers.PropertyFactory.lineJoin;
import static org.maplibre.android.style.layers.PropertyFactory.lineOpacity;
import static org.maplibre.android.style.layers.PropertyFactory.lineSortKey;
import static org.maplibre.android.style.layers.PropertyFactory.lineWidth;
import static org.maplibre.android.style.layers.PropertyFactory.symbolSortKey;
import static org.maplibre.android.style.layers.PropertyFactory.symbolSpacing;
import static org.maplibre.android.style.layers.PropertyFactory.textColor;
import static org.maplibre.android.style.layers.PropertyFactory.textField;
import static org.maplibre.android.style.layers.PropertyFactory.textHaloBlur;
import static org.maplibre.android.style.layers.PropertyFactory.textHaloColor;
import static org.maplibre.android.style.layers.PropertyFactory.textHaloWidth;
import static org.maplibre.android.style.layers.PropertyFactory.textLetterSpacing;
import static org.maplibre.android.style.layers.PropertyFactory.textMaxAngle;
import static org.maplibre.android.style.layers.PropertyFactory.textPadding;
import static org.maplibre.android.style.layers.PropertyFactory.textPitchAlignment;
import static org.maplibre.android.style.layers.PropertyFactory.textSize;
import static org.maplibre.android.style.layers.PropertyFactory.textTransform;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdate;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapLibreMapOptions;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.layers.FillLayer;
import org.maplibre.android.style.layers.Layer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.PropertyValue;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import me.aap.utils.log.Log;

/**
 * The one map of the Vedat Harita screen and the map dials: a native MapLibre view behind the page,
 * with the dark OpenFreeMap style (OpenStreetMap data). The page is see-through where the map shows
 * and decides what the camera does; touches outside its buttons also move the map.
 */
public class VedatMap implements View.OnTouchListener, View.OnAttachStateChangeListener {
	private static final String STYLE = "https://tiles.openfreemap.org/styles/dark";
	private static final String ME = "vedat-me";
	private static final String ROUTE = "vedat-route";
	private static final String ARROW = "vedat-arrow";
	private static final String AREA = "vedat-area";
	private static final String LOOK = "vedat/harita.json";
	private static final String NOTHING = "{\"type\":\"FeatureCollection\",\"features\":[]}";

	private final View page;
	private final Consumer<String> events;
	private final List<RectF> buttons = new ArrayList<>();
	private MapView view;
	private MapLibreMap map;
	private Style style;
	private boolean resumed;
	/** When the view was moved at once for another screen; 0 after its first picture there. */
	private long jumped;
	private boolean redrawn;
	private boolean pan;
	private boolean gesture;
	private boolean unsupported;
	/** The downloaded map's style that is shown while there is no internet, null for the online one. */
	private String offline;
	private long differsSince;
	private String route;
	private int color = 0xff2f8cff;
	/** The car screen's map screen draws the position arrow twice the size, inside a glowing ring. */
	private boolean bigArrow;
	private double lat = Double.NaN;
	private double lon;
	private double heading = Double.NaN;
	/** How far off the position may be, in meters; 0 when it is not worth showing. */
	private double accuracy;
	private String area = "";
	private double bearingTold = Double.NaN;
	private long bearingTime;
	private static JSONArray look;

	/** @param events runs a piece of JavaScript in the page */
	@SuppressLint("ClickableViewAccessibility")
	public VedatMap(View page, Consumer<String> events) {
		this.page = page;
		this.events = events;
		page.setOnTouchListener(this);
		page.addOnAttachStateChangeListener(this);
	}

	private void state(String s) {
		events.accept("window.vedatMapState&&vedatMapState('" + s + "')");
	}

	/** Called every second while the map is on screen. */
	public void show(boolean pan) {
		this.pan = pan;

		if (unsupported) {
			state("unsupported");
			return;
		}

		if (view == null) {
			try {
				create();
			} catch (Throwable ex) {
				// a phone or car screen that can't draw it must not take the app down
				Log.e(ex, "Failed to create the map");
				if (view != null) ((ViewGroup) page.getParent()).removeView(view);
				view = null;
				unsupported = true;
				state("unsupported");
				return;
			}
		}

		if (!resumed) {
			view.onStart();
			view.onResume();
			resumed = true;
		}

		view.setVisibility(View.VISIBLE);
		page.setBackgroundColor(Color.TRANSPARENT);
		chooseStyle();
		// the page may have been loaded again and not know the state
		if ((style != null) && !waiting()) state("ready");
		if (!Double.isNaN(bearingTold) && (map != null)) events.accept(
				"window.vedatBearing&&vedatBearing(" + Math.round(bearingTold) + ")");
	}

	/** The view still holds the picture of the screen before. Never waits longer than half a second. */
	private boolean waiting() {
		if ((jumped != 0) && (SystemClock.elapsedRealtime() - jumped > 500)) jumped = 0;
		return jumped != 0;
	}

	/** The first picture of the new screen is drawn: now the page may open its window to the map. */
	private void drawn() {
		if (jumped == 0) return;
		page.post(() -> {
			if ((jumped == 0) || !resumed || (style == null)) return;

			if (!redrawn) {
				// this one may have been begun before the move
				redrawn = true;
				map.triggerRepaint();
				return;
			}

			jumped = 0;
			state("fresh");
		});
	}

	private void create() {
		Context ctx = page.getContext();
		MapLibre.getInstance(ctx.getApplicationContext());
		// a texture, so that it composes under the see-through page and on the car screen
		MapLibreMapOptions options = MapLibreMapOptions.createFromAttributes(ctx).textureMode(true);
		// what is seen before the first picture: the map's own ground, not the light default
		options.foregroundLoadColor(0xff070b14);
		view = new MapView(ctx, options);
		((ViewGroup) page.getParent()).addView(view, 0, new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		view.onCreate(null);
		view.addOnDidFinishRenderingFrameListener((fully, encoding, rendering) -> drawn());
		view.addOnDidFailLoadingMapListener(message -> {
			Log.e("Map failed to load: ", message);
			if (style == null) state("error");
		});
		state("loading");
		view.getMapAsync(m -> {
			map = m;
			m.getUiSettings().setLogoEnabled(false);
			m.getUiSettings().setAttributionEnabled(false);
			m.getUiSettings().setCompassEnabled(false);
			m.addOnCameraMoveStartedListener(reason -> {
				if (pan && (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE))
					events.accept("window.vedatMapMoved&&vedatMapMoved()");
			});
			// the page's compass shows how the map is turned
			m.addOnCameraMoveListener(() -> bearing(false));
			m.addOnCameraIdleListener(() -> bearing(true));
			m.addOnMapLongClickListener(p -> {
				if (!pan) return false;
				events.accept("window.vedatMapLong&&vedatMapLong(" + p.getLongitude() + "," +
						p.getLatitude() + ")");
				return true;
			});
			m.moveCamera(CameraUpdateFactory.newCameraPosition(new CameraPosition.Builder()
					.target(new LatLng(39, 35.2)).zoom(5).build()));
			load();
		});
	}

	private void bearing(boolean last) {
		if (map == null) return;
		double b = map.getCameraPosition().bearing;
		long now = SystemClock.elapsedRealtime();
		double d = Math.abs(b - bearingTold) % 360;
		if (!Double.isNaN(bearingTold) && (Math.min(d, 360 - d) < (last ? 0.5 : 2))) return;
		if (!last && (now - bearingTime < 150)) return;
		bearingTold = b;
		bearingTime = now;
		events.accept("window.vedatBearing&&vedatBearing(" + Math.round(b) + ")");
	}

	/** Loads the style, again after a failure. */
	public void load() {
		if (map == null) return;
		style = null;
		state("loading");
		offline = wantedStyle();
		String json = (offline == null) ? null : VedatOffline.read(offline);
		Style.Builder builder = (json == null) ? new Style.Builder().fromUri(STYLE) :
				new Style.Builder().fromJson(json);
		map.setStyle(builder, s -> {
			style = s;
			dress(s, page.getContext());
			area = "";
			add(s);
			drawMe();
			drawRoute();
			state("ready");
		});
	}

	/** The downloaded area to draw from: only without internet, the one around the car if there is one. */
	private String wantedStyle() {
		Context ctx = page.getContext();
		return VedatOffline.isOnline(ctx) ? null : VedatOffline.styleAt(ctx, lat, lon);
	}

	/** Changes between the online map and the downloaded one, and tells the page what is covered. */
	private void chooseStyle() {
		Context ctx = page.getContext();
		boolean online = VedatOffline.isOnline(ctx);
		events.accept("window.vedatCover=" + (!online && VedatOffline.covers(ctx, lat, lon)));
		if (map == null) return;

		String wanted = wantedStyle();

		if (Objects.equals(offline, wanted) || sameStyle(offline, wanted)) {
			// another area with the same map: nothing to load again
			offline = wanted;
			differsSince = 0;
		} else if (differsSince == 0) {
			differsSince = SystemClock.elapsedRealtime();
		} else if (SystemClock.elapsedRealtime() - differsSince > 4000) {
			// not for a short loss of the connection, the map would blink
			differsSince = 0;
			load();
		}
	}

	private static boolean sameStyle(String a, String b) {
		if ((a == null) || (b == null)) return false;
		String text = VedatOffline.read(a);
		return (text != null) && text.equals(VedatOffline.read(b));
	}

	/**
	 * The look of every Vedat map: the rules of assets/vedat/harita.json over the ready made style, the
	 * online one and the downloaded one alike.
	 */
	private static void dress(Style s, Context ctx) {
		try {
			if (look == null) look = new JSONObject(read(ctx)).getJSONArray("rules");
			List<Layer> layers = s.getLayers();

			for (int i = 0; i < look.length(); i++) {
				JSONObject rule = look.getJSONObject(i);
				Pattern id = Pattern.compile(rule.getString("id"));
				JSONObject set = rule.getJSONObject("set");
				List<PropertyValue<?>> values = new ArrayList<>();

				for (Iterator<String> it = set.keys(); it.hasNext(); ) {
					String name = it.next();
					PropertyValue<?> v = property(name, set.get(name));
					if (v == null) Log.e("Unknown map property: ", name);
					else values.add(v);
				}

				PropertyValue<?>[] a = values.toArray(new PropertyValue<?>[0]);
				for (Layer l : layers) {
					if (id.matcher(l.getId()).find()) l.setProperties(a);
				}
			}
		} catch (IOException | JSONException | RuntimeException ex) {
			// the map still works, only with the ready made colours
			Log.e(ex, "Failed to apply the map's look");
		}
	}

	private static String read(Context ctx) throws IOException {
		try (InputStream in = ctx.getAssets().open(LOOK)) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[4096];
			for (int n = in.read(buf); n != -1; n = in.read(buf)) out.write(buf, 0, n);
			return out.toString("UTF-8");
		}
	}

	/** One property of the style: a text, a number or an expression. */
	private static PropertyValue<?> property(String name, Object v) {
		if (v instanceof JSONArray) {
			Expression e = Expression.raw(v.toString());
			return switch (name) {
				case "line-color" -> lineColor(e);
				case "line-width" -> lineWidth(e);
				case "line-sort-key" -> lineSortKey(e);
				case "text-field" -> textField(e);
				case "text-color" -> textColor(e);
				case "text-size" -> textSize(e);
				case "symbol-sort-key" -> symbolSortKey(e);
				default -> null;
			};
		}

		if (v instanceof Number) {
			Float f = ((Number) v).floatValue();
			return switch (name) {
				case "fill-opacity" -> fillOpacity(f);
				case "line-opacity" -> lineOpacity(f);
				case "icon-opacity" -> iconOpacity(f);
				case "symbol-spacing" -> symbolSpacing(f);
				case "text-size" -> textSize(f);
				case "text-padding" -> textPadding(f);
				case "text-max-angle" -> textMaxAngle(f);
				case "text-letter-spacing" -> textLetterSpacing(f);
				case "text-halo-width" -> textHaloWidth(f);
				case "text-halo-blur" -> textHaloBlur(f);
				default -> null;
			};
		}

		String t = String.valueOf(v);
		return switch (name) {
			case "background-color" -> backgroundColor(t);
			case "fill-color" -> fillColor(t);
			case "fill-outline-color" -> fillOutlineColor(t);
			case "line-color" -> lineColor(t);
			case "line-cap" -> lineCap(t);
			case "line-join" -> lineJoin(t);
			case "text-color" -> textColor(t);
			case "text-halo-color" -> textHaloColor(t);
			case "text-transform" -> textTransform(t);
			case "text-pitch-alignment" -> textPitchAlignment(t);
			default -> null;
		};
	}

	private void add(Style s) {
		s.addImage(ARROW, arrow());
		s.addSource(new GeoJsonSource(ROUTE));
		s.addSource(new GeoJsonSource(AREA));
		s.addSource(new GeoJsonSource(ME));
		// how exact the position is: a faint disc on the ground with a thin edge
		s.addLayer(new FillLayer(AREA, AREA).withProperties(fillColor(hex(color)), fillOpacity(0.10f)));
		s.addLayer(new LineLayer(AREA + "-edge", AREA).withProperties(lineColor(hex(color)),
				lineWidth(1.2f), lineOpacity(0.45f)));
		s.addLayer(new LineLayer(ROUTE + "-casing", ROUTE).withProperties(lineColor("#000000"),
				lineWidth(11f), lineCap(Property.LINE_CAP_ROUND), lineJoin(Property.LINE_JOIN_ROUND)));
		s.addLayer(new LineLayer(ROUTE, ROUTE).withProperties(lineColor(hex(color)), lineWidth(7f),
				lineCap(Property.LINE_CAP_ROUND), lineJoin(Property.LINE_JOIN_ROUND)));
		s.addLayer(new SymbolLayer(ME, ME).withProperties(iconImage(ARROW), iconAllowOverlap(true),
				iconIgnorePlacement(true), iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
				iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP)));
	}

	public void setBigArrow(boolean big) {
		if (bigArrow == big) return;
		bigArrow = big;
		if (style != null) style.addImage(ARROW, arrow());
	}

	/**
	 * The position arrow of every map: blue with a white edge, in a soft neon light and a thin ring
	 * whose bright front part shows the direction. The car's map screen has it larger.
	 */
	private Bitmap arrow() {
		float d = page.getResources().getDisplayMetrics().density * (bigArrow ? 1f : 0.68f);
		int size = Math.round(116 * d);
		Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(bitmap);
		float m = size / 2f;
		float r = 47 * d;
		int rgb = color & 0xffffff;
		Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		// the light: strongest under the arrow, gone at the edge of the picture
		p.setShader(new RadialGradient(m, m, m, new int[]{0x7a000000 | rgb, 0x40000000 | rgb,
				0x16000000 | rgb, rgb}, new float[]{0, 0.45f, 0.8f, 1}, Shader.TileMode.CLAMP));
		c.drawCircle(m, m, m, p);
		p.setShader(null);
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeCap(Paint.Cap.ROUND);
		p.setStrokeWidth(5 * d);
		p.setColor(0x38000000 | rgb);
		c.drawCircle(m, m, r, p);
		p.setStrokeWidth(1.8f * d);
		p.setColor(0xc8000000 | rgb);
		c.drawCircle(m, m, r, p);
		p.setStrokeWidth(4.5f * d);
		p.setColor(mix(color, Color.WHITE, 0.55f));
		c.drawArc(new RectF(m - r, m - r, m + r, m + r), -116, 52, false, p);

		// on a 40 unit grid around the middle
		float u = 2 * 44 * d / 40f;
		Path path = new Path();
		path.moveTo(m, m - 16 * u);
		path.lineTo(m + 12 * u, m + 14 * u);
		path.lineTo(m, m + 8 * u);
		path.lineTo(m - 12 * u, m + 14 * u);
		path.close();
		p.setStrokeJoin(Paint.Join.ROUND);
		// a dark line under the white one keeps the arrow apart from light roads
		p.setStrokeWidth(5.6f * u);
		p.setColor(0xb0050a16);
		c.drawPath(path, p);
		p.setStrokeWidth(3.4f * u);
		p.setColor(Color.WHITE);
		c.drawPath(path, p);
		p.setStyle(Paint.Style.FILL);
		p.setShader(new LinearGradient(m - 9 * u, m - 16 * u, m + 9 * u, m + 14 * u,
				mix(color, Color.WHITE, 0.35f), mix(color, Color.BLACK, 0.25f), Shader.TileMode.CLAMP));
		c.drawPath(path, p);
		// the right half is a little darker, like a folded sheet
		Path half = new Path();
		half.moveTo(m, m - 16 * u);
		half.lineTo(m + 12 * u, m + 14 * u);
		half.lineTo(m, m + 8 * u);
		half.close();
		p.setShader(null);
		p.setColor(0x30000820);
		c.drawPath(half, p);
		return bitmap;
	}

	private static int mix(int a, int b, float part) {
		return Color.rgb(Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * part),
				Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * part),
				Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * part));
	}

	private static String hex(int color) {
		return String.format("#%06x", color & 0xffffff);
	}

	/** The route's GeoJSON geometry, null for no route. */
	public void setRoute(String geometry, int color) {
		boolean recolor = this.color != color;
		boolean changed = (geometry == null) ? (route != null) : !geometry.equals(route);
		this.color = color;
		route = geometry;
		if (style == null) return;

		if (recolor) {
			style.addImage(ARROW, arrow());
			Layer l = style.getLayer(ROUTE);
			if (l != null) l.setProperties(lineColor(hex(color)));
			l = style.getLayer(AREA);
			if (l != null) l.setProperties(fillColor(hex(color)));
			l = style.getLayer(AREA + "-edge");
			if (l != null) l.setProperties(lineColor(hex(color)));
		}
		if (changed) drawRoute();
	}

	private void drawRoute() {
		GeoJsonSource s = style.getSourceAs(ROUTE);
		if (s == null) return;
		s.setGeoJson((route == null) ? NOTHING :
				"{\"type\":\"Feature\",\"properties\":{},\"geometry\":" + route + "}");
	}

	private void drawMe() {
		if (Double.isNaN(lat)) return;
		drawArea();
		GeoJsonSource s = style.getSourceAs(ME);
		if (s == null) return;
		s.setGeoJson("{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\"," +
				"\"coordinates\":[" + lon + "," + lat + "]}}");
		Layer l = style.getLayer(ME);
		if ((l != null) && !Double.isNaN(heading)) l.setProperties(iconRotate((float) heading));
	}

	/** The circle the car is certainly in, as the receiver reports it. */
	private void drawArea() {
		String a = NOTHING;

		// a few meters are hidden under the arrow, a very rough position would colour the whole map
		if ((accuracy >= 6) && (accuracy <= 2000)) {
			StringBuilder b = new StringBuilder(1400);
			double north = accuracy / 111195;
			double east = north / Math.max(0.05, Math.cos(Math.toRadians(lat)));

			for (int i = 0; i <= 48; i++) {
				double t = 2 * Math.PI * (i % 48) / 48;
				b.append((i == 0) ? '[' : ",[").append(String.format(Locale.ROOT, "%.6f,%.6f]",
						lon + east * Math.sin(t), lat + north * Math.cos(t)));
			}

			a = "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Polygon\"," +
					"\"coordinates\":[[" + b + "]]}}";
		}

		if (a.equals(area)) return;
		GeoJsonSource s = style.getSourceAs(AREA);
		if (s == null) return;
		area = a;
		s.setGeoJson(a);
	}

	/**
	 * The car's position and, when following, the camera.
	 *
	 * @param heading  where the car points in degrees, NaN if unknown
	 * @param accuracy of the position in meters
	 * @param north    north stays up; otherwise the map turns with the car
	 * @param padding left, top, right, bottom in CSS pixels of a page that is width wide
	 */
	public void camera(double lat, double lon, double heading, double accuracy, boolean north,
										 double zoom, double tilt, double[] padding, double width, boolean follow,
										 boolean jump) {
		this.lat = lat;
		this.lon = lon;
		this.heading = heading;
		this.accuracy = accuracy;
		if (style == null) return;
		drawMe();
		if (!follow) return;
		double f = scale(width);
		CameraUpdate to = CameraUpdateFactory.newCameraPosition(new CameraPosition.Builder()
				.target(new LatLng(lat, lon)).zoom(zoom).tilt(tilt)
				.bearing(north ? 0 : Double.isNaN(heading) ? map.getCameraPosition().bearing : heading)
				.padding(padding[0] * f, padding[1] * f, padding[2] * f, padding[3] * f).build());

		if (jump) {
			// another dial: it must not begin with the place and the angle of the one before
			jumped = SystemClock.elapsedRealtime();
			redrawn = false;
			map.moveCamera(to);
			map.triggerRepaint();
		} else if (!waiting()) {
			map.animateCamera(to, 900);
		}
	}

	/** Shows the whole route. */
	public void fit() {
		if ((style == null) || (route == null)) return;

		try {
			JSONArray points = new JSONObject(route).getJSONArray("coordinates");
			if (points.length() < 2) return;
			LatLngBounds.Builder b = new LatLngBounds.Builder();

			for (int i = 0; i < points.length(); i++) {
				JSONArray p = points.getJSONArray(i);
				b.include(new LatLng(p.getDouble(1), p.getDouble(0)));
			}

			int pad = Math.round(70 * page.getResources().getDisplayMetrics().density);
			map.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), pad), 800);
		} catch (JSONException | RuntimeException ex) {
			Log.e(ex, "Failed to show the route");
		}
	}

	/**
	 * Where on the page the map is: "left,top,width,height" in CSS pixels of a page that is width wide,
	 * null for the whole page.
	 */
	public void setBounds(String rect, double width) {
		if (view == null) return;
		int w = ViewGroup.LayoutParams.MATCH_PARENT;
		int h = ViewGroup.LayoutParams.MATCH_PARENT;
		float x = 0;
		float y = 0;
		String[] v = (rect == null) ? null : rect.split(",");

		if ((v != null) && (v.length == 4)) {
			float f = (float) scale(width);
			try {
				x = Float.parseFloat(v[0]) * f;
				y = Float.parseFloat(v[1]) * f;
				w = Math.max(1, Math.round(Float.parseFloat(v[2]) * f));
				h = Math.max(1, Math.round(Float.parseFloat(v[3]) * f));
			} catch (NumberFormatException ignore) {
				return;
			}
		}

		ViewGroup.LayoutParams p = view.getLayoutParams();

		if ((p.width != w) || (p.height != h)) {
			p.width = w;
			p.height = h;
			view.setLayoutParams(p);
		}

		view.setTranslationX(x);
		view.setTranslationY(y);
	}

	private double scale(double width) {
		return (width > 0) ? page.getWidth() / width : 1;
	}

	/** Where the page's buttons and panels are: touches there don't move the map. */
	public void setButtons(String rects, double width) {
		buttons.clear();
		if (rects == null) return;
		float f = (float) scale(width);

		for (String r : rects.split(";")) {
			String[] v = r.split(",");
			if (v.length != 4) continue;
			try {
				buttons.add(new RectF(Float.parseFloat(v[0]) * f, Float.parseFloat(v[1]) * f,
						Float.parseFloat(v[2]) * f, Float.parseFloat(v[3]) * f));
			} catch (NumberFormatException ignore) {
			}
		}
	}

	@SuppressLint("ClickableViewAccessibility")
	@Override
	public boolean onTouch(View v, MotionEvent e) {
		if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
			gesture = pan && resumed;
			for (RectF r : buttons) {
				if (r.contains(e.getX(), e.getY())) gesture = false;
			}
		}

		if (gesture && (view != null)) {
			MotionEvent copy = MotionEvent.obtain(e);
			view.dispatchTouchEvent(copy);
			copy.recycle();
		}

		// the page gets the touch as well
		return false;
	}

	/** Not on screen: stops drawing and downloading, keeps the map for the next time. */
	public void hide() {
		pan = false;
		gesture = false;
		if ((view == null) || !resumed) return;
		view.onPause();
		view.onStop();
		resumed = false;
		jumped = 0;
		view.setVisibility(View.INVISIBLE);
		page.setBackgroundColor(Color.WHITE);
	}

	@Override
	public void onViewAttachedToWindow(@NonNull View v) {
	}

	@Override
	public void onViewDetachedFromWindow(@NonNull View v) {
		if (view == null) return;
		hide();
		view.onDestroy();
		ViewGroup parent = (ViewGroup) view.getParent();
		if (parent != null) parent.removeView(view);
		view = null;
		map = null;
		style = null;
		bearingTold = Double.NaN;
	}
}
