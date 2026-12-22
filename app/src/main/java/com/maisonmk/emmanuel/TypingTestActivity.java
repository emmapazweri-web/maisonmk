package com.maisonmk.emmanuel;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Timed typing practice: words per minute (5 correct characters = 1 word) and accuracy. */
public class TypingTestActivity extends MkActivity {

    private static final String[] ENGLISH = {
            "Dear Sir, thank you for your letter of the third of May. We are pleased to confirm that your order has been received and will be delivered within ten working days.",
            "A good secretary keeps the diary up to date, answers calls politely and records every message with the name, number and time of the caller.",
            "The minutes of the last meeting were read and approved. The chairperson asked each member to submit a short report before the end of the month.",
            "Please find attached the invoice for the services provided in March. Kindly arrange payment within thirty days and quote the reference number."};
    private static final String[] FRENCH = {
            "Madame, Monsieur, nous avons bien reçu votre lettre du trois mai. Nous avons le plaisir de confirmer que votre commande sera livrée dans un délai de dix jours.",
            "Une bonne secrétaire tient l'agenda à jour, répond au téléphone avec courtoisie et note chaque message avec le nom, le numéro et l'heure de l'appel.",
            "Le compte rendu de la dernière réunion a été lu et approuvé. Le président a demandé à chaque membre de remettre un bref rapport avant la fin du mois.",
            "Veuillez trouver ci-joint la facture des services fournis en mars. Merci de procéder au règlement dans les trente jours en rappelant la référence."};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView tvTime, tvScore, tvText;
    private ScrollView textBox;
    private EditText input;
    private boolean french;
    private int minutes = 1;
    private long endAt;
    private String target = "";
    private int round;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long left = endAt - SystemClock.elapsedRealtime();
            if (left <= 0) {
                finishTest();
                return;
            }
            showTime((left + 999) / 1000);
            showScore(minutes * 60000L - left);
            handler.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        french = "fr".equals(LanguageManager.getLanguage(this));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        page.setPadding(pad, pad, pad, pad);
        page.addView(label("Typing speed test", 22));

        LinearLayout choices = new LinearLayout(this);
        for (final int m : new int[]{1, 3, 5}) {
            choices.addView(button(m + " min", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    minutes = m;
                    reset();
                }
            }), new LinearLayout.LayoutParams(0, -2, 1f));
        }
        page.addView(choices);
        page.addView(button("English / Français", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                french = !french;
                reset();
            }
        }));

        tvTime = label("", 20);
        page.addView(tvTime);
        tvText = label("", 17);
        textBox = new ScrollView(this);
        textBox.addView(tvText);
        page.addView(textBox, new LinearLayout.LayoutParams(-1, 0, 1f));

        // No paste, no suggestions, no auto-correct: the score must be the student's own typing.
        input = new EditText(this) {
            @Override
            public boolean onTextContextMenuItem(int id) {
                return false;
            }
        };
        input.setLongClickable(false);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        input.setHint("Start typing to begin");
        input.setFilters(new InputFilter[]{new InputFilter() {
            @Override
            public CharSequence filter(CharSequence s, int start, int end, Spanned dest, int a, int b) {
                return end - start - (b - a) > 30 ? "" : null;
            }
        }});
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { onTyped(); }
        });
        page.addView(input);
        tvScore = label("", 16);
        page.addView(tvScore);
        page.addView(button("Restart", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                round++;
                reset();
            }
        }));
        page.setBackgroundResource(R.color.background);
        setContentView(page);
        reset();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    private void reset() {
        handler.removeCallbacks(tick);
        endAt = 0;
        String[] source = french ? FRENCH : ENGLISH;
        StringBuilder b = new StringBuilder();
        // Long enough for 5 minutes at 150 words per minute.
        for (int i = round; b.length() < 4000; i++) b.append(source[i % source.length]).append(' ');
        target = b.toString();
        input.setEnabled(true);
        input.setText("");
        textBox.scrollTo(0, 0);
        showTime(minutes * 60);
        int best = prefs().getInt(key(), 0);
        tvScore.setText(best > 0 ? "Best: " + best + " WPM" : "");
    }

    private void onTyped() {
        String typed = typed();
        if (endAt == 0 && typed.length() > 0) {
            endAt = SystemClock.elapsedRealtime() + minutes * 60000L;
            handler.post(tick);
        }
        SpannableString s = new SpannableString(target);
        int n = Math.min(typed.length(), target.length());
        for (int i = 0; i < n; i++) {
            s.setSpan(new BackgroundColorSpan(typed.charAt(i) == target.charAt(i) ? 0x3328A745 : 0x55E53935),
                    i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        tvText.setText(s);
        Layout layout = tvText.getLayout();
        if (layout != null && n > 0) {
            textBox.scrollTo(0, Math.max(0, layout.getLineTop(layout.getLineForOffset(n)) - dp(30)));
        }
    }

    private String typed() {
        return input.getText().toString().replace('\u2019', '\'');
    }

    private int correct() {
        String typed = typed();
        int c = 0;
        for (int i = 0; i < Math.min(typed.length(), target.length()); i++) {
            if (typed.charAt(i) == target.charAt(i)) c++;
        }
        return c;
    }

    private int accuracy() {
        int total = typed().length();
        return total == 0 ? 0 : correct() * 100 / total;
    }

    private void showScore(long elapsedMs) {
        if (elapsedMs < 2000) return;
        tvScore.setText(Math.round(correct() / 5.0 / (elapsedMs / 60000.0)) + " WPM  ·  " + accuracy() + "% accuracy");
    }

    private void finishTest() {
        handler.removeCallbacks(tick);
        input.setEnabled(false);
        showTime(0);
        int wpm = (int) Math.round(correct() / 5.0 / minutes);
        int accuracy = accuracy();
        String result = "Result: " + wpm + " WPM  ·  " + accuracy + "% accuracy";
        // A best score only counts with at least 90% accuracy.
        if (accuracy >= 90 && wpm > prefs().getInt(key(), 0)) {
            prefs().edit().putInt(key(), wpm).apply();
            result += "\nNew best score!";
        }
        tvScore.setText(result);
    }

    private void showTime(long seconds) {
        tvTime.setText(String.format(java.util.Locale.US, "%d:%02d", seconds / 60, seconds % 60));
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("typing", Context.MODE_PRIVATE);
    }

    private String key() {
        return "best_" + new Session(this).email() + "_" + minutes + (french ? "_fr" : "_en");
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView label(String text, int sp) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(getResources().getColor(R.color.text_dark));
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    private Button button(String text, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(action);
        return b;
    }
}
