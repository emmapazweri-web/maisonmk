package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * "My downloads": the videos and PDFs saved on this phone, and the ones being saved now.
 * Everything here comes from the phone itself, so it works with no internet at all.
 */
public class DownloadsActivity extends MkActivity {

    private Session session;
    private LinearLayout list;
    private View scroll;
    private View empty;
    private TextView tvStorage;
    private TextView tvPremiumBanner;
    private TextView btnClearAll;

    private final Handler handler = new Handler();
    private String lastSignature = "";

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!signature().equals(lastSignature)) render();
            handler.postDelayed(this, 700);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_downloads);

        list = (LinearLayout) findViewById(R.id.listContainer);
        scroll = findViewById(R.id.scroll);
        empty = findViewById(R.id.tvEmpty);
        tvStorage = (TextView) findViewById(R.id.tvStorage);
        tvPremiumBanner = (TextView) findViewById(R.id.tvPremiumBanner);
        btnClearAll = (TextView) findViewById(R.id.btnClearAll);

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        tvPremiumBanner.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PremiumActivity.open(DownloadsActivity.this, "Offline downloads");
            }
        });
        btnClearAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClearAll();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session == null || !session.isLoggedIn()) return;
        render();
        handler.removeCallbacks(ticker);
        handler.postDelayed(ticker, 700);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    /** Changes whenever something is saving, finishes, or is removed. */
    private String signature() {
        StringBuilder sb = new StringBuilder();
        List<DownloadService.Job> jobs = DownloadService.activeJobs();
        for (int i = 0; i < jobs.size(); i++) {
            sb.append(jobs.get(i).url).append('=').append(jobs.get(i).percent()).append(';');
        }
        sb.append('|').append(Downloads.list(this).size());
        return sb.toString();
    }

    private void render() {
        lastSignature = signature();
        list.removeAllViews();

        boolean allowed = Downloads.allowed(this);
        tvPremiumBanner.setVisibility(allowed ? View.GONE : View.VISIBLE);

        List<DownloadService.Job> jobs = DownloadService.activeJobs();
        List<Downloads.Item> items = Downloads.list(this);

        for (int i = 0; i < jobs.size(); i++) list.addView(buildActiveRow(jobs.get(i)));
        for (int i = 0; i < items.size(); i++) list.addView(buildSavedRow(items.get(i), allowed));

        boolean nothing = jobs.isEmpty() && items.isEmpty();
        empty.setVisibility(nothing ? View.VISIBLE : View.GONE);
        scroll.setVisibility(nothing ? View.GONE : View.VISIBLE);
        btnClearAll.setVisibility(items.isEmpty() ? View.INVISIBLE : View.VISIBLE);

        long used = Downloads.usedBytes(this);
        tvStorage.setText(items.size() + (items.size() == 1 ? " lesson" : " lessons") + " saved  -  "
                + Formatter.formatShortFileSize(this, used) + " used  -  "
                + Formatter.formatShortFileSize(this, Downloads.freeBytes(this)) + " free on the phone");
    }

    // -------------------------------------------------------------------------- rows

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int pad = dp(14);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);
        return card;
    }

    private View buildActiveRow(final DownloadService.Job job) {
        LinearLayout card = card();

        TextView title = new TextView(this);
        title.setText(job.title == null || job.title.length() == 0 ? "Lesson" : job.title);
        title.setTextSize(16);
        title.setTextColor(getResources().getColor(R.color.text_dark));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(title);

        int p = job.percent();
        TextView status = new TextView(this);
        status.setText(p <= 0 ? "Waiting..." : "Saving... " + p + "%");
        status.setTextSize(13);
        status.setTextColor(getResources().getColor(R.color.primary));
        status.setPadding(0, dp(4), 0, dp(6));
        card.addView(status);

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(Math.max(0, p));
        card.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(6)));

        TextView cancel = new TextView(this);
        cancel.setText("Cancel");
        cancel.setTextSize(13);
        cancel.setTextColor(getResources().getColor(R.color.accent));
        cancel.setPadding(0, dp(10), dp(16), dp(2));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DownloadService.cancel(job.url);
                Toast.makeText(DownloadsActivity.this, LanguageManager.tr(DownloadsActivity.this, "Download cancelled."), Toast.LENGTH_SHORT).show();
            }
        });
        card.addView(cancel);
        return card;
    }

    private View buildSavedRow(final Downloads.Item it, final boolean allowed) {
        LinearLayout card = card();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);

        boolean video = Downloads.KIND_VIDEO.equals(it.kind);

        if (video) {
            PlayPauseView play = new PlayPauseView(this);
            play.setPlaying(false);
            play.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
            card.addView(play);
        } else {
            android.widget.ImageView tag = new android.widget.ImageView(this);
            tag.setImageDrawable(getResources().getDrawable(R.drawable.ic_pdf));
            tag.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            card.addView(tag, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(14);
        card.addView(col, colLp);

        TextView title = new TextView(this);
        title.setText(it.title);
        title.setTextSize(16);
        title.setTextColor(getResources().getColor(R.color.text_dark));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(title);

        String when = it.savedAt > 0
                ? new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(it.savedAt)) : "";
        TextView meta = new TextView(this);
        meta.setText((video ? "Video" : "PDF") + "  -  " + Formatter.formatShortFileSize(this, it.size)
                + (when.length() > 0 ? "  -  saved " + when : ""));
        meta.setTextSize(12);
        meta.setTextColor(getResources().getColor(R.color.text_muted));
        meta.setPadding(0, dp(3), 0, 0);
        col.addView(meta);

        TextView remove = new TextView(this);
        remove.setText("Remove");
        remove.setTextSize(13);
        remove.setTextColor(getResources().getColor(R.color.accent));
        remove.setPadding(0, dp(8), dp(16), dp(2));
        remove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmRemove(it);
            }
        });
        col.addView(remove);

        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(it, allowed);
            }
        });
        return card;
    }

    private void open(Downloads.Item it, boolean allowed) {
        if (!allowed) {
            PremiumActivity.open(this, "Offline downloads");
            return;
        }
        if (Downloads.KIND_VIDEO.equals(it.kind)) {
            Intent i = new Intent(this, PlayerActivity.class);
            i.putExtra(PlayerActivity.EXTRA_URL, it.url);
            i.putExtra(PlayerActivity.EXTRA_TITLE, it.title);
            i.putExtra(PlayerActivity.EXTRA_CAPTION, it.caption);
            i.putExtra(PlayerActivity.EXTRA_META, "Saved on this phone");
            startActivity(i);
        } else if (Build.VERSION.SDK_INT >= 21) {
            Intent i = new Intent(this, PdfViewerActivity.class);
            i.putExtra(PdfViewerActivity.EXTRA_URL, it.url);
            i.putExtra(PdfViewerActivity.EXTRA_TITLE, it.title);
            startActivity(i);
        } else {
            Toast.makeText(this, LanguageManager.tr(this, "This Android version can't show PDFs inside the app."),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void confirmRemove(final Downloads.Item it) {
        new LanguageManager.Builder(this)
                .setMessage("Remove \"" + it.title + "\" from this phone? You can save it again later.")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Remove", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Downloads.deleteKind(DownloadsActivity.this, it.kind, it.url);
                        render();
                    }
                })
                .show();
    }

    private void confirmClearAll() {
        new LanguageManager.Builder(this)
                .setMessage("Remove every saved lesson from this phone?")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Remove all", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        List<Downloads.Item> all = Downloads.list(DownloadsActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Downloads.deleteKind(DownloadsActivity.this, all.get(i).kind, all.get(i).url);
                        }
                        render();
                    }
                })
                .show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
