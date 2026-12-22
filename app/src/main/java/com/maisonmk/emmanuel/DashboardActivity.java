package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class DashboardActivity extends MkActivity {

    private Session session;
    private LinearLayout container;
    private boolean animatedOnce = false;
    private ImageView ivAvatar;
    private TextView tvWelcome;
    private TextView tvProfession;
    private TextView tvStatCourses;
    private TextView tvStatProgress;
    private TextView tvCompleteHint;
    private TextView tvAdminBadge;
    private Button btnChat;
    private LinearLayout adminHolder;
    private TextView tvAdminPrice;
    private LinearLayout courseToggle;
    private boolean gridMode = false;

    // The courses from the server (the last good copy is also kept on the phone).
    private JSONArray courses = new JSONArray();
    private LinearLayout continueHolder;
    private LinearLayout streakHolder;
    private LinearLayout dailyHolder;
    private LinearLayout liveHolder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn()) {
            goToLogin();
            return;
        }

        setContentView(R.layout.activity_dashboard);

        findViewById(R.id.btnTypingTest).setOnClickListener(new View.OnClickListener() {

            @Override

            public void onClick(View v) {

                startActivity(new Intent(DashboardActivity.this, TypingTestActivity.class));

            }

        });
        BottomNav.attach(this, 0);

        PushRegistrar.ensureRegistered(this);
        AppUpdateActivity.check(this);
        NotificationChecker.check(this);

        View searchBar = findViewById(R.id.searchBar);
        if (searchBar != null) {
            searchBar.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(DashboardActivity.this, SearchActivity.class));
                }
            });
        }

        ivAvatar = (ImageView) findViewById(R.id.ivAvatar);
        tvWelcome = (TextView) findViewById(R.id.tvWelcome);
        tvProfession = (TextView) findViewById(R.id.tvProfession);
        tvStatCourses = (TextView) findViewById(R.id.tvStatCourses);
        tvStatProgress = (TextView) findViewById(R.id.tvStatProgress);
        tvCompleteHint = (TextView) findViewById(R.id.tvCompleteHint);
        tvAdminBadge = (TextView) findViewById(R.id.tvAdminBadge);
        adminHolder = (LinearLayout) findViewById(R.id.adminHolder);
        courseToggle = (LinearLayout) findViewById(R.id.courseToggle);
        Button btnVideos = (Button) findViewById(R.id.btnVideos);
        btnChat = (Button) findViewById(R.id.btnChat);
        container = (LinearLayout) findViewById(R.id.courseContainer);
        continueHolder = (LinearLayout) findViewById(R.id.continueHolder);
        streakHolder = (LinearLayout) findViewById(R.id.streakHolder);
        dailyHolder = (LinearLayout) findViewById(R.id.dailyHolder);
        liveHolder = (LinearLayout) findViewById(R.id.liveHolder);
        try {
            gridMode = getSharedPreferences("mk_ui", MODE_PRIVATE).getBoolean("course_grid", false);
        } catch (Exception ignored) {
        }
        buildAdminPanel();
        buildCourseToggle();
        Anim.cascadeChildren((ViewGroup) container.getParent(), 0);
        Button btnProfile = (Button) findViewById(R.id.btnProfile);
        Button btnLogout = (Button) findViewById(R.id.btnLogout);

        View.OnClickListener openProfile = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, ProfileActivity.class));
            }
        };
        findViewById(R.id.btnBell).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, NotificationsActivity.class));
            }
        });
        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View v) {
                Anim.spin(v);
                v.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        startActivity(new Intent(DashboardActivity.this, SettingsActivity.class));
                    }
                }, 160);
            }
        });

        ivAvatar.setOnClickListener(openProfile);
        btnProfile.setOnClickListener(openProfile);
        tvCompleteHint.setOnClickListener(openProfile);

        final View cardAi = findViewById(R.id.cardAi);
        cardAi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, AiChatActivity.class));
            }
        });
        // the little robot gently floats
        View robot = findViewById(R.id.ivAiRobot);
        android.animation.ObjectAnimator bob = android.animation.ObjectAnimator.ofFloat(
                robot, "translationY", 0f, -6f * getResources().getDisplayMetrics().density);
        bob.setDuration(1300);
        bob.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        bob.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        bob.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        bob.start();

        btnVideos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, VideosActivity.class));
            }
        });

        findViewById(R.id.btnLibrary).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, LibraryActivity.class));
            }
        });

        btnChat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, ChatListActivity.class));
            }
        });

        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                logout();
            }
        });

        // Show the last list we saw straight away, then refresh it from the server.
        try {
            String cached = session.cachedCourses();
            if (cached.length() > 0) courses = new JSONArray(cached);
        } catch (Exception ignored) {
            courses = new JSONArray();
        }
    }

    @Override
    protected void onResume() {
        NotificationChecker.check(this);

        super.onResume();
        if (tvWelcome == null || !session.isLoggedIn()) return;
        bindProfile();
        renderCourses();      // also updates the progress bars after coming back from a course
        refreshFromServer();
        loadCourses();
        ProgressSync.pull(this, session, new Runnable() {
            @Override
            public void run() {
                renderCourses();      // progress restored from the server
            }
        });
        loadChatUnread();
        loadLiveCard();
        loadDailyQuiz();
        loadBellCount();
        LastActivity.pull(this, new Runnable() {
            @Override
            public void run() {
                bindContinue();       // the "Continue learning" card from the student's other phone
            }
        });
    }

    /** Shows how many unread chat messages there are on the Chat button. */
    private void loadChatUnread() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final int n = ApiClient.get("chat_unread.php", token).optInt("unread", 0);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            btnChat.setText(n > 0 ? "Chat with friends  (" + n + " new)" : "Chat with friends");
                            BottomNav.setChatUnread(DashboardActivity.this, n);
                        }
                    });
                } catch (Exception ignored) {
                    // no internet or the server is not updated yet: keep the normal text
                }
            }
        }).start();
    }

    private void bindProfile() {
        tvWelcome.setText(session.name());
        String profession = session.profession();
        boolean admin = session.isAdmin();
        String who = admin ? "Administrator"
                : (profession.length() > 0 ? profession : "Student");
        if (!admin && session.isPremium()) who += "  -  Premium";
        tvProfession.setText(who);
        tvAdminBadge.setVisibility(admin ? View.VISIBLE : View.GONE);
        int adminVis = admin ? View.VISIBLE : View.GONE;
        adminHolder.setVisibility(adminVis);
        if (tvAdminPrice != null) tvAdminPrice.setText(PremiumActivity.formatPrice(session.premiumPrice()));
        AvatarLoader.show(this, ivAvatar, session);

        boolean incomplete = session.photoUrl().length() == 0 || session.profession().length() == 0;
        tvCompleteHint.setVisibility(incomplete ? View.VISIBLE : View.GONE);
    }

    /** Pulls the latest profile from the server (also checks the login is still valid). */
    private void refreshFromServer() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.get("profile.php", token);
                    session.saveUser(r.getJSONObject("user"));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) bindProfile();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    if (e.code == 401) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(DashboardActivity.this, LanguageManager.tr(DashboardActivity.this, "Session expired. Please log in again."), Toast.LENGTH_LONG).show();
                                clearLocalSession();
                                goToLogin();
                            }
                        });
                    }
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    /** Asks the server for the course list. */
    private void loadCourses() {
        final String token = session.token();
        if (courses.length() == 0) showCoursesSkeleton();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.get("courses.php", token);
                    final JSONArray arr = r.getJSONArray("courses");
                    session.setCachedCourses(arr.toString());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            courses = arr;
                            renderCourses();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    // A 401 is handled by refreshFromServer() (it logs the user out).
                    if (e.code == 401) return;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            if (courses.length() == 0) {
                                showCoursesMessage(e.getMessage() + "\nTap here to try again.", true);
                            } else {
                                renderCourses();      // keep showing the saved list
                            }
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            if (courses.length() == 0) {
                                showCoursesMessage("Unexpected reply from the server.\nTap here to try again.", true);
                            } else {
                                renderCourses();
                            }
                        }
                    });
                }
            }
        }).start();
    }

    /** Shimmering course cards while the list loads. */
    private void showCoursesSkeleton() {
        container.removeAllViews();
        container.addView(new SkeletonView(this, SkeletonView.LIST).withInset(0),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void showCoursesMessage(String text, boolean retry) {
        container.removeAllViews();
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(getResources().getColor(R.color.text_muted));
        tv.setPadding(dp(8), dp(24), dp(8), dp(24));
        if (retry) {
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    loadCourses();
                }
            });
        }
        container.addView(tv);
    }

    private void renderCourses() {
        bindStreak();
        bindContinue();
        int n = courses.length();
        Anim.countUp(tvStatCourses, n, "");
        if (n == 0) {
            tvStatProgress.setText("0%");
            showCoursesMessage(session.isAdmin()
                    ? "No courses yet. Tap \"Add a course\" in the Admin console to create the first one."
                    : "No courses yet. Check back soon.", false);
            return;
        }

        if (!animatedOnce) {
            animatedOnce = true;
            Anim.listTransition(container);
        } else {
            container.setLayoutTransition(null);
        }
        int total = fillCourses();
        Anim.countUp(tvStatProgress, total / n, "%");
    }

    /** Draws the courses as a list or as a 2-column grid (the student's choice). Returns the progress sum. */
    private int fillCourses() {
        container.removeAllViews();
        int total = 0;
        List<View> views = new ArrayList<View>();
        for (int i = 0; i < courses.length(); i++) {
            JSONObject c = courses.optJSONObject(i);
            if (c == null) continue;
            int progress = session.getProgress("c" + c.optInt("id"));
            total += progress;
            views.add(gridMode ? buildCourseTile(c, progress) : buildCourseCard(c, progress));
        }
        if (!gridMode) {
            for (View v : views) container.addView(v);
        } else {
            for (int i = 0; i < views.size(); i += 2) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setBaselineAligned(false);
                row.addView(views.get(i));
                if (i + 1 < views.size()) {
                    row.addView(views.get(i + 1));
                } else {
                    View spacer = new View(this);
                    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, 1, 1f);
                    sp.leftMargin = dp(5);
                    sp.rightMargin = dp(5);
                    row.addView(spacer, sp);
                }
                container.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }
        return total;
    }

    /** The red number on the bell: unread notifications in the server inbox. */
    private void loadBellCount() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.get("notifications.php", token);
                    JSONArray arr = r.optJSONArray("notifications");
                    if (arr == null) return;
                    int n = 0;
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o != null && !o.optBoolean("is_read", false)) n++;
                    }
                    final int count = n;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            ((BellView) findViewById(R.id.btnBell)).setCount(count);
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    /** "5 days in a row" + a shortcut to My notes. */
    private void bindStreak() {
        if (streakHolder == null) return;
        streakHolder.removeAllViews();
        int cur = Streak.current(this);
        boolean today = Streak.studiedToday(this);
        int best = Streak.best(this);
        int notes = Notes.count(this);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_course_card);
        card.setElevation(dp(3));
        card.setPadding(dp(16), dp(14), dp(12), dp(14));

        TextView flame = new TextView(this);
        flame.setText(cur > 0 ? "\uD83D\uDD25" : "\u2728");
        flame.setTextSize(28);
        flame.setIncludeFontPadding(false);
        card.addView(flame);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(12);
        card.addView(col, colLp);

        TextView title = new TextView(this);
        title.setText(cur > 0 ? cur + (cur == 1 ? " day" : " days") + " in a row" : "Start your streak today");
        title.setTextSize(16);
        title.setTextColor(cur > 0 && !today ? 0xFFC66A00 : getResources().getColor(R.color.text_dark));
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        col.addView(title);

        TextView sub = new TextView(this);
        String s;
        if (today) s = "Great job, you studied today" + (best > cur ? "  \u00B7  best " + best : "");
        else if (cur > 0) s = "Study today to keep your streak";
        else s = "Open any lesson to begin";
        sub.setText(s);
        sub.setTextSize(12.5f);
        sub.setTextColor(getResources().getColor(R.color.text_muted));
        col.addView(sub);

        TextView chip = new TextView(this);
        chip.setText("\uD83D\uDD16 " + notes);
        chip.setTextSize(14);
        chip.setGravity(Gravity.CENTER);
        chip.setTextColor(getResources().getColor(R.color.primary));
        chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chip.setBackgroundResource(R.drawable.bg_circle_soft);
        chip.setPadding(dp(14), dp(9), dp(14), dp(9));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setCornerRadius(dp(20));
        g.setColor(0xFFEAF0FF);
        chip.setBackgroundDrawable(g);
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, NotesActivity.class));
            }
        });
        card.addView(chip);

        streakHolder.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }


    /** The "Live class" card: the next class that is running or coming up (hidden when there is none). */
    private void loadLiveCard() {
        if (liveHolder == null) return;
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                JSONArray arr = null;
                try {
                    arr = ApiClient.get("live_classes.php", token).getJSONArray("classes");
                } catch (Exception ignored) {
                    // offline or server not updated yet: keep what is shown
                }
                final JSONArray result = arr;
                if (result == null) return;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        LiveReminder.sync(DashboardActivity.this, result);
                        bindLiveCard(result);
                    }
                });
            }
        }).start();
    }

    private void bindLiveCard(JSONArray classes) {
        liveHolder.removeAllViews();
        long now = System.currentTimeMillis();
        JSONObject next = null;
        for (int i = 0; i < classes.length(); i++) {
            JSONObject o = classes.optJSONObject(i);
            if (o == null) continue;
            if (LiveUtil.state(o.optLong("starts_ts"), o.optInt("duration_min", 60), now) != LiveUtil.ENDED) {
                next = o;
                break;
            }
        }
        if (next == null) {
            liveHolder.setVisibility(View.GONE);
            return;
        }
        final long start = next.optLong("starts_ts");
        final int dur = next.optInt("duration_min", 60);
        final String link = next.optString("link", "");
        final int state = LiveUtil.state(start, dur, now);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_ai_card);
        card.setElevation(dp(3));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, LiveClassesActivity.class));
            }
        });

        TextView label = new TextView(this);
        label.setText((state == LiveUtil.LIVE ? "\u25CF " : "")
                + LanguageManager.tr(this, state == LiveUtil.LIVE ? "Live now" : "Next live class"));
        label.setTextSize(12);
        label.setTypeface(null, Typeface.BOLD);
        label.setTextColor(state == LiveUtil.LIVE ? 0xFFFFB3BE : 0xFFD2DDF8);
        LinearLayout labelRow = new LinearLayout(this);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView meetIcon = new ImageView(this);
        meetIcon.setImageResource(R.drawable.ic_google_meet);
        LinearLayout.LayoutParams mip = new LinearLayout.LayoutParams(dp(22), dp(22));
        mip.rightMargin = dp(8);
        labelRow.addView(meetIcon, mip);
        labelRow.addView(label);
        card.addView(labelRow);

        TextView title = new TextView(this);
        title.setText(next.optString("title", ""));
        title.setTextSize(18);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(0, dp(4), 0, 0);
        card.addView(title);

        TextView when = new TextView(this);
        when.setText(LiveUtil.when(this, start, dur) + "\n" + LiveUtil.countdown(this, start, dur, now));
        when.setTextSize(13);
        when.setTextColor(0xFFD2DDF8);
        when.setPadding(0, dp(4), 0, 0);
        card.addView(when);

        boolean ready = state == LiveUtil.LIVE || state == LiveUtil.OPENING;
        if (ready) {
            TextView join = new TextView(this);
            join.setText(LanguageManager.tr(this, "Join class"));
            join.setGravity(Gravity.CENTER);
            join.setTextSize(15);
            join.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            join.setTextColor(0xFF173B8F);
            join.setBackgroundColor(0xFFFFFFFF);
            join.setPadding(dp(12), dp(12), dp(12), dp(12));
            LinearLayout.LayoutParams jp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            jp.topMargin = dp(12);
            card.addView(join, jp);
            join.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    LiveUtil.join(DashboardActivity.this, link);
                }
            });
        }
        liveHolder.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        liveHolder.setVisibility(View.VISIBLE);
    }

    /** "Daily quiz": asks the server for today's quiz (made from what is taught) and shows a card. */
    private void loadDailyQuiz() {
        if (dailyHolder == null) return;
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("daily_quiz.php", token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) bindDailyQuiz(r);
                        }
                    });
                } catch (ApiClient.ApiException e) {
                    // Offline or server busy: the card simply stays as it was.
                }
            }
        }).start();
    }

    private void bindDailyQuiz(JSONObject r) {
        if (dailyHolder == null) return;
        dailyHolder.removeAllViews();
        if (r == null || !r.optBoolean("available", false)) {
            dailyHolder.setVisibility(View.GONE);
            return;
        }
        final int quizId = r.optInt("quiz_id");
        final String quizTitle = r.optString("title", "Daily quiz");
        boolean done = r.optBoolean("done_today", false);
        int n = r.optInt("questions", 5);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_course_card);
        card.setElevation(dp(3));
        card.setPadding(dp(16), dp(14), dp(14), dp(14));

        TextView icon = new TextView(this);
        icon.setText(done ? "\u2705" : "\uD83E\uDDE0");
        icon.setTextSize(28);
        icon.setIncludeFontPadding(false);
        card.addView(icon);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(12);
        card.addView(col, colLp);

        TextView title = new TextView(this);
        title.setText("Quiz of the day");
        title.setTextSize(16);
        title.setTextColor(getResources().getColor(R.color.text_dark));
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        col.addView(title);

        TextView sub = new TextView(this);
        String s;
        if (done) {
            s = r.isNull("best") ? "Done today" : "Done today  \u00B7  best " + r.optInt("best") + "%";
            s += "  \u00B7  tap to practise again";
        } else {
            s = n + " questions about what you learn  \u00B7  2 min";
        }
        sub.setText(s);
        sub.setTextSize(12.5f);
        sub.setTextColor(getResources().getColor(R.color.text_muted));
        col.addView(sub);

        TextView go = new TextView(this);
        go.setText(done ? "Again" : "Start");
        go.setTextSize(14);
        go.setGravity(Gravity.CENTER);
        go.setTextColor(0xFFFFFFFF);
        go.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        go.setPadding(dp(16), dp(9), dp(16), dp(9));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setCornerRadius(dp(20));
        g.setColor(done ? 0xFF16845B : 0xFF173B8F);
        go.setBackgroundDrawable(g);
        card.addView(go);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(DashboardActivity.this, QuizActivity.class);
                i.putExtra(QuizActivity.EXTRA_QUIZ_ID, quizId);
                i.putExtra(QuizActivity.EXTRA_TITLE, quizTitle);
                startActivity(i);
            }
        });
        dailyHolder.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dailyHolder.setVisibility(View.VISIBLE);
    }

    /** "Continue learning": the last video, PDF or quiz the student opened. Tap = straight back to it. */
    private void bindContinue() {
        if (continueHolder == null) return;
        continueHolder.removeAllViews();
        continueHolder.setVisibility(View.GONE);
        final JSONObject last = LastActivity.get(this);
        if (last == null) return;

        JSONObject found = null;
        int courseId = last.optInt("course_id");
        for (int i = 0; i < courses.length(); i++) {
            JSONObject c = courses.optJSONObject(i);
            if (c != null && c.optInt("id") == courseId) {
                found = c;
                break;
            }
        }
        if (found == null || found.optBoolean("locked", false)) return;
        final JSONObject course = found;

        String kind = last.optString("kind", "v");
        String itemTitle = last.optString("item_title", "");
        String courseTitle = course.optString("title", last.optString("course_title", ""));
        int progress = session.getProgress("c" + courseId);

        String symbol;
        String headline;
        if (LastActivity.QUIZ.equals(kind)) {
            symbol = "\uD83D\uDCDD";
            headline = itemTitle.length() > 0 ? itemTitle : "Quiz";
        } else if (LastActivity.PDF.equals(kind)) {
            symbol = "\uD83D\uDCC4";
            headline = itemTitle.length() > 0 ? itemTitle : "Document";
        } else {
            symbol = "\u25B6";
            headline = "Course video";
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_course_card);
        card.setElevation(dp(3));
        card.setPadding(dp(14), dp(14), dp(12), dp(14));

        TextView icon = new TextView(this);
        icon.setText(symbol);
        icon.setGravity(Gravity.CENTER);
        icon.setTextSize(20);
        icon.setTextColor(0xFFFFFFFF);
        android.graphics.drawable.GradientDrawable chip = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF173B8F, 0xFF4D74E0});
        chip.setCornerRadius(dp(16));
        icon.setBackgroundDrawable(chip);
        card.addView(icon, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(14);
        card.addView(col, colLp);

        TextView label = new TextView(this);
        label.setText(progress >= 100 ? "REVIEW" : "CONTINUE LEARNING");
        label.setTextSize(11);
        label.setLetterSpacing(0.08f);
        label.setTextColor(getResources().getColor(R.color.primary));
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        col.addView(label);

        TextView title = new TextView(this);
        title.setText(headline);
        title.setTextSize(16);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setTextColor(getResources().getColor(R.color.text_dark));
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setPadding(0, dp(2), 0, 0);
        col.addView(title);

        TextView sub = new TextView(this);
        sub.setText(courseTitle + "  \u00B7  " + progress + "%");
        sub.setTextSize(12.5f);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        sub.setTextColor(getResources().getColor(R.color.text_muted));
        col.addView(sub);

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgressDrawable(getResources().getDrawable(R.drawable.progress_course));
        bar.setMax(100);
        bar.setProgress(progress);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(5));
        barLp.topMargin = dp(8);
        col.addView(bar, barLp);

        TextView go = new TextView(this);
        go.setText("\u203A");
        go.setGravity(Gravity.CENTER);
        go.setTextSize(22);
        go.setIncludeFontPadding(false);
        go.setTextColor(getResources().getColor(R.color.primary));
        go.setBackgroundResource(R.drawable.bg_circle_soft);
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        goLp.leftMargin = dp(8);
        card.addView(go, goLp);

        final String resume = last.optString("kind", "v") + ":" + last.optInt("item_id", 0);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(DashboardActivity.this, CourseActivity.class);
                i.putExtra(CourseActivity.EXTRA_COURSE, course.toString());
                i.putExtra(CourseActivity.EXTRA_RESUME, resume);
                startActivity(i);
            }
        });

        continueHolder.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        continueHolder.setVisibility(View.VISIBLE);
    }

    private View buildCourseCard(final JSONObject course, int progress) {
        final int id = course.optInt("id");
        final String title = course.optString("title", "");
        String desc = course.optString("description", "");
        final boolean paid = course.optBoolean("premium", false);
        final boolean locked = course.optBoolean("locked", false);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_course_card);
        card.setElevation(dp(3));
        int pad = dp(14);
        card.setPadding(pad, pad, dp(12), pad);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        lp.leftMargin = dp(2);
        lp.rightMargin = dp(2);
        card.setLayoutParams(lp);

        // Picture (first one) or a coloured tile with the first letter.
        ImageView iv = new RoundedImageView(this, 18);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(68), dp(68)));
        Bitmap placeholder = ImageUtil.tile(title, 168);
        JSONArray imgs = course.optJSONArray("images");
        String thumb = "";
        if (imgs != null && imgs.length() > 0) {
            JSONObject first = imgs.optJSONObject(0);
            if (first != null) thumb = first.optString("thumb", "");
        }
        if (thumb.length() > 0) {
            ImageLoader.load(this, iv, thumb, 200, placeholder);
        } else {
            iv.setImageBitmap(placeholder);
        }
        card.addView(iv);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(14);
        col.setLayoutParams(colLp);

        // Title + FREE/PRO tag
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(16.5f);
        tvTitle.setTextColor(getResources().getColor(R.color.text_dark));
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTitle.setMaxLines(2);
        tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleRow.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (paid || session.isAdmin()) {
            TextView badge = ProBadge.create(this, paid);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.leftMargin = dp(8);
            titleRow.addView(badge, blp);
        }
        col.addView(titleRow);

        if (desc.length() > 0) {
            TextView tvDesc = new TextView(this);
            tvDesc.setText(desc);
            tvDesc.setTextSize(13);
            tvDesc.setTextColor(getResources().getColor(R.color.text_muted));
            tvDesc.setMaxLines(2);
            tvDesc.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tvDesc.setPadding(0, dp(3), 0, 0);
            col.addView(tvDesc);
        }

        if (locked) {
            TextView tvLock = new TextView(this);
            tvLock.setText("Unlock with PRO");
            tvLock.setTextSize(13);
            tvLock.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            tvLock.setTextColor(getResources().getColor(R.color.pro_gold));
            tvLock.setPadding(0, dp(10), 0, 0);
            col.addView(tvLock);
        } else {
            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setProgressDrawable(getResources().getDrawable(R.drawable.progress_course));
            bar.setMax(100);
            bar.setProgress(progress);
            Anim.progress(bar, progress);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
            barLp.topMargin = dp(12);
            col.addView(bar, barLp);

            TextView tvStatus = new TextView(this);
            tvStatus.setTextSize(12);
            tvStatus.setPadding(0, dp(6), 0, 0);
            if (progress >= 100) {
                tvStatus.setText("Completed");
                tvStatus.setTextColor(getResources().getColor(R.color.success));
                tvStatus.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            } else if (progress <= 0) {
                tvStatus.setText("Not started");
                tvStatus.setTextColor(getResources().getColor(R.color.text_hint));
            } else {
                tvStatus.setText(progress + "% complete");
                tvStatus.setTextColor(getResources().getColor(R.color.primary));
                tvStatus.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            }
            col.addView(tvStatus);
        }

        if (session.isAdmin()) {
            LinearLayout adminRow = new LinearLayout(this);
            adminRow.setOrientation(LinearLayout.HORIZONTAL);

            TextView tvToggle = new TextView(this);
            tvToggle.setText(paid ? "Make FREE" : "Make PRO");
            tvToggle.setTextSize(13);
            tvToggle.setTextColor(getResources().getColor(R.color.primary));
            tvToggle.setPadding(0, dp(6), dp(20), dp(4));
            tvToggle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setCoursePremium(id, !paid);
                }
            });
            adminRow.addView(tvToggle);

            TextView tvDelete = new TextView(this);
            tvDelete.setText("Delete");
            tvDelete.setTextSize(13);
            tvDelete.setTextColor(getResources().getColor(R.color.accent));
            tvDelete.setPadding(0, dp(6), dp(16), dp(4));
            tvDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(id, title);
                }
            });
            adminRow.addView(tvDelete);
            col.addView(adminRow);
        }
        card.addView(col);

        // Round arrow button on the right (the lock picture when the course is locked).
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        goLp.leftMargin = dp(8);
        if (locked) {
            ImageView lockIv = new ImageView(this);
            lockIv.setImageResource(R.drawable.ic_lock_pro);
            lockIv.setBackgroundResource(R.drawable.bg_circle_gold_soft);
            lockIv.setPadding(dp(7), dp(7), dp(7), dp(7));
            card.addView(lockIv, goLp);
        } else {
            TextView go = new TextView(this);
            go.setText("\u203A");
            go.setGravity(Gravity.CENTER);
            go.setTextSize(22);
            go.setTextColor(getResources().getColor(R.color.primary));
            go.setIncludeFontPadding(false);
            go.setBackgroundResource(R.drawable.bg_circle_soft);
            card.addView(go, goLp);
        }

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (course.optBoolean("locked", false)) {
                    PremiumActivity.open(DashboardActivity.this, title);
                    return;
                }
                Intent i = new Intent(DashboardActivity.this, CourseActivity.class);
                i.putExtra(CourseActivity.EXTRA_COURSE, course.toString());
                startActivity(i);
            }
        });
        return card;
    }


    // =====================================================================
    //  Admin console
    // =====================================================================

    private android.graphics.drawable.GradientDrawable rounded(int fill, int radiusDp, int strokeColor) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) g.setStroke(dp(1), strokeColor);
        return g;
    }

    private void buildAdminPanel() {
        adminHolder.removeAllViews();

        // Title row
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = new TextView(this);
        t1.setText(LanguageManager.tr(this, "Admin console"));
        t1.setTextSize(20);
        t1.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t1.setTextColor(getResources().getColor(R.color.text_dark));
        titles.addView(t1);
        TextView t2 = new TextView(this);
        t2.setText(LanguageManager.tr(this, "Everything you manage, in one place"));
        t2.setTextSize(13);
        t2.setTextColor(getResources().getColor(R.color.text_muted));
        t2.setPadding(0, dp(2), 0, 0);
        titles.addView(t2);
        head.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView chip = new TextView(this);
        chip.setText("ADMIN");
        chip.setTextSize(11);
        chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chip.setTextColor(0xFFFFFFFF);
        chip.setBackground(rounded(getResources().getColor(R.color.primary), 12, 0));
        chip.setPadding(dp(10), dp(4), dp(10), dp(4));
        head.addView(chip);
        adminHolder.addView(head);

        // Hero: AI Studio
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setBackgroundResource(R.drawable.bg_ai_card);
        hero.setElevation(dp(3));
        hero.setPadding(dp(16), dp(16), dp(14), dp(16));
        hero.setClickable(true);
        TextView spark = new TextView(this);
        spark.setText("\u2728");
        spark.setTextSize(24);
        spark.setGravity(Gravity.CENTER);
        spark.setIncludeFontPadding(false);
        spark.setBackground(rounded(0x26FFFFFF, 18, 0));
        hero.addView(spark, new LinearLayout.LayoutParams(dp(52), dp(52)));
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams htLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        htLp.leftMargin = dp(14);
        TextView h1 = new TextView(this);
        h1.setText(LanguageManager.tr(this, "AI Studio"));
        h1.setTextSize(17);
        h1.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        h1.setTextColor(0xFFFFFFFF);
        ht.addView(h1);
        TextView h2 = new TextView(this);
        h2.setText(LanguageManager.tr(this, "Build a whole course with AI in minutes"));
        h2.setTextSize(13);
        h2.setTextColor(getResources().getColor(R.color.on_dark_muted));
        h2.setPadding(0, dp(2), 0, 0);
        ht.addView(h2);
        hero.addView(ht, htLp);
        TextView arrow = new TextView(this);
        arrow.setText("\u203A");
        arrow.setTextSize(28);
        arrow.setTextColor(0xFFFFFFFF);
        hero.addView(arrow);
        hero.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, AiStudioActivity.class));
            }
        });
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.topMargin = dp(14);
        adminHolder.addView(hero, heroLp);

        // Tiles, two per row
        View[] tiles = new View[6];
        tiles[0] = adminTile(R.drawable.ic_add_custom, 0xFFE8EEFF, "Add a course", "Create a new course",
                new Intent(this, AddCourseActivity.class), null);
        tiles[1] = adminTile(R.drawable.ic_video_custom, 0xFFFFE9ED, "Add a video", "Upload a lesson",
                new Intent(this, AddVideoActivity.class), null);
        tiles[2] = adminTile(R.drawable.ic_google_meet, 0xFFEFF6FF, "Live classes", "Schedule on Google Meet",
                new Intent(this, LiveClassesActivity.class), null);
        tiles[3] = adminTile(R.drawable.ic_certificate_custom, 0xFFFFF3DC, "Premium access", "Activate a student",
                null, new Runnable() {
                    @Override
                    public void run() {
                        askPremiumEmail();
                    }
                });
        tiles[4] = adminTile(R.drawable.ic_payment_custom, 0xFFE6F5EE, "Premium price",
                PremiumActivity.formatPrice(session.premiumPrice()), null, new Runnable() {
                    @Override
                    public void run() {
                        askPremiumPrice();
                    }
                });
        tvAdminPrice = (TextView) tiles[4].getTag();
        tiles[5] = adminTile(R.drawable.ic_book_custom, 0xFFEAF0FF, "Book orders", "Physical copy requests",
                new Intent(this, BookOrdersActivity.class), null);
        for (int i = 0; i < tiles.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBaselineAligned(false);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            l.rightMargin = dp(6);
            row.addView(tiles[i], l);
            LinearLayout.LayoutParams r = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            r.leftMargin = dp(6);
            row.addView(tiles[i + 1], r);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = dp(12);
            adminHolder.addView(row, rowLp);
        }
        Anim.attachPress(adminHolder);
    }

    /** One square tile of the admin console. The caption TextView is kept in the tile's tag. */
    private View adminTile(int icon, int chipColor, String label, String caption,
                           final Intent go, final Runnable action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(rounded(0xFFFFFFFF, 22, getResources().getColor(R.color.card_border)));
        tile.setElevation(dp(2));
        tile.setPadding(dp(14), dp(14), dp(12), dp(14));
        tile.setClickable(true);
        tile.setFocusable(true);

        ImageView chip = new ImageView(this);
        chip.setImageResource(icon);
        chip.setBackground(rounded(chipColor, 14, 0));
        chip.setPadding(dp(10), dp(10), dp(10), dp(10));
        tile.addView(chip, new LinearLayout.LayoutParams(dp(46), dp(46)));

        TextView tl = new TextView(this);
        tl.setText(LanguageManager.tr(this, label));
        tl.setTextSize(15.5f);
        tl.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tl.setTextColor(getResources().getColor(R.color.text_dark));
        tl.setMaxLines(2);
        tl.setPadding(0, dp(12), 0, 0);
        tile.addView(tl);

        TextView tc = new TextView(this);
        tc.setText(go == null && action != null && "Premium price".equals(label)
                ? caption : LanguageManager.tr(this, caption));
        tc.setTextSize(12.5f);
        tc.setTextColor(getResources().getColor(R.color.text_muted));
        tc.setMaxLines(2);
        tc.setPadding(0, dp(2), 0, 0);
        tile.addView(tc);
        tile.setTag(tc);

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (go != null) startActivity(go);
                else if (action != null) action.run();
            }
        });
        return tile;
    }

    // =====================================================================
    //  Courses: list / grid switch
    // =====================================================================

    /** Small icon for the list / grid switch: three bars or four squares. */
    private static class ViewModeIcon extends View {
        private final boolean grid;
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        ViewModeIcon(android.content.Context c, boolean grid) {
            super(c);
            this.grid = grid;
        }

        void setColor(int color) {
            paint.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas cv) {
            float w = getWidth(), h = getHeight();
            float size = Math.min(w, h) * 0.46f;
            float x0 = (w - size) / 2f, y0 = (h - size) / 2f;
            android.graphics.RectF r = new android.graphics.RectF();
            if (grid) {
                float gap = size * 0.16f, sq = (size - gap) / 2f;
                for (int a = 0; a < 2; a++) {
                    for (int b = 0; b < 2; b++) {
                        r.set(x0 + b * (sq + gap), y0 + a * (sq + gap),
                                x0 + b * (sq + gap) + sq, y0 + a * (sq + gap) + sq);
                        cv.drawRoundRect(r, sq * 0.28f, sq * 0.28f, paint);
                    }
                }
            } else {
                float bar = size * 0.2f, gap = (size - 3 * bar) / 2f;
                for (int i = 0; i < 3; i++) {
                    r.set(x0, y0 + i * (bar + gap), x0 + size, y0 + i * (bar + gap) + bar);
                    cv.drawRoundRect(r, bar / 2f, bar / 2f, paint);
                }
            }
        }
    }

    private ViewModeIcon iconList;
    private ViewModeIcon iconGrid;
    private FrameLayout cellList;
    private FrameLayout cellGrid;

    private void buildCourseToggle() {
        courseToggle.removeAllViews();
        courseToggle.setBackground(rounded(0xFFE8EEFF, 18, 0));
        courseToggle.setPadding(dp(3), dp(3), dp(3), dp(3));
        iconList = new ViewModeIcon(this, false);
        iconGrid = new ViewModeIcon(this, true);
        cellList = toggleCell(iconList, "List view");
        cellGrid = toggleCell(iconGrid, "Grid view");
        courseToggle.addView(cellList);
        courseToggle.addView(cellGrid);
        cellList.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setGridMode(false);
            }
        });
        cellGrid.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setGridMode(true);
            }
        });
        paintToggle();
    }

    private FrameLayout toggleCell(ViewModeIcon icon, String description) {
        FrameLayout cell = new FrameLayout(this);
        cell.setClickable(true);
        cell.setContentDescription(LanguageManager.tr(this, description));
        cell.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        cell.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(34)));
        return cell;
    }

    private void paintToggle() {
        int on = getResources().getColor(R.color.primary);
        cellList.setBackground(gridMode ? null : rounded(on, 15, 0));
        cellGrid.setBackground(gridMode ? rounded(on, 15, 0) : null);
        iconList.setColor(gridMode ? getResources().getColor(R.color.text_hint) : 0xFFFFFFFF);
        iconGrid.setColor(gridMode ? 0xFFFFFFFF : getResources().getColor(R.color.text_hint));
    }

    private void setGridMode(boolean grid) {
        if (gridMode == grid) return;
        gridMode = grid;
        try {
            getSharedPreferences("mk_ui", MODE_PRIVATE).edit().putBoolean("course_grid", grid).apply();
        } catch (Exception ignored) {
        }
        paintToggle();
        if (courses.length() > 0) {
            container.setLayoutTransition(null);
            fillCourses();
            container.setAlpha(0f);
            container.animate().alpha(1f).setDuration(220).start();
        }
    }

    /** Grid version of a course: picture on top, then title, progress and (admin) actions. */
    private View buildCourseTile(final JSONObject course, int progress) {
        final int id = course.optInt("id");
        final String title = course.optString("title", "");
        final boolean paid = course.optBoolean("premium", false);
        final boolean locked = course.optBoolean("locked", false);

        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(rounded(0xFFFFFFFF, 22, getResources().getColor(R.color.card_border)));
        tile.setElevation(dp(3));
        tile.setPadding(dp(8), dp(8), dp(8), dp(12));
        tile.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.leftMargin = dp(5);
        lp.rightMargin = dp(5);
        lp.bottomMargin = dp(12);
        tile.setLayoutParams(lp);

        FrameLayout pic = new FrameLayout(this);
        ImageView iv = new RoundedImageView(this, 16);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap placeholder = ImageUtil.tile(title, 300);
        JSONArray imgs = course.optJSONArray("images");
        String thumb = "";
        if (imgs != null && imgs.length() > 0) {
            JSONObject first = imgs.optJSONObject(0);
            if (first != null) thumb = first.optString("thumb", "");
        }
        if (thumb.length() > 0) {
            ImageLoader.load(this, iv, thumb, 420, placeholder);
        } else {
            iv.setImageBitmap(placeholder);
        }
        pic.addView(iv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (paid || session.isAdmin()) {
            TextView badge = ProBadge.create(this, paid);
            FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.RIGHT);
            bl.topMargin = dp(6);
            bl.rightMargin = dp(6);
            pic.addView(badge, bl);
        }
        if (locked) {
            ImageView lock = new ImageView(this);
            lock.setImageResource(R.drawable.ic_lock_pro);
            lock.setPadding(dp(5), dp(5), dp(5), dp(5));
            lock.setBackground(rounded(0xF2FFFFFF, 14, 0));
            FrameLayout.LayoutParams ll = new FrameLayout.LayoutParams(dp(32), dp(32),
                    Gravity.BOTTOM | Gravity.LEFT);
            ll.bottomMargin = dp(6);
            ll.leftMargin = dp(6);
            pic.addView(lock, ll);
        }
        tile.addView(pic, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(104)));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(15);
        tvTitle.setTextColor(getResources().getColor(R.color.text_dark));
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTitle.setMinLines(2);
        tvTitle.setMaxLines(2);
        tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tvTitle.setPadding(dp(4), dp(10), dp(4), 0);
        tile.addView(tvTitle);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(4), 0, dp(4), 0);
        if (locked) {
            TextView tvLock = new TextView(this);
            tvLock.setText(LanguageManager.tr(this, "Unlock with PRO"));
            tvLock.setTextSize(12.5f);
            tvLock.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            tvLock.setTextColor(getResources().getColor(R.color.pro_gold));
            tvLock.setPadding(0, dp(8), 0, 0);
            info.addView(tvLock);
        } else {
            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setProgressDrawable(getResources().getDrawable(R.drawable.progress_course));
            bar.setMax(100);
            bar.setProgress(progress);
            Anim.progress(bar, progress);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(5));
            barLp.topMargin = dp(10);
            info.addView(bar, barLp);
            TextView st = new TextView(this);
            st.setTextSize(12);
            st.setPadding(0, dp(5), 0, 0);
            if (progress >= 100) {
                st.setText(LanguageManager.tr(this, "Completed"));
                st.setTextColor(getResources().getColor(R.color.success));
                st.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            } else if (progress <= 0) {
                st.setText(LanguageManager.tr(this, "Not started"));
                st.setTextColor(getResources().getColor(R.color.text_hint));
            } else {
                st.setText(progress + "%");
                st.setTextColor(getResources().getColor(R.color.primary));
                st.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            }
            info.addView(st);
        }
        if (session.isAdmin()) {
            LinearLayout adminRow = new LinearLayout(this);
            adminRow.setOrientation(LinearLayout.HORIZONTAL);
            TextView tg = new TextView(this);
            tg.setText(LanguageManager.tr(this, paid ? "Make FREE" : "Make PRO"));
            tg.setTextSize(12);
            tg.setTextColor(getResources().getColor(R.color.primary));
            tg.setPadding(0, dp(8), dp(14), dp(2));
            tg.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setCoursePremium(id, !paid);
                }
            });
            adminRow.addView(tg);
            TextView del = new TextView(this);
            del.setText(LanguageManager.tr(this, "Delete"));
            del.setTextSize(12);
            del.setTextColor(getResources().getColor(R.color.accent));
            del.setPadding(0, dp(8), 0, dp(2));
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(id, title);
                }
            });
            adminRow.addView(del);
            info.addView(adminRow);
        }
        tile.addView(info);

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (course.optBoolean("locked", false)) {
                    PremiumActivity.open(DashboardActivity.this, title);
                    return;
                }
                Intent i = new Intent(DashboardActivity.this, CourseActivity.class);
                i.putExtra(CourseActivity.EXTRA_COURSE, course.toString());
                startActivity(i);
            }
        });
        return tile;
    }

    /** Admin: switches a course between FREE and PRO. */
    private void setCoursePremium(final int id, final boolean premium) {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HashMap<String, String> f = new HashMap<String, String>();
                    f.put("target", "course");
                    f.put("id", String.valueOf(id));
                    f.put("premium", premium ? "1" : "0");
                    JSONObject r = ApiClient.post("set_premium.php", token, f);
                    final JSONObject updated = r.optJSONObject("course");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            if (updated != null) replaceCourse(updated);
                            Toast.makeText(DashboardActivity.this, LanguageManager.tr(DashboardActivity.this, premium
                                    ? "Course is now PRO (paid)." : "Course is now FREE.") ,
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(DashboardActivity.this, LanguageManager.tr(DashboardActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void replaceCourse(JSONObject updated) {
        JSONArray out = new JSONArray();
        for (int i = 0; i < courses.length(); i++) {
            JSONObject c = courses.optJSONObject(i);
            if (c != null && c.optInt("id") == updated.optInt("id")) out.put(updated);
            else if (c != null) out.put(c);
        }
        courses = out;
        session.setCachedCourses(courses.toString());
        renderCourses();
    }

    /** Admin: shows the current Premium price and lets the admin type a new one. */
    private void askPremiumPrice() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setHint("New price in BIF, e.g. 150000");
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setSingleLine(true);
        et.setText(String.valueOf(session.premiumPrice()));
        et.setSelection(et.getText().length());
        // Second box: the dollar price used for crypto payments.
        final android.widget.EditText etUsd = new android.widget.EditText(this);
        etUsd.setHint("Crypto price in USD, e.g. 50");
        etUsd.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etUsd.setSingleLine(true);
        final android.widget.LinearLayout boxes = new android.widget.LinearLayout(this);
        boxes.setOrientation(android.widget.LinearLayout.VERTICAL);
        boxes.addView(et);
        boxes.addView(etUsd);
        final String priceToken = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final double usd = ApiClient.get("premium_price.php", priceToken).optDouble("price_usd", 0);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (usd > 0 && etUsd.length() == 0) etUsd.setText(String.valueOf(usd));
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
        new LanguageManager.Builder(this)
                .setTitle("Premium price")
                .setMessage("Current price: " + PremiumActivity.formatPrice(session.premiumPrice())
                        + "\nStudents pay the new price from their next payment.")
                .setView(boxes)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        savePremiumPrice(et.getText().toString().trim(), etUsd.getText().toString().trim());
                    }
                })
                .show();
    }

    private void savePremiumPrice(final String price, final String priceUsd) {
        if (price.length() == 0) {
            Toast.makeText(this, LanguageManager.tr(this, "Enter the price first."), Toast.LENGTH_LONG).show();
            return;
        }
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String msg;
                long saved = 0;
                try {
                    HashMap<String, String> f = new HashMap<String, String>();
                    f.put("price", price);
                    f.put("price_usd", priceUsd);
                    JSONObject r = ApiClient.post("premium_price.php", token, f);
                    saved = r.optLong("price_bif", 0);
                    msg = saved > 0 ? "Premium price is now " + PremiumActivity.formatPrice(saved)
                                    + (r.optDouble("price_usd", 0) > 0 ? " / $" + r.optDouble("price_usd") : "") + "."
                            : r.optString("message", "Could not change the price.");
                } catch (ApiClient.ApiException e) {
                    msg = e.getMessage();
                }
                final String shown = msg;
                final long newPrice = saved;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (newPrice > 0) {
                            session.setPremiumPrice(newPrice);
                            if (tvAdminPrice != null) tvAdminPrice.setText(PremiumActivity.formatPrice(newPrice));
                        }
                        Toast.makeText(DashboardActivity.this, LanguageManager.tr(DashboardActivity.this, shown) , Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    /** Admin: asks for the email of a student, then activates (or removes) premium on that account. */
    private void askPremiumEmail() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setHint("Student's account email");
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        et.setSingleLine(true);
        new LanguageManager.Builder(this)
                .setTitle("Premium subscription")
                .setMessage("Enter the email of the account.")
                .setView(et)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Remove", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        setUserPremium(et.getText().toString().trim(), false);
                    }
                })
                .setPositiveButton("Activate", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        setUserPremium(et.getText().toString().trim(), true);
                    }
                })
                .show();
    }

    private void setUserPremium(final String email, final boolean premium) {
        if (email.length() == 0) {
            Toast.makeText(this, LanguageManager.tr(this, "Enter the email first."), Toast.LENGTH_LONG).show();
            return;
        }
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    HashMap<String, String> f = new HashMap<String, String>();
                    f.put("email", email);
                    f.put("premium", premium ? "1" : "0");
                    JSONObject r = ApiClient.post("set_user_premium.php", token, f);
                    String who = r.optString("name", email);
                    msg = premium ? "Premium activated for " + who + "." : "Premium removed for " + who + ".";
                } catch (ApiClient.ApiException e) {
                    msg = e.getMessage();
                }
                final String shown = msg;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(DashboardActivity.this, LanguageManager.tr(DashboardActivity.this, shown) , Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private JSONArray without(int id) {
        JSONArray out = new JSONArray();
        for (int i = 0; i < courses.length(); i++) {
            JSONObject c = courses.optJSONObject(i);
            if (c != null && c.optInt("id") != id) out.put(c);
        }
        return out;
    }

    private void confirmDelete(final int id, String title) {
        new LanguageManager.Builder(this)
                .setTitle("Delete course?")
                .setMessage("\"" + title + "\" with its pictures and video will be removed for all students.")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteCourse(id);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteCourse(final int id) {
        showCoursesMessage("Deleting...", false);
        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("id", String.valueOf(id));
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    ApiClient.post("delete_course.php", token, fields);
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
                            Toast.makeText(DashboardActivity.this, LanguageManager.tr(DashboardActivity.this, err) , Toast.LENGTH_LONG).show();
                        } else {
                            courses = without(id);      // it is gone: drop it from our copy too
                            session.setCachedCourses(courses.toString());
                        }
                        renderCourses();
                        loadCourses();      // then confirm with the server
                    }
                });
            }
        }).start();
    }

    private void logout() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    ApiClient.post("logout.php", token, null);
                } catch (Exception ignored) {
                }
            }
        }).start();
        clearLocalSession();
        goToLogin();
    }

    private void clearLocalSession() {
        AvatarLoader.cacheFile(this).delete();
        ChatUtil.clearVoiceCache(this);      // private voice messages must not stay on a shared phone
        LiveReminder.clear(this);
        Downloads.clearAll(this);
        session.clear();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private void goToLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
