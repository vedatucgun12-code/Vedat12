package me.aap.fermata.ui.view;

import static org.maplibre.android.style.layers.PropertyFactory.backgroundColor;
import static org.maplibre.android.style.layers.PropertyFactory.fillColor;
import static org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap;
import static org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement;
import static org.maplibre.android.style.layers.PropertyFactory.iconImage;
import static org.maplibre.android.style.layers.PropertyFactory.iconPitchAlignment;
import static org.maplibre.android.style.layers.PropertyFactory.iconRotate;
import static org.maplibre.android.style.layers.PropertyFactory.iconRotationAlignment;
import static org.maplibre.android.style.layers.PropertyFactory.lineCap;
import static org.maplibre.android.style.layers.PropertyFactory.lineColor;
import static org.maplibre.android.style.layers.PropertyFactory.lineJoin;
import static org.maplibre.android.style.layers.PropertyFactory.lineWidth;
import static org.maplibre.android.style.layers.PropertyFactory.textColor;
import static org.maplibre.android.style.layers.PropertyFactory.textField;
import static org.maplibre.android.style.layers.PropertyFactory.textHaloColor;
import static org.maplibre.android.style.layers.PropertyFactory.textHaloWidth;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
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
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapLibreMapOptions;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.layers.BackgroundLayer;
import org.maplibre.android.style.layers.FillLayer;
import org.maplibre.android.style.layers.Layer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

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
	private static final String NOTHING = "{\"type\":\"FeatureCollection\",\"features\":[]}";

	private final View page;
	private final Consumer<String> events;
	private final List<RectF> buttons = new ArrayList<>();
	private MapView view;
	private MapLibreMap map;
	private Style style;
	private boolean resumed;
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
		if (style != null) state("ready");
	}

	private void create() {
		Context ctx = page.getContext();
		MapLibre.getInstance(ctx.getApplicationContext());
		// a texture, so that it composes under the see-through page and on the car screen
		MapLibreMapOptions options = MapLibreMapOptions.createFromAttributes(ctx).textureMode(true);
		view = new MapView(ctx, options);
		((ViewGroup) page.getParent()).addView(view, 0, new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		view.onCreate(null);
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
			darken(s);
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

	/** Darker than the ready made style: near black ground, grey roads, readable names. */
	private static void darken(Style s) {
		for (Layer l : s.getLayers()) {
			String id = l.getId();

			if (l instanceof BackgroundLayer) {
				l.setProperties(backgroundColor("#0b0c0e"));
			} else if (l instanceof FillLayer f) {
				String src = f.getSourceLayer();
				l.setProperties(fillColor("water".equals(src) ? "#0f1722" :
						"building".equals(src) ? "#1a1c21" : "#0e0f11"));
			} else if (l instanceof LineLayer line) {
				if (!"transportation".equals(line.getSourceLayer())) continue;
				l.setProperties(lineColor(id.contains("casing") || id.contains("outline") ? "#07080a" :
						id.matches(".*(motorway|major|trunk|primary).*") ? "#6a727e" : "#3d424b"));
			} else if (l instanceof SymbolLayer symbol) {
				String src = symbol.getSourceLayer();
				boolean place = "place".equals(src);
				if (!place && !"transportation_name".equals(src) && !"water_name".equals(src)) continue;
				l.setProperties(textColor(place ? "#f2f4f8" : "#c9ced8"), textHaloColor("#050607"),
						textHaloWidth(1.4f));
				if (!id.contains("shield") && !id.contains("ref")) {
					l.setProperties(textField(Expression.coalesce(Expression.get("name:tr"),
							Expression.get("name"))));
				}
			}
		}
	}

	private void add(Style s) {
		s.addImage(ARROW, arrow());
		s.addSource(new GeoJsonSource(ROUTE));
		s.addSource(new GeoJsonSource(ME));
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

	/** Twice the arrow's size, in a soft ring whose bright front part shows the direction. */
	private Bitmap bigArrow() {
		float d = page.getResources().getDisplayMetrics().density;
		int size = Math.round(116 * d);
		Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(bitmap);
		float m = size / 2f;
		float r = 48 * d;
		int rgb = color & 0xffffff;
		Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		p.setStyle(Paint.Style.FILL);
		p.setColor(0x1f000000 | rgb);
		c.drawCircle(m, m, r, p);
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeCap(Paint.Cap.ROUND);
		// the glow: wide and faint under thin and clear
		float[] width = {12, 7, 2};
		int[] alpha = {0x1c000000, 0x3a000000, 0xb0000000};
		for (int i = 0; i < width.length; i++) {
			p.setStrokeWidth(width[i] * d);
			p.setColor(alpha[i] | rgb);
			c.drawCircle(m, m, r, p);
		}
		p.setStrokeWidth(4 * d);
		p.setColor(0xff000000 | rgb);
		c.drawArc(new RectF(m - r, m - r, m + r, m + r), -122, 64, false, p);

		// the same shape as the small arrow, on a 40 unit grid around the middle
		float u = 2 * 44 * d / 40f;
		Path path = new Path();
		path.moveTo(m, m - 16 * u);
		path.lineTo(m + 12 * u, m + 14 * u);
		path.lineTo(m, m + 8 * u);
		path.lineTo(m - 12 * u, m + 14 * u);
		path.close();
		p.setStyle(Paint.Style.FILL);
		p.setColor(Color.WHITE);
		c.drawPath(path, p);
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeJoin(Paint.Join.ROUND);
		p.setStrokeWidth(2 * u);
		p.setColor(color);
		c.drawPath(path, p);
		return bitmap;
	}

	private Bitmap arrow() {
		if (bigArrow) return bigArrow();
		float d = page.getResources().getDisplayMetrics().density;
		int size = Math.round(44 * d);
		Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(bitmap);
		float u = size / 40f;
		Path path = new Path();
		path.moveTo(20 * u, 4 * u);
		path.lineTo(32 * u, 34 * u);
		path.lineTo(20 * u, 28 * u);
		path.lineTo(8 * u, 34 * u);
		path.close();
		Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		p.setColor(Color.WHITE);
		c.drawPath(path, p);
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeWidth(2 * u);
		p.setColor(color);
		c.drawPath(path, p);
		return bitmap;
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
		GeoJsonSource s = style.getSourceAs(ME);
		if (s == null) return;
		s.setGeoJson("{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\"," +
				"\"coordinates\":[" + lon + "," + lat + "]}}");
		Layer l = style.getLayer(ME);
		if ((l != null) && !Double.isNaN(heading)) l.setProperties(iconRotate((float) heading));
	}

	/**
	 * The car's position and, when following, the camera.
	 *
	 * @param heading degrees, NaN to keep the map's direction
	 * @param padding left, top, right, bottom in CSS pixels of a page that is width wide
	 */
	public void camera(double lat, double lon, double heading, double zoom, double tilt,
										 double[] padding, double width, boolean follow) {
		this.lat = lat;
		this.lon = lon;
		this.heading = heading;
		if (style == null) return;
		drawMe();
		if (!follow) return;
		double f = scale(width);
		map.animateCamera(CameraUpdateFactory.newCameraPosition(new CameraPosition.Builder()
				.target(new LatLng(lat, lon)).zoom(zoom).tilt(tilt)
				.bearing(Double.isNaN(heading) ? map.getCameraPosition().bearing : heading)
				.padding(padding[0] * f, padding[1] * f, padding[2] * f, padding[3] * f).build()), 900);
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
	}
}
