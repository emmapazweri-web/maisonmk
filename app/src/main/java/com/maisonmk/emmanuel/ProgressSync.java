package com.maisonmk.emmanuel;

import android.app.Activity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;

/** Keeps the course progress on the server too, so it follows the student to a new phone. */
public class ProgressSync {

    /** Tells the server that the student opened the video ("v") or a document ("p<id>"). Silent when offline. */
    public static void push(final Session session, final int courseId, final String item) {
        final String token = session.token();
        if (token.length() == 0 || courseId <= 0) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HashMap<String, String> f = new HashMap<String, String>();
                    f.put("course_id", String.valueOf(courseId));
                    f.put("item", item);
                    ApiClient.post("progress.php", token, f);
                } catch (Exception ignored) {
                    // Offline: pull() uploads it next time the dashboard opens.
                }
            }
        }).start();
    }

    /**
     * Downloads the server's progress into this phone (new phone = progress restored) and uploads
     * anything this phone has that the server does not know yet. onDone runs on the screen thread.
     */
    public static void pull(final Activity act, final Session session, final Runnable onDone) {
        final String token = session.token();
        if (token.length() == 0) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.get("progress.php", token);
                    JSONArray list = r.optJSONArray("courses");
                    if (list == null) return;

                    JSONObject upload = new JSONObject();
                    boolean any = false;
                    for (int i = 0; i < list.length(); i++) {
                        JSONObject c = list.optJSONObject(i);
                        if (c == null) continue;
                        String key = "c" + c.optInt("course_id");
                        JSONArray have = c.optJSONArray("items");
                        String known = "," + (have == null ? "" : have.join(",").replace("\"", "")) + ",";
                        JSONArray missing = new JSONArray();
                        String local = session.items(key);
                        if (local.length() > 0) {
                            for (String it : local.split(",")) {
                                if (it.length() > 0 && !known.contains("," + it + ",")) missing.put(it);
                            }
                        }
                        if (missing.length() > 0) {
                            upload.put(String.valueOf(c.optInt("course_id")), missing);
                            any = true;
                        }
                    }
                    if (any) {
                        HashMap<String, String> f = new HashMap<String, String>();
                        f.put("sync", upload.toString());
                        ApiClient.post("progress.php", token, f);
                        r = ApiClient.get("progress.php", token);
                        list = r.optJSONArray("courses");
                        if (list == null) return;
                    }

                    for (int i = 0; i < list.length(); i++) {
                        JSONObject c = list.optJSONObject(i);
                        if (c == null) continue;
                        String key = "c" + c.optInt("course_id");
                        JSONArray have = c.optJSONArray("items");
                        for (int k = 0; have != null && k < have.length(); k++) {
                            session.setItemDone(key, have.optString(k));
                        }
                        session.setProgress(key, c.optInt("percent", 0));
                        session.setCourseComplete(key, c.optBoolean("complete", false) && !c.optBoolean("locked", false));
                    }
                    if (onDone != null && act != null) {
                        act.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (!act.isFinishing()) onDone.run();
                            }
                        });
                    }
                } catch (Exception ignored) {
                    // Offline or session expired: the dashboard handles that elsewhere.
                }
            }
        }).start();
    }
}
