package com.maisonmk.emmanuel;

import android.app.Activity;
import android.app.Dialog;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import java.util.ArrayList;
import java.util.List;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shows a course PDF inside the app (no other app needed). Needs Android 5.0 (API 21) or newer,
 * because it uses the system PdfRenderer; CourseActivity opens other phones' PDFs another way.
 *
 * The file is downloaded once into the app's cache (so it opens instantly and works offline the
 * next time), then pages are drawn on demand as you scroll. Tap a page to zoom.
 */
public class PdfViewerActivity extends MkActivity {

    public static final String EXTRA_URL = "url";
    public static final String EXTRA_TITLE = "title";

    private String url;
    private String title;

    private ListView listView;
    private View loadingBox;
    private View errorBox;
    private TextView tvStatus;
    private TextView tvError;
    private TextView tvCounter;

    private PdfRenderer renderer;
    private ParcelFileDescriptor pfd;
    private int pageCount = 0;
    private int lastFirst = 0;          // the page at the top of the screen
    private boolean restored = false;
    private int[] pageW;
    private int[] pageH;

    /** Everything that touches the PdfRenderer runs here, one task at a time. */
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private volatile boolean closed = false;
    private volatile boolean cancelDownload = false;

    private LruCache<String, Bitmap> cache;
    private final Set<String> pending = new HashSet<String>();
    private PagesAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        url = getIntent().getStringExtra(EXTRA_URL);
        title = getIntent().getStringExtra(EXTRA_TITLE);
        if (url == null || url.length() == 0) {
            finish();
            return;
        }
        if (title == null) title = "Document";

        setContentView(R.layout.activity_pdf_viewer);

        listView = (ListView) findViewById(R.id.pdfPages);
        loadingBox = findViewById(R.id.pdfLoading);
        errorBox = findViewById(R.id.pdfError);
        tvStatus = (TextView) findViewById(R.id.tvPdfStatus);
        tvError = (TextView) findViewById(R.id.tvPdfError);
        tvCounter = (TextView) findViewById(R.id.tvPageCounter);
        ((TextView) findViewById(R.id.tvPdfTitle)).setText(title);

