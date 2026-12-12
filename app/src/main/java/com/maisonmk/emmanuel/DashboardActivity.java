package com.maisonmk.emmanuel;

import androidx.appcompat.app.AppCompatActivity;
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

public class DashboardActivity extends AppCompatActivity {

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
    private Button btnAdminAdd;
    private Button btnAdminAddCourse;
    private Button btnAdminPremium;
    private Button btnChat;
    private Button btnAdminPrice;

    // The courses from the server (the last good copy is also kept on the phone).
    private JSONArray courses = new JSONArray();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn()) {
            goToLogin();
            return;
        }

        setContentView(R.layout.activity_dashboard);
        BottomNav.attach(this, 0);

        PushRegistrar.ensureRegistered(this);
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
        btnAdminAdd = (Button) findViewById(R.id.btnAdminAdd);
        btnAdminAddCourse = (Button) findViewById(R.id.btnAdminAddCourse);
        btnAdminPremium = (Button) findViewById(R.id.btnAdminPremium);
        btnAdminPrice = (Button) findViewById(R.id.btnAdminPrice);
        Button btnVideos = (Button) findViewById(R.id.btnVideos);
        btnChat = (Button) findViewById(R.id.btnChat);
        container = (LinearLayout) findViewById(R.id.courseContainer);
        Anim.cascadeChildren((ViewGroup) container.getParent(), 0);
        Button btnProfile = (Button) findViewById(R.id.btnProfile);
        Button btnLogout = (Button) findViewById(R.id.btnLogout);

        View.OnClickListener openProfile = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, ProfileActivity.class));
            }
        };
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

        btnAdminAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, AddVideoActivity.class));
            }
        });

        btnAdminAddCourse.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(DashboardActivity.this, AddCourseActivity.class));
            }
        });

        btnAdminPremium.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askPremiumEmail();
            }
        });

        btnAdminPrice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askPremiumPrice();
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
        btnAdminPremium.setVisibility(adminVis);
        btnAdminAdd.setVisibility(adminVis);
        btnAdminAddCourse.setVisibility(adminVis);
        btnAdminPrice.setVisibility(adminVis);
        btnAdminPrice.setText("Admin: premium price (" + PremiumActivity.formatPrice(session.premiumPrice()) + ")");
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
                                Toast.makeText(DashboardActivity.this,
                                        "Session expired. Please log in again.", Toast.LENGTH_LONG).show();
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
        int n = courses.length();
        Anim.countUp(tvStatCourses, n, "");
        if (n == 0) {
            tvStatProgress.setText("0%");
            showCoursesMessage(session.isAdmin()
                    ? "No courses yet. Tap \"Admin: add a course\" to create the first one."
                    : "No courses yet. Check back soon.", false);
            return;
        }

        if (!animatedOnce) {
            animatedOnce = true;
            Anim.listTransition(container);
        } else {
            container.setLayoutTransition(null);
        }
        container.removeAllViews();
        int total = 0;
        for (int i = 0; i < n; i++) {
            JSONObject c = courses.optJSONObject(i);
            if (c == null) continue;
            int progress = session.getProgress("c" + c.optInt("id"));
            total += progress;
            container.addView(buildCourseCard(c, progress));
        }
        Anim.countUp(tvStatProgress, total / n, "%");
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

        // Round arrow button on the right (gold when the course is locked).
        TextView go = new TextView(this);
        go.setText(locked ? "\uD83D\uDD12" : "\u203A");
        go.setGravity(Gravity.CENTER);
        go.setTextSize(locked ? 14 : 22);
        go.setTextColor(getResources().getColor(locked ? R.color.pro_gold : R.color.primary));
        go.setIncludeFontPadding(false);
        go.setBackgroundResource(locked ? R.drawable.bg_circle_gold_soft : R.drawable.bg_circle_soft);
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        goLp.leftMargin = dp(8);
        card.addView(go, goLp);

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
                            Toast.makeText(DashboardActivity.this, premium
                                    ? "Course is now PRO (paid)." : "Course is now FREE.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(DashboardActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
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
        new AlertDialog.Builder(this)
                .setTitle("Premium price")
                .setMessage("Current price: " + PremiumActivity.formatPrice(session.premiumPrice())
                        + "\nStudents pay the new price from their next payment.")
                .setView(et)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        savePremiumPrice(et.getText().toString().trim());
                    }
                })
                .show();
    }

    private void savePremiumPrice(final String price) {
        if (price.length() == 0) {
            Toast.makeText(this, "Enter the price first.", Toast.LENGTH_LONG).show();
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
                    JSONObject r = ApiClient.post("premium_price.php", token, f);
                    saved = r.optLong("price_bif", 0);
                    msg = saved > 0 ? "Premium price is now " + PremiumActivity.formatPrice(saved) + "."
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
                            btnAdminPrice.setText("Admin: premium price ("
                                    + PremiumActivity.formatPrice(newPrice) + ")");
                        }
                        Toast.makeText(DashboardActivity.this, shown, Toast.LENGTH_LONG).show();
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
        new AlertDialog.Builder(this)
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
            Toast.makeText(this, "Enter the email first.", Toast.LENGTH_LONG).show();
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
                        Toast.makeText(DashboardActivity.this, shown, Toast.LENGTH_LONG).show();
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
        new AlertDialog.Builder(this)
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
                            Toast.makeText(DashboardActivity.this, err, Toast.LENGTH_LONG).show();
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
