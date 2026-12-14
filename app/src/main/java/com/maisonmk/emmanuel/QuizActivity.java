package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;


import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays one quiz: one question at a time, instant feedback with an explanation,
 * then a result screen with an animated score ring. The server picks the questions' order,
 * reveals each right answer only after the student answered, and decides pass or fail.
 */
public class QuizActivity extends MkActivity {

    public static final String EXTRA_QUIZ_ID = "quiz_id";
    public static final String EXTRA_TITLE = "quiz_title";
    public static final String EXTRA_COURSE_ID = "course_id";
    public static final String RESULT_PASSED = "passed";
    public static final String RESULT_ALL_PASSED = "all_passed";

    private static final int GREEN = 0xFF16845B;
    private static final int GREEN_SOFT = 0xFFE6F6EF;
    private static final int RED = 0xFFC52B43;
    private static final int RED_SOFT = 0xFFFFEEF1;
    private static final int BLUE = 0xFF173B8F;
    private static final int BLUE_SOFT = 0xFFEAF0FF;
    private static final int LINE = 0xFFE2E7F1;

    private Session session;
    private int quizId;
    private String quizTitle;

    private JSONArray questions;
    private int attemptId;
    private int passMark = 70;
    private int index = 0;
    private int correctCount = 0;
    private int streak = 0;
    private boolean answered = false;
    private boolean busy = false;
    private boolean finished = false;
    private int selectedPos = -1;
    private boolean examMode = false;
    private long endAtMs = 0;                 // when the timer runs out (SystemClock.elapsedRealtime), 0 = no timer
    private final Handler timerHandler = new Handler();
    private TextView tvTimer;
    private JSONObject lastResult;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (endAtMs == 0 || finished || isFinishing()) return;
            long left = (endAtMs - SystemClock.elapsedRealtime()) / 1000;
            if (left <= 0) {
                tvTimer.setText("\u23F1 0:00");
                endAtMs = 0;
                Toast.makeText(QuizActivity.this, LanguageManager.tr(QuizActivity.this, "Time is up!"), Toast.LENGTH_LONG).show();
                finishQuiz();
                return;
            }
            tvTimer.setText("\u23F1 " + (left / 60) + ":" + (left % 60 < 10 ? "0" : "") + (left % 60));
            tvTimer.setTextColor(left <= 60 ? RED : BLUE);
            timerHandler.postDelayed(this, 500);
        }
    };

    private LinearLayout stepper;
    private TextView tvStep;
    private TextView tvStreak;
    private ProgressBar bar;
    private LinearLayout body;
    private Button btnMain;
    private ConfettiView confetti;
    private final List<LinearLayout> optionRows = new ArrayList<LinearLayout>();
    private final List<Integer> optionIndex = new ArrayList<Integer>();   // original index of each option row

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        quizId = getIntent().getIntExtra(EXTRA_QUIZ_ID, 0);
        quizTitle = getIntent().getStringExtra(EXTRA_TITLE);
        if (quizTitle == null) quizTitle = "Quiz";
        buildScreen();
        loadQuiz();
    }

    // ------------------------------------------------------------------ screen

    private void buildScreen() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(getResources().getColor(R.color.background));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        // header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.bg_header_modern);
        header.setPadding(dp(16), dp(36), dp(16), dp(22));
        TextView quit = new TextView(this);
        quit.setText("\u2715 Quit");
        quit.setTextColor(Color.WHITE);
        quit.setTextSize(16);
        quit.setPadding(dp(6), dp(6), dp(6), dp(6));
        quit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });
        header.addView(quit);
        TextView title = new TextView(this);
        title.setText(quizTitle);
        title.setTextColor(Color.WHITE);
        title.setTextSize(18);
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView ghost = new TextView(this);
        ghost.setText("\u2715 Quit");
        ghost.setTextSize(16);
        ghost.setPadding(dp(6), dp(6), dp(6), dp(6));
        ghost.setVisibility(View.INVISIBLE);
        header.addView(ghost);
        col.addView(header, new LinearLayout.LayoutParams(-1, -2));

        // stepper: "Question 2 of 8" + streak + bar
        stepper = new LinearLayout(this);
        stepper.setOrientation(LinearLayout.VERTICAL);
        stepper.setPadding(dp(20), dp(16), dp(20), dp(4));
        stepper.setVisibility(View.GONE);
        LinearLayout stepRow = new LinearLayout(this);
        stepRow.setGravity(Gravity.CENTER_VERTICAL);
        tvStep = new TextView(this);
        tvStep.setTextColor(getResources().getColor(R.color.text_muted));
        tvStep.setTextSize(13);
        tvStep.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        stepRow.addView(tvStep, new LinearLayout.LayoutParams(0, -2, 1f));
        tvTimer = new TextView(this);
        tvTimer.setTextSize(15);
        tvTimer.setTextColor(BLUE);
        tvTimer.setPadding(0, 0, dp(12), 0);
        tvTimer.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTimer.setVisibility(View.GONE);
        stepRow.addView(tvTimer);
        tvStreak = new TextView(this);
        tvStreak.setTextSize(13);
        tvStreak.setTextColor(0xFFC66A00);
        tvStreak.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        stepRow.addView(tvStreak);
        stepper.addView(stepRow);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgressDrawable(getResources().getDrawable(R.drawable.progress_course));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(6));
        blp.topMargin = dp(10);
        stepper.addView(bar, blp);
        col.addView(stepper, new LinearLayout.LayoutParams(-1, -2));

        // scrolling body
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(12), dp(16), dp(20));
        scroll.addView(body, new ViewGroup.LayoutParams(-1, -2));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        // bottom button
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setPadding(dp(16), dp(8), dp(16), dp(16));
        btnMain = new Button(this);
        btnMain.setBackgroundResource(R.drawable.bg_button);
        btnMain.setTextColor(Color.WHITE);
        btnMain.setAllCaps(false);
        btnMain.setTextSize(15);
        btnMain.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        btnMain.setVisibility(View.GONE);
        bottom.addView(btnMain, new LinearLayout.LayoutParams(-1, dp(56)));
        col.addView(bottom, new LinearLayout.LayoutParams(-1, -2));

        confetti = new ConfettiView(this);
        root.addView(confetti, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        showLoading("Getting your questions\u2026");
    }

    private void showLoading(String text) {
        body.removeAllViews();
        btnMain.setVisibility(View.GONE);
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(getResources().getColor(R.color.text_muted));
        t.setTextSize(15);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(80), 0, 0);
        body.addView(t, new LinearLayout.LayoutParams(-1, -2));
    }

    // ------------------------------------------------------------------ loading

    private void loadQuiz() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("quiz.php?action=start&quiz_id=" + quizId, token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            attemptId = r.optInt("attempt_id");
                            passMark = r.optInt("pass_mark", 70);
                            examMode = r.optBoolean("exam", false);
                            int limit = r.optInt("time_limit_sec", 0);
                            timerHandler.removeCallbacks(tick);
                            if (limit > 0) {
                                endAtMs = SystemClock.elapsedRealtime() + limit * 1000L;
                                tvTimer.setVisibility(View.VISIBLE);
                                timerHandler.post(tick);
                            } else {
                                endAtMs = 0;
                                tvTimer.setVisibility(View.GONE);
                            }
                            questions = r.optJSONArray("questions");
                            if (questions == null || questions.length() == 0) {
                                showError("This quiz has no questions yet.");
                                return;
                            }
                            index = 0;
                            correctCount = 0;
                            streak = 0;
                            finished = false;
                            stepper.setVisibility(View.VISIBLE);
                            showQuestion();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) showError(e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private void showError(String message) {
        body.removeAllViews();
        stepper.setVisibility(View.GONE);
        TextView t = new TextView(this);
        t.setText(message);
        t.setTextColor(getResources().getColor(R.color.text_dark));
        t.setTextSize(15);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(60), dp(16), 0);
        body.addView(t, new LinearLayout.LayoutParams(-1, -2));
        btnMain.setVisibility(View.VISIBLE);
        btnMain.setText("Try again");
        btnMain.setEnabled(true);
        btnMain.setAlpha(1f);
        btnMain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLoading("Getting your questions\u2026");
                loadQuiz();
            }
        });
    }

    // ------------------------------------------------------------------ one question

    private void showQuestion() {
        final JSONObject q = questions.optJSONObject(index);
        if (q == null) {
            showResult();
            return;
        }
        answered = false;
        busy = false;
        selectedPos = -1;
        optionRows.clear();
        optionIndex.clear();
        body.removeAllViews();

        int n = questions.length();
        tvStep.setText("Question " + (index + 1) + " of " + n);
        tvStreak.setText(streak >= 2 ? "\uD83D\uDD25 " + streak + " in a row" : "");
        animateBar(index * 100 / n);

        // question card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_course_card);
        card.setElevation(dp(3));
        card.setPadding(dp(22), dp(22), dp(22), dp(22));
        TextView tq = new TextView(this);
        tq.setText(q.optString("q"));
        tq.setTextColor(getResources().getColor(R.color.text_dark));
        tq.setTextSize(19);
        tq.setLineSpacing(dp(3), 1f);
        tq.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(tq);
        body.addView(card, new LinearLayout.LayoutParams(-1, -2));

        // options
        JSONArray opts = q.optJSONArray("options");
        for (int i = 0; opts != null && i < opts.length(); i++) {
            JSONObject o = opts.optJSONObject(i);
            if (o == null) continue;
            final int pos = i;
            LinearLayout row = makeOption(i, o.optString("t"));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (answered || busy) return;
                    selectOption(pos);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(10);
            body.addView(row, lp);
            optionRows.add(row);
            optionIndex.add(o.optInt("i"));
        }
        Anim.cascadeChildren(body, 0);

        btnMain.setVisibility(View.VISIBLE);
        btnMain.setText(examMode ? (index + 1 >= n ? "Confirm and finish" : "Confirm and continue") : "Check answer");
        setMainEnabled(false);
        btnMain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkAnswer(q.optInt("id"));
            }
        });
    }

    private LinearLayout makeOption(int i, String text) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(14), dp(14), dp(14));
        row.setClickable(true);
        paintOption(row, LINE, Color.WHITE);

        TextView letter = new TextView(this);
        letter.setText(String.valueOf((char) ('A' + i)));
        letter.setGravity(Gravity.CENTER);
        letter.setTextSize(14);
        letter.setTextColor(BLUE);
        letter.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(BLUE_SOFT);
        letter.setBackgroundDrawable(circle);
        letter.setTag("letter");
        row.addView(letter, new LinearLayout.LayoutParams(dp(32), dp(32)));

        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(16);
        t.setTextColor(getResources().getColor(R.color.text_dark));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
        tlp.leftMargin = dp(12);
        row.addView(t, tlp);

        TextView mark = new TextView(this);
        mark.setTextSize(18);
        mark.setTypeface(Typeface.DEFAULT_BOLD);
        mark.setTag("mark");
        row.addView(mark);
        return row;
    }

    private void paintOption(View row, int stroke, int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(20));
        g.setColor(fill);
        g.setStroke(dp(2), stroke);
        row.setBackgroundDrawable(g);
        row.setElevation(dp(1));
    }

    private void selectOption(int pos) {
        selectedPos = pos;
        for (int i = 0; i < optionRows.size(); i++) {
            boolean on = i == pos;
            paintOption(optionRows.get(i), on ? BLUE : LINE, on ? BLUE_SOFT : Color.WHITE);
            TextView mk = (TextView) optionRows.get(i).findViewWithTag("mark");
            if (mk != null) {
                mk.setText(on ? "\u2713" : "");
                mk.setTextColor(BLUE);
            }
        }
        optionRows.get(pos).performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        setMainEnabled(true);
    }

    private void setMainEnabled(boolean on) {
        btnMain.setEnabled(on);
        btnMain.setAlpha(on ? 1f : 0.45f);
    }

    // ------------------------------------------------------------------ checking

    private void checkAnswer(final int questionId) {
        if (selectedPos < 0 || busy || answered) return;
        busy = true;
        setMainEnabled(false);
        btnMain.setText("Checking\u2026");
        final int choice = optionIndex.get(selectedPos);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("attempt_id", String.valueOf(attemptId));
                    f.put("question_id", String.valueOf(questionId));
                    f.put("choice", String.valueOf(choice));
                    final JSONObject r = ApiClient.post("quiz.php?action=answer", token, f);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) revealAnswer(r);
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            if (e.code == 410) {
                                Toast.makeText(QuizActivity.this, LanguageManager.tr(QuizActivity.this, "Time is up!"), Toast.LENGTH_LONG).show();
                                finishQuiz();
                                return;
                            }
                            busy = false;
                            btnMain.setText(examMode ? "Confirm and continue" : "Check answer");
                            setMainEnabled(true);
                            Toast.makeText(QuizActivity.this, LanguageManager.tr(QuizActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void revealAnswer(JSONObject r) {
        answered = true;
        busy = false;
        if (r.optBoolean("exam", false)) {
            // Exam mode: no feedback now, the review comes after the last question.
            index++;
            if (index >= questions.length()) finishQuiz(); else showQuestion();
            return;
        }
        boolean correct = r.optBoolean("correct", false);
        int rightOriginal = r.optInt("correct_index", -1);
        String explanation = r.optString("explanation", "");

        for (int i = 0; i < optionRows.size(); i++) {
            LinearLayout row = optionRows.get(i);
            TextView mark = (TextView) row.findViewWithTag("mark");
            boolean isRight = optionIndex.get(i) == rightOriginal;
            if (isRight) {
                paintOption(row, GREEN, GREEN_SOFT);
                mark.setText("\u2713");
                mark.setTextColor(GREEN);
                if (i != selectedPos || correct) Anim.pop(mark, 0);
            } else if (i == selectedPos) {
                paintOption(row, RED, RED_SOFT);
                mark.setText("\u2717");
                mark.setTextColor(RED);
            } else {
                row.setAlpha(0.55f);
            }
        }

        if (correct) {
            correctCount++;
            streak++;
            Anim.pop(optionRows.get(selectedPos), 0);
        } else {
            streak = 0;
            Anim.shake(optionRows.get(selectedPos));
            optionRows.get(selectedPos).performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
        tvStreak.setText(streak >= 2 ? "\uD83D\uDD25 " + streak + " in a row" : "");

        // feedback card
        LinearLayout fb = new LinearLayout(this);
        fb.setOrientation(LinearLayout.VERTICAL);
        fb.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(16));
        g.setColor(correct ? GREEN_SOFT : RED_SOFT);
        fb.setBackgroundDrawable(g);
        TextView head = new TextView(this);
        head.setText(correct ? praise() : "Not quite");
        head.setTextSize(16);
        head.setTextColor(correct ? GREEN : RED);
        head.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        fb.addView(head);
        if (explanation.length() > 0) {
            TextView ex = new TextView(this);
            ex.setText(explanation);
            ex.setTextSize(14);
            ex.setLineSpacing(dp(2), 1f);
            ex.setTextColor(getResources().getColor(R.color.text_dark));
            ex.setPadding(0, dp(6), 0, 0);
            fb.addView(ex);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(14);
        body.addView(fb, lp);
        Anim.swap(fb);

        boolean last = index + 1 >= questions.length();
        btnMain.setText(last ? "See my result" : "Next question");
        setMainEnabled(true);
        btnMain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                index++;
                if (index >= questions.length()) {
                    finishQuiz();
                } else {
                    showQuestion();
                }
            }
        });
        final View fbf = fb;
        fb.post(new Runnable() {
            @Override
            public void run() {
                View p = (View) body.getParent();
                if (p instanceof ScrollView) ((ScrollView) p).smoothScrollTo(0, fbf.getBottom());
            }
        });
    }

    private String praise() {
        if (streak >= 4) return "Unstoppable!";
        if (streak == 3) return "On fire!";
        if (streak == 2) return "Two in a row!";
        return "Correct!";
    }

    // ------------------------------------------------------------------ result

    private void finishQuiz() {
        endAtMs = 0;
        timerHandler.removeCallbacks(tick);
        tvTimer.setVisibility(View.GONE);
        showLoading("Marking your quiz\u2026");
        animateBar(100);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("attempt_id", String.valueOf(attemptId));
                    final JSONObject r = ApiClient.post("quiz.php?action=finish", token, f);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) showResult(r);
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            showError(e.getMessage());
                            btnMain.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    finishQuiz();
                                }
                            });
                        }
                    });
                }
            }
        }).start();
    }

    private void showResult() {
        finishQuiz();
    }

    private void showResult(JSONObject r) {
        finished = true;
        lastResult = r;
        endAtMs = 0;
        timerHandler.removeCallbacks(tick);
        final boolean passed = r.optBoolean("passed", false);
        final boolean allPassed = r.optBoolean("all_passed", false);
        int percent = r.optInt("percent", 0);
        int score = r.optInt("score", 0);
        int total = r.optInt("total", 1);
        int mark = r.optInt("pass_mark", passMark);
        final boolean blocked = !passed && r.has("attempts_left") && !r.isNull("attempts_left")
                && r.optInt("attempts_left") == 0;

        Intent data = new Intent();
        data.putExtra(RESULT_PASSED, passed);
        data.putExtra(RESULT_ALL_PASSED, allPassed);
        data.putExtra(EXTRA_QUIZ_ID, quizId);
        setResult(RESULT_OK, data);

        stepper.setVisibility(View.GONE);
        body.removeAllViews();

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(20), dp(28), dp(20), dp(24));

        TextView headline = new TextView(this);
        headline.setText(passed ? "You passed! \uD83C\uDF89" : "Keep going \uD83D\uDCAA");
        headline.setTextSize(24);
        headline.setTextColor(getResources().getColor(R.color.text_dark));
        headline.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(headline);

        ScoreRingView ring = new ScoreRingView(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(210), dp(210));
        rlp.topMargin = dp(18);
        card.addView(ring, rlp);
        ring.show(percent, mark, score + " of " + total);

        TextView msg = new TextView(this);
        msg.setGravity(Gravity.CENTER);
        msg.setTextSize(15);
        msg.setLineSpacing(dp(3), 1f);
        msg.setTextColor(getResources().getColor(R.color.text_muted));
        String text;
        if (passed && allPassed) {
            text = "You passed every quiz of this course. Your certificate is on its way.";
        } else if (passed) {
            text = "Pass mark: " + mark + "%. Great work \u2014 this quiz is done.";
        } else {
            int need = (int) Math.ceil(mark * total / 100.0);
            text = "You need " + mark + "% to pass (" + need + " of " + total
                    + " right). Read the lesson again and give it another go.";
            if (r.optBoolean("time_up", false)) text = "Time ran out. " + text;
            if (blocked) {
                text += "\n\nNo attempts left for now. You can try again in " + waitText(r.optInt("wait_seconds", 0)) + ".";
            } else if (r.has("attempts_left") && !r.isNull("attempts_left")) {
                text += "\n\nAttempts left: " + r.optInt("attempts_left") + ".";
            }
        }
        msg.setText(text);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
        mlp.topMargin = dp(14);
        card.addView(msg, mlp);
        body.addView(card, new LinearLayout.LayoutParams(-1, -2));
        Anim.pop(card, 0);

        if (passed) {
            confetti.post(new Runnable() {
                @Override
                public void run() {
                    confetti.burst();
                }
            });
            card.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }

        // buttons
        btnMain.setVisibility(View.VISIBLE);
        setMainEnabled(true);
        if (passed) {
            btnMain.setText("Back to the course");
            btnMain.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
        } else if (blocked) {
            btnMain.setText("Back to the course");
            btnMain.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
        } else {
            btnMain.setText("Try again");
            btnMain.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showLoading("Getting your questions\u2026");
                    loadQuiz();
                }
            });
        }
        final JSONArray review = r.optJSONArray("review");
        if (review != null && review.length() > 0) {
            Button rv = new Button(this);
            rv.setBackgroundResource(R.drawable.bg_button_outline);
            rv.setTextColor(RED);
            rv.setAllCaps(false);
            rv.setTextSize(14);
            rv.setText("Review my mistakes (" + review.length() + ")");
            rv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showReview(review);
                }
            });
            LinearLayout.LayoutParams rlp2 = new LinearLayout.LayoutParams(-1, dp(52));
            rlp2.topMargin = dp(12);
            body.addView(rv, rlp2);
        }
        Button second = new Button(this);
        second.setBackgroundResource(R.drawable.bg_button_outline);
        second.setTextColor(BLUE);
        second.setAllCaps(false);
        second.setTextSize(14);
        second.setText(passed ? "Take it again" : (blocked ? "Close" : "Back to the course"));
        second.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (passed) {
                    showLoading("Getting your questions\u2026");
                    loadQuiz();
                } else {
                    finish();
                }
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(52));
        slp.topMargin = dp(12);
        body.addView(second, slp);
    }

    // ------------------------------------------------------------------ review of mistakes

    private static String waitText(int sec) {
        if (sec >= 3600) return ((sec + 3599) / 3600) + " h";
        if (sec >= 60) return ((sec + 59) / 60) + " min";
        return Math.max(1, sec) + " s";
    }

    /** Every wrong or unanswered question with the right answer and the explanation. */
    private void showReview(JSONArray review) {
        body.removeAllViews();
        stepper.setVisibility(View.GONE);
        TextView head = new TextView(this);
        head.setText("Your mistakes");
        head.setTextSize(22);
        head.setTextColor(getResources().getColor(R.color.text_dark));
        head.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        body.addView(head, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < review.length(); i++) {
            JSONObject q = review.optJSONObject(i);
            if (q == null) continue;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setPadding(dp(16), dp(16), dp(16), dp(16));
            TextView tq = new TextView(this);
            tq.setText((i + 1) + ". " + q.optString("q"));
            tq.setTextSize(16);
            tq.setTextColor(getResources().getColor(R.color.text_dark));
            tq.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            card.addView(tq);
            JSONArray opts = q.optJSONArray("options");
            int your = q.optInt("your", -1);
            int right = q.optInt("correct", -1);
            for (int k = 0; opts != null && k < opts.length(); k++) {
                boolean isRight = k == right;
                boolean isYours = k == your;
                if (!isRight && !isYours) continue;
                TextView o = new TextView(this);
                o.setText((isRight ? "\u2713 " : "\u2717 ") + opts.optString(k)
                        + (isRight ? "  (right answer)" : "  (your answer)"));
                o.setTextSize(14);
                o.setTextColor(isRight ? GREEN : RED);
                o.setPadding(dp(10), dp(8), dp(10), dp(8));
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(dp(12));
                g.setColor(isRight ? GREEN_SOFT : RED_SOFT);
                o.setBackgroundDrawable(g);
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-1, -2);
                olp.topMargin = dp(8);
                card.addView(o, olp);
            }
            if (!q.optBoolean("answered", true)) {
                TextView na = new TextView(this);
                na.setText("You did not answer this question.");
                na.setTextSize(13);
                na.setTextColor(getResources().getColor(R.color.text_muted));
                na.setPadding(0, dp(8), 0, 0);
                card.addView(na);
            }
            String ex = q.optString("explanation", "");
            if (ex.length() > 0) {
                TextView te = new TextView(this);
                te.setText(ex);
                te.setTextSize(13);
                te.setLineSpacing(dp(2), 1f);
                te.setTextColor(getResources().getColor(R.color.text_muted));
                te.setPadding(0, dp(10), 0, 0);
                card.addView(te);
            }
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
            clp.topMargin = dp(12);
            body.addView(card, clp);
        }
        btnMain.setVisibility(View.VISIBLE);
        btnMain.setText("Back to my result");
        setMainEnabled(true);
        btnMain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (lastResult != null) showResult(lastResult);
            }
        });
    }

    @Override
    protected void onDestroy() {
        timerHandler.removeCallbacks(tick);
        super.onDestroy();
    }

    // ------------------------------------------------------------------ back / quit

    @Override
    public void onBackPressed() {
        if (finished || questions == null || index == 0 && !answered) {
            super.onBackPressed();
            return;
        }
        new LanguageManager.Builder(this)
                .setTitle("Quit this quiz?")
                .setMessage(endAtMs > 0 || examMode
                        ? "Leaving now ends this attempt and it counts as one of your attempts."
                        : "Your answers so far will not count. You can start again anytime.")
                .setNegativeButton("Keep going", null)
                .setPositiveButton("Quit", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        QuizActivity.super.onBackPressed();
                    }
                })
                .show();
    }

    /** Slides the bar from where it is to the new value. */
    private void animateBar(int target) {
        android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofInt(bar, "progress", bar.getProgress(), target);
        a.setDuration(450);
        a.setInterpolator(new android.view.animation.DecelerateInterpolator());
        a.start();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
