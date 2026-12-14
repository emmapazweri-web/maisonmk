package com.maisonmk.emmanuel;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

/** Fires the daily reminder (and re-plans it after the phone restarts). */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            Reminder.schedule(c);
            return;
        }
        if (!new Session(c).isLoggedIn()) return;
        if (!Reminder.isEnabled(c)) return;
        if (Streak.studiedToday(c)) return;          // already studied today: no nagging

        int streak = Streak.current(c);
        int v = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % 3;
        String title;
        String body;
        if (streak >= 1) {
            title = "Keep your " + streak + "-day" + " streak alive \uD83D\uDD25";
            body = "Just a few minutes today and you keep going.";
        } else if (v == 0) {
            title = "Time to study \uD83D\uDCDA";
            body = "Your courses are waiting. Start a lesson for a few minutes.";
        } else if (v == 1) {
            title = "Small steps, big results";
            body = "Open a video or a document and start a new streak.";
        } else {
            title = "Ready to learn something new?";
            body = "Pick up where you left off in Maison MK.";
        }
        NotificationHelper.show(c, 7301, "course", title, body);
    }
}
