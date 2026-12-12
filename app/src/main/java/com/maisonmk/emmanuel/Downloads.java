package com.maisonmk.emmanuel;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.StatFs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Lessons the student saved on the phone to use without internet: PDFs and videos.
 * They live in the app's own private folder (not the cache), so Android does not clear them
 * when it needs space. A small index (title, caption, date) lets the "My downloads" screen
 * list them without asking the server, so it works with no connection at all.
 *
 * Saving is a Premium perk: Session.isPremium() decides, see allowed().
 */
public final class Downloads {

    public static final String KIND_PDF = "pdf";
    public static final String KIND_VIDEO = "video";

    private static final String PREFS = "maisonmk_downloads";
    private static final String KEY_INDEX = "index";

    private Downloads() {
    }

    /** One saved lesson, as shown in "My downloads". */
    public static final class Item {
        public String kind;
        public String url;
        public String title;
        public String caption;
        public long savedAt;
        public long size;
        public File file;
    }

    // ------------------------------------------------------------------ folders

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(), "downloads");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static File videoDir(Context c) {
        File d = new File(c.getFilesDir(), "downloads_videos");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** The file name used on the phone for a document address. */
    public static String nameOf(String url) {
        String name = url == null ? "" : url;
        int q = name.indexOf('?');
        if (q >= 0) name = name.substring(0, q);
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._-]", "_");
        if (name.length() == 0) name = "document.pdf";
        return name;
    }

    /** Videos get a short code in front so two lessons with the same file name never clash. */
    private static String videoNameOf(String url) {
        String name = nameOf(url);
        if ("document.pdf".equals(name)) name = "video.mp4";
        return Integer.toHexString(url == null ? 0 : url.hashCode()) + "_" + name;
    }

    // --------------------------------------------------------------- PDFs (old API)

    public static File file(Context c, String url) {
        return new File(dir(c), nameOf(url));
    }

    public static boolean has(Context c, String url) {
        File f = file(c, url);
        return f.exists() && f.length() > 0;
    }

    public static void delete(Context c, String url) {
        file(c, url).delete();
        new File(file(c, url).getPath() + ".part").delete();
        forget(c, url);
    }

    // ------------------------------------------------------------------- by kind

    public static File fileFor(Context c, String kind, String url) {
        return KIND_VIDEO.equals(kind) ? new File(videoDir(c), videoNameOf(url)) : file(c, url);
    }

    /** The unfinished copy of a download (kept so it can resume after the connection drops). */
    public static File partFor(Context c, String kind, String url) {
        return new File(fileFor(c, kind, url).getPath() + ".part");
    }

    public static boolean hasKind(Context c, String kind, String url) {
        File f = fileFor(c, kind, url);
        return f.exists() && f.length() > 0;
    }

    public static boolean hasVideo(Context c, String url) {
        return hasKind(c, KIND_VIDEO, url);
    }

    /** True when a download was started earlier and stopped half way. */
    public static boolean hasPartial(Context c, String kind, String url) {
        File p = partFor(c, kind, url);
        return p.exists() && p.length() > 0 && !hasKind(c, kind, url);
    }

    public static void deleteKind(Context c, String kind, String url) {
        fileFor(c, kind, url).delete();
        partFor(c, kind, url).delete();
        forget(c, url);
    }

    public static void discardPartial(Context c, String kind, String url) {
        partFor(c, kind, url).delete();
    }

    /** Removes every saved lesson (used when the person logs out). */
    public static void clearAll(Context c) {
        List<DownloadService.Job> running = DownloadService.activeJobs();
        for (int i = 0; i < running.size(); i++) DownloadService.cancel(running.get(i).url);
        wipe(dir(c));
        wipe(videoDir(c));
        prefs(c).edit().clear().apply();
    }

    private static void wipe(File d) {
        File[] all = d.listFiles();
        if (all == null) return;
        for (File f : all) f.delete();
    }

    // ------------------------------------------------------------ premium perk

    /** Saving and using downloads needs an active Premium account (admins count). */
    public static boolean allowed(Context c) {
        return new Session(c).isPremium();
    }

    // -------------------------------------------------------------------- index

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static JSONArray readIndex(Context c) {
        try {
            return new JSONArray(prefs(c).getString(KEY_INDEX, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /** Notes that a lesson is now saved (adds it, or updates it if it was already there). */
    public static synchronized void remember(Context c, String kind, String url,
                                             String title, String caption) {
        JSONArray old = readIndex(c);
        JSONArray now = new JSONArray();
        try {
            for (int i = 0; i < old.length(); i++) {
                JSONObject o = old.optJSONObject(i);
                if (o != null && !url.equals(o.optString("url"))) now.put(o);
            }
            JSONObject o = new JSONObject();
            o.put("kind", kind);
            o.put("url", url);
            o.put("title", title == null ? "" : title);
            o.put("caption", caption == null ? "" : caption);
            o.put("saved_at", System.currentTimeMillis());
            now.put(o);
            prefs(c).edit().putString(KEY_INDEX, now.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static synchronized void forget(Context c, String url) {
        JSONArray old = readIndex(c);
        JSONArray now = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject o = old.optJSONObject(i);
            if (o != null && !url.equals(o.optString("url"))) now.put(o);
        }
        prefs(c).edit().putString(KEY_INDEX, now.toString()).apply();
    }

    /** Everything saved on this phone, newest first. Entries whose file is gone are skipped. */
    public static List<Item> list(Context c) {
        List<Item> out = new ArrayList<Item>();
        JSONArray idx = readIndex(c);
        for (int i = 0; i < idx.length(); i++) {
            JSONObject o = idx.optJSONObject(i);
            if (o == null) continue;
            Item it = new Item();
            it.kind = o.optString("kind", KIND_PDF);
            it.url = o.optString("url", "");
            it.title = o.optString("title", "");
            it.caption = o.optString("caption", "");
            it.savedAt = o.optLong("saved_at", 0);
            it.file = fileFor(c, it.kind, it.url);
            if (it.url.length() == 0 || !it.file.exists() || it.file.length() == 0) continue;
            it.size = it.file.length();
            if (it.title.length() == 0) it.title = it.file.getName();
            out.add(it);
        }
        Collections.sort(out, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                return a.savedAt < b.savedAt ? 1 : (a.savedAt > b.savedAt ? -1 : 0);
            }
        });
        return out;
    }

    public static long usedBytes(Context c) {
        long total = 0;
        List<Item> all = list(c);
        for (int i = 0; i < all.size(); i++) total += all.get(i).size;
        return total;
    }

    // ------------------------------------------------------- phone and network

    /** Free space for saving lessons, in bytes. */
    public static long freeBytes(Context c) {
        try {
            StatFs s = new StatFs(c.getFilesDir().getPath());
            if (Build.VERSION.SDK_INT >= 18) return s.getAvailableBytes();
            return (long) s.getAvailableBlocks() * (long) s.getBlockSize();
        } catch (Exception e) {
            return Long.MAX_VALUE;
        }
    }

    public static boolean isOnline(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo ni = cm == null ? null : cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    /** Mobile data (or any connection that charges by the megabyte). */
    public static boolean isMetered(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.isActiveNetworkMetered();
        } catch (Exception e) {
            return false;
        }
    }
}
