package com.maisonmk.emmanuel;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;

/**
 * Global search: courses, video lessons, library books, and people.
 */
public class SearchActivity extends MkActivity {

    private Session session;
    private EditText etQuery;
    private TextView tvStatus;
    private LinearLayout results;
    private final Handler handler = new Handler();
    private Runnable pending;
    private int requestGen = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_search);
        etQuery = (EditText) findViewById(R.id.etQuery);
        tvStatus = (TextView) findViewById(R.id.tvStatus);
        results = (LinearLayout) findViewById(R.id.results);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        etQuery.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    runSearch(etQuery.getText().toString().trim(), true);
                    return true;
                }
                return false;
            }
        });

        etQuery.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override
            public void afterTextChanged(Editable s) {
                final String q = s.toString().trim();
                if (pending != null) handler.removeCallbacks(pending);
                pending = new Runnable() {
                    @Override
                    public void run() {
                        runSearch(q, false);
                    }
                };
                handler.postDelayed(pending, 350);
            }
        });

        String prefill = getIntent().getStringExtra("q");
        if (prefill != null && prefill.length() > 0) {
            etQuery.setText(prefill);
            etQuery.setSelection(prefill.length());
        } else {
            etQuery.requestFocus();
        }
    }

    private void runSearch(final String q, final boolean fromIme) {
        if (q.length() < 1) {
            results.removeAllViews();
            tvStatus.setText("Type at least 1 character to search.");
            tvStatus.setVisibility(View.VISIBLE);
            return;
        }
        tvStatus.setVisibility(View.GONE);
        results.removeAllViews();
        results.addView(new SkeletonView(this, SkeletonView.LIST).withInset(0));
        final int gen = ++requestGen;
        final String token = session.token();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String ep = "search.php?q=" + URLEncoder.encode(q, "UTF-8");
                    final JSONObject r = ApiClient.get(ep, token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (gen != requestGen) return;
                            if (!r.optBoolean("ok", false)) {
                                results.removeAllViews();
 tvStatus.setVisibility(View.VISIBLE);
 tvStatus.setText(r.optString("message", "Search failed."));
                                return;
                            }
                            render(r);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (gen != requestGen) return;
                            results.removeAllViews();
 tvStatus.setVisibility(View.VISIBLE);
 tvStatus.setText("Could not search. Check your connection.");
                            if (fromIme) {
                                Toast.makeText(SearchActivity.this, LanguageManager.tr(SearchActivity.this, "Search failed"), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void render(JSONObject r) {
        results.removeAllViews();
        int total = 0;
        total += addSection("Courses", r.optJSONArray("courses"), "course");
        total += addSection("Videos", r.optJSONArray("videos"), "video");
        total += addSection("Books", r.optJSONArray("books"), "book");
        total += addSection("People", r.optJSONArray("people"), "person");

        if (total == 0) {
            tvStatus.setText("No results for \"" + r.optString("q", "") + "\".");
            tvStatus.setVisibility(View.VISIBLE);
        } else {
            tvStatus.setVisibility(View.GONE);
        }
    }

    private int addSection(String title, JSONArray arr, final String kind) {
        if (arr == null || arr.length() == 0) return 0;

        TextView head = new TextView(this);
        head.setText(title);
        head.setTextColor(getResources().getColor(R.color.text_dark));
        head.setTextSize(16);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = dp(14);
        hp.bottomMargin = dp(6);
        hp.leftMargin = dp(4);
        results.addView(head, hp);

        for (int i = 0; i < arr.length(); i++) {
            final JSONObject item = arr.optJSONObject(i);
            if (item == null) continue;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openItem(kind, item);
                }
            });

            TextView t1 = new TextView(this);
            t1.setTextColor(getResources().getColor(R.color.text_dark));
            t1.setTextSize(15);
            t1.setTypeface(Typeface.DEFAULT_BOLD);

            TextView t2 = new TextView(this);
            t2.setTextColor(getResources().getColor(R.color.text_muted));
            t2.setTextSize(13);

            if ("course".equals(kind)) {
                t1.setText(item.optString("title", "Course"));
                t2.setText(trim(item.optString("description", ""), 100));
            } else if ("video".equals(kind)) {
                t1.setText(item.optString("title", "Video"));
                t2.setText(trim(item.optString("caption", ""), 100));
            } else if ("book".equals(kind)) {
                t1.setText(item.optString("title", "Book"));
                String author = item.optString("author", "");
                t2.setText(author.length() > 0 ? author : trim(item.optString("description", ""), 100));
            } else {
                String un = item.optString("username", "");
                String name = item.optString("name", "User");
                t1.setText(un.length() > 0 ? ("@" + un) : name);
                t2.setText(un.length() > 0 ? name : "Open chat");
            }

            row.addView(t1);
            if (t2.getText().length() > 0) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(2);
                row.addView(t2, lp);
            }

            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rp.bottomMargin = dp(8);
            results.addView(row, rp);
        }
        return arr.length();
    }

    private void openItem(String kind, JSONObject item) {
        try {
            if ("course".equals(kind)) {
                Intent i = new Intent(this, CourseActivity.class);
                i.putExtra(CourseActivity.EXTRA_COURSE, item.toString());
                startActivity(i);
            } else if ("video".equals(kind)) {
                Intent i = new Intent(this, PlayerActivity.class);
                i.putExtra(PlayerActivity.EXTRA_URL, item.optString("url", ""));
                i.putExtra(PlayerActivity.EXTRA_TITLE, item.optString("title", ""));
                i.putExtra(PlayerActivity.EXTRA_CAPTION, item.optString("caption", ""));
                i.putExtra(PlayerActivity.EXTRA_VIDEO_ID, item.optInt("id", 0));
                i.putExtra(PlayerActivity.EXTRA_SIZE, item.optLong("size", 0));
                startActivity(i);
            } else if ("book".equals(kind)) {
                startActivity(new Intent(this, LibraryActivity.class));
            } else if ("person".equals(kind)) {
                Intent i = new Intent(this, ChatActivity.class);
                i.putExtra(ChatActivity.EXTRA_PEER_ID, item.optInt("id", 0));
                i.putExtra(ChatActivity.EXTRA_NAME, item.optString("name", ""));
                i.putExtra(ChatActivity.EXTRA_USERNAME, item.optString("username", ""));
                i.putExtra(ChatActivity.EXTRA_PHOTO, item.optString("photo_url", ""));
                startActivity(i);
            }
        } catch (Exception e) {
            Toast.makeText(this, LanguageManager.tr(this, "Could not open item"), Toast.LENGTH_SHORT).show();
        }
    }

    private static String trim(String s, int max) {
        if (s == null) return "";
        s = s.replace('\n', ' ').trim();
        if (s.length() <= max) return s;
        return s.substring(0, max - 1) + "…";
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