        // Page pictures take a lot of memory: keep only what fits in a share of the app's heap.
        final int cacheBytes = (int) Math.min(Integer.MAX_VALUE, Runtime.getRuntime().maxMemory() / 6);
        cache = new LruCache<String, Bitmap>(cacheBytes) {
            @Override
            protected int sizeOf(String key, Bitmap b) {
                return b.getByteCount();
            }
        };

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.tvPdfBookmark).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pageCount <= 0) return;
                final int page = lastFirst;
                Notes.prompt(PdfViewerActivity.this, "Save page " + (page + 1), "", new Notes.OnText() {
                    @Override
                    public void done(String text) {
                        Notes.add(PdfViewerActivity.this, Notes.PDF, title, url, 0, page, 0, text);
                        Toast.makeText(PdfViewerActivity.this, LanguageManager.tr(PdfViewerActivity.this, "Page ") + (page + 1) + " saved to My notes", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        findViewById(R.id.tvPdfShare).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_SUBJECT, title);
                send.putExtra(Intent.EXTRA_TEXT, title + "\n" + url);
                startActivity(Intent.createChooser(send, "Share this document"));
            }
        });
        ((Button) findViewById(R.id.btnPdfRetry)).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                start();
            }
        });
        ((Button) findViewById(R.id.btnPdfExternal)).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openElsewhere(PdfViewerActivity.this, url);
            }
        });

        adapter = new PagesAdapter();
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showZoom(position);
            }
        });
        listView.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(AbsListView view, int scrollState) {
            }

            @Override
            public void onScroll(AbsListView view, int first, int visible, int total) {
                updateCounter(first, visible);
            }
        });

        buildToolbar();
        headerIcon(R.id.tvBack, R.drawable.ic_pdfv_back, "Back");
        headerIcon(R.id.tvPdfBookmark, R.drawable.ic_pdfv_note, "Save note");
        headerIcon(R.id.tvPdfShare, R.drawable.ic_pdfv_share, "Share");
        applySettings();
        start();
    }

    // ----------------------------------------------------------------- toolbar

    private LinearLayout toolbar;
    private View header;
    private boolean fullScreen = false;
    private int theme;

    private void buildToolbar() {
        LinearLayout root = (LinearLayout) listView.getParent().getParent();
        header = root.getChildAt(0);
        toolbar = new LinearLayout(this);
        toolbar.setBackgroundColor(PdfTools.BAR);
        PdfTools.addEqual(toolbar, PdfTools.button(this, R.drawable.ic_pdfv_pages, "Pages", new View.OnClickListener() {
            public void onClick(View v) { showThumbnails(); }
        }));
        PdfTools.addEqual(toolbar, PdfTools.button(this, R.drawable.ic_pdfv_goto, "Go to", new View.OnClickListener() {
            public void onClick(View v) { showGoTo(); }
        }));
        PdfTools.addEqual(toolbar, PdfTools.button(this, R.drawable.ic_pdfv_bookmark, "Bookmarks", new View.OnClickListener() {
            public void onClick(View v) { showBookmarks(); }
        }));
        PdfTools.addEqual(toolbar, PdfTools.button(this, R.drawable.ic_pdfv_display, "Display", new View.OnClickListener() {
            public void onClick(View v) { showDisplay(); }
        }));
        PdfTools.addEqual(toolbar, PdfTools.button(this, R.drawable.ic_pdfv_fullscreen, "Full screen", new View.OnClickListener() {
            public void onClick(View v) { setFullScreen(true); }
        }));
        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void headerIcon(int id, int icon, String description) {
        TextView t = (TextView) findViewById(id);
        t.setText("");
        t.setCompoundDrawablesWithIntrinsicBounds(icon, 0, 0, 0);
        t.setContentDescription(LanguageManager.tr(this, description));
        t.setPadding(dp(8), dp(8), dp(8), dp(8));
    }

    private void applySettings() {
        theme = PdfTools.prefs(this).getInt("theme", PdfTools.THEMES[0]);
        listView.setKeepScreenOn(PdfTools.prefs(this).getBoolean("awake", false));
        listView.setBackgroundColor(theme == PdfTools.THEMES[5] ? 0xFF202124 : 0xFFDDE1E8);
        adapter.notifyDataSetChanged();
    }

    private void setFullScreen(boolean on) {
        fullScreen = on;
        header.setVisibility(on ? View.GONE : View.VISIBLE);
        toolbar.setVisibility(on ? View.GONE : View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(on ? View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY : 0);
        if (on) Toast.makeText(this, LanguageManager.tr(this, "Press Back to leave full screen"), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (fullScreen) setFullScreen(false);
        else super.onBackPressed();
    }

    private void jumpTo(int page) {
        lastFirst = page;
        listView.setSelection(page);
    }

    private void showThumbnails() {
        if (pageCount <= 0) return;
        GridView grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(dp(8));
        grid.setVerticalSpacing(dp(8));
        final int w = (getResources().getDisplayMetrics().widthPixels - dp(52)) / 3;
        grid.setAdapter(new BaseAdapter() {
            public int getCount() { return pageCount; }
            public Object getItem(int i) { return null; }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                TextView t = old == null ? new TextView(PdfViewerActivity.this) : (TextView) old;
                t.setTextColor(PdfTools.TEXT);
                t.setGravity(Gravity.CENTER);
                t.setText(String.valueOf(i + 1));
                thumbnail(i, w, t);
                return t;
            }
        });
        grid.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                getResources().getDisplayMetrics().heightPixels * 6 / 10));
        final Dialog d = PdfTools.sheet(this, "Pages", grid);
        grid.setSelection(lastFirst);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> a, View v, int i, long id) {
                d.dismiss();
                jumpTo(i);
            }
        });
    }

    /** Draws a small page picture above the number in "target". */
    private void thumbnail(final int page, final int w, final TextView target) {
        final int h = Math.max(1, Math.round((float) w * pageH[page] / pageW[page]));
        final String key = "t" + page;
        target.setTag(key);
        Bitmap b = cache.get(key);
        BitmapDrawable d = b == null ? null : new BitmapDrawable(getResources(), b);
        Drawable show = d != null ? d : new ColorDrawable(Color.WHITE);
        show.setBounds(0, 0, w, h);
        show.setColorFilter(PdfTools.filter(theme));
        target.setCompoundDrawables(null, show, null, null);
        if (b != null) return;
        exec.submit(new Runnable() {
            public void run() {
                if (closed || renderer == null || !key.equals(target.getTag())) return;
                try {
                    final Bitmap made = renderPage(page, w, h);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (closed) return;
                            cache.put(key, made);
                            if (key.equals(target.getTag())) thumbnail(page, w, target);
                        }
                    });
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private void showGoTo() {
        if (pageCount <= 0) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        final TextView label = new TextView(this);
        label.setTextColor(PdfTools.TEXT);
        label.setGravity(Gravity.CENTER);
        label.setText((lastFirst + 1) + " / " + pageCount);
        SeekBar bar = new SeekBar(this);
        bar.setMax(pageCount - 1);
        bar.setProgress(lastFirst);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                label.setText((p + 1) + " / " + pageCount);
                if (user) jumpTo(p);
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        box.addView(label);
        box.addView(bar);
        PdfTools.sheet(this, "Go to page", box);
    }

    private void showBookmarks() {
        if (pageCount <= 0) return;
        final int here = lastFirst;
        final List<Integer> marks = PdfTools.bookmarks(this, url);
        List<String> rows = new ArrayList<String>();
        rows.add((marks.contains(here) ? "\u2212  Remove page " : "+  Bookmark page ") + (here + 1));
        for (int p : marks) rows.add("\u2605  Page " + (p + 1));
        new AlertDialog.Builder(this).setTitle("Bookmarks")
                .setItems(rows.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int i) {
                        if (i == 0) PdfTools.toggleBookmark(PdfViewerActivity.this, url, here);
                        else if (marks.get(i - 1) < pageCount) jumpTo(marks.get(i - 1));
                    }
                }).show();
    }

    private void showDisplay() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout colors = new LinearLayout(this);
        for (final int color : PdfTools.THEMES) {
            TextView dot = new TextView(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(color);
            g.setStroke(dp(color == theme ? 3 : 1), color == theme ? 0xFF4C8DFF : 0xFF888888);
            dot.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(40));
            lp.rightMargin = dp(10);
            colors.addView(dot, lp);
            dot.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    PdfTools.prefs(PdfViewerActivity.this).edit().putInt("theme", color).apply();
                    applySettings();
                }
            });
        }
        CheckBox awake = new CheckBox(this);
        awake.setText(LanguageManager.tr(this, "Keep screen on"));
        awake.setTextColor(PdfTools.TEXT);
        awake.setChecked(listView.getKeepScreenOn());
        awake.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) {
                PdfTools.prefs(PdfViewerActivity.this).edit().putBoolean("awake", on).apply();
                applySettings();
            }
        });
        box.addView(colors);
        box.addView(awake);
        PdfTools.sheet(this, "Reading background", box);
    }

    /** Opens a PDF address in whatever app the phone has for it (used when the viewer can't). */
    public static void openElsewhere(Activity a, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(Uri.parse(url), "application/pdf");
            a.startActivity(i);
        } catch (Exception e) {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e2) {
                Toast.makeText(a, LanguageManager.tr(a, "No app found to open this document."), Toast.LENGTH_LONG).show();
            }
        }
    }

    // ------------------------------------------------------------ download + open

    /** Where this document is kept on the phone. */
    public static File cacheDir(android.content.Context c) {
        File d = new File(c.getCacheDir(), "pdfs");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private File localFile() {
        if (Downloads.allowed(this) && Downloads.has(this, url)) {
            return Downloads.file(this, url);   // saved for offline reading (Premium)
        }
        return new File(cacheDir(this), Downloads.nameOf(url));
    }

    private void start() {
        showLoading("Opening document...");
        final File f = localFile();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (!f.exists() || f.length() == 0) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                showLoading("Downloading... 0%");
                            }
                        });
                        ApiClient.downloadUrlToFile(url, f, new ApiClient.UploadListener() {
                            private int last = -1;

                            @Override
                            public boolean onProgress(long got, long total) {
                                if (total > 0) {
                                    final int pct = (int) (got * 100 / total);
                                    if (pct != last) {
                                        last = pct;
                                        runOnUiThread(new Runnable() {
                                            @Override
                                            public void run() {
                                                tvStatus.setText("Downloading... " + pct + "%");
                                            }
                                        });
                                    }
                                }
                                return !cancelDownload;
                            }
                        });
                    }
                } catch (ApiClient.ApiException e) {
                    if (e.code != -1) showError(e.getMessage());
                    return;
                }
                openRenderer(f);
            }
        }).start();
    }

    private void openRenderer(final File f) {
        exec.submit(new Runnable() {
            @Override
            public void run() {
                if (closed) return;
                try {
                    pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
                    renderer = new PdfRenderer(pfd);
                    int n = renderer.getPageCount();
                    int[] w = new int[n];
                    int[] h = new int[n];
                    for (int i = 0; i < n; i++) {
                        PdfRenderer.Page p = renderer.openPage(i);
                        w[i] = Math.max(1, p.getWidth());
                        h[i] = Math.max(1, p.getHeight());
                        p.close();
                    }
                    pageW = w;
                    pageH = h;
                    pageCount = n;
                } catch (Exception e) {
                    // Damaged file, a password-protected PDF, or a half-downloaded copy.
                    f.delete();
                    closeRendererNow();
                    showError("This document can't be shown inside the app. "
                            + "It may be damaged or protected by a password.");
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (closed) return;
                        if (pageCount == 0) {
                            showError("This document has no pages.");
                            return;
                        }
                        loadingBox.setVisibility(View.GONE);
                        errorBox.setVisibility(View.GONE);
                        listView.setVisibility(View.VISIBLE);
                        tvCounter.setVisibility(View.VISIBLE);
                        adapter.notifyDataSetChanged();
                        updateCounter(0, 1);
                        // Open on the page the student was reading last time.
                        final int saved = Resume.pdfPage(PdfViewerActivity.this, url);
                        if (saved > 0 && saved < pageCount) {
                            lastFirst = saved;
                            listView.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (closed) return;
                                    listView.setSelection(saved);
                                    restored = true;
                                    Toast.makeText(PdfViewerActivity.this, LanguageManager.tr(PdfViewerActivity.this, "Back to page ") + (saved + 1), Toast.LENGTH_SHORT).show();
                                }
                            });
                        } else {
                            restored = true;
                        }
                    }
                });
            }
        });
    }

    /** Must run on the "exec" thread. */
    private void closeRendererNow() {
        try {
            if (renderer != null) renderer.close();
        } catch (Exception ignored) {
        }
        try {
            if (pfd != null) pfd.close();
        } catch (Exception ignored) {
        }
        renderer = null;
        pfd = null;
    }

    private void showLoading(String text) {
        tvStatus.setText(text);
        loadingBox.setVisibility(View.VISIBLE);
        errorBox.setVisibility(View.GONE);
        listView.setVisibility(View.GONE);
        tvCounter.setVisibility(View.GONE);
    }

    private void showError(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (closed) return;
                tvError.setText(message);
                loadingBox.setVisibility(View.GONE);
                listView.setVisibility(View.GONE);
                tvCounter.setVisibility(View.GONE);
                errorBox.setVisibility(View.VISIBLE);
            }
        });
    }

    // ------------------------------------------------------------------- pages

    private void updateCounter(int first, int visible) {
        if (pageCount == 0) return;
        if (restored) lastFirst = first;
        int shown = first + 1;
        // When the list is scrolled to the end the last page may only be partly the "first" one.
        if (first + visible >= pageCount) shown = Math.max(shown, pageCount);
        tvCounter.setText("Page " + Math.min(shown, pageCount) + " of " + pageCount);
    }

    private int listPageWidth() {
        int w = listView.getWidth() - listView.getPaddingLeft() - listView.getPaddingRight();
        if (w <= 0) {
            w = getResources().getDisplayMetrics().widthPixels - dp(16);
        }
        return w;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private class PagesAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return pageCount;
        }

        @Override
        public Object getItem(int position) {
            return null;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ImageView iv = (ImageView) convertView;
            if (iv == null) {
                iv = new ImageView(PdfViewerActivity.this);
                iv.setScaleType(ImageView.ScaleType.FIT_XY);
                iv.setBackgroundColor(Color.WHITE);
            }
            int w = listPageWidth();
            int h = Math.max(1, Math.round((float) w * pageH[position] / pageW[position]));
            AbsListView.LayoutParams lp = new AbsListView.LayoutParams(w, h);
            iv.setLayoutParams(lp);
            iv.setColorFilter(PdfTools.filter(theme));

            String key = position + "@" + w;
            Bitmap b = cache.get(key);
            if (b != null) {
                iv.setImageBitmap(b);
            } else {
                iv.setImageDrawable(null);
                requestPage(position, w, h, key);
            }
            return iv;
        }
    }

    /** Draws one page in the background, then refreshes the list. */
    private void requestPage(final int position, final int w, final int h, final String key) {
        if (pending.contains(key)) return;
        pending.add(key);
        exec.submit(new Runnable() {
            @Override
            public void run() {
                Bitmap bmp = null;
                if (!closed && renderer != null) {
                    try {
                        bmp = renderPage(position, w, h);
                    } catch (Throwable ignored) {
                        // out of memory or a page the system can't draw: leave it blank
                    }
                }
                final Bitmap result = bmp;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        pending.remove(key);
                        if (closed) return;
                        if (result != null) {
                            cache.put(key, result);
                            adapter.notifyDataSetChanged();
                        }
                    }
                });
            }
        });
    }

    /** Must run on the "exec" thread. */
    private Bitmap renderPage(int position, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.WHITE);
        PdfRenderer.Page page = renderer.openPage(position);
        try {
            page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        } finally {
            page.close();
        }
        return b;
    }

    // -------------------------------------------------------------------- zoom

    /** Full-screen, high-resolution page you can pinch, drag and double-tap. */
    private void showZoom(final int position) {
        if (position < 0 || position >= pageCount) return;

        final Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF202124);

        final ZoomImageView zoom = new ZoomImageView(this);
        root.addView(zoom, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final TextView hint = new TextView(this);
        hint.setText("Loading page " + (position + 1) + "...");
        hint.setTextColor(0xFFFFFFFF);
        hint.setTextSize(15);
        root.addView(hint, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        TextView close = new TextView(this);
        close.setText("Close ✕");
        close.setTextColor(0xFFFFFFFF);
        close.setTextSize(15);
        close.setBackgroundResource(R.drawable.bg_pill_dark);
        close.setPadding(dp(16), dp(8), dp(16), dp(8));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.RIGHT);
        clp.topMargin = dp(16);
        clp.rightMargin = dp(16);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        root.addView(close, clp);

        TextView tip = new TextView(this);
        tip.setText("Pinch or double-tap to zoom");
        tip.setTextColor(0xFFCCCCCC);
        tip.setTextSize(12);
        root.addView(tip, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        ((FrameLayout.LayoutParams) tip.getLayoutParams()).bottomMargin = dp(14);

        zoom.setColorFilter(PdfTools.filter(theme));
        d.setContentView(root);

        // This bitmap is not in the cache, so it is released when the dialog closes.
        final Bitmap[] holder = new Bitmap[1];
        final boolean[] dismissed = new boolean[1];
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialog) {
                dismissed[0] = true;
                zoom.setImageDrawable(null);
                if (holder[0] != null) {
                    holder[0].recycle();
                    holder[0] = null;
                }
            }
        });
        d.show();

        // Sharper than the list, but never more than a share of the memory.
        float aspect = (float) pageH[position] / pageW[position];
        int w = Math.min(Math.round(getResources().getDisplayMetrics().widthPixels * 2.2f), 2200);
        long budget = Runtime.getRuntime().maxMemory() / 5;
        while (w > 600 && (long) w * Math.round(w * aspect) * 4 > budget) {
            w = Math.round(w * 0.85f);
        }
        final int rw = w;
        final int rh = Math.max(1, Math.round(w * aspect));

        exec.submit(new Runnable() {
            @Override
            public void run() {
                Bitmap bmp = null;
                if (!closed && renderer != null) {
                    try {
                        bmp = renderPage(position, rw, rh);
                    } catch (Throwable ignored) {
                    }
                }
                final Bitmap result = bmp;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (dismissed[0] || closed) {
                            if (result != null) result.recycle();
                            return;
                        }
                        if (result == null) {
                            hint.setText("This page can't be enlarged.");
                            return;
                        }
                        holder[0] = result;
                        hint.setVisibility(View.GONE);
                        zoom.setImageBitmap(result);
                    }
                });
            }
        });
    }

    // --------------------------------------------------------------- life cycle

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // The pages must be redrawn for the new width.
        listView.post(new Runnable() {
            @Override
            public void run() {
                adapter.notifyDataSetChanged();
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Only once the pages are on screen, so a document that never loaded doesn't erase the place.
        if (pageCount > 0 && restored) Resume.savePdfPage(this, url, lastFirst);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        closed = true;
        cancelDownload = true;
        if (cache != null) cache.evictAll();
        // Close the renderer only after any page that is being drawn has finished.
        try {
            exec.submit(new Runnable() {
                @Override
                public void run() {
                    closeRendererNow();
                }
            });
        } catch (Exception ignored) {
        }
        exec.shutdown();
    }
}
