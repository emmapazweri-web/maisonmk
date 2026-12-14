package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import java.util.Map;

/** Admin only: create or edit a quiz (lesson quiz or final test), by hand or drafted by the AI. */
public class QuizEditorActivity extends MkActivity {

    public static final String EXTRA_COURSE_ID = "course_id";
    public static final String EXTRA_COURSE_TITLE = "course_title";
    public static final String EXTRA_QUIZ_ID = "quiz_id";      // 0 = a new quiz

    private static final int BLUE = 0xFF173B8F;
    private static final int GREEN = 0xFF16845B;
    private static final int LINE = 0xFFE2E7F1;

    private Session session;
    private int courseId;
    private String courseTitle;
    private int quizId;
    private boolean isFinal = false;

    private EditText etTitle;
    private EditText etPass;
    private EditText etTime;
    private EditText etTries;
    private EditText etWait;
    private EditText etDraw;
    private TextView tabLesson;
    private TextView tabFinal;
    private LinearLayout questionList;
    private TextView tvCount;
    private Button btnSave;
    private Button btnAi;
    private final List<QBlock> blocks = new ArrayList<QBlock>();

    /** The fields of one question on screen. */
    private class QBlock {
        LinearLayout root;
        TextView heading;
        EditText q;
        EditText ex;
        EditText[] opts = new EditText[4];
        TextView[] dots = new TextView[4];
        int correct = 0;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn() || !session.isAdmin()) {
            finish();
            return;
        }
        courseId = getIntent().getIntExtra(EXTRA_COURSE_ID, 0);
        courseTitle = getIntent().getStringExtra(EXTRA_COURSE_TITLE);
        if (courseTitle == null) courseTitle = "";
        quizId = getIntent().getIntExtra(EXTRA_QUIZ_ID, 0);
        build();
        if (quizId > 0) {
            loadExisting();
        } else {
            addBlock(null);
            selectKind(false);
        }
    }

    // ------------------------------------------------------------------ screen

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.background));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.bg_header_modern);
        header.setPadding(dp(16), dp(36), dp(16), dp(22));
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
        title.setText(quizId > 0 ? "Edit quiz" : "New quiz");
        title.setTextColor(Color.WHITE);
        title.setTextSize(18);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView ghost = new TextView(this);
        ghost.setText("\u2039 Back");
        ghost.setTextSize(16);
        ghost.setPadding(dp(6), dp(6), dp(6), dp(6));
        ghost.setVisibility(View.INVISIBLE);
        header.addView(ghost);
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(16), dp(16), dp(28));
        scroll.addView(body, new ViewGroup.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        // kind + title + pass mark
        LinearLayout card = card();
        card.addView(label("Type"));
        LinearLayout tabs = new LinearLayout(this);
        tabLesson = tab("Lesson quiz", false);
        tabFinal = tab("Final test", true);
        tabs.addView(tabLesson, new LinearLayout.LayoutParams(0, dp(44), 1f));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        flp.leftMargin = dp(10);
        tabs.addView(tabFinal, flp);
        card.addView(tabs);
        card.addView(label("Title"));
        etTitle = field("e.g. Lesson 1 quiz, or Final test", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        card.addView(etTitle, new LinearLayout.LayoutParams(-1, -2));
        card.addView(label("Pass mark (%)"));
        etPass = field("70", InputType.TYPE_CLASS_NUMBER);
        etPass.setText("70");
        card.addView(etPass, new LinearLayout.LayoutParams(-1, -2));
        card.addView(label("Timer in minutes (0 = no timer)"));
        etTime = field("0", InputType.TYPE_CLASS_NUMBER);
        etTime.setText("0");
        card.addView(etTime, new LinearLayout.LayoutParams(-1, -2));
        card.addView(label("Attempts allowed (0 = unlimited)"));
        etTries = field("0", InputType.TYPE_CLASS_NUMBER);
        etTries.setText("0");
        card.addView(etTries, new LinearLayout.LayoutParams(-1, -2));
        card.addView(label("Wait in minutes after the attempts are used"));
        etWait = field("60", InputType.TYPE_CLASS_NUMBER);
        etWait.setText("60");
        card.addView(etWait, new LinearLayout.LayoutParams(-1, -2));
        card.addView(label("Questions per attempt (0 = all). Write more questions than this to make a question bank: each student gets a random selection."));
        etDraw = field("0", InputType.TYPE_CLASS_NUMBER);
        etDraw.setText("0");
        card.addView(etDraw, new LinearLayout.LayoutParams(-1, -2));
        body.addView(card, new LinearLayout.LayoutParams(-1, -2));

        // AI helper
        btnAi = new Button(this);
        btnAi.setBackgroundResource(R.drawable.bg_button_outline);
        btnAi.setTextColor(BLUE);
        btnAi.setAllCaps(false);
        btnAi.setTextSize(14);
        btnAi.setText("\u2728 Draft questions with AI");
        btnAi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askAi();
            }
        });
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, dp(52));
        alp.topMargin = dp(14);
        body.addView(btnAi, alp);

        tvCount = new TextView(this);
        tvCount.setTextColor(getResources().getColor(R.color.text_muted));
        tvCount.setTextSize(13);
        tvCount.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvCount.setPadding(dp(4), dp(18), 0, dp(2));
        body.addView(tvCount);

        questionList = new LinearLayout(this);
        questionList.setOrientation(LinearLayout.VERTICAL);
        body.addView(questionList, new LinearLayout.LayoutParams(-1, -2));

        Button add = new Button(this);
        add.setBackgroundResource(R.drawable.bg_button_outline);
        add.setTextColor(BLUE);
        add.setAllCaps(false);
        add.setTextSize(14);
        add.setText("+ Add a question");
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                QBlock b = addBlock(null);
                b.q.requestFocus();
            }
        });
        LinearLayout.LayoutParams addp = new LinearLayout.LayoutParams(-1, dp(52));
        addp.topMargin = dp(14);
        body.addView(add, addp);

        btnSave = new Button(this);
        btnSave.setBackgroundResource(R.drawable.bg_button);
        btnSave.setTextColor(Color.WHITE);
        btnSave.setAllCaps(false);
        btnSave.setTextSize(15);
        btnSave.setText("Save quiz");
        btnSave.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(56));
        slp.topMargin = dp(20);
        body.addView(btnSave, slp);

        if (quizId > 0) {
            TextView del = new TextView(this);
            del.setText("Delete this quiz");
            del.setTextColor(getResources().getColor(R.color.accent));
            del.setTextSize(14);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, dp(18), 0, dp(6));
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete();
                }
            });
            body.addView(del, new LinearLayout.LayoutParams(-1, -2));
        }
        setContentView(root);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.bg_card);
        c.setPadding(dp(16), dp(14), dp(16), dp(16));
        return c;
    }

    private TextView label(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(13);
        v.setTextColor(getResources().getColor(R.color.text_muted));
        v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        v.setPadding(0, dp(12), 0, dp(6));
        return v;
    }

    private static int intOf(EditText e, int fallback) {
        try {
            return Integer.parseInt(e.getText().toString().trim());
        } catch (Exception ex) {
            return fallback;
        }
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setBackgroundResource(R.drawable.bg_input);
        e.setTextColor(getResources().getColor(R.color.text_dark));
        e.setHintTextColor(getResources().getColor(R.color.text_hint));
        e.setTextSize(15);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        return e;
    }

    private TextView tab(String text, final boolean forFinal) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(14);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectKind(forFinal);
            }
        });
        return t;
    }

    private void selectKind(boolean forFinal) {
        isFinal = forFinal;
        if (quizId == 0 && etTime != null) {      // sensible defaults for a NEW quiz
            etTime.setText(forFinal ? "20" : "0");
            etTries.setText(forFinal ? "3" : "0");
            etWait.setText("60");
        }
        styleTab(tabLesson, !forFinal);
        styleTab(tabFinal, forFinal);
        if (etPass.getText().toString().trim().length() == 0) etPass.setText("70");
    }

    private void styleTab(TextView t, boolean on) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(14));
        g.setColor(on ? BLUE : Color.WHITE);
        g.setStroke(dp(2), on ? BLUE : LINE);
        t.setBackgroundDrawable(g);
        t.setTextColor(on ? Color.WHITE : BLUE);
    }

    // ------------------------------------------------------------------ question blocks

    private QBlock addBlock(JSONObject data) {
        final QBlock b = new QBlock();
        b.root = card();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        b.heading = new TextView(this);
        b.heading.setTextSize(15);
        b.heading.setTextColor(getResources().getColor(R.color.text_dark));
        b.heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        top.addView(b.heading, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView remove = new TextView(this);
        remove.setText("Remove");
        remove.setTextSize(13);
        remove.setTextColor(getResources().getColor(R.color.accent));
        remove.setPadding(dp(10), dp(6), dp(2), dp(6));
        remove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                blocks.remove(b);
                questionList.removeView(b.root);
                renumber();
            }
        });
        top.addView(remove);
        b.root.addView(top);

        b.q = field("The question", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(-1, -2);
        qlp.topMargin = dp(8);
        b.root.addView(b.q, qlp);

        TextView hint = new TextView(this);
        hint.setText("Answers \u2014 tap the circle of the right one");
        hint.setTextSize(12);
        hint.setTextColor(getResources().getColor(R.color.text_muted));
        hint.setPadding(0, dp(12), 0, dp(2));
        b.root.addView(hint);

        for (int i = 0; i < 4; i++) {
            final int pos = i;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView dot = new TextView(this);
            dot.setGravity(Gravity.CENTER);
            dot.setTextSize(20);
            dot.setPadding(dp(4), 0, dp(10), 0);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    b.correct = pos;
                    paintDots(b);
                }
            });
            b.dots[i] = dot;
            row.addView(dot);
            b.opts[i] = field("Answer " + (char) ('A' + i) + (i >= 2 ? " (optional)" : ""),
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            row.addView(b.opts[i], new LinearLayout.LayoutParams(0, -2, 1f));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.topMargin = dp(8);
            b.root.addView(row, rlp);
        }

        b.ex = field("Why it is right (shown after the answer, optional)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.topMargin = dp(12);
        b.root.addView(b.ex, elp);

        if (data != null) {
            b.q.setText(data.optString("q"));
            JSONArray o = data.optJSONArray("options");
            for (int i = 0; o != null && i < o.length() && i < 4; i++) b.opts[i].setText(o.optString(i));
            b.correct = Math.max(0, Math.min(3, data.optInt("correct", 0)));
            b.ex.setText(data.optString("explanation", ""));
        }
        paintDots(b);
        blocks.add(b);
        questionList.addView(b.root, lp);
        renumber();
        return b;
    }

    private void paintDots(QBlock b) {
        for (int i = 0; i < 4; i++) {
            boolean on = i == b.correct;
            b.dots[i].setText(on ? "\u25CF" : "\u25CB");
            b.dots[i].setTextColor(on ? GREEN : 0xFF8792A8);
        }
    }

    private void renumber() {
        for (int i = 0; i < blocks.size(); i++) blocks.get(i).heading.setText("Question " + (i + 1));
        tvCount.setText(blocks.size() + (blocks.size() == 1 ? " QUESTION" : " QUESTIONS"));
    }

    // ------------------------------------------------------------------ load / save / delete

    private void loadExisting() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("quiz.php?action=get&quiz_id=" + quizId, token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            JSONObject q = r.optJSONObject("quiz");
                            if (q == null) return;
                            etTitle.setText(q.optString("title"));
                            etPass.setText(String.valueOf(q.optInt("pass_mark", 70)));
                            etTime.setText(String.valueOf(q.optInt("time_limit_min", 0)));
                            etTries.setText(String.valueOf(q.optInt("max_attempts", 0)));
                            etWait.setText(String.valueOf(q.optInt("cooldown_min", 60)));
                            etDraw.setText(String.valueOf(q.optInt("draw_count", 0)));
                            selectKind("final".equals(q.optString("kind")));
                            JSONArray qs = q.optJSONArray("questions");
                            for (int i = 0; qs != null && i < qs.length(); i++) addBlock(qs.optJSONObject(i));
                            if (blocks.isEmpty()) addBlock(null);
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(QuizEditorActivity.this, LanguageManager.tr(QuizEditorActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                            finish();
                        }
                    });
                }
            }
        }).start();
    }

    private void save() {
        final String title = etTitle.getText().toString().trim();
        if (title.length() == 0) {
            toast("Please give the quiz a title.");
            etTitle.requestFocus();
            return;
        }
        int pass = 70;
        try {
            pass = Integer.parseInt(etPass.getText().toString().trim());
        } catch (Exception ignored) {
        }
        if (pass < 10 || pass > 100) {
            toast("The pass mark must be between 10 and 100.");
            return;
        }
        JSONArray qs = new JSONArray();
        try {
            for (int n = 0; n < blocks.size(); n++) {
                QBlock b = blocks.get(n);
                String q = b.q.getText().toString().trim();
                boolean anyOption = false;
                for (int i = 0; i < 4; i++) if (b.opts[i].getText().toString().trim().length() > 0) anyOption = true;
                if (q.length() == 0 && !anyOption) continue;          // an empty block is ignored
                if (q.length() == 0) {
                    toast("Question " + (n + 1) + " has no text.");
                    b.q.requestFocus();
                    return;
                }
                JSONArray opts = new JSONArray();
                int mapped = -1;
                for (int i = 0; i < 4; i++) {
                    String o = b.opts[i].getText().toString().trim();
                    if (o.length() == 0) continue;
                    if (i == b.correct) mapped = opts.length();
                    opts.put(o);
                }
                if (opts.length() < 2) {
                    toast("Question " + (n + 1) + " needs at least two answers.");
                    return;
                }
                if (mapped < 0) {
                    toast("Question " + (n + 1) + ": the right answer is empty. Tap the circle of a filled answer.");
                    return;
                }
                JSONObject o = new JSONObject();
                o.put("q", q);
                o.put("options", opts);
                o.put("correct", mapped);
                o.put("explanation", b.ex.getText().toString().trim());
                qs.put(o);
            }
            if (qs.length() == 0) {
                toast("Add at least one question.");
                return;
            }
            JSONObject quiz = new JSONObject();
            quiz.put("id", quizId);
            quiz.put("course_id", courseId);
            quiz.put("title", title);
            quiz.put("kind", isFinal ? "final" : "lesson");
            quiz.put("pass_mark", pass);
            quiz.put("time_limit_min", intOf(etTime, 0));
            quiz.put("max_attempts", intOf(etTries, 0));
            quiz.put("cooldown_min", intOf(etWait, 60));
            quiz.put("draw_count", intOf(etDraw, 0));
            quiz.put("questions", qs);
            send(quiz.toString());
        } catch (Exception e) {
            toast("Could not read the form.");
        }
    }

    private void send(final String quizJson) {
        btnSave.setEnabled(false);
        btnSave.setText("Saving\u2026");
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("quiz", quizJson);
                    ApiClient.post("quiz.php?action=save", token, f);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(QuizEditorActivity.this, LanguageManager.tr(QuizEditorActivity.this, "Quiz saved \u2713"), Toast.LENGTH_SHORT).show();
                            setResult(RESULT_OK);
                            finish();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            btnSave.setEnabled(true);
                            btnSave.setText("Save quiz");
                            toast(e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private void confirmDelete() {
        new LanguageManager.Builder(this)
                .setTitle("Delete this quiz?")
                .setMessage("The questions and every student's results for this quiz will be removed.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        final String token = session.token();
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    Map<String, String> f = new HashMap<String, String>();
                                    f.put("quiz_id", String.valueOf(quizId));
                                    ApiClient.post("quiz.php?action=delete", token, f);
                                    runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() {
                                            setResult(RESULT_OK);
                                            finish();
                                        }
                                    });
                                } catch (final ApiClient.ApiException e) {
                                    runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() {
                                            toast(e.getMessage());
                                        }
                                    });
                                }
                            }
                        }).start();
                    }
                })
                .show();
    }

    // ------------------------------------------------------------------ AI draft

    private void askAi() {
        final EditText focus = field("What should the questions cover? (optional)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        final int[] values = {3, 5, 8, 10};
        final android.widget.RadioGroup group = new android.widget.RadioGroup(this);
        for (int i = 0; i < values.length; i++) {
            android.widget.RadioButton rb = new android.widget.RadioButton(this);
            rb.setId(1000 + i);
            rb.setText(values[i] + " questions");
            rb.setTextSize(15);
            group.addView(rb);
        }
        group.check(1001);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), 0);
        box.addView(focus, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, -2);
        glp.topMargin = dp(12);
        box.addView(group, glp);
        new LanguageManager.Builder(this)
                .setTitle("Draft with AI")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Write them", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        int idx = group.getCheckedRadioButtonId() - 1000;
                        if (idx < 0 || idx >= values.length) idx = 1;
                        draft(focus.getText().toString().trim(), values[idx]);
                    }
                })
                .show();
    }

    private void draft(String topic, int count) {
        String t = etTitle.getText().toString().trim();
        btnAi.setEnabled(false);
        btnAi.setText("\u2728 Writing questions\u2026");
        final String token = session.token();
        final Map<String, String> f = new HashMap<String, String>();
        f.put("course_title", courseTitle);
        f.put("topic", (t.length() > 0 ? t + ". " : "") + topic);
        f.put("count", String.valueOf(count));
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.post("quiz.php?action=generate", token, f, 70000);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            btnAi.setEnabled(true);
                            btnAi.setText("\u2728 Draft questions with AI");
                            JSONArray qs = r.optJSONArray("questions");
                            // A fresh, untouched first block is replaced by the draft.
                            if (blocks.size() == 1 && blocks.get(0).q.getText().toString().trim().length() == 0) {
                                questionList.removeView(blocks.get(0).root);
                                blocks.clear();
                            }
                            for (int i = 0; qs != null && i < qs.length(); i++) addBlock(qs.optJSONObject(i));
                            toast("Draft ready \u2014 please read every question and fix anything wrong before saving.");
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            btnAi.setEnabled(true);
                            btnAi.setText("\u2728 Draft questions with AI");
                            toast(e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private void toast(String m) {
        Toast.makeText(this, LanguageManager.tr(this, m) , Toast.LENGTH_LONG).show();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
