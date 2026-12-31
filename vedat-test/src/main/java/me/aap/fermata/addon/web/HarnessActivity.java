package me.aap.fermata.addon.web;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.GeolocationPermissions;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.view.VedatOffline;

/** The app's page in a real WebView, with the map related part of VedatBridge. */
public class HarnessActivity extends Activity {
	public WebView web;
	public final me.aap.fermata.media.service.MediaSessionCallback player =
			new me.aap.fermata.media.service.MediaSessionCallback();
	private final MainActivityDelegate delegate = new MainActivityDelegate();

	@Override
	protected void onCreate(Bundle state) {
		super.onCreate(state);
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
		FrameLayout root = new FrameLayout(this);
		web = new WebView(this);
		web.getSettings().setJavaScriptEnabled(true);
		web.getSettings().setDomStorageEnabled(true);
		web.getSettings().setGeolocationEnabled(true);
		web.getSettings().setAllowFileAccess(true);
		web.setWebChromeClient(new WebChromeClient() {
			@Override
			public void onGeolocationPermissionsShowPrompt(String origin,
																										 GeolocationPermissions.Callback cb) {
				cb.invoke(origin, true, false);
			}
		});
		web.setWebViewClient(new WebViewClient() {
			@Override
			public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
				Uri uri = request.getUrl();
				if (!"vedat".equals(uri.getScheme())) return false;
				String cmd = String.valueOf(uri.getHost());

				switch (cmd) {
					case "drive" -> VedatDrive.run(view, delegate,
							"1".equals(uri.getQueryParameter("on")) && view.isShown());
					case "map" -> VedatDrive.map(view, uri);
					case "cam" -> VedatDrive.camera(view, uri);
					case "net" -> VedatDrive.request(view, uri);
					case "say" -> VedatVoice.say(view, player, uri.getQueryParameter("t"),
							Double.parseDouble(uri.getQueryParameter("v")));
					case "hush" -> VedatVoice.hush();
					case "off" -> VedatOffline.handle(view.getContext(), uri,
							js -> view.evaluateJavascript(js, null));
					default -> {}
				}
				return true;
			}
		});
		root.addView(web, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));
		setContentView(root);
		String url = getIntent().getStringExtra("url");
		web.loadUrl(url == null ? WebBrowserAddon.HOME_URL : url);
	}
}
