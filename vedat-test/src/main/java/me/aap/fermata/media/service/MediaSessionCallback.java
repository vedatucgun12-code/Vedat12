package me.aap.fermata.media.service;

import me.aap.fermata.media.engine.MediaEngine;

/** Test stand-in: a player that is always playing. */
public class MediaSessionCallback {
	public final MediaEngine engine = new MediaEngine();

	public MediaEngine getEngine() {
		return engine;
	}

	public boolean isPlaying() {
		return true;
	}
}
