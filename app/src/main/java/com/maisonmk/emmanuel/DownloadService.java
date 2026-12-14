package com.maisonmk.emmanuel;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Saves lessons (videos and PDFs) on the phone in the background, one after the other.
 * It keeps running if the student leaves the screen or locks the phone, shows one progress
 * notification with a Cancel button, and resumes a half-finished download on the next try.
 */
public class DownloadService extends Service {

    private static final String ACTION_START = "com.maisonmk.emmanuel.DOWNLOAD_START";
    private static final String ACTION_CANCEL_ALL = "com.maisonmk.emmanuel.DOWNLOAD_CANCEL_ALL";
    private static final String EXTRA_KIND = "kind";
    private static final String EXTRA_URL = "url";
    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_CAPTION = "caption";

    private static final String CHANNEL_ID = "maisonmk_downloads";
    private static final int PROGRESS_ID = 7300;
    private static final int RESULT_ID_BASE = 7400;

    /** Progress value of a lesson that is waiting for its turn. */
    public static final int QUEUED = -1;
    /** Returned by progress() when the lesson is not being saved. */
    public static final int NONE = -2;

    /** What is being saved right now (and waiting): address -> job. Read by the screens. */
    private static final Map<String, Job> JOBS = new ConcurrentHashMap<String, Job>();
    private static final AtomicInteger RESULT_COUNTER = new AtomicInteger();

    /** One lesson being saved. */
    public static final class Job {
        public final String kind;
        public final String url;
        public final String title;
        public final String caption;
        volatile int percent = QUEUED;
        volatile boolean cancelled = false;

        Job(String kind, String url, String title, String caption) {
            this.kind = kind;
            this.url = url;
            this.title = title;
            this.caption = caption;
        }

        public int percent() {
            return percent;
        }
    }

    // ------------------------------------------------------------- used by screens

    /** Starts saving a lesson. Safe to call twice for the same lesson. */
    public static void start(Context ctx, String kind, String url, String title, String caption) {
        if (url == null || url.length() == 0 || JOBS.containsKey(url)) return;
        JOBS.put(url, new Job(kind, url, title, caption));
        Intent i = new Intent(ctx, DownloadService.class);
        i.setAction(ACTION_START);
        i.putExtra(EXTRA_KIND, kind);
        i.putExtra(EXTRA_URL, url);
        i.putExtra(EXTRA_TITLE, title);
        i.putExtra(EXTRA_CAPTION, caption);
        if (Build.VERSION.SDK_INT >= 26) {
            ctx.startForegroundService(i);
        } else {
            ctx.startService(i);
        }
    }

    /** QUEUED, 0-100 while saving, or NONE. */
    public static int progress(String url) {
        Job j = url == null ? null : JOBS.get(url);
        return j == null ? NONE : j.percent;
    }

    /** Stops saving this lesson and throws away the unfinished copy. */
    public static void cancel(String url) {
        Job j = url == null ? null : JOBS.get(url);
        if (j != null) j.cancelled = true;
    }

    public static List<Job> activeJobs() {
        return new ArrayList<Job>(JOBS.values());
    }

    // ---------------------------------------------------------------------- service

    private ExecutorService exec;
    private final AtomicInteger pending = new AtomicInteger();
    private final Handler main = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock wakeLock;
    private long lastNotify = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        exec = Executors.newSingleThreadExecutor();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Android requires this right away when the service was started for the foreground.
        startForeground(PROGRESS_ID, progressNotification("Maison MK", "Preparing...", 0, true));

        if (intent != null && ACTION_CANCEL_ALL.equals(intent.getAction())) {
            for (Job j : JOBS.values()) j.cancelled = true;
            if (pending.get() == 0) finishIfIdle();
            return START_NOT_STICKY;
        }

        if (intent == null || !ACTION_START.equals(intent.getAction())) {
            finishIfIdle();
            return START_NOT_STICKY;
        }

        String url = intent.getStringExtra(EXTRA_URL);
        Job job = url == null ? null : JOBS.get(url);
        if (job == null) {
            job = new Job(intent.getStringExtra(EXTRA_KIND), url,
                    intent.getStringExtra(EXTRA_TITLE), intent.getStringExtra(EXTRA_CAPTION));
            if (url == null) {
                finishIfIdle();
                return START_NOT_STICKY;
            }
            JOBS.put(url, job);
        }

