package com.maisonmk.emmanuel;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * The live class schedule. Students see upcoming classes with a Join button (opens the Google Meet link). The administrator can also schedule, edit and delete classes.
 */
public class LiveClassesActivity extends MkActivity {

    private Session session;
    private LinearLayout list;
    private View scroll;
    private View loadingBox;
    private View messageBox;
    private TextView tvMessage;
    private View btnRetry;
    private JSONArray classes = new JSONArray();
    private boolean loadedOnce = false;
    private final Handler ticker = new Handler(Looper.getMainLooper());

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (isFinishing()) return;
            if (loadedOnce && classes.length() > 0) render();   // refreshes the countdowns
            ticker.postDelayed(this, 30000);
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
        setContentView(R.layout.activity_live_classes);
        list = (LinearLayout) findViewById(R.id.listContainer);
        scroll = findViewById(R.id.scroll);
        loadingBox = findViewById(R.id.loadingBox);
        messageBox = findViewById(R.id.messageBox);
        tvMessage = (TextView) findViewById(R.id.tvMessage);
        btnRetry = findViewById(R.id.btnRetry);

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        btnRetry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load(true);
            }
        });

        View btnAdd = findViewById(R.id.btnAdd);
        if (session.isAdmin()) {
            btnAdd.setVisibility(View.VISIBLE);
            btnAdd.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(LiveClassesActivity.this, AddLiveClassActivity.class));
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session == null || !session.isLoggedIn()) return;
        load(!loadedOnce);
        ticker.removeCallbacks(tick);
        ticker.postDelayed(tick, 30000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ticker.removeCallbacks(tick);
    }

    private void show(boolean loading, boolean message, String msg) {
        loadingBox.setVisibility(loading ? View.VISIBLE : View.GONE);
        messageBox.setVisibility(message ? View.VISIBLE : View.GONE);
        scroll.setVisibility(!loading && !message ? View.VISIBLE : View.GONE);
        if (msg != null) tvMessage.setText(LanguageManager.tr(this, msg));
    }

    private void load(boolean showSkeleton) {
        if (showSkeleton) show(true, false, null);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String problem = null;
                JSONArray arr = null;
                try {
                    arr = ApiClient.get("live_classes.php", token).getJSONArray("classes");
                } catch (ApiClient.ApiException e) {
                    problem = e.getMessage();
                } catch (Exception e) {
                    problem = "Unexpected reply from the server.";
                }
                final String err = problem;
                final JSONArray result = arr;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (err != null) {
                            if (!loadedOnce) {
                                btnRetry.setVisibility(View.VISIBLE);
                                show(false, true, err + "\nTap to try again.");
                            }
                            return;
                        }
                        classes = result;
                        loadedOnce = true;
                        LiveReminder.sync(LiveClassesActivity.this, classes);
                        render();
                    }
                });
            }
        }).start();
    }

    private void render() {
        list.removeAllViews();
        if (classes.length() == 0) {
            btnRetry.setVisibility(View.GONE);
            show(false, true, session.isAdmin()
                    ? "No live classes yet.\nTap the button below to schedule the first one."
                    : "No live classes scheduled yet.\nYou will get a notification when one is planned.");
            return;
        }
        long now = System.currentTimeMillis();
        boolean headerUpcoming = false;
        boolean headerPast = false;

        // upcoming and live first (the server sends them in time order) ...
        for (int i = 0; i < classes.length(); i++) {
            JSONObject o = classes.optJSONObject(i);
            if (o == null) continue;
            if (LiveUtil.state(o.optLong("starts_ts"), o.optInt("duration_min", 60), now) == LiveUtil.ENDED) continue;
            if (!headerUpcoming) {
                list.addView(sectionLabel("Upcoming classes"));
                headerUpcoming = true;
            }
            list.addView(buildCard(o, now));
        }
        // ... then the ones that just ended, newest first
        for (int i = classes.length() - 1; i >= 0; i--) {
            JSONObject o = classes.optJSONObject(i);
            if (o == null) continue;
            if (LiveUtil.state(o.optLong("starts_ts"), o.optInt("duration_min", 60), now) != LiveUtil.ENDED) continue;
            if (!headerPast) {
                list.addView(sectionLabel("Past classes"));
                headerPast = true;
            }
            list.addView(buildCard(o, now));
        }
        if (!headerUpcoming) {
            TextView none = new TextView(this);
            none.setText(LanguageManager.tr(this, "No upcoming class right now."));
            none.setTextColor(getResources().getColor(R.color.text_muted));
            none.setTextSize(14);
            none.setPadding(dp(4), dp(4), 0, dp(8));
            list.addView(none, 0);
        }
        show(false, false, null);
    }

    private View sectionLabel(String text) {
        TextView t = new TextView(this);
        t.setText(LanguageManager.tr(this, text));
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text_muted));
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(dp(4), dp(6), 0, dp(8));
        return t;
    }

    private View buildCard(final JSONObject o, long now) {
        final int id = o.optInt("id");
        final String title = o.optString("title", "");
        final String link = o.optString("link", "");
        final long start = o.optLong("starts_ts");
        final int dur = o.optInt("duration_min", 60);
        final int state = LiveUtil.state(start, dur, now);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);
        if (state == LiveUtil.ENDED) card.setAlpha(0.65f);

        // platform + countdown
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView meetIcon = new ImageView(this);
        meetIcon.setImageResource(R.drawable.ic_google_meet);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(26), dp(26));
        ip.rightMargin = dp(8);
        top.addView(meetIcon, ip);
        TextView platform = new TextView(this);
        platform.setText("Google Meet");
        platform.setTextSize(12);
        platform.setTypeface(null, Typeface.BOLD);
        platform.setTextColor(getResources().getColor(R.color.primary));
        platform.setBackgroundResource(R.drawable.bg_chip);
        platform.setPadding(dp(10), dp(4), dp(10), dp(4));
        top.addView(platform, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View gap = new View(this);
        top.addView(gap, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView status = new TextView(this);
        status.setText((state == LiveUtil.LIVE ? "\u25CF " : "") + LiveUtil.countdown(this, start, dur, now));
        status.setTextSize(13);
        status.setTypeface(null, Typeface.BOLD);
        status.setTextColor(getResources().getColor(
                state == LiveUtil.LIVE ? R.color.accent
                        : state == LiveUtil.ENDED ? R.color.text_muted : R.color.free_green));
        top.addView(status);
        card.addView(top);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTitle.setTextColor(getResources().getColor(R.color.text_dark));
        tvTitle.setPadding(0, dp(10), 0, 0);
        card.addView(tvTitle);

        TextView tvWhen = new TextView(this);
        tvWhen.setText("\uD83D\uDCC5  " + LiveUtil.when(this, start, dur) + "  (" + dur + " min)");
        tvWhen.setTextSize(14);
        tvWhen.setTextColor(getResources().getColor(R.color.text_muted));
        tvWhen.setPadding(0, dp(4), 0, 0);
        card.addView(tvWhen);

        String courseTitle = o.optString("course_title", "");
        if (courseTitle.length() > 0) {
            TextView tvCourse = new TextView(this);
            tvCourse.setText(LanguageManager.tr(this, "Course") + ": " + courseTitle);
            tvCourse.setTextSize(13);
            tvCourse.setTextColor(getResources().getColor(R.color.primary));
            tvCourse.setPadding(0, dp(4), 0, 0);
            card.addView(tvCourse);
        }
        String desc = o.optString("description", "");
        if (desc.length() > 0) {
            TextView tvDesc = new TextView(this);
            tvDesc.setText(desc);
            tvDesc.setTextSize(14);
            tvDesc.setTextColor(getResources().getColor(R.color.text_muted));
            tvDesc.setPadding(0, dp(8), 0, 0);
            card.addView(tvDesc);
        }

        if (state != LiveUtil.ENDED) {
            TextView join = new TextView(this);
            join.setGravity(Gravity.CENTER);
            join.setTextSize(15);
            join.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            join.setPadding(dp(12), dp(14), dp(12), dp(14));
            boolean ready = state == LiveUtil.LIVE || state == LiveUtil.OPENING;
            if (ready) {
                join.setText(LanguageManager.tr(this, "Join class"));
                join.setTextColor(0xFFFFFFFF);
                join.setBackgroundResource(R.drawable.bg_button);
            } else {
                join.setText(LanguageManager.tr(this, "Join (opens 15 min before)"));
                join.setTextColor(getResources().getColor(R.color.primary));
                join.setBackgroundResource(R.drawable.bg_button_outline);
            }
            LinearLayout.LayoutParams jp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            jp.topMargin = dp(12);
            join.setLayoutParams(jp);
            final boolean readyNow = ready;
            join.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (readyNow) {
                        LiveUtil.join(LiveClassesActivity.this, link);
                    } else {
                        askEarly(link);
                    }
                }
            });
            card.addView(join);
        }

        if (session.isAdmin()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(10), 0, 0);
            TextView edit = actionText("Edit", R.color.primary);
            edit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = new Intent(LiveClassesActivity.this, AddLiveClassActivity.class);
                    i.putExtra("id", id);
                    i.putExtra("title", title);
                    i.putExtra("link", link);
                    i.putExtra("description", o.optString("description", ""));
                    i.putExtra("starts_ts", start);
                    i.putExtra("duration_min", dur);
                    i.putExtra("course_id", o.optInt("course_id", 0));
                    i.putExtra("course_title", o.optString("course_title", ""));
                    startActivity(i);
                }
            });
            TextView del = actionText("Delete", R.color.accent);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(id);
                }
            });
            row.addView(edit);
            row.addView(del);
            card.addView(row);
        }
        return card;
    }

    private TextView actionText(String label, int colorRes) {
        TextView t = new TextView(this);
        t.setText(LanguageManager.tr(this, label));
        t.setTextSize(14);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(getResources().getColor(colorRes));
        t.setPadding(0, dp(4), dp(24), dp(4));
        return t;
    }

    private void askEarly(final String link) {
        new LanguageManager.Builder(this)
                .setTitle("This class has not started yet")
                .setMessage("The link opens 15 minutes before the start. Open it anyway?")
                .setPositiveButton("Open anyway", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        LiveUtil.join(LiveClassesActivity.this, link);
                    }
                })
                .setNegativeButton("Not now", null)
                .show();
    }

    private void confirmDelete(final int id) {
        new LanguageManager.Builder(this)
                .setTitle("Delete this class?")
                .setMessage("Students will be told that it is cancelled.")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        delete(id);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void delete(final int id) {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("id", String.valueOf(id));
                    ApiClient.post("delete_live_class.php", token, f);
                } catch (ApiClient.ApiException e) {
                    err = e.getMessage();
                }
                final String msg = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (msg != null) {
                            Toast.makeText(LiveClassesActivity.this,
                                    LanguageManager.tr(LiveClassesActivity.this, msg), Toast.LENGTH_LONG).show();
                        }
                        load(false);
                    }
                });
            }
        }).start();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
