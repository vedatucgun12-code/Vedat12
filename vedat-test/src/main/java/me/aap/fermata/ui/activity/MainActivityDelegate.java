package me.aap.fermata.ui.activity;

/** Test stand-in: the phone activity, permissions are granted at install. */
public class MainActivityDelegate {
	public boolean isCarActivityNotMirror() {
		return false;
	}

	public Permissions getAppActivity() {
		return p -> {};
	}

	public interface Permissions {
		void checkPermissions(String... permissions);
	}
}
