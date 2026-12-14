package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Locale;

/** Comments and likes of one video lesson. */
public class CommentsActivity extends MkActivity {

    public static final String EXTRA_VIDEO_ID = "video_id";
    public static final String EXTRA_TITLE = "title";

    private Session session;
    private int videoId;

    private ScrollView scroll;
    private LinearLayout commentList;
    private View loadingBox;
    private View messageBox;
    private TextView tvMessage;
    private TextView tvLessonTitle;
    private TextView btnLike;
    private EditText etComment;
    private Button btnSend;

    private boolean liked = false;
    private int likes = 0;
    private boolean likeBusy = false;
    private boolean sending = false;
    private boolean firstLoad = true;

    private static final int BLUE = 0xFF173B8F;
    private static final int BLUE_SOFT = 0xFFEAF0FF;
    private static final int GREEN = 0xFF16845B;
    private static final int GREEN_SOFT = 0xFFE6F6EF;
    private static final int ORANGE = 0xFFC66A00;
    private static final int ORANGE_SOFT = 0xFFFFF3E0;
    private TextView tabAll;
    private TextView tabQuestions;
    private TextView btnAsk;
    private TextView replyBar;
    private boolean onlyQuestions = false;
    private boolean askMode = false;
    private int replyToId = 0;
    private String replyToName = "";
    private boolean amAdmin = false;
    private int unanswered = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        videoId = getIntent().getIntExtra(EXTRA_VIDEO_ID, 0);
        if (!session.isLoggedIn() || videoId <= 0) {
            finish();
            return;
        }
        setContentView(R.layout.activity_comments);

        scroll = (ScrollView) findViewById(R.id.scroll);
        commentList = (LinearLayout) findViewById(R.id.commentList);
        loadingBox = findViewById(R.id.loadingBox);
        messageBox = findViewById(R.id.messageBox);
        tvMessage = (TextView) findViewById(R.id.tvMessage);
        tvLessonTitle = (TextView) findViewById(R.id.tvLessonTitle);
        btnLike = (TextView) findViewById(R.id.btnLike);
        etComment = (EditText) findViewById(R.id.etComment);
        btnSend = (Button) findViewById(R.id.btnSend);

