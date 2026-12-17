package com.maisonmk.emmanuel;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Polls the server inbox and shows system notifications for new items.
 * Works without FCM; when FCM is configured on the server, pushes still land
 * and this remains a reliable fallback when the app opens.
 */
public final class NotificationChecker {

    private static long lastRunMs = 0;

    private NotificationChecker() {
    }

    /** Remembers ids already shown by a push, so polling does not ring twice. */
    static void markShown(Context ctx, int id) {
        ctx.getSharedPreferences("mk_push", Context.MODE_PRIVATE)
                .edit().putBoolean("n" + id, true).apply();
    }

    private static boolean wasShown(Context ctx, int id) {
        return ctx.getSharedPreferences("mk_push", Context.MODE_PRIVATE).contains("n" + id);
    }

    public static void check(final Context ctx) {
        final Session session = new Session(ctx);
        if (!session.isLoggedIn()) return;

        long now = System.currentTimeMillis();
        if (now - lastRunMs < 15000L) return; // throttle
        lastRunMs = now;

        final int after = session.lastNotificationId();
        final Context app = ctx.getApplicationContext();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.get(
                            "notifications.php?after_id=" + after, session.token());
                    if (!r.optBoolean("ok", false)) return;
                    JSONArray list = r.optJSONArray("notifications");
                    if (list == null || list.length() == 0) return;

                    int maxId = after;
                    for (int i = 0; i < list.length(); i++) {
                        JSONObject n = list.getJSONObject(i);
                        int id = n.optInt("id", 0);
                        if (id <= after) continue;
                        if (id > maxId) maxId = id;
                        if (wasShown(app, id)) continue;
                        NotificationHelper.show(
                                app,
                                id,
                                n.optString("type", ""),
                                n.optString("title", "Maison MK"),
                                n.optString("body", ""));
                    }
                    if (maxId > after) {
                        session.setLastNotificationId(maxId);
                    }
                } catch (Exception ignored) {
                }
            }
        }).start();
    }
}
