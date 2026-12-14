package com.maisonmk.emmanuel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.text.format.Formatter;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * The "Save offline" control used under a video and next to a PDF. It checks the Premium
 * perk, the free space and the kind of connection (to protect the student's data bundle),
 * starts DownloadService, and keeps its own label up to date while the lesson is saving.
 */
public final class OfflineSave {

    /** Above this size, using mobile data needs a confirmation even if Wi-Fi only is off. */
    private static final long BIG_ON_MOBILE = 10L * 1024 * 1024;

    private OfflineSave() {
    }

    public static boolean isDirectVideo(String url) {
        if (url == null) return false;
        String u = url.toLowerCase(Locale.US);
        int q = u.indexOf('?');
        if (q >= 0) u = u.substring(0, q);
        return u.endsWith(".mp4") || u.endsWith(".m4v") || u.endsWith(".3gp") || u.endsWith(".webm");
    }

    /** Fills "view" as a Save offline / Saving 42% / Saved button and keeps it fresh. */
    public static void bind(final Activity a, final TextView view, final String kind, final String url,
                            final String title, final String caption, final long size,
                            final Runnable onChanged) {
        refresh(a, view, kind, url);
        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int p = DownloadService.progress(url);
                if (p != DownloadService.NONE) {
                    DownloadService.cancel(url);
                    Toast.makeText(a, LanguageManager.tr(a, "Download cancelled."), Toast.LENGTH_SHORT).show();
                } else if (Downloads.hasKind(a, kind, url)) {
                    confirmRemove(a, kind, url, title, new Runnable() {
                        @Override
                        public void run() {
                            refresh(a, view, kind, url);
                            if (onChanged != null) onChanged.run();
                        }
                    });
                } else {
                    save(a, kind, url, title, caption, size, new Runnable() {
                        @Override
                        public void run() {
                            refresh(a, view, kind, url);
                            watch(a, view, kind, url, onChanged);
                        }
                    });
                }
                refresh(a, view, kind, url);
                watch(a, view, kind, url, onChanged);
            }
        });
        watch(a, view, kind, url, onChanged);
    }

    /** While a lesson is saving, re-reads its state twice a second until it ends. */
    private static void watch(final Activity a, final TextView view, final String kind, final String url,
                              final Runnable onChanged) {
        if (DownloadService.progress(url) == DownloadService.NONE) return;
        view.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (a.isFinishing() || view.getWindowToken() == null) return;
                refresh(a, view, kind, url);
                if (DownloadService.progress(url) != DownloadService.NONE) {
                    view.postDelayed(this, 500);
                } else if (onChanged != null) {
                    onChanged.run();
                }
            }
        }, 500);
    }

    private static void refresh(Activity a, TextView view, String kind, String url) {
        int p = DownloadService.progress(url);
        String text;
        int color;
        if (p != DownloadService.NONE) {
            text = p <= 0 ? "Saving... (tap to cancel)" : "Saving... " + p + "% (tap to cancel)";
            color = R.color.primary;
        } else if (Downloads.hasKind(a, kind, url)) {
            text = "Saved \u2713 (tap to remove)";
            color = R.color.free_green;
        } else if (Downloads.hasPartial(a, kind, url)) {
            text = "Resume saving";
            color = R.color.primary;
        } else {
            text = Downloads.allowed(a) ? "Save offline" : "Save offline \uD83D\uDD12";
            color = Downloads.allowed(a) ? R.color.primary : R.color.pro_gold;
        }
        view.setText(text);
        view.setTextColor(a.getResources().getColor(color));
        view.setTypeface(view.getTypeface(), Typeface.BOLD);
    }

    // ----------------------------------------------------------- the round icon button

    /** The YouTube-style download icon (used in the video player). Same rules as the text button. */
    public static void bindIcon(final Activity a, final DownloadIconView icon, final String kind, final String url,
                                final String title, final String caption, final long size) {
        refreshIcon(a, icon, kind, url);
        icon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (DownloadService.progress(url) != DownloadService.NONE) {
                    DownloadService.cancel(url);
                    Toast.makeText(a, LanguageManager.tr(a, "Download cancelled."), Toast.LENGTH_SHORT).show();
                } else if (Downloads.hasKind(a, kind, url)) {
                    confirmRemove(a, kind, url, title, new Runnable() {
                        @Override
                        public void run() {
                            refreshIcon(a, icon, kind, url);
                        }
                    });
                } else {
                    save(a, kind, url, title, caption, size, new Runnable() {
                        @Override
                        public void run() {
                            refreshIcon(a, icon, kind, url);
                            watchIcon(a, icon, kind, url);
                        }
                    });
                }
                refreshIcon(a, icon, kind, url);
                watchIcon(a, icon, kind, url);
            }
        });
        watchIcon(a, icon, kind, url);
    }

    private static void watchIcon(final Activity a, final DownloadIconView icon, final String kind, final String url) {
        if (DownloadService.progress(url) == DownloadService.NONE) return;
        icon.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (a.isFinishing() || icon.getWindowToken() == null) return;
                refreshIcon(a, icon, kind, url);
                if (DownloadService.progress(url) != DownloadService.NONE) icon.postDelayed(this, 500);
            }
        }, 500);
    }

    private static void refreshIcon(Activity a, DownloadIconView icon, String kind, String url) {
        int p = DownloadService.progress(url);
        icon.setLocked(!Downloads.allowed(a));
        if (p != DownloadService.NONE) icon.setState(DownloadIconView.SAVING, Math.max(p, 0));
        else if (Downloads.hasKind(a, kind, url)) icon.setState(DownloadIconView.SAVED, 100);
        else icon.setState(DownloadIconView.IDLE, 0);
    }

    // ------------------------------------------------------------------------ steps

    /** Premium check, then storage check, then connection check, then start. */
    public static void save(final Activity a, final String kind, final String url,
                            final String title, final String caption, final long size,
                            final Runnable started) {
        if (!Downloads.allowed(a)) {
            Toast.makeText(a, LanguageManager.tr(a, "Offline downloads are a Premium feature."), Toast.LENGTH_LONG).show();
            PremiumActivity.open(a, "Offline downloads");
            return;
        }
        if (url == null || url.length() == 0
                || (Downloads.KIND_VIDEO.equals(kind) && !isDirectVideo(url))) {
            Toast.makeText(a, LanguageManager.tr(a, "This lesson is a web link, so it can't be saved on the phone."),
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!Downloads.isOnline(a)) {
            Toast.makeText(a, LanguageManager.tr(a, "No internet connection. Connect once to save this lesson."),
                    Toast.LENGTH_LONG).show();
            return;
        }

        long free = Downloads.freeBytes(a);
        if (size > 0 && free < size + 30L * 1024 * 1024) {
            new LanguageManager.Builder(a)
                    .setTitle("Not enough storage")
                    .setMessage("This lesson needs about " + Formatter.formatShortFileSize(a, size)
                            + " but the phone has only " + Formatter.formatShortFileSize(a, free)
                            + " free. Remove some downloads or other files and try again.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        if (Downloads.isMetered(a)) {
            String amount = size > 0 ? "about " + Formatter.formatShortFileSize(a, size) : "a lot of data";
            boolean wifiOnly = new Session(a).wifiOnlyDownloads();
            if (wifiOnly || size <= 0 || size >= BIG_ON_MOBILE) {
                new LanguageManager.Builder(a)
                        .setTitle("You are on mobile data")
                        .setMessage((wifiOnly
                                ? "Downloads are set to Wi-Fi only. "
                                : "") + "Saving this lesson will use " + amount
                                + " of your data bundle. Connect to Wi-Fi to save it for free, "
                                + "or download now.")
                        .setNegativeButton("Not now", null)
                        .setPositiveButton("Download now", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                begin(a, kind, url, title, caption, started);
                            }
                        })
                        .show();
                return;
            }
        }
        begin(a, kind, url, title, caption, started);
    }

    private static void begin(Activity a, String kind, String url, String title, String caption,
                              Runnable started) {
        DownloadService.start(a.getApplicationContext(), kind, url, title, caption);
        Toast.makeText(a, LanguageManager.tr(a, "Saving \"") + title + "\"... You can leave this screen; "
                + "it continues in the background.", Toast.LENGTH_LONG).show();
        if (started != null) started.run();
    }

    private static void confirmRemove(final Activity a, final String kind, final String url,
                                      String title, final Runnable onChanged) {
        new LanguageManager.Builder(a)
                .setMessage("Remove \"" + title + "\" from this phone? You can save it again later.")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Remove", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Downloads.deleteKind(a, kind, url);
                        Toast.makeText(a, LanguageManager.tr(a, "Removed from this phone."), Toast.LENGTH_SHORT).show();
                        if (onChanged != null) onChanged.run();
                    }
                })
                .show();
    }
}
