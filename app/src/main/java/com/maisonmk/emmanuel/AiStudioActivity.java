package com.maisonmk.emmanuel;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;


import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Admin only. Type a topic: the AI plans a whole course, writes a quiz for every lesson,
 * a final test and a study-guide PDF, and adds everything to the app in one go.
 */
public class AiStudioActivity extends MkActivity {

    private static final int BLUE = 0xFF173B8F;
    private static final int LINE = 0xFFD6DEF3;

    private Session session;
    private LinearLayout body;
    private TextView tvHeaderSub;

    // form
    private String language = "English";
    private String level = "Beginner";
    private int lessonCount = 4;
    private int questionCount = 6;
    private boolean withFinal = true;
    private boolean withGuide = true;
    private boolean premium = false;
    private boolean notifyStudents = true;
    private String topic = "";

    // plan
    private String planTitle = "";
    private String planDescription = "";
    private String planAnnouncement = "";
    private String planFinalFocus = "";
    private final List<String[]> lessons = new ArrayList<String[]>();   // {title, focus}

    // build
    private final List<TextView[]> stepViews = new ArrayList<TextView[]>(); // {icon, label, detail}
    private volatile boolean building = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn() || !session.isAdmin()) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.background));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.bg_header_modern);
        header.setPadding(dp(16), dp(34), dp(16), dp(22));
        TextView back = new TextView(this);
        back.setText("\u2039 Back");
        back.setTextColor(Color.WHITE);
        back.setTextSize(16);
        back.setPadding(dp(6), dp(6), dp(6), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });
        header.addView(back);
        TextView title = new TextView(this);
        title.setText("\u2728 AI Studio");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setPadding(dp(6), dp(12), 0, 0);
        header.addView(title);
        tvHeaderSub = new TextView(this);
        tvHeaderSub.setTextColor(0xCCFFFFFF);
        tvHeaderSub.setTextSize(14);
        tvHeaderSub.setPadding(dp(6), dp(2), 0, 0);
        header.addView(tvHeaderSub);
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(8), dp(16), dp(32));
        scroll.addView(body, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        showForm();
    }

    @Override
    public void onBackPressed() {
        if (building) {
            Toast.makeText(this, LanguageManager.tr(this, "Please wait, the AI is still building your course."), Toast.LENGTH_SHORT).show();
            return;
        }
        super.onBackPressed();
    }

    // ================================================================= 1. form

    private void showForm() {
        tvHeaderSub.setText("Describe a topic. The AI builds the course, the quizzes and a study guide.");
        body.removeAllViews();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout c1 = card();
        c1.addView(label("What should the course teach?"));
        final EditText et = input("e.g. Professional minute-taking for business meetings", true);
        et.setText(topic);
        c1.addView(et);
        body.addView(c1);

        LinearLayout c2 = card();
        c2.addView(label("Language"));
        c2.addView(choices(new String[]{"English", "Fran\u00E7ais", "Kirundi"}, language, new Choice() {
            @Override
            public void pick(String v) {
                language = v;
            }
        }));
        c2.addView(label("Level"));
        c2.addView(choices(new String[]{"Beginner", "Intermediate", "Advanced"}, level, new Choice() {
            @Override
            public void pick(String v) {
                level = v;
            }
        }));
        c2.addView(stepper("Lessons (one quiz each)", 1, 8, lessonCount, new IntCb() {
            @Override
            public void set(int v) {
                lessonCount = v;
            }
        }));
        c2.addView(stepper("Questions per quiz", 3, 10, questionCount, new IntCb() {
            @Override
            public void set(int v) {
                questionCount = v;
            }
        }));
        body.addView(c2);

        LinearLayout c3 = card();
        c3.addView(label("Also create"));
        c3.addView(toggle("Final test (10 questions, 3 tries)", withFinal, new BoolCb() {
            @Override
            public void set(boolean v) {
                withFinal = v;
            }
        }));
        c3.addView(toggle("Study guide PDF for students", withGuide, new BoolCb() {
            @Override
            public void set(boolean v) {
                withGuide = v;
            }
        }));
        c3.addView(toggle("Notify all students about the new course", notifyStudents, new BoolCb() {
            @Override
            public void set(boolean v) {
                notifyStudents = v;
            }
        }));
        c3.addView(toggle("Make it a PRO (paid) course", premium, new BoolCb() {
            @Override
            public void set(boolean v) {
                premium = v;
            }
        }));
        body.addView(c3);

        TextView go = bigButton("\u2728  Generate course plan");
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                topic = et.getText().toString().trim();
                if (topic.length() < 3) {
                    Toast.makeText(AiStudioActivity.this, LanguageManager.tr(AiStudioActivity.this, "Describe the course topic first."), Toast.LENGTH_SHORT).show();
                    return;
                }
                requestPlan();
            }
        });
        body.addView(go, lp(dp(6)));
    }

    // ================================================================= 2. plan

    private void requestPlan() {
        tvHeaderSub.setText("The AI is planning your course...");
        body.removeAllViews();
        body.addView(loadingBlock("Planning the lessons", "This takes about 10 to 20 seconds."));

        final String token = session.token();
        final HashMap<String, String> f = new HashMap<String, String>();
        f.put("topic", topic);
        f.put("level", level);
        f.put("language", language);
        f.put("lessons", String.valueOf(lessonCount));
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                JSONObject plan = null;
                try {
                    JSONObject r = ApiClient.post("ai_studio.php?action=plan", token, f, 100000);
                    plan = r.optJSONObject("plan");
                    if (plan == null) error = "The AI answered in a format I could not read. Please try again.";
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Something went wrong. Check your connection and try again.";
                }
                final String err = error;
                final JSONObject p = plan;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (err != null) {
                            showError(err, new Runnable() {
                                @Override
                                public void run() {
                                    showForm();
                                }
                            });
                            return;
                        }
                        readPlan(p);
                        showPlan();
                    }
                });
            }
        }).start();
    }

    private void readPlan(JSONObject p) {
        planTitle = p.optString("title", "");
        planDescription = p.optString("description", "");
        planAnnouncement = p.optString("announcement", "");
        planFinalFocus = p.optString("final_focus", planTitle);
        lessons.clear();
        JSONArray arr = p.optJSONArray("lessons");
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject l = arr.optJSONObject(i);
            if (l == null) continue;
            lessons.add(new String[]{l.optString("title", "Lesson " + (i + 1)), l.optString("focus", "")});
        }
    }

    private void showPlan() {
        tvHeaderSub.setText("Review the plan. Edit anything you like, then create everything.");
        body.removeAllViews();

        LinearLayout c1 = card();
        c1.addView(label("Course title"));
        final EditText etTitle = input("Title", false);
        etTitle.setText(planTitle);
        c1.addView(etTitle);
        c1.addView(label("Description"));
        final EditText etDesc = input("Description", true);
        etDesc.setText(planDescription);
        c1.addView(etDesc);
        body.addView(c1);

        LinearLayout c2 = card();
        c2.addView(label("Lessons and quizzes (" + lessons.size() + ")"));
        for (int i = 0; i < lessons.size(); i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(10), 0, 0);

            TextView num = new TextView(this);
            num.setText(String.valueOf(i + 1));
            num.setGravity(Gravity.CENTER);
            num.setTextColor(Color.WHITE);
            num.setTextSize(14);
            num.setTypeface(Typeface.DEFAULT_BOLD);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0xFF173B8F, 0xFF4D74E0});
            g.setCornerRadius(dp(12));
            num.setBackgroundDrawable(g);
            row.addView(num, new LinearLayout.LayoutParams(dp(34), dp(34)));

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            colLp.leftMargin = dp(12);
            row.addView(col, colLp);
            TextView t = new TextView(this);
            t.setText(lessons.get(i)[0]);
            t.setTextSize(15);
            t.setTextColor(getResources().getColor(R.color.text_dark));
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            col.addView(t);
            if (lessons.get(i)[1].length() > 0) {
                TextView f = new TextView(this);
                f.setText(lessons.get(i)[1]);
                f.setTextSize(12.5f);
                f.setTextColor(getResources().getColor(R.color.text_muted));
                col.addView(f);
            }
            TextView x = new TextView(this);
            x.setText("\u2715");
            x.setTextSize(16);
            x.setTextColor(getResources().getColor(R.color.accent));
            x.setPadding(dp(12), dp(8), dp(4), dp(8));
            x.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (lessons.size() <= 1) {
                        Toast.makeText(AiStudioActivity.this, LanguageManager.tr(AiStudioActivity.this, "Keep at least one lesson."), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    planTitle = etTitle.getText().toString();
                    planDescription = etDesc.getText().toString();
                    lessons.remove(index);
                    showPlan();
                }
            });
            row.addView(x);
            c2.addView(row);
        }
        body.addView(c2);

        LinearLayout c3 = card();
        c3.addView(label("Will be created"));
        c3.addView(info("\uD83D\uDCDA  The course" + (premium ? " (PRO)" : " (free)")));
        c3.addView(info("\uD83D\uDCDD  " + lessons.size() + " quizzes, " + questionCount + " questions each"));
        if (withFinal) c3.addView(info("\uD83C\uDFC6  Final test, 10 questions"));
        if (withGuide) c3.addView(info("\uD83D\uDCC4  Study guide PDF"));
        if (notifyStudents) c3.addView(info("\uD83D\uDD14  Notification to all students"));
        body.addView(c3);

        TextView create = bigButton("\uD83D\uDE80  Create everything");
        create.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                planTitle = etTitle.getText().toString().trim();
                planDescription = etDesc.getText().toString().trim();
                if (planTitle.length() < 2) {
                    Toast.makeText(AiStudioActivity.this, LanguageManager.tr(AiStudioActivity.this, "The course needs a title."), Toast.LENGTH_SHORT).show();
                    return;
                }
                startBuild();
            }
        });
        body.addView(create, lp(dp(6)));

        TextView again = ghostButton("\u21BB  Write a new plan");
        again.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestPlan();
            }
        });
        body.addView(again, lp(dp(10)));
        TextView change = ghostButton("\u2039  Change the topic");
        change.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showForm();
            }
        });
        body.addView(change, lp(dp(6)));
    }

    // ================================================================= 3. build

    private void startBuild() {
        building = true;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        tvHeaderSub.setText("Building your course. Keep this screen open.");
        body.removeAllViews();
        stepViews.clear();

        final List<String> labels = new ArrayList<String>();
        labels.add("Creating the course");
        for (int i = 0; i < lessons.size(); i++) labels.add("Quiz " + (i + 1) + ": " + lessons.get(i)[0]);
        if (withFinal) labels.add("Final test");
        if (withGuide) labels.add("Study guide PDF");

        LinearLayout c = card();
        c.addView(label(planTitle));
        for (int i = 0; i < labels.size(); i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(10), 0, 0);
            TextView icon = new TextView(this);
            icon.setText("\u25CB");
            icon.setTextSize(20);
            icon.setGravity(Gravity.CENTER);
            icon.setTextColor(0xFFB0B8CC);
            row.addView(icon, new LinearLayout.LayoutParams(dp(34), dp(34)));
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            colLp.leftMargin = dp(10);
            row.addView(col, colLp);
            TextView t = new TextView(this);
            t.setText(labels.get(i));
            t.setTextSize(15);
            t.setTextColor(getResources().getColor(R.color.text_dark));
            col.addView(t);
            TextView d = new TextView(this);
            d.setText("Waiting");
            d.setTextSize(12.5f);
            d.setTextColor(getResources().getColor(R.color.text_muted));
            col.addView(d);
            c.addView(row);
            stepViews.add(new TextView[]{icon, t, d});
        }
        body.addView(c);

        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                runBuild(token);
            }
        }).start();
    }

    private void setStep(final int i, final int state, final String detail) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (isFinishing() || i >= stepViews.size()) return;
                TextView icon = stepViews.get(i)[0];
                TextView d = stepViews.get(i)[2];
                if (state == 1) {
                    icon.setText("\u25D4");
                    icon.setTextColor(BLUE);
                    icon.setAlpha(0.4f);
                    icon.animate().alpha(1f).setDuration(500).start();
                } else if (state == 2) {
                    icon.setText("\u2713");
                    icon.setTextColor(0xFF16845B);
                    icon.setAlpha(1f);
                } else if (state == 3) {
                    icon.setText("!");
                    icon.setTextColor(0xFFE5334B);
                    icon.setAlpha(1f);
                }
                d.setText(detail);
                d.setTextColor(state == 3 ? 0xFFE5334B : getResources().getColor(R.color.text_muted));
            }
        });
    }

    private void runBuild(String token) {
        int step = 0;
        int ok = 0;
        int total = stepViews.size();

        // 1) the course
        setStep(step, 1, "Saving...");
        int courseId = 0;
        try {
            HashMap<String, String> f = new HashMap<String, String>();
            f.put("title", planTitle);
            f.put("description", planDescription);
            f.put("premium", premium ? "1" : "0");
            f.put("notify", notifyStudents ? "1" : "0");
            f.put("announcement", planAnnouncement);
            JSONObject r = ApiClient.post("ai_studio.php?action=create_course", token, f);
            courseId = r.optInt("course_id", 0);
        } catch (ApiClient.ApiException e) {
            setStep(step, 3, e.getMessage());
        } catch (Exception e) {
            setStep(step, 3, "Could not reach the server.");
        }
        if (courseId <= 0) {
            finishBuild(0, total, 0);
            return;
        }
        setStep(step, 2, "Course created");
        ok++;
        step++;

        // 2) one quiz per lesson
        for (int i = 0; i < lessons.size(); i++) {
            String[] l = lessons.get(i);
            setStep(step, 1, "The AI is writing " + questionCount + " questions...");
            String err = makeQuiz(token, courseId, l[0], l[1], questionCount, "lesson");
            if (err == null) {
                setStep(step, 2, questionCount + " questions saved");
                ok++;
            } else {
                setStep(step, 3, err);
            }
            step++;
        }

        // 3) final test
        if (withFinal) {
            setStep(step, 1, "The AI is writing the final test...");
            StringBuilder focus = new StringBuilder(planFinalFocus);
            for (String[] l : lessons) focus.append(". ").append(l[0]);
            String err = makeQuiz(token, courseId, "Final test: " + planTitle, focus.toString(), 10, "final");
            if (err == null) {
                setStep(step, 2, "10 questions saved");
                ok++;
            } else {
                setStep(step, 3, err);
            }
            step++;
        }

        // 4) the study guide
        if (withGuide) {
            setStep(step, 1, "The AI is writing the guide and making the PDF...");
            try {
                JSONArray titles = new JSONArray();
                for (String[] l : lessons) titles.put(l[0]);
                HashMap<String, String> f = new HashMap<String, String>();
                f.put("course_id", String.valueOf(courseId));
                f.put("lessons", titles.toString());
                f.put("language", language);
                ApiClient.post("ai_studio.php?action=guide", token, f, 115000);
                setStep(step, 2, "PDF added to the course");
                ok++;
            } catch (ApiClient.ApiException e) {
                setStep(step, 3, e.getMessage());
            } catch (Exception e) {
                setStep(step, 3, "Could not finish the guide. You can add a PDF by hand.");
            }
        }
        finishBuild(ok, total, courseId);
    }

    /** Asks the AI for questions, then saves the quiz. Returns null on success, or a short error. */
    private String makeQuiz(String token, int courseId, String title, String focus, int count, String kind) {
        try {
            HashMap<String, String> g = new HashMap<String, String>();
            g.put("course_title", planTitle);
            g.put("topic", focus);
            g.put("count", String.valueOf(count));
            g.put("language", language);
            JSONObject r = ApiClient.post("quiz.php?action=generate", token, g, 70000);
            JSONArray qs = r.optJSONArray("questions");
            if (qs == null || qs.length() == 0) return "The AI returned no questions.";

            JSONObject quiz = new JSONObject();
            quiz.put("course_id", courseId);
            quiz.put("title", title);
            quiz.put("kind", kind);
            quiz.put("pass_mark", 70);
            quiz.put("time_limit_min", "final".equals(kind) ? 15 : 0);
            quiz.put("max_attempts", "final".equals(kind) ? 3 : 0);
            quiz.put("cooldown_min", 60);
            quiz.put("draw_count", 0);
            quiz.put("questions", qs);
            HashMap<String, String> f = new HashMap<String, String>();
            f.put("quiz", quiz.toString());
            ApiClient.post("quiz.php?action=save", token, f);
            return null;
        } catch (ApiClient.ApiException e) {
            return e.getMessage();
        } catch (Exception e) {
            return "Could not reach the server.";
        }
    }

    private void finishBuild(final int ok, final int total, final int courseId) {
        building = false;
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) return;
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                boolean all = ok == total;
                tvHeaderSub.setText(courseId <= 0 ? "The course could not be created."
                        : (all ? "Done! Your course is live." : "Done, with a few problems."));

                LinearLayout c = card();
                TextView big = new TextView(AiStudioActivity.this);
                big.setText(courseId <= 0 ? "\u26A0\uFE0F" : (all ? "\uD83C\uDF89" : "\u2705"));
                big.setTextSize(44);
                big.setGravity(Gravity.CENTER);
                c.addView(big);
                TextView msg = new TextView(AiStudioActivity.this);
                msg.setText(courseId <= 0
                        ? "Nothing was created. Check the message above and try again."
                        : ok + " of " + total + " steps finished.\n"
                        + (all ? "Students can open the course now."
                        : "Failed steps can be added by hand: open the course and use Add a quiz or Add a PDF."));
                msg.setTextSize(15);
                msg.setGravity(Gravity.CENTER);
                msg.setLineSpacing(dp(3), 1f);
                msg.setTextColor(getResources().getColor(R.color.text_dark));
                msg.setPadding(0, dp(8), 0, dp(6));
                c.addView(msg);
                body.addView(c, lp(dp(12)));

                if (courseId > 0) {
                    TextView home = bigButton("Go to Home and open the course");
                    home.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Intent i = new Intent(AiStudioActivity.this, DashboardActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                            startActivity(i);
                            finish();
                        }
                    });
                    body.addView(home, lp(dp(6)));
                }
                TextView another = ghostButton(courseId > 0 ? "\u2728  Create another course" : "\u2039  Back to the plan");
                another.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (courseId > 0) {
                            topic = "";
                            showForm();
                        } else {
                            showPlan();
                        }
                    }
                });
                body.addView(another, lp(dp(10)));
            }
        });
    }

    // ================================================================= pieces

    private interface Choice {
        void pick(String v);
    }

    private interface IntCb {
        void set(int v);
    }

    private interface BoolCb {
        void set(boolean v);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.bg_course_card);
        c.setElevation(dp(3));
        c.setPadding(dp(16), dp(14), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        lp.leftMargin = dp(2);
        lp.rightMargin = dp(2);
        c.setLayoutParams(lp);
        return c;
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setTextColor(BLUE);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(0, dp(8), 0, dp(6));
        return t;
    }

    private TextView info(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14.5f);
        t.setTextColor(getResources().getColor(R.color.text_dark));
        t.setPadding(0, dp(5), 0, dp(3));
        return t;
    }

    private EditText input(String hint, boolean multi) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(15);
        e.setTextColor(getResources().getColor(R.color.text_dark));
        e.setInputType(multi
                ? (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
                : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        if (multi) {
            e.setMinLines(3);
            e.setGravity(Gravity.TOP);
        }
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(14));
        g.setColor(0xFFF5F8FF);
        g.setStroke(dp(1), LINE);
        e.setBackgroundDrawable(g);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        return e;
    }

    private View choices(final String[] opts, String current, final Choice cb) {
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] chips = new TextView[opts.length];
        for (int i = 0; i < opts.length; i++) {
            final String v = opts[i];
            TextView t = new TextView(this);
            t.setText(v);
            t.setTextSize(13.5f);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(14), dp(9), dp(14), dp(9));
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            row.addView(t, lp);
            chips[i] = t;
            paintChip(t, v.equals(current));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    cb.pick(v);
                    for (int k = 0; k < opts.length; k++) paintChip(chips[k], opts[k].equals(v));
                }
            });
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(row);
        return hs;
    }

    private void paintChip(TextView t, boolean on) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(20));
        g.setColor(on ? BLUE : 0xFFE9EDF7);
        t.setBackgroundDrawable(g);
        t.setTextColor(on ? Color.WHITE : 0xFF4A5470);
    }

    private View stepper(String text, final int min, final int max, int value, final IntCb cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(12), 0, 0);
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14.5f);
        t.setTextColor(getResources().getColor(R.color.text_dark));
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final int[] cur = {value};
        final TextView num = new TextView(this);
        num.setText(String.valueOf(value));
        num.setTextSize(17);
        num.setGravity(Gravity.CENTER);
        num.setTypeface(Typeface.DEFAULT_BOLD);
        num.setTextColor(BLUE);
        TextView minus = roundBtn("\u2212");
        TextView plus = roundBtn("+");
        minus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (cur[0] > min) {
                    cur[0]--;
                    num.setText(String.valueOf(cur[0]));
                    cb.set(cur[0]);
                }
            }
        });
        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (cur[0] < max) {
                    cur[0]++;
                    num.setText(String.valueOf(cur[0]));
                    cb.set(cur[0]);
                }
            }
        });
        row.addView(minus, new LinearLayout.LayoutParams(dp(36), dp(36)));
        row.addView(num, new LinearLayout.LayoutParams(dp(40), dp(36)));
        row.addView(plus, new LinearLayout.LayoutParams(dp(36), dp(36)));
        return row;
    }

    private TextView roundBtn(String s) {
        TextView b = new TextView(this);
        b.setText(s);
        b.setTextSize(20);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(BLUE);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xFFE3EAFB);
        b.setBackgroundDrawable(g);
        return b;
    }

    private View toggle(String text, boolean on, final BoolCb cb) {
        final TextView t = new TextView(this);
        t.setTextSize(14.5f);
        t.setPadding(0, dp(11), 0, dp(11));
        t.setTextColor(getResources().getColor(R.color.text_dark));
        final boolean[] state = {on};
        final String base = text;
        t.setText((on ? "\u2611  " : "\u2610  ") + base);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                state[0] = !state[0];
                t.setText((state[0] ? "\u2611  " : "\u2610  ") + base);
                cb.set(state[0]);
            }
        });
        return t;
    }

    private TextView bigButton(String text) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(16);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF173B8F, 0xFF4D74E0});
        g.setCornerRadius(dp(28));
        b.setBackgroundDrawable(g);
        b.setElevation(dp(4));
        b.setPadding(dp(20), dp(16), dp(20), dp(16));
        return b;
    }

    private TextView ghostButton(String text) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(15);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(BLUE);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(28));
        g.setColor(0xFFE9EDF7);
        b.setBackgroundDrawable(g);
        b.setPadding(dp(20), dp(14), dp(20), dp(14));
        return b;
    }

    private LinearLayout.LayoutParams lp(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = top;
        p.leftMargin = dp(2);
        p.rightMargin = dp(2);
        return p;
    }

    private View loadingBlock(String title, String text) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(24), dp(60), dp(24), 0);
        TextView e = new TextView(this);
        e.setText("\u2728");
        e.setTextSize(46);
        e.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFE3EAFB, 0xFFF5F8FF});
        g.setShape(GradientDrawable.OVAL);
        e.setBackgroundDrawable(g);
        box.addView(e, new LinearLayout.LayoutParams(dp(110), dp(110)));
        e.setAlpha(0.5f);
        e.animate().alpha(1f).setDuration(900).start();
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(19);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(getResources().getColor(R.color.text_dark));
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(0, dp(18), 0, dp(6));
        box.addView(t);
        TextView s = new TextView(this);
        s.setText(text);
        s.setTextSize(14.5f);
        s.setGravity(Gravity.CENTER);
        s.setTextColor(getResources().getColor(R.color.text_muted));
        box.addView(s);
        return box;
    }

    private void showError(String message, final Runnable retry) {
        tvHeaderSub.setText("Something went wrong.");
        body.removeAllViews();
        LinearLayout c = card();
        TextView big = new TextView(this);
        big.setText("\u26A0\uFE0F");
        big.setTextSize(40);
        big.setGravity(Gravity.CENTER);
        c.addView(big);
        TextView msg = new TextView(this);
        msg.setText(message);
        msg.setTextSize(15);
        msg.setGravity(Gravity.CENTER);
        msg.setTextColor(getResources().getColor(R.color.text_dark));
        msg.setPadding(0, dp(8), 0, dp(4));
        c.addView(msg);
        body.addView(c, lp(dp(12)));
        TextView again = bigButton("Try again");
        again.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                retry.run();
            }
        });
        body.addView(again, lp(dp(10)));
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
