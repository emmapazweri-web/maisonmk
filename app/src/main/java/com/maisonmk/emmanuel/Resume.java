package com.maisonmk.emmanuel;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/**
 * "Pick up where you left off": remembers, per student on this phone, how far they got in a video
 * (in milliseconds) and in a PDF (page number). Keyed by the file's address, so every screen that
 * opens the same lesson shares one position.
 */
public final class Resume {

    /** Under this a video just starts from the beginning. */
    private static final int MIN_VIDEO_MS = 10 * 1000;
    /** Within this of the end the lesson counts as watched: start over next time. */
    private static final int END_MARGIN_MS = 15 * 1000;

    private Resume() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("resume_positions", Context.MODE_PRIVATE);
    }

    private static String key(Context c, String kind, String url) {
        return kind + "|" + new Session(c).email() + "|" + url;
    }

    // ------------------------------------------------------------------ video

    /** Where to continue this video, in ms; 0 = from the start. */
    public static int video(Context c, String url) {
        if (url == null || url.length() == 0) return 0;
        return prefs(c).getInt(key(c, "v", url), 0);
    }

    public static void saveVideo(Context c, String url, int posMs, int durationMs) {
        if (url == null || url.length() == 0) return;
        boolean nothingToKeep = posMs < MIN_VIDEO_MS
                || (durationMs > 0 && posMs > durationMs - END_MARGIN_MS);
        SharedPreferences.Editor e = prefs(c).edit();
        if (nothingToKeep) e.remove(key(c, "v", url));
        else e.putInt(key(c, "v", url), posMs);
        e.apply();
    }

    /** Jump to an exact moment (a saved note), even a very early one. */
    public static void setVideo(Context c, String url, int posMs) {
        if (url == null || url.length() == 0) return;
        SharedPreferences.Editor e = prefs(c).edit();
        if (posMs <= 0) e.remove(key(c, "v", url));
        else e.putInt(key(c, "v", url), posMs);
        e.apply();
    }

    public static void clearVideo(Context c, String url) {
        if (url != null) prefs(c).edit().remove(key(c, "v", url)).apply();
    }

    // ------------------------------------------------------------------ PDF

    /** The page (0-based) to open this document on; 0 = the first page. */
    public static int pdfPage(Context c, String url) {
        if (url == null || url.length() == 0) return 0;
        return prefs(c).getInt(key(c, "p", url), 0);
    }

    public static void savePdfPage(Context c, String url, int page) {
        if (url == null || url.length() == 0) return;
        SharedPreferences.Editor e = prefs(c).edit();
        if (page <= 0) e.remove(key(c, "p", url));
        else e.putInt(key(c, "p", url), page);
        e.apply();
    }

    // ------------------------------------------------------------------ text

    public static String clock(int ms) {
        int total = ms / 1000;
        int h = total / 3600;
        int m = (total % 3600) / 60;
        int s = total % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%d:%02d", m, s);
    }
}
