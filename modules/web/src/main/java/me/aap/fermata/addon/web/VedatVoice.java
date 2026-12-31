package me.aap.fermata.addon.web;

import static android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.WebView;

import java.util.Locale;

import me.aap.fermata.media.engine.MediaEngine;
import me.aap.fermata.media.service.MediaSessionCallback;
import me.aap.utils.log.Log;

/**
 * Reads the navigation instructions of the Vedat map aloud, with the phone's own text to speech in
 * Turkish. Music gets quieter while it speaks.
 */
class VedatVoice {
	private static final Handler handler = new Handler(Looper.getMainLooper());
	private static final AudioAttributes ATTRS = new AudioAttributes.Builder()
			.setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
			.setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
	private static VedatVoice instance;

	private final AudioManager audio;
	private final AudioFocusRequest focus =
			new AudioFocusRequest.Builder(AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
					.setAudioAttributes(ATTRS).build();
	private final Runnable quiet = this::finished;
	private TextToSpeech tts;
	/** "starting", "ok", "none" (no Turkish voice) or "error" */
	private String state = "starting";
	private String pending;
	private float volume = 1f;
	private int count;
	private MediaEngine ducked;
	private MediaSessionCallback cb;
	private WebView view;

	private VedatVoice(Context ctx) {
		audio = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
		tts = new TextToSpeech(ctx, status -> handler.post(() -> ready(status)));
	}

	static void say(WebView view, MediaSessionCallback cb, String text, double percent) {
		if ((text == null) || text.isEmpty() || (text.length() > 300)) return;
		if ((instance != null) && instance.state.equals("error")) instance = null;
		if (instance == null) instance = new VedatVoice(view.getContext().getApplicationContext());
		instance.view = view;
		instance.cb = cb;
		instance.volume = (float) Math.max(0.2, Math.min(1, percent / 100));
		instance.speak(text);
	}

	static void hush() {
		if (instance == null) return;
		instance.pending = null;
		if (instance.tts != null) instance.tts.stop();
		instance.finished();
	}

	private void ready(int status) {
		if (status != TextToSpeech.SUCCESS) {
			state = "error";
		} else if (tts.setLanguage(new Locale("tr", "TR")) < TextToSpeech.LANG_AVAILABLE) {
			state = "none";
		} else {
			state = "ok";
			tts.setAudioAttributes(ATTRS);
			tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
				@Override
				public void onStart(String id) {
				}

				@Override
				public void onDone(String id) {
					handler.post(() -> end(id));
				}

				@Override
				@SuppressWarnings("deprecation")
				public void onError(String id) {
					handler.post(() -> end(id));
				}
			});
		}

		report();
		String text = pending;
		pending = null;
		if (text != null) speak(text);
	}

	private void speak(String text) {
		if (state.equals("starting")) {
			pending = text;
			return;
		}

		// a voice installed meanwhile is found on the next try
		if (state.equals("none") &&
				(tts.setLanguage(new Locale("tr", "TR")) >= TextToSpeech.LANG_AVAILABLE)) {
			ready(TextToSpeech.SUCCESS);
		}

		if (!state.equals("ok")) {
			report();
			return;
		}

		try {
			audio.requestAudioFocus(focus);
			duck();
			Bundle params = new Bundle();
			params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume);
			handler.removeCallbacks(quiet);
			// if the engine never reports the end, the music must not stay quiet
			handler.postDelayed(quiet, 20000);

			// a newer instruction replaces the one that is being read
			if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, String.valueOf(++count)) !=
					TextToSpeech.SUCCESS) {
				state = "error";
				finished();
				report();
			}
		} catch (RuntimeException ex) {
			Log.e(ex, "Failed to speak");
			finished();
		}
	}

	private void duck() {
		MediaEngine eng = (cb == null) ? null : cb.getEngine();
		if ((eng == null) || (eng == ducked) || !cb.isPlaying()) return;
		eng.duck(true);
		ducked = eng;
	}

	private void end(String id) {
		if (String.valueOf(count).equals(id)) finished();
	}

	private void finished() {
		handler.removeCallbacks(quiet);
		audio.abandonAudioFocusRequest(focus);
		if (ducked == null) return;

		try {
			ducked.duck(false);
		} catch (RuntimeException ex) {
			Log.d(ex, "The player is gone");
		}

		ducked = null;
	}

	private void report() {
		if ((view == null) || state.equals("starting")) return;
		String url = view.getUrl();
		if ((url != null) && url.startsWith(WebBrowserAddon.HOME_URL))
			view.evaluateJavascript("window.vedatVoiceState&&vedatVoiceState('" + state + "')", null);
	}
}
