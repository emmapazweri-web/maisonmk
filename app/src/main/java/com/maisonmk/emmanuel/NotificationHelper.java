package com.maisonmk.emmanuel;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Shows system notifications without external libraries.
 * Works on API 16+; uses channels on API 26+.
 */
public final class NotificationHelper {

    public static final String CHANNEL_ID = "maisonmk_main";
    private static final int BASE_ID = 7100;

    private NotificationHelper() {
    }

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        android.app.NotificationChannel ch = new android.app.NotificationChannel(
                CHANNEL_ID,
                LanguageManager.tr(ctx, "Maison MK"),
                NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription(LanguageManager.tr(ctx, "Courses, videos, chat and premium updates"));
        nm.createNotificationChannel(ch);
    }

    public static void show(Context ctx, int id, String type, String title, String body) {
        if (body != null && body.contains(ChatUtil.IMG_PREFIX)) body = "Sent you a photo";
        title = LanguageManager.tr(ctx, title == null ? "Maison MK" : title);
        body = LanguageManager.tr(ctx, body == null ? "" : body);
        ensureChannel(ctx);
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent open = openIntent(ctx, type);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getActivity(ctx, id, open, flags);

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(ctx, CHANNEL_ID);
        } else {
            b = new Notification.Builder(ctx);
        }
        b.setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setAutoCancel(true)
                .setContentIntent(pi);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
        }
        nm.notify(BASE_ID + (id % 100000), b.build());
    }

    private static Intent openIntent(Context ctx, String type) {
        Intent i;
        if ("update".equals(type)) {
            i = new Intent(ctx, AppUpdateActivity.class);
        } else if ("chat".equals(type)) {
            i = new Intent(ctx, ChatListActivity.class);
        } else if ("live".equals(type)) {
            i = new Intent(ctx, LiveClassesActivity.class);
        } else if ("video".equals(type)) {
            i = new Intent(ctx, VideosActivity.class);
        } else if ("course".equals(type)) {
            i = new Intent(ctx, DashboardActivity.class);
        } else if ("premium".equals(type)) {
            i = new Intent(ctx, PremiumActivity.class);
        } else {
            i = new Intent(ctx, DashboardActivity.class);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return i;
    }
}
