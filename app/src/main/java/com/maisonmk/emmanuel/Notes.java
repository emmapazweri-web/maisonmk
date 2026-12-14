package com.maisonmk.emmanuel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Notes and bookmarks: a saved PDF page or a saved video moment, with an optional note.
 * Kept per student on this phone, newest first.
 */
public final class Notes {

    public static final String PDF = "pdf";
    public static final String VIDEO = "video";
    private static final int MAX = 500;

    public interface OnText {
        void done(String text);
    }

    private Notes() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("study_notes", Context.MODE_PRIVATE);
    }

    private static String key(Context c) {
        return "n|" + new Session(c).email();
    }

    public static JSONArray all(Context c) {
        try {
            return new JSONArray(prefs(c).getString(key(c), "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static void store(Context c, JSONArray a) {
        prefs(c).edit().putString(key(c), a.toString()).apply();
    }

    public static int count(Context c) {
        return all(c).length();
    }

    public static void add(Context c, String type, String title, String url,
                           int courseId, int page, int posMs, String text) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", System.currentTimeMillis());
            o.put("type", type);
            o.put("title", title == null ? "" : title);
            o.put("url", url == null ? "" : url);
            o.put("course_id", courseId);
            o.put("page", page);
            o.put("pos_ms", posMs);
            o.put("text", text == null ? "" : text);
            JSONArray old = all(c);
            JSONArray next = new JSONArray();
            next.put(o);
            for (int i = 0; i < old.length() && next.length() < MAX; i++) next.put(old.get(i));
            store(c, next);
        } catch (Exception ignored) {
        }
    }

    public static void delete(Context c, long id) {
        JSONArray old = all(c);
        JSONArray next = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject o = old.optJSONObject(i);
            if (o != null && o.optLong("id") != id) next.put(o);
        }
        store(c, next);
    }

    public static void update(Context c, long id, String text) {
        JSONArray old = all(c);
        for (int i = 0; i < old.length(); i++) {
            JSONObject o = old.optJSONObject(i);
            if (o != null && o.optLong("id") == id) {
                try {
                    o.put("text", text == null ? "" : text);
                } catch (Exception ignored) {
                }
            }
        }
        store(c, old);
    }

    /** Asks for an optional note, then calls cb.done(text) (text may be empty). */
    public static void prompt(Activity a, String heading, String initial, final OnText cb) {
        final EditText et = new EditText(a);
        et.setHint("Write a note (optional)");
        et.setText(initial == null ? "" : initial);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        et.setMinLines(2);
        et.setMaxLines(5);
        float d = a.getResources().getDisplayMetrics().density;
        FrameLayout box = new FrameLayout(a);
        box.addView(et, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        box.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), 0);
        new LanguageManager.Builder(a)
                .setTitle(heading)
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cb.done(et.getText().toString().trim());
                    }
                })
                .show();
    }
}
