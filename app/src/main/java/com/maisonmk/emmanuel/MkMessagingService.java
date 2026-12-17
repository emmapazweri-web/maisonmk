package com.maisonmk.emmanuel;

import android.content.Context;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/** Receives Firebase pushes, also while the app is closed. */
public class MkMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(String token) {
        PushRegistrar.register(getApplicationContext(), token);
    }

    @Override
    public void onMessageReceived(RemoteMessage message) {
        Context app = getApplicationContext();
        if (!new Session(app).isLoggedIn()) return;
        Map<String, String> d = message.getData();
        int id = 0;
        try {
            id = Integer.parseInt(d.get("nid"));
        } catch (Exception ignored) {
        }
        NotificationHelper.show(app, id, d.get("type"), d.get("title"), d.get("body"));
        NotificationChecker.markShown(app, id);
    }
}
