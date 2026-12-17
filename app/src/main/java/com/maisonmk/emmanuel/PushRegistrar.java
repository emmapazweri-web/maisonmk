package com.maisonmk.emmanuel;

import android.content.Context;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Registers a device token with the server.
 * Uses a stable local token when Firebase is not linked; replace with a real FCM
 * token later by calling register(context, fcmToken).
 */
public final class PushRegistrar {

    private PushRegistrar() {
    }

    /** Call after login / on dashboard open. Runs network work on a background thread. */
    public static void ensureRegistered(final Context ctx) {
        final Session session = new Session(ctx);
        if (!session.isLoggedIn()) return;

        try {
            final Context app = ctx.getApplicationContext();
            com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) register(app, task.getResult());
                    });
            return;
        } catch (Exception noFirebase) {
            // google-services.json was not in the build: keep the local token and polling.
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String token = session.pushToken();
                    if (token == null || token.length() < 8) {
                        token = buildLocalToken(ctx);
                        session.setPushToken(token);
                    }
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("token", token);
                    f.put("platform", "android");
                    ApiClient.post("register_push.php", session.token(), f);
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    /**
     * Call this from FirebaseMessagingService.onNewToken when you add FCM.
     * Until then, a local UUID token still enables the server inbox + polling.
     */
    public static void register(final Context ctx, final String fcmToken) {
        if (fcmToken == null || fcmToken.length() < 8) return;
        final Session session = new Session(ctx);
        session.setPushToken(fcmToken);
        if (!session.isLoggedIn()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("token", fcmToken);
                    f.put("platform", "android");
                    ApiClient.post("register_push.php", session.token(), f);
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private static String buildLocalToken(Context ctx) {
        String androidId = "";
        try {
            androidId = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
        } catch (Exception ignored) {
        }
        if (androidId == null) androidId = "";
        String seed = androidId + "|" + Build.SERIAL + "|" + UUID.randomUUID().toString();
        // Stable-ish per install: prefer existing shared pref if any
        return "local_" + UUID.nameUUIDFromBytes(seed.getBytes()).toString().replace("-", "");
    }
}
