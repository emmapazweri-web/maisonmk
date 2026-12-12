package com.maisonmk.emmanuel;

import android.content.Context;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Small helpers shared by the chat screens. */
public class ChatUtil {

    /** "@Alice_K " becomes "alice_k". */
    public static String cleanUsername(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase(Locale.US);
        while (s.startsWith("@")) s = s.substring(1);
        return s;
    }

    /** Returns null when the username is fine, otherwise a message to show the person. */
    public static String usernameProblem(String s) {
        if (s.length() == 0) return "Please type a username.";
        if (!s.matches("[a-z][a-z0-9_]{2,19}")) {
            return "Use 3 to 20 characters: letters, digits or _ , starting with a letter. No spaces.";
        }
        return null;
    }

    /** Where downloaded voice messages are kept on the phone (the system may empty it). */
    public static File voiceDir(Context c) {
        File d = new File(c.getCacheDir(), "chat_voice");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static void clearVoiceCache(Context c) {
        File[] files = voiceDir(c).listFiles();
        if (files == null) return;
        for (int i = 0; i < files.length; i++) {
            files[i].delete();
        }
    }

    /** 4300 ms becomes "0:04". */
    public static String duration(long ms) {
        long s = (ms + 500) / 1000;
        long sec = s % 60;
        return (s / 60) + ":" + (sec < 10 ? "0" : "") + sec;
    }

    /** ts = seconds since 1970. Shown in the phone's own time zone. */
    public static String clock(long ts) {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(ts * 1000L));
    }

    private static int dayKey(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts * 1000L);
        return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR);
    }

    public static int dayKeyOf(long ts) {
        return dayKey(ts);
    }

    private static int todayKey() {
        return dayKey(System.currentTimeMillis() / 1000L);
    }

    private static int yesterdayKey() {
        return dayKey(System.currentTimeMillis() / 1000L - 86400L);
    }

    /** "Today", "Yesterday" or "12 Mar 2026" (the line between messages of different days). */
    public static String dayLabel(long ts) {
        int k = dayKey(ts);
        if (k == todayKey()) return "Today";
        if (k == yesterdayKey()) return "Yesterday";
        return new SimpleDateFormat("d MMM yyyy", Locale.US).format(new Date(ts * 1000L));
    }

    /** The small time on the right of a conversation in the chat list. */
    public static String listTime(long ts) {
        int k = dayKey(ts);
        if (k == todayKey()) return clock(ts);
        if (k == yesterdayKey()) return "Yesterday";
        return new SimpleDateFormat("d MMM", Locale.US).format(new Date(ts * 1000L));
    }
}
