package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Locale;

/** The list of video lessons. Everyone can watch; admins can also add and delete. */
public class VideosActivity extends MkActivity {

    private Session session;
    private LinearLayout list;
    private View scroll;
    private View loadingBox;
    private View messageBox;
    private TextView tvMessage;
    private TextView btnAdd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_videos);
        BottomNav.attach(this, 1);

        list = (LinearLayout) findViewById(R.id.listContainer);
        Anim.listTransition(list);
        scroll = findViewById(R.id.scroll);
        loadingBox = findViewById(R.id.loadingBox);
        messageBox = findViewById(R.id.messageBox);
        tvMessage = (TextView) findViewById(R.id.tvMessage);
        btnAdd = (TextView) findViewById(R.id.btnAdd);
        Button btnRetry = (Button) findViewById(R.id.btnRetry);

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnRetry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load();
            }
        });

        btnAdd.setVisibility(session.isAdmin() ? View.VISIBLE : View.INVISIBLE);
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(VideosActivity.this, AddVideoActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list != null) load();
    }

    private void showLoading() {
        loadingBox.setVisibility(View.VISIBLE);
        messageBox.setVisibility(View.GONE);
        scroll.setVisibility(View.GONE);
    }

    private void showMessage(String text, boolean canRetry) {
        loadingBox.setVisibility(View.GONE);
        scroll.setVisibility(View.GONE);
        messageBox.setVisibility(View.VISIBLE);
        tvMessage.setText(text);
        findViewById(R.id.btnRetry).setVisibility(canRetry ? View.VISIBLE : View.GONE);
    }

    private void load() {
        showLoading();
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.get("videos.php", token);
                    final JSONArray arr = r.getJSONArray("videos");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) render(arr);
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            if (e.code == 401) {
                                Toast.makeText(VideosActivity.this, LanguageManager.tr(VideosActivity.this, "Session expired. Please log in again."), Toast.LENGTH_LONG).show();
                                finish();
                            } else {
                                String more = "";
                                if (Downloads.allowed(VideosActivity.this)
                                        && Downloads.list(VideosActivity.this).size() > 0) {
                                    more = "\n\nYour saved lessons are still available: "
                                            + "open \"My downloads\" from the menu button on the Home screen.";
                                }
                                showMessage(e.getMessage() + more, true);
                            }
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) showMessage("Unexpected reply from the server.", true);
                        }
                    });
                }
            }
        }).start();
    }

    private void render(JSONArray arr) {
        list.removeAllViews();
        if (arr.length() == 0) {
            showMessage(session.isAdmin()
                    ? "No videos yet. Tap \"+ Add\" to publish the first lesson."
                    : "No video lessons yet. Check back soon.", false);
            return;
        }
        loadingBox.setVisibility(View.GONE);
        messageBox.setVisibility(View.GONE);
        scroll.setVisibility(View.VISIBLE);

        for (int i = 0; i < arr.length(); i++) {
            JSONObject v = arr.optJSONObject(i);
            if (v != null) list.addView(buildCard(v));
        }
    }

    private View buildCard(JSONObject v) {
        final int id = v.optInt("id");
        final String title = v.optString("title", "");
        final String caption = v.optString("caption", "");
        final String url = v.optString("url", "");
        long size = v.optLong("size", 0);
        final long fileSize = size;
        final String meta = buildMeta(v.optString("created_at", ""), size);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int pad = dp(14);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);

        PlayPauseView play = new PlayPauseView(this);
        play.setPlaying(false);
        play.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        card.addView(play);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(14);
        col.setLayoutParams(colLp);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(16);
        tvTitle.setTextColor(getResources().getColor(R.color.text_dark));
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setMaxLines(2);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(tvTitle);

        if (caption.length() > 0) {
            TextView tvCaption = new TextView(this);
            tvCaption.setText(caption);
            tvCaption.setTextSize(13);
            tvCaption.setTextColor(getResources().getColor(R.color.text_muted));
            tvCaption.setMaxLines(2);
            tvCaption.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(tvCaption);
        }

        if (meta.length() > 0) {
            TextView tvMeta = new TextView(this);
            tvMeta.setText(meta);
            tvMeta.setTextSize(12);
            tvMeta.setTextColor(getResources().getColor(R.color.primary));
            tvMeta.setPadding(0, dp(4), 0, 0);
            col.addView(tvMeta);
        }

        addActions(col, id, title, v.optBoolean("liked", false), v.optInt("likes", 0),
                v.optInt("comments", 0));
        addOfflineButton(col, title, caption, url, size);

        if (session.isAdmin()) {
            TextView tvDelete = new TextView(this);
            tvDelete.setText("Delete");
            tvDelete.setTextSize(13);
            tvDelete.setTextColor(getResources().getColor(R.color.accent));
            tvDelete.setPadding(0, dp(8), dp(16), dp(4));
            tvDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(id, title);
                }
            });
            col.addView(tvDelete);
        }
        card.addView(col);

        final boolean vLiked = v.optBoolean("liked", false);
        final int vLikes = v.optInt("likes", 0);
        final int vComments = v.optInt("comments", 0);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openVideo(title, caption, url, meta, id, vLiked, vLikes, vComments, fileSize);
            }
        });
        return card;
    }

    /** "Save offline" under a lesson (only for videos the phone can store, not YouTube links). */
    private void addOfflineButton(LinearLayout col, String title, String caption, String url, long size) {
        if (!OfflineSave.isDirectVideo(url)) return;
        TextView tv = new TextView(this);
        tv.setTextSize(14);
        tv.setPadding(0, dp(4), dp(16), dp(8));
        OfflineSave.bind(this, tv, Downloads.KIND_VIDEO, url, title, caption, size, null);
        col.addView(tv);
    }

    /** The "Like" and "Comments" buttons under a lesson. */
    private void addActions(LinearLayout col, final int id, final String title,
                            boolean liked0, int likes0, int comments0) {
        final boolean[] liked = {liked0};
        final int[] likes = {likes0};
        final boolean[] busy = {false};

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        final TextView tvLike = new TextView(this);
        tvLike.setTextSize(14);
        tvLike.setPadding(0, dp(8), dp(22), dp(8));
        bindLike(tvLike, liked[0], likes[0]);
        tvLike.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleLike(id, tvLike, liked, likes, busy);
            }
        });
        row.addView(tvLike);

        TextView tvComments = new TextView(this);
        tvComments.setTextSize(14);
        tvComments.setTextColor(getResources().getColor(R.color.primary));
        tvComments.setText(comments0 > 0 ? "Comments (" + comments0 + ")" : "Comment");
        tvComments.setPadding(0, dp(8), dp(16), dp(8));
        tvComments.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(VideosActivity.this, CommentsActivity.class);
                i.putExtra(CommentsActivity.EXTRA_VIDEO_ID, id);
                i.putExtra(CommentsActivity.EXTRA_TITLE, title);
                startActivity(i);
            }
        });
        row.addView(tvComments);
        col.addView(row);
    }

    private void bindLike(TextView tv, boolean liked, int count) {
        tv.setText("\u2665  " + (liked ? "Liked" : "Like") + (count > 0 ? "  " + count : ""));
        tv.setTextColor(getResources().getColor(liked ? R.color.accent : R.color.text_muted));
        tv.setTypeface(null, liked ? Typeface.BOLD : Typeface.NORMAL);
    }

    /** Like or unlike: shown at once, then confirmed by the server (or undone if it fails). */
    private void toggleLike(final int id, final TextView tv, final boolean[] liked,
                            final int[] likes, final boolean[] busy) {
        if (busy[0]) return;
        busy[0] = true;
        final boolean oldLiked = liked[0];
        final int oldLikes = likes[0];
        liked[0] = !liked[0];
        likes[0] = Math.max(0, likes[0] + (liked[0] ? 1 : -1));
        bindLike(tv, liked[0], likes[0]);

        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("video_id", String.valueOf(id));
        new Thread(new Runnable() {
            @Override
            public void run() {
                JSONObject res = null;
                String error = null;
                try {
                    res = ApiClient.post("video_like.php", token, fields);
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final JSONObject r = res;
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy[0] = false;
                        if (isFinishing()) return;
                        if (r != null) {
                            liked[0] = r.optBoolean("liked", liked[0]);
                            likes[0] = r.optInt("likes", likes[0]);
                        } else {
                            liked[0] = oldLiked;
                            likes[0] = oldLikes;
                            Toast.makeText(VideosActivity.this, LanguageManager.tr(VideosActivity.this, err) , Toast.LENGTH_LONG).show();
                        }
                        bindLike(tv, liked[0], likes[0]);
                    }
                });
            }
        }).start();
    }

    private void openVideo(String title, String caption, String url, String meta,
                           int id, boolean liked, int likes, int comments, long fileSize) {
        if (isDirectVideo(url)) {
            Intent i = new Intent(this, PlayerActivity.class);
            i.putExtra(PlayerActivity.EXTRA_URL, url);
            i.putExtra(PlayerActivity.EXTRA_TITLE, title);
            i.putExtra(PlayerActivity.EXTRA_CAPTION, caption);
            i.putExtra(PlayerActivity.EXTRA_META, meta);
            i.putExtra(PlayerActivity.EXTRA_VIDEO_ID, id);
            i.putExtra(PlayerActivity.EXTRA_SIZE, fileSize);
            i.putExtra(PlayerActivity.EXTRA_LIKED, liked);
            i.putExtra(PlayerActivity.EXTRA_LIKES, likes);
            i.putExtra(PlayerActivity.EXTRA_COMMENTS, comments);
            startActivity(i);
        } else {
            // A web page (YouTube, Vimeo...): let the phone open it in the right app.
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) {
                Toast.makeText(this, LanguageManager.tr(this, "No app found to open this link."), Toast.LENGTH_LONG).show();
            }
        }
    }

    private static boolean isDirectVideo(String url) {
        String u = url.toLowerCase(Locale.US);
        int q = u.indexOf('?');
        if (q >= 0) u = u.substring(0, q);
        return u.endsWith(".mp4") || u.endsWith(".m4v") || u.endsWith(".3gp") || u.endsWith(".webm");
    }

    private String buildMeta(String createdAt, long size) {
        String date = "";
        if (createdAt.length() >= 10) {
            try {
                java.util.Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        .parse(createdAt.substring(0, 10));
                date = new SimpleDateFormat("d MMM yyyy", Locale.US).format(d);
            } catch (Exception e) {
                date = createdAt.substring(0, 10);
            }
        }
        String sz = size > 0 ? Formatter.formatShortFileSize(this, size) : "";
        if (date.length() > 0 && sz.length() > 0) return date + "  \u00B7  " + sz;
        return date.length() > 0 ? date : sz;
    }

    private void confirmDelete(final int id, String title) {
        new LanguageManager.Builder(this)
                .setTitle("Delete video?")
                .setMessage("\"" + title + "\" will be removed for all students.")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteVideo(id);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteVideo(final int id) {
        showLoading();
        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("id", String.valueOf(id));
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    ApiClient.post("delete_video.php", token, fields);
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (err != null) {
                            Toast.makeText(VideosActivity.this, LanguageManager.tr(VideosActivity.this, err) , Toast.LENGTH_LONG).show();
                        }
                        load();
                    }
                });
            }
        }).start();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
