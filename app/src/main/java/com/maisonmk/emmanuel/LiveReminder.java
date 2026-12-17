package com.maisonmk.emmanuel;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Local reminders for live classes: one alarm 15 minutes before and one at the start.
 * They work without internet and without push. The schedule is re-planned every time the
 * app loads the class list, and after the phone restarts (from the saved copy).
 */
public final class LiveReminder {

    public static final String ACTION = "com.maisonmk.emmanuel.LIVE_REMINDER";
    private static final String PREFS = "live_reminders";
    private static final String KEY_CACHE = "cache";

    private LiveReminder() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static PendingIntent pending(Context c, int id, int kind, String title, long startTs, boolean create) {
        Intent i = new Intent(c, LiveReminderReceiver.class);
        i.setAction(ACTION);
        i.setData(Uri.parse("mklive://class/" + id + "/" + kind));   // makes each alarm unique
        i.putExtra("id", id);
        i.putExtra("kind", kind);
        i.putExtra("title", title);
        i.putExtra("start", startTs);
        int flags = create ? PendingIntent.FLAG_UPDATE_CURRENT : PendingIntent.FLAG_NO_CREATE;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c.getApplicationContext(), id * 2 + kind, i, flags);
    }

    private static void cancelFor(Context c, AlarmManager am, int id) {
        for (int kind = 0; kind < 2; kind++) {
            PendingIntent pi = pending(c, id, kind, "", 0, false);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
    }

    /** Replaces all planned alarms by the ones for this list of classes (JSON from the server). */
    public static void sync(Context c, JSONArray classes) {
        Context app = c.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null || classes == null) return;

        // 1. cancel what was planned before
        String old = prefs(app).getString(KEY_CACHE, "");
        if (old.length() > 0) {
            try {
                JSONArray prev = new JSONArray(old);
                for (int i = 0; i < prev.length(); i++) {
                    cancelFor(app, am, prev.getJSONObject(i).optInt("id"));
                }
            } catch (Exception ignored) {
            }
        }

        // 2. plan the upcoming ones, and keep a small copy for after a restart
        JSONArray keep = new JSONArray();
        long now = System.currentTimeMillis();
        for (int i = 0; i < classes.length(); i++) {
            JSONObject o = classes.optJSONObject(i);
            if (o == null) continue;
            int id = o.optInt("id");
            long startTs = o.optLong("starts_ts");
            String title = o.optString("title", "");
            long startMs = startTs * 1000L;
            if (id <= 0 || startMs <= now) continue;
            try {
                JSONObject k = new JSONObject();
                k.put("id", id);
                k.put("title", title);
                k.put("starts_ts", startTs);
                keep.put(k);
            } catch (Exception ignored) {
            }
            plan(app, am, id, 0, title, startTs, startMs - LiveUtil.EARLY_MS, now);
            plan(app, am, id, 1, title, startTs, startMs, now);
        }
        prefs(app).edit().putString(KEY_CACHE, keep.toString()).apply();
    }

    private static void plan(Context app, AlarmManager am, int id, int kind, String title,
                             long startTs, long atMs, long now) {
        if (atMs <= now) return;
        PendingIntent pi = pending(app, id, kind, title, startTs, true);
        if (Build.VERSION.SDK_INT >= 23) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, atMs, pi);
        }
    }

    /** After a phone restart: plan the alarms again from the saved copy. */
    public static void restore(Context c) {
        String saved = prefs(c).getString(KEY_CACHE, "");
        if (saved.length() == 0) return;
        try {
            sync(c, new JSONArray(saved));
        } catch (Exception ignored) {
        }
    }

    /** On logout: no more reminders for this account. */
    public static void clear(Context c) {
        sync(c, new JSONArray());
    }
}
