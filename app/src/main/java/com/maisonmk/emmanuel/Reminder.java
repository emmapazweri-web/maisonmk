package com.maisonmk.emmanuel;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/** The daily "time to study" reminder: on by default at 18:00, the student can change it in Settings. */
public final class Reminder {

    public static final String ACTION = "com.maisonmk.emmanuel.STUDY_REMINDER";
    private static final int REQ = 7301;

    private Reminder() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("study_reminder", Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context c) {
        return prefs(c).getBoolean("on", true);
    }

    public static int hour(Context c) {
        return prefs(c).getInt("hour", 18);
    }

    public static int minute(Context c) {
        return prefs(c).getInt("minute", 0);
    }

    public static void set(Context c, boolean on, int hour, int minute) {
        prefs(c).edit().putBoolean("on", on).putInt("hour", hour).putInt("minute", minute).apply();
        schedule(c);
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, ReminderReceiver.class);
        i.setAction(ACTION);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c.getApplicationContext(), REQ, i, flags);
    }

    /** (Re)plans the daily alarm from the saved settings. Safe to call as often as needed. */
    public static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getApplicationContext().getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = pending(c);
        am.cancel(pi);
        if (!isEnabled(c)) return;

        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, hour(c));
        t.set(Calendar.MINUTE, minute(c));
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis()) t.add(Calendar.DAY_OF_YEAR, 1);
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY, pi);
    }
}
