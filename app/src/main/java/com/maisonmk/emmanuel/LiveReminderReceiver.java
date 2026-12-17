package com.maisonmk.emmanuel;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.atomic.AtomicBoolean;

/** Fires the "class starts soon" / "class is starting" notifications. */
public class LiveReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(final Context c, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            LiveReminder.restore(c);
            return;
        }
        if (intent == null || !LiveReminder.ACTION.equals(action)) return;

        final Context app = c.getApplicationContext();
        final Session session = new Session(app);
        if (!session.isLoggedIn()) return;

        final int id = intent.getIntExtra("id", 0);
        final int kind = intent.getIntExtra("kind", 0);
        final String title = intent.getStringExtra("title");
        final long start = intent.getLongExtra("start", 0);
        final PendingResult pr = goAsync();
        final AtomicBoolean done = new AtomicBoolean(false);

        // Safety net: if the server does not answer within 7 seconds, show the reminder anyway.
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (done.getAndSet(true)) return;
                notifyNow(app, id, kind, title);
                pr.finish();
            }
        }, 7000);

        new Thread(new Runnable() {
            @Override
            public void run() {
                // Ask the server first: the class may have been cancelled or moved meanwhile.
                boolean stillValid = true;
                try {
                    JSONObject r = ApiClient.get("live_classes.php", session.token());
                    JSONArray list = r.optJSONArray("classes");
                    if (r.optBoolean("ok", false) && list != null) {
                        LiveReminder.sync(app, list);   // also fixes the other alarms
                        stillValid = false;
                        for (int i = 0; i < list.length(); i++) {
                            JSONObject o = list.getJSONObject(i);
                            if (o.optInt("id") == id && o.optLong("starts_ts") == start) {
                                stillValid = true;
                                break;
                            }
                        }
                    }
                } catch (Exception offline) {
                    // no internet: show the reminder anyway
                }
                if (done.getAndSet(true)) return;       // the safety net already answered
                if (stillValid) notifyNow(app, id, kind, title);
                pr.finish();
            }
        }).start();
    }

    private static void notifyNow(Context app, int id, int kind, String title) {
        String body = kind == 0
                ? "Starts in 15 minutes. Tap to join."
                : "Your live class is starting now. Tap to join.";
        NotificationHelper.show(app, 9000 + id * 2 + kind, "live",
                title == null || title.length() == 0 ? "Live class" : title, body);
    }
}
