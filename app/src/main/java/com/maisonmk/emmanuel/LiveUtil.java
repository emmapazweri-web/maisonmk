package com.maisonmk.emmanuel;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Small helpers shared by the live class screens: times, countdowns and opening the link. */
public final class LiveUtil {

    /** The Join button becomes active this long before the start. */
    public static final long EARLY_MS = 15L * 60L * 1000L;

    public static final int UPCOMING = 0;   // more than 15 minutes away
    public static final int OPENING = 1;    // starts within 15 minutes
    public static final int LIVE = 2;       // running now
    public static final int ENDED = 3;

    private LiveUtil() {
    }

    public static Locale localeFor(Context c) {
        String code = LanguageManager.getLanguage(c);
        if ("fr".equals(code)) return Locale.FRENCH;
        if ("sw".equals(code)) return new Locale("sw");
        return Locale.ENGLISH;      // English, and Kirundi (no system date names for it)
    }

    public static int state(long startTs, int durMin, long nowMs) {
        long start = startTs * 1000L;
        long end = start + durMin * 60000L;
        if (nowMs >= end) return ENDED;
        if (nowMs >= start) return LIVE;
        if (start - nowMs <= EARLY_MS) return OPENING;
        return UPCOMING;
    }

    /** "Thu 17 Dec  -  18:00 - 19:00" in the phone's own time zone. */
    public static String when(Context c, long startTs, int durMin) {
        Locale l = localeFor(c);
        Date s = new Date(startTs * 1000L);
        Date e = new Date((startTs + durMin * 60L) * 1000L);
        SimpleDateFormat day = new SimpleDateFormat("EEE d MMM", l);
        SimpleDateFormat hm = new SimpleDateFormat("HH:mm", l);
        String d = day.format(s);
        if (d.length() > 0) d = Character.toUpperCase(d.charAt(0)) + d.substring(1);
        return d + "  \u00B7  " + hm.format(s) + " \u2013 " + hm.format(e);
    }

    /** "Live now", "Starts in 2 h 15 min", "Ended" ... */
    public static String countdown(Context c, long startTs, int durMin, long nowMs) {
        int st = state(startTs, durMin, nowMs);
        if (st == ENDED) return LanguageManager.tr(c, "Ended");
        if (st == LIVE) return LanguageManager.tr(c, "Live now");
        long mins = (startTs * 1000L - nowMs + 59999L) / 60000L;
        String pre = LanguageManager.tr(c, "Starts in") + " ";
        if (mins < 60) return pre + mins + " min";
        long hours = mins / 60;
        if (hours < 24) {
            long rest = mins % 60;
            return pre + hours + " h" + (rest > 0 ? " " + rest + " min" : "");
        }
        long days = hours / 24;
        return pre + days + " " + LanguageManager.tr(c, days == 1 ? "day" : "days");
    }

    /** Opens the Google Meet link (the Meet app if installed, otherwise the browser). */
    public static void join(Activity a, String link) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(link));
            a.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(a, LanguageManager.tr(a, "No app can open this link."), Toast.LENGTH_LONG).show();
        }
    }
}
