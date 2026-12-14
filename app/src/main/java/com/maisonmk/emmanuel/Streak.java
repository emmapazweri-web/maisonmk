package com.maisonmk.emmanuel;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.Locale;

/**
 * Study streak: how many days in a row the student opened a lesson (video, PDF or quiz).
 * Kept per student on this phone. Stored as "lastDay|current|best".
 */
public final class Streak {

    private Streak() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("study_streak", Context.MODE_PRIVATE);
    }

    private static String key(Context c) {
        return "s|" + new Session(c).email();
    }

    private static String day(Calendar cal) {
        return String.format(Locale.US, "%04d-%02d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }

    private static String today() {
        return day(Calendar.getInstance());
    }

    private static String yesterday() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -1);
        return day(c);
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private static String[] read(Context c) {
        String s = prefs(c).getString(key(c), "");
        String[] p = s.split("\\|");
        if (p.length < 3) return new String[]{"", "0", "0"};
        return p;
    }

    /** The student studied right now: extends the streak once per day. */
    public static void touch(Context c) {
        String[] p = read(c);
        String t = today();
        if (t.equals(p[0])) return;
        int cur = num(p[1]);
        int best = num(p[2]);
        cur = yesterday().equals(p[0]) ? cur + 1 : 1;
        if (cur > best) best = cur;
        prefs(c).edit().putString(key(c), t + "|" + cur + "|" + best).apply();
    }

    /** Days in a row, counting today; 0 when the streak is broken. */
    public static int current(Context c) {
        String[] p = read(c);
        if (today().equals(p[0]) || yesterday().equals(p[0])) return num(p[1]);
        return 0;
    }

    public static int best(Context c) {
        return num(read(c)[2]);
    }

    public static boolean studiedToday(Context c) {
        return today().equals(read(c)[0]);
    }
}
