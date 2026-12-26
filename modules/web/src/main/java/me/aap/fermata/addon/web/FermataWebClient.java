package me.aap.fermata.addon.web;

import static me.aap.utils.ui.activity.ActivityListener.FRAGMENT_CONTENT_CHANGED;

import android.graphics.Bitmap;
import android.net.Uri;
import android.util.TypedValue;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;

import androidx.annotation.NonNull;
import androidx.webkit.WebResourceErrorCompat;
import androidx.webkit.WebViewClientCompat;
import androidx.webkit.WebViewFeature;

import java.util.Locale;

import me.aap.fermata.addon.web.yt.YoutubeFragment;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.utils.async.Completed;
import me.aap.utils.async.FutureSupplier;
import me.aap.utils.async.Promise;
import me.aap.utils.function.BooleanConsumer;
import me.aap.utils.log.Log;

/**
 * @author Andrey Pavlenko
 */
public class FermataWebClient extends WebViewClientCompat {
	BooleanConsumer loading;

	private static void syncChrome(WebView view, String url) {
		MainActivityDelegate.getActivityDelegate(view.getContext()).onSuccess(a -> {
			if (a.getActiveFragment() instanceof WebBrowserFragment f) {
				f.updateChrome(url);
			}
		});
	}

	@Override
	public void onPageStarted(WebView view, String url, Bitmap favicon) {
		if (loading != null) {
			loading.accept(true);
		} else {
			MainActivityDelegate.getActivityDelegate(view.getContext())
					.onSuccess(a -> a.setContentLoading(new Promise<>()));
		}
		syncChrome(view, url);
		super.onPageStarted(view, url, favicon);
	}

	@Override
	public void onPageFinished(WebView view, String url) {
		FermataWebView v = (FermataWebView) view;
		FutureSupplier<MainActivityDelegate> f =
				MainActivityDelegate.getActivityDelegate(v.getContext());
		f.onSuccess(a -> a.setContentLoading(Completed.completedVoid()));

		if (loading != null) {
			loading.accept(false);
			loading = null;
		}

		super.onPageFinished(view, url);
		((FermataWebView) view).hideKeyboard();
		v.pageLoaded(url);
		syncChrome(view, url);

		// Vedat: local screens use the accent color of the theme selected in settings
		if ((url != null) && url.startsWith(WebBrowserAddon.VEDAT_PREFIX)) {
			TypedValue color = new TypedValue();
			if (view.getContext().getTheme()
					.resolveAttribute(androidx.appcompat.R.attr.colorAccent, color, true)) {
				view.evaluateJavascript(String.format(Locale.ROOT,
						"document.documentElement.style.setProperty('--accent','#%06X')",
						color.data & 0xFFFFFF), null);
			}
		}
		f.onSuccess(a -> a.fireBroadcastEvent(FRAGMENT_CONTENT_CHANGED));
	}

	@Override
	public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
		super.doUpdateVisitedHistory(view, url, isReload);
		((FermataWebView) view).urlChanged(url);
		syncChrome(view, url);
	}

	@Override
	public boolean shouldOverrideUrlLoading(@NonNull WebView view,
																					@NonNull WebResourceRequest request) {
		// Vedat: local screen buttons that open app screens
		if ("vedat".equals(request.getUrl().getScheme())) {
			String page = view.getUrl();
			if ((page != null) && page.startsWith(WebBrowserAddon.VEDAT_PREFIX)) {
				String host = request.getUrl().getHost();
				int id = "settings".equals(host) ? me.aap.fermata.R.id.settings_fragment :
						"tv".equals(host) ? me.aap.fermata.R.id.tv_fragment :
								me.aap.fermata.R.id.folders_fragment;
				MainActivityDelegate.getActivityDelegate(view.getContext())
						.onSuccess(a -> a.showFragment(id));
			}
			return true;
		}

		if (isYoutubeUri(request.getUrl())) {
			try {
				MainActivityDelegate a =
						MainActivityDelegate.getActivityDelegate(view.getContext()).peek();
				if (a == null) return false;
				if (!(a.showFragment(me.aap.fermata.R.id.youtube_fragment) instanceof YoutubeFragment f))
					return false;
				f.loadUrl(request.getUrl().toString());
				return true;
			} catch (IllegalArgumentException ex) {
				Log.d(ex);
			}
		}

		return false;
	}

	public static boolean isYoutubeUri(Uri uri) {
		String host = uri.getHost();
		return ((host != null) && ((host.endsWith("youtube.com") && !host.endsWith("tv.youtube.com")) ||
				host.equals("youtu.be")));
	}

	@Override
	public void onReceivedError(@NonNull WebView view, @NonNull WebResourceRequest request,
															@NonNull WebResourceErrorCompat error) {
		if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_RESOURCE_ERROR_GET_DESCRIPTION)) {
			Log.e("Web error received: " + error.getDescription());
		} else {
			Log.e("Web error received");
		}

		super.onReceivedError(view, request, error);
	}
}
