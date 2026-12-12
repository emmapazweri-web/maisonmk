package com.maisonmk.emmanuel;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Privacy Policy and Terms of Service, two tabs on one screen.
 * It does not need a login, so it can be opened from the Register screen too.
 * Start it with EXTRA_PAGE = PAGE_PRIVACY or PAGE_TERMS to choose the first tab.
 */
public class LegalActivity extends AppCompatActivity {

    public static final String EXTRA_PAGE = "page";
    public static final String PAGE_PRIVACY = "privacy";
    public static final String PAGE_TERMS = "terms";

    private static final String STATE_PAGE = "page";

    private TextView tabPrivacy;
    private TextView tabTerms;
    private LinearLayout content;
    private ScrollView scroll;
    private String page = PAGE_PRIVACY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_legal);

        tabPrivacy = (TextView) findViewById(R.id.tabPrivacy);
        tabTerms = (TextView) findViewById(R.id.tabTerms);
        content = (LinearLayout) findViewById(R.id.legalContent);
        scroll = (ScrollView) findViewById(R.id.legalScroll);

        String start = getIntent().getStringExtra(EXTRA_PAGE);
        if (savedInstanceState != null) {
            start = savedInstanceState.getString(STATE_PAGE, start);
        }
        page = PAGE_TERMS.equals(start) ? PAGE_TERMS : PAGE_PRIVACY;

        ((TextView) findViewById(R.id.tvBack)).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        tabPrivacy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                show(PAGE_PRIVACY);
            }
        });
        tabTerms.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                show(PAGE_TERMS);
            }
        });

        show(page);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_PAGE, page);
    }

    private void show(String which) {
        page = which;
        boolean privacy = PAGE_PRIVACY.equals(which);
        styleTab(tabPrivacy, privacy);
        styleTab(tabTerms, !privacy);

        content.removeAllViews();
        addTitle(privacy ? "Privacy Policy" : "Terms of Service");
        addMuted("Last updated: " + LegalContent.LAST_UPDATED);

        String[] blocks = privacy ? LegalContent.PRIVACY : LegalContent.TERMS;
        for (int i = 0; i < blocks.length; i++) {
            String b = blocks[i];
            String text = b.substring(2);
            char kind = b.charAt(0);
            if (kind == 'H') {
                addHeading(text);
            } else if (kind == 'B') {
                addBullet(text);
            } else {
                addParagraph(text);
            }
        }
        scroll.scrollTo(0, 0);
    }

    private void styleTab(TextView tab, boolean active) {
        tab.setBackgroundResource(active ? R.drawable.bg_tab_active : R.drawable.bg_tab_idle);
        tab.setTextColor(getResources().getColor(active ? R.color.primary : R.color.text_muted));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView make(CharSequence text, int sp, int colorRes, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(getResources().getColor(colorRes));
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private void addTitle(String s) {
        TextView t = make(s, 24, R.color.text_dark, true);
        content.addView(t);
    }

    private void addMuted(String s) {
        TextView t = make(s, 13, R.color.text_muted, false);
        ((LinearLayout.LayoutParams) t.getLayoutParams()).topMargin = dp(4);
        content.addView(t);
    }

    private void addHeading(String s) {
        TextView t = make(s, 17, R.color.text_dark, true);
        ((LinearLayout.LayoutParams) t.getLayoutParams()).topMargin = dp(22);
        content.addView(t);
    }

    private void addParagraph(String s) {
        TextView t = make(s, 15, R.color.text_dark, false);
        t.setLineSpacing(dp(3), 1f);
        ((LinearLayout.LayoutParams) t.getLayoutParams()).topMargin = dp(8);
        content.addView(t);
    }

    private void addBullet(String s) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(6);
        row.setLayoutParams(rp);

        TextView dot = make("•", 15, R.color.primary, true);
        dot.setLayoutParams(new LinearLayout.LayoutParams(dp(18), ViewGroup.LayoutParams.WRAP_CONTENT));
        dot.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView t = make(s, 15, R.color.text_dark, false);
        t.setLineSpacing(dp(3), 1f);
        t.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        row.addView(dot);
        row.addView(t);
        content.addView(row);
    }
}
