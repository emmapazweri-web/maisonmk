package com.maisonmk.emmanuel;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

/** Keeps the login token and a copy of the user's profile on the phone. */
public class Session {

    private final SharedPreferences prefs;
    private final SharedPreferences progress;

    public Session(Context context) {
        Context app = context.getApplicationContext();
        prefs = app.getSharedPreferences("maisonmk_session", Context.MODE_PRIVATE);
        progress = app.getSharedPreferences("maisonmk_progress", Context.MODE_PRIVATE);
    }

    public boolean isLoggedIn() {
        return token().length() > 0;
    }

    public String token() {
        return prefs.getString("token", "");
    }

    public void saveLogin(String token, JSONObject user) {
        prefs.edit().putString("token", token).apply();
        saveUser(user);
    }

    public void saveUser(JSONObject u) {
        prefs.edit()
                .putString("name", u.optString("name", ""))
                .putString("username", u.optString("username", ""))
                .putString("email", u.optString("email", ""))
                .putString("phone", u.optString("phone", ""))
                .putString("city", u.optString("city", ""))
                .putString("profession", u.optString("profession", ""))
                .putString("bio", u.optString("bio", ""))
                .putString("photo_url", u.optString("photo_url", ""))
                .putString("role", u.optString("role", "student"))
                .putBoolean("premium", u.optBoolean("premium", false))
                .apply();
    }

    public String name() { return prefs.getString("name", ""); }

    /** The name friends use to find this person in Chat ("" until it is chosen). */
    public String username() { return prefs.getString("username", ""); }

    public void setUsername(String username) {
        prefs.edit().putString("username", username == null ? "" : username).apply();
    }
    public String email() { return prefs.getString("email", ""); }
    public String phone() { return prefs.getString("phone", ""); }
    public String city() { return prefs.getString("city", ""); }
    public String profession() { return prefs.getString("profession", ""); }
    public String bio() { return prefs.getString("bio", ""); }
    public String photoUrl() { return prefs.getString("photo_url", ""); }
    public String role() { return prefs.getString("role", "student"); }

    /** The server decides who is an admin; this only controls what the app shows. */
    public boolean isAdmin() { return "admin".equals(role()); }

    /** Premium subscription active (admins always count). The server enforces it; this only drives the screens. */
    public boolean isPremium() { return isAdmin() || prefs.getBoolean("premium", false); }

    public String cachedAvatarUrl() { return prefs.getString("avatar_cached_url", ""); }

    public void setCachedAvatarUrl(String url) {
        prefs.edit().putString("avatar_cached_url", url).apply();
    }

    /** The last course list from the server, kept so "My courses" still shows when offline. */
    public String cachedCourses() { return prefs.getString("courses_json", ""); }

    public void setCachedCourses(String json) {
        prefs.edit().putString("courses_json", json).apply();
    }


    /** Device push token registered with the server (FCM or local UUID). */
    public String pushToken() { return prefs.getString("push_token", ""); }

    public void setPushToken(String token) {
        prefs.edit().putString("push_token", token == null ? "" : token).apply();
    }

    /** Highest notification id already shown on this phone. */
    public int lastNotificationId() { return prefs.getInt("last_notif_id", 0); }

    public void setLastNotificationId(int id) {
        if (id > lastNotificationId()) {
            prefs.edit().putInt("last_notif_id", id).apply();
        }
    }

    /** Last Premium price (BIF) seen from the server, so the screens show it at once. */
    public long premiumPrice() { return prefs.getLong("premium_price", 150000L); }

    public void setPremiumPrice(long value) {
        if (value > 0) prefs.edit().putLong("premium_price", value).apply();
    }

    /** Offline downloads: ask before using mobile data (on by default, to protect data bundles). */
    public boolean wifiOnlyDownloads() { return prefs.getBoolean("wifi_only_downloads", true); }

    public void setWifiOnlyDownloads(boolean value) {
        prefs.edit().putBoolean("wifi_only_downloads", value).apply();
    }

    public void clear() {
        prefs.edit().clear().apply();
    }

    /** Course progress 0-100, kept per account on this phone. */
    public int getProgress(String courseId) {
        return progress.getInt(email() + "_" + courseId, 0);
    }

    private String itemsKey(String courseId) { return email() + "_" + courseId + "_items"; }

    /** Has this lesson item (the video "v", or a document "p<id>") been opened? */
    public boolean isItemDone(String courseId, String item) {
        return ("," + progress.getString(itemsKey(courseId), "") + ",").contains("," + item + ",");
    }

    /** Comma list of the opened items of a course ("v,p3"), or "". */
    public String items(String courseId) { return progress.getString(itemsKey(courseId), ""); }

    public void setItemDone(String courseId, String item) {
        if (isItemDone(courseId, item)) return;
        String cur = progress.getString(itemsKey(courseId), "");
        progress.edit().putString(itemsKey(courseId), cur.length() == 0 ? item : cur + "," + item).apply();
    }

    /** The student marked the whole course as finished. */
    public boolean isCourseComplete(String courseId) {
        return progress.getBoolean(email() + "_" + courseId + "_complete", false);
    }

    public void setCourseComplete(String courseId, boolean value) {
        progress.edit().putBoolean(email() + "_" + courseId + "_complete", value).apply();
    }

    public void setProgress(String courseId, int value) {
        if (value > 100) value = 100;
        if (value < 0) value = 0;
        progress.edit().putInt(email() + "_" + courseId, value).apply();
    }
}
