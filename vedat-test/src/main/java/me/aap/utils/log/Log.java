package me.aap.utils.log;

/** Test stand-in for the app's logger. */
public class Log {
	private static String join(Object[] a) {
		StringBuilder b = new StringBuilder();
		for (Object o : a) b.append(o);
		return b.toString();
	}

	public static void e(Object... a) {
		android.util.Log.e("VEDATAPP", join(a));
	}

	public static void e(Throwable t, Object... a) {
		android.util.Log.e("VEDATAPP", join(a), t);
	}

	public static void d(Object... a) {
		android.util.Log.d("VEDATAPP", join(a));
	}

	public static void d(Throwable t, Object... a) {
		android.util.Log.d("VEDATAPP", join(a), t);
	}
}
