package me.aap.fermata.media.engine;

/** Test stand-in for the app's player engine: only what the voice uses. */
public class MediaEngine {
	public boolean ducked;
	public int ducks;

	public void duck(boolean on) {
		ducked = on;
		if (on) ducks++;
	}
}
