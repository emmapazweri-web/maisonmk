package com.maisonmk.emmanuel;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.HashMap;

/**
 * Remembers the last thing a student opened (a video, a PDF or a quiz) so the Home screen
 * can show a "Continue learning" card. Stored per student on this phone.
 */
public final class LastActivity {

    public static final String VIDEO = "v";
    public static final String PDF = "p";
    public static final String QUIZ = "q";

    private LastActivity() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("last_activity", Context.MODE_PRIVATE);
    }

    private static String key(Context c) {
        return "last|" + new Session(c).email();
    }

    public static void save(Context c, int courseId, String courseTitle, String kind,
                            int itemId, String itemTitle) {
        Streak.touch(c);                        // opening a lesson counts for today's streak
        try {
            JSONObject o = new JSONObject();
            o.put("course_id", courseId);
            o.put("course_title", courseTitle == null ? "" : courseTitle);
            o.put("kind", kind);
            o.put("item_id", itemId);
            o.put("item_title", itemTitle == null ? "" : itemTitle);
            o.put("at", System.currentTimeMillis());
            prefs(c).edit().putString(key(c), o.toString()).apply();
            push(c, o.toString());
        } catch (Exception ignored) {
        }
    }

    /** Tells the server, so the card also shows on the student's other phone. Silent when offline. */
    private static void push(Context c, final String json) {
        final String token = new Session(c).token();
        if (token.length() == 0) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HashMap<String, String> f = new HashMap<String, String>();
                    f.put("data", json);
                    ApiClient.post("last_activity.php", token, f);
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    /**
     * Fetches the server's copy and keeps it when it is newer than this phone's.
     * onChanged runs on the screen thread only when the local copy was replaced.
     */
    public static void pull(final Activity act, final Runnable onChanged) {
        final Context app = act.getApplicationContext();
        final String token = new Session(app).token();
        if (token.length() == 0) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.get("last_activity.php", token);
                    JSONObject remote = r.optJSONObject("last");
                    if (remote == null) return;
                    JSONObject local = get(app);
                    long localAt = local == null ? 0 : local.optLong("at", 0);
                    if (remote.optLong("at", 0) > localAt) {
                        prefs(app).edit().putString(key(app), remote.toString()).apply();
                        if (onChanged != null && !act.isFinishing()) act.runOnUiThread(onChanged);
                    }
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    /** The last opened item, or null when the student has not opened anything yet. */
    public static JSONObject get(Context c) {
        String s = prefs(c).getString(key(c), "");
        if (s.length() == 0) return null;
        try {
            return new JSONObject(s);
        } catch (Exception e) {
            return null;
        }
    }
}