        acquireWakeLock();
        pending.incrementAndGet();
        final Job todo = job;
        exec.submit(new Runnable() {
            @Override
            public void run() {
                try {
                    download(todo);
                } finally {
                    JOBS.remove(todo.url);
                    pending.decrementAndGet();
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            finishIfIdle();
                        }
                    });
                }
            }
        });
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        releaseWakeLock();
        if (exec != null) exec.shutdown();
        super.onDestroy();
    }

    private void finishIfIdle() {
        if (pending.get() > 0) return;
        releaseWakeLock();
        stopForeground(true);
        stopSelf();
    }

    private void acquireWakeLock() {
        try {
            if (wakeLock == null) {
                PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "maisonmk:download");
                wakeLock.setReferenceCounted(false);
            }
            if (!wakeLock.isHeld()) wakeLock.acquire(2 * 60 * 60 * 1000L);   // never longer than 2 hours
        } catch (Exception ignored) {
        }
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------------- work

    private void download(final Job job) {
        final File dest = Downloads.fileFor(this, job.kind, job.url);
        final String label = job.title == null || job.title.length() == 0 ? "lesson" : job.title;
        String problem = null;
        boolean cancelled = false;

        job.percent = 0;
        updateProgress(label, 0, true);

        try {
            ApiClient.downloadResumable(job.url, dest, new ApiClient.UploadListener() {
                private int last = -1;

                @Override
                public boolean onProgress(long got, long total) {
                    if (job.cancelled) return false;
                    int pct = total > 0 ? (int) (got * 100 / total) : 0;
                    if (pct != last) {
                        last = pct;
                        job.percent = pct;
                        long now = System.currentTimeMillis();
                        if (now - lastNotify > 600 || pct >= 100) {
                            lastNotify = now;
                            updateProgress(label, pct, total <= 0);
                        }
                    }
                    return true;
                }
            });
            Downloads.remember(this, job.kind, job.url, job.title, job.caption);
        } catch (ApiClient.ApiException e) {
            if (e.code == -1 || job.cancelled) {
                cancelled = true;
                Downloads.discardPartial(this, job.kind, job.url);
            } else {
                problem = e.getMessage();
            }
        }

        if (cancelled) return;
        if (problem == null) {
            showResult("Saved for offline", label, true);
        } else {
            showResult("Could not save \"" + label + "\"", problem + " Tap Save offline to continue.", false);
        }
    }

    // ---------------------------------------------------------------- notifications

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        android.app.NotificationChannel ch = new android.app.NotificationChannel(
                CHANNEL_ID, LanguageManager.tr(this, "Offline downloads"), NotificationManager.IMPORTANCE_LOW);
        ch.setDescription(LanguageManager.tr(this, "Progress of lessons saved for offline use"));
        nm.createNotificationChannel(ch);
    }

    private Notification.Builder builder() {
        ensureChannel();
        return Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
    }

    private Notification progressNotification(String title, String text, int pct, boolean indeterminate) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;

        Intent open = new Intent(this, DownloadsActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(this, 1, open, flags);

        Intent cancel = new Intent(this, DownloadService.class);
        cancel.setAction(ACTION_CANCEL_ALL);
        PendingIntent cancelPi = PendingIntent.getService(this, 2, cancel, flags);

        Notification.Builder b = builder();
        b.setContentTitle(LanguageManager.tr(this, title))
                .setContentText(LanguageManager.tr(this, text))
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setOngoing(true)
                .setContentIntent(openPi)
                .setProgress(100, pct, indeterminate)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, LanguageManager.tr(this, "Cancel"), cancelPi);
        return b.build();
    }

    private void updateProgress(String label, int pct, boolean indeterminate) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        int waiting = Math.max(0, pending.get() - 1);
        String text = LanguageManager.tr(this, indeterminate ? "Saving..." : "Saving... " + pct + "%");
        if (waiting > 0) {
            String suffix = waiting == 1 ? "  (1 more waiting)" : "  (" + waiting + " more waiting)";
            text += LanguageManager.tr(this, suffix);
        }
        nm.notify(PROGRESS_ID, progressNotification(label, text, pct, indeterminate));
    }

    private void showResult(String title, String text, boolean ok) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        Intent open = new Intent(this, DownloadsActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int id = RESULT_ID_BASE + (RESULT_COUNTER.incrementAndGet() % 100);
        PendingIntent pi = PendingIntent.getActivity(this, id, open, flags);

        Notification.Builder b = builder();
        String translatedTitle = LanguageManager.tr(this, title);
        String translatedText = LanguageManager.tr(this, text);
        b.setContentTitle(translatedTitle)
                .setContentText(translatedText)
                .setStyle(new Notification.BigTextStyle().bigText(translatedText))
                .setSmallIcon(ok ? android.R.drawable.stat_sys_download_done
                        : android.R.drawable.stat_notify_error)
                .setAutoCancel(true)
                .setContentIntent(pi);
        nm.notify(id, b.build());
    }
}