        tabAll = (TextView) findViewById(R.id.tabAll);
        tabQuestions = (TextView) findViewById(R.id.tabQuestions);
        btnAsk = (TextView) findViewById(R.id.btnAsk);
        replyBar = (TextView) findViewById(R.id.replyBar);
        amAdmin = session.isAdmin();
        if (amAdmin) btnAsk.setVisibility(View.GONE);
        tabAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onlyQuestions = false;
                styleTabs();
                load(false);
            }
        });
        tabQuestions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onlyQuestions = true;
                styleTabs();
                load(false);
            }
        });
        btnAsk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startAsking();
            }
        });
        replyBar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearMode();
            }
        });
        styleTabs();

        String title = getIntent().getStringExtra(EXTRA_TITLE);
        tvLessonTitle.setText(title == null ? "" : title);
        bindLike();

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnRetry).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load(false);
            }
        });
        btnLike.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleLike();
            }
        });
        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendComment();
            }
        });

        load(true);
    }

    // ---------- loading ----------

    private void load(final boolean scrollToEnd) {
        if (firstLoad) {
            loadingBox.setVisibility(View.VISIBLE);
            messageBox.setVisibility(View.GONE);
            scroll.setVisibility(View.GONE);
        }
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("video_comments.php?video_id=" + videoId + (onlyQuestions ? "&only=questions" : ""), token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            firstLoad = false;
                            render(r, scrollToEnd);
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            if (e.code == 401) {
                                Toast.makeText(CommentsActivity.this, LanguageManager.tr(CommentsActivity.this, "Session expired. Please log in again."), Toast.LENGTH_LONG).show();
                                finish();
                            } else {
                                showError(e.getMessage());
                            }
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) showError("Unexpected reply from the server.");
                        }
                    });
                }
            }
        }).start();
    }

    private void showError(String text) {
        if (!firstLoad) {
            Toast.makeText(this, LanguageManager.tr(this, text) , Toast.LENGTH_LONG).show();
            return;
        }
        loadingBox.setVisibility(View.GONE);
        scroll.setVisibility(View.GONE);
        messageBox.setVisibility(View.VISIBLE);
        tvMessage.setText(text);
    }

    private void render(JSONObject r, boolean scrollToEnd) {
        liked = r.optBoolean("liked", false);
        likes = r.optInt("likes", 0);
        bindLike();
        String title = r.optString("title", "");
        if (title.length() > 0) tvLessonTitle.setText(title);

        loadingBox.setVisibility(View.GONE);
        messageBox.setVisibility(View.GONE);
        scroll.setVisibility(View.VISIBLE);

        unanswered = r.optInt("unanswered", 0);
        styleTabs();
        commentList.removeAllViews();
        JSONArray arr = r.optJSONArray("comments");
        if (arr == null || arr.length() == 0) {
            TextView empty = new TextView(this);
            empty.setText(onlyQuestions
                    ? "No questions yet. Tap \"Ask the teacher\" if something is not clear."
                    : "No comments yet. Be the first to comment!");
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            empty.setTextSize(14);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(40), 0, dp(40));
            commentList.addView(empty);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject c = arr.optJSONObject(i);
            if (c != null) commentList.addView(buildComment(c));
        }
        if (scrollToEnd) {
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    scroll.fullScroll(View.FOCUS_DOWN);
                }
            });
        }
    }

    private View buildComment(JSONObject c) {
        final int id = c.optInt("id");
        String name = c.optString("name", "");
        boolean mine = c.optBoolean("mine", false);
        boolean admin = c.optBoolean("is_admin", false);
        boolean canDelete = c.optBoolean("can_delete", false);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundResource(R.drawable.bg_card);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(10);
        row.setLayoutParams(rowLp);

        ImageView avatar = new ImageView(this);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        avatar.setImageBitmap(ImageUtil.initials(name, dp(76)));
        row.addView(avatar);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(10);
        col.setLayoutParams(colLp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvName = new TextView(this);
        tvName.setText(mine ? name + " (you)" : name);
        tvName.setTextSize(14);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(getResources().getColor(R.color.text_dark));
        tvName.setSingleLine(true);
        head.addView(tvName);

        if (admin) {
            TextView badge = new TextView(this);
            badge.setText("ADMIN");
            badge.setTextSize(10);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setTextColor(0xFFFFFFFF);
            badge.setBackgroundResource(R.drawable.bg_badge);
            badge.setPadding(dp(6), dp(1), dp(6), dp(1));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bl.leftMargin = dp(6);
            badge.setLayoutParams(bl);
            head.addView(badge);
        }
        col.addView(head);

        TextView tvDate = new TextView(this);
        tvDate.setText(formatDate(c.optString("created_at", "")));
        tvDate.setTextSize(11);
        tvDate.setTextColor(getResources().getColor(R.color.text_muted));
        col.addView(tvDate);

        TextView tvText = new TextView(this);
        tvText.setText(c.optString("text", ""));
        tvText.setTextSize(15);
        tvText.setTextColor(getResources().getColor(R.color.text_dark));
        tvText.setPadding(0, dp(6), 0, 0);
        col.addView(tvText);

        final boolean isQuestion = c.optBoolean("is_question", false);
        final boolean answered = c.optBoolean("answered", false);
        final String shownName = name;
        if (isQuestion) {
            TextView st = new TextView(this);
            st.setText(answered ? "\u2713 Answered by the teacher" : "\u23F3 Waiting for the teacher");
            st.setTextSize(11);
            st.setTypeface(null, Typeface.BOLD);
            st.setTextColor(answered ? GREEN : ORANGE);
            st.setBackgroundColor(answered ? GREEN_SOFT : ORANGE_SOFT);
            st.setPadding(dp(8), dp(3), dp(8), dp(3));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(8);
            col.addView(st, slp);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.addView(actionText("Reply", BLUE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startReply(id, shownName);
            }
        }));
        if (amAdmin && isQuestion) {
            actions.addView(actionText(answered ? "Reopen" : "Mark answered", GREEN, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    markAnswered(id, !answered);
                }
            }));
        }
        if (canDelete) {
            actions.addView(actionText("Delete", getResources().getColor(R.color.accent), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(id);
                }
            }));
        }
        col.addView(actions);

        JSONArray reps = c.optJSONArray("replies");
        for (int i = 0; reps != null && i < reps.length(); i++) {
            JSONObject rp = reps.optJSONObject(i);
            if (rp != null) col.addView(buildReply(rp, id, shownName));
        }
        row.addView(col);
        return row;
    }

    private TextView actionText(String text, int color, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(color);
        t.setPadding(0, dp(8), dp(18), dp(4));
        t.setOnClickListener(l);
        return t;
    }

    /** One reply under a comment, slightly indented, with a blue bar on the left. */
    private View buildReply(JSONObject rp, final int rootId, final String rootName) {
        final int rid = rp.optInt("id");
        String name = rp.optString("name", "");
        boolean admin = rp.optBoolean("is_admin", false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(admin ? BLUE_SOFT : 0xFFF5F6FA);
        box.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        box.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView tn = new TextView(this);
        tn.setText(rp.optBoolean("mine", false) ? name + " (you)" : name);
        tn.setTextSize(13);
        tn.setTypeface(null, Typeface.BOLD);
        tn.setTextColor(getResources().getColor(R.color.text_dark));
        tn.setSingleLine(true);
        head.addView(tn);
        if (admin) {
            TextView badge = new TextView(this);
            badge.setText("TEACHER");
            badge.setTextSize(10);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setTextColor(0xFFFFFFFF);
            badge.setBackgroundResource(R.drawable.bg_badge);
            badge.setPadding(dp(6), dp(1), dp(6), dp(1));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bl.leftMargin = dp(6);
            head.addView(badge, bl);
        }
        box.addView(head);
        TextView td = new TextView(this);
        td.setText(formatDate(rp.optString("created_at", "")));
        td.setTextSize(11);
        td.setTextColor(getResources().getColor(R.color.text_muted));
        box.addView(td);
        TextView tt = new TextView(this);
        tt.setText(rp.optString("text", ""));
        tt.setTextSize(14);
        tt.setTextColor(getResources().getColor(R.color.text_dark));
        tt.setPadding(0, dp(4), 0, 0);
        box.addView(tt);
        LinearLayout acts = new LinearLayout(this);
        acts.addView(actionText("Reply", BLUE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startReply(rootId, rootName);
            }
        }));
        if (rp.optBoolean("can_delete", false)) {
            acts.addView(actionText("Delete", getResources().getColor(R.color.accent), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(rid);
                }
            }));
        }
        box.addView(acts);
        return box;
    }

    // ---------- reply / ask the teacher / answered ----------

    private void styleTabs() {
        styleTab(tabAll, !onlyQuestions, "All");
        styleTab(tabQuestions, onlyQuestions, amAdmin && unanswered > 0 ? "Questions (" + unanswered + " open)" : "Questions");
    }

    private void styleTab(TextView t, boolean on, String text) {
        t.setText(text);
        t.setTextColor(on ? 0xFFFFFFFF : BLUE);
        t.setBackgroundColor(on ? BLUE : BLUE_SOFT);
        t.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void startReply(int rootId, String name) {
        askMode = false;
        replyToId = rootId;
        replyToName = name;
        replyBar.setText("Replying to " + name + "   \u2715 cancel");
        replyBar.setVisibility(View.VISIBLE);
        etComment.setHint("Write your reply...");
        focusComposer();
    }

    private void startAsking() {
        askMode = true;
        replyToId = 0;
        replyBar.setText("Your question goes to the teacher   \u2715 cancel");
        replyBar.setVisibility(View.VISIBLE);
        etComment.setHint("Ask the teacher about this lesson...");
        focusComposer();
    }

    private void clearMode() {
        askMode = false;
        replyToId = 0;
        replyBar.setVisibility(View.GONE);
        etComment.setHint("Write a comment...");
    }

    private void focusComposer() {
        etComment.requestFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(etComment, InputMethodManager.SHOW_IMPLICIT);
    }

    private void markAnswered(final int commentId, final boolean value) {
        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("id", String.valueOf(commentId));
        fields.put("answered", value ? "1" : "0");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    ApiClient.post("mark_answered.php", token, fields);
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
                        if (err != null) Toast.makeText(CommentsActivity.this, LanguageManager.tr(CommentsActivity.this, err) , Toast.LENGTH_LONG).show();
                        load(false);
                    }
                });
            }
        }).start();
    }

    private String formatDate(String raw) {
        if (raw.length() < 16) return raw;
        try {
            java.util.Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(raw);
            return new SimpleDateFormat("d MMM yyyy, HH:mm", Locale.US).format(d);
        } catch (Exception e) {
            return raw;
        }
    }

    // ---------- like / unlike ----------

    private void bindLike() {
        btnLike.setText("\u2665  " + likes);
        btnLike.setTextColor(getResources().getColor(liked ? R.color.accent : R.color.text_muted));
        btnLike.setTypeface(null, liked ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void toggleLike() {
        if (likeBusy) return;
        likeBusy = true;
        final boolean oldLiked = liked;
        final int oldLikes = likes;
        // Show the change at once; the server's answer then confirms it (or we undo it).
        liked = !liked;
        likes = Math.max(0, likes + (liked ? 1 : -1));
        bindLike();

        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("video_id", String.valueOf(videoId));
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
                        likeBusy = false;
                        if (isFinishing()) return;
                        if (r != null) {
                            liked = r.optBoolean("liked", liked);
                            likes = r.optInt("likes", likes);
                        } else {
                            liked = oldLiked;
                            likes = oldLikes;
                            Toast.makeText(CommentsActivity.this, LanguageManager.tr(CommentsActivity.this, err) , Toast.LENGTH_LONG).show();
                        }
                        bindLike();
                    }
                });
            }
        }).start();
    }

    // ---------- write / delete ----------

    private void sendComment() {
        if (sending) return;
        final String text = etComment.getText().toString().trim();
        if (text.length() == 0) {
            Toast.makeText(this, LanguageManager.tr(this, "Please write a message first."), Toast.LENGTH_SHORT).show();
            return;
        }
        sending = true;
        btnSend.setEnabled(false);

        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("video_id", String.valueOf(videoId));
        fields.put("body", text);
        if (replyToId > 0) fields.put("parent_id", String.valueOf(replyToId));
        if (askMode) fields.put("question", "1");
        final boolean wasAsk = askMode;
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    ApiClient.post("add_comment.php", token, fields);
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        sending = false;
                        btnSend.setEnabled(true);
                        if (isFinishing()) return;
                        if (err != null) {
                            Toast.makeText(CommentsActivity.this, LanguageManager.tr(CommentsActivity.this, err) , Toast.LENGTH_LONG).show();
                            return;
                        }
                        etComment.setText("");
                        hideKeyboard();
                        clearMode();
                        if (wasAsk && !onlyQuestions) {
                            onlyQuestions = true;       // show the new question straight away
                            styleTabs();
                        }
                        load(true);
                    }
                });
            }
        }).start();
    }

    private void confirmDelete(final int commentId) {
        new LanguageManager.Builder(this)
                .setMessage("Delete this message and the replies under it?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        deleteComment(commentId);
                    }
                })
                .show();
    }

    private void deleteComment(final int commentId) {
        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("id", String.valueOf(commentId));
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    ApiClient.post("delete_comment.php", token, fields);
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
                            Toast.makeText(CommentsActivity.this, LanguageManager.tr(CommentsActivity.this, err) , Toast.LENGTH_LONG).show();
                        }
                        load(false);
                    }
                });
            }
        }).start();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etComment.getWindowToken(), 0);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
