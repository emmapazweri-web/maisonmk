package com.maisonmk.emmanuel;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;

/** "Maison AI": a study assistant. The question goes to our server, which asks the AI service. */
public class AiChatActivity extends AppCompatActivity {

    private static final int MAX_SENT = 12;      // messages sent to the server each time
    private static final int MAX_KEPT = 40;      // messages kept on the phone

    private static final String[] SUGGESTIONS = {
            "Write a professional email asking for a meeting",
            "Explain filing and records management simply",
            "Give me 5 tips to type faster and with fewer mistakes",
            "How should I greet visitors at reception?"
    };

    private Session session;
    private final Handler handler = new Handler();

    private ScrollView scroll;
    private LinearLayout msgList;
    private View emptyBox;
    private EditText etAsk;
    private ChatIconView btnAsk;
    private TextView tvStatus;
    private RobotView robotHeader;
    private RobotView robotBig;

    private final ArrayList<String[]> history = new ArrayList<String[]>();   // {role, content}
    private boolean waiting = false;
    private View typingRow;
    private TextView typingNow;           // the bubble being typed out
    private Runnable typeTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_ai_chat);

        scroll = (ScrollView) findViewById(R.id.scroll);
        msgList = (LinearLayout) findViewById(R.id.msgList);
        emptyBox = findViewById(R.id.emptyBox);
        etAsk = (EditText) findViewById(R.id.etAsk);
        btnAsk = (ChatIconView) findViewById(R.id.btnAsk);
        tvStatus = (TextView) findViewById(R.id.tvStatus);
        robotHeader = (RobotView) findViewById(R.id.robotHeader);
        robotBig = (RobotView) findViewById(R.id.robotBig);
        robotHeader.setShowBubble(false);
        btnAsk.setIcon(ChatIconView.SEND);

        String first = session.name();
        if (first == null) first = "";
        first = first.trim();
        int sp = first.indexOf(' ');
        if (sp > 0) first = first.substring(0, sp);
        ((TextView) findViewById(R.id.tvGreeting)).setText(
                first.length() > 0 ? "Hello " + first + "!" : "Hello!");

        buildChips();

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnNew).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                newChat();
            }
        });
        btnAsk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ask(etAsk.getText().toString());
            }
        });
        etAsk.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                btnAsk.setAlpha(s.toString().trim().length() > 0 && !waiting ? 1f : 0.45f);
            }
        });
        btnAsk.setAlpha(0.45f);

        restoreHistory();
        // the robot says hello
        Anim.cascadeChildren((ViewGroup) ((ViewGroup) emptyBox).getChildAt(0), 0);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    // ---------- empty state ----------

    private void buildChips() {
        LinearLayout box = (LinearLayout) findViewById(R.id.chipBox);
        for (int i = 0; i < SUGGESTIONS.length; i++) {
            final String q = SUGGESTIONS[i];
            TextView chip = new TextView(this);
            chip.setText(q);
            chip.setTextColor(0xFF173B8F);
            chip.setTextSize(14);
            chip.setBackgroundResource(R.drawable.bg_chip);
            chip.setPadding(dp(18), dp(12), dp(18), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ask(q);
                }
            });
            box.addView(chip);
        }
    }

    private void showEmpty(boolean empty) {
        emptyBox.setVisibility(empty ? View.VISIBLE : View.GONE);
        scroll.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // ---------- conversation ----------

    private void newChat() {
        if (waiting) return;
        stopTyping();
        history.clear();
        msgList.removeAllViews();
        saveHistory();
        showEmpty(true);
        Anim.cascadeChildren((ViewGroup) ((ViewGroup) emptyBox).getChildAt(0), 0);
    }

    private void ask(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.length() == 0 || waiting) return;
        etAsk.setText("");
        hideKeyboard();
        stopTyping();
        showEmpty(false);
        history.add(new String[]{"user", text});
        addUserBubble(text, true);
        saveHistory();
        requestReply();
    }

    private void requestReply() {
        waiting = true;
        btnAsk.setAlpha(0.45f);
        robotHeader.setThinking(true);
        tvStatus.setText("Thinking...");
        showTyping();

        JSONArray arr = new JSONArray();
        int from = Math.max(0, history.size() - MAX_SENT);
        try {
            for (int i = from; i < history.size(); i++) {
                JSONObject o = new JSONObject();
                o.put("role", history.get(i)[0]);
                o.put("content", history.get(i)[1]);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("messages", arr.toString());
        final String token = session.token();

        new Thread(new Runnable() {
            @Override
            public void run() {
                String reply = null;
                String error = null;
                boolean expired = false;
                try {
                    JSONObject r = ApiClient.post("ai_chat.php", token, fields, 60000);
                    reply = r.optString("reply", "").trim();
                    if (reply.length() == 0) error = "The assistant sent an empty answer. Please try again.";
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                    expired = e.code == 401;
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final String rep = reply;
                final String err = error;
                final boolean exp = expired;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        waiting = false;
                        robotHeader.setThinking(false);
                        tvStatus.setText("Online");
                        hideTyping();
                        if (exp) {
                            Toast.makeText(AiChatActivity.this,
                                    "Session expired. Please log in again.", Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }
                        if (err != null) {
                            addErrorBubble(err);
                            return;
                        }
                        history.add(new String[]{"assistant", rep});
                        saveHistory();
                        addBotBubble(rep, true);
                    }
                });
            }
        }).start();
    }

    // ---------- bubbles ----------

    private void appear(View v, boolean fromRight) {
        v.setAlpha(0f);
        v.setTranslationY(dp(18));
        v.setTranslationX(dp(fromRight ? 24 : -24));
        v.setScaleX(0.96f);
        v.setScaleY(0.96f);
        v.animate().alpha(1f).translationY(0f).translationX(0f).scaleX(1f).scaleY(1f)
                .setDuration(320).setInterpolator(new DecelerateInterpolator(1.6f)).start();
    }

    private void addUserBubble(final String text, boolean animate) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setTextColor(0xFFFFFFFF);
        tv.setLineSpacing(0, 1.12f);
        tv.setBackgroundResource(R.drawable.bg_bubble_me);
        tv.setPadding(dp(14), dp(10), dp(14), dp(10));
        tv.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.8f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.RIGHT;
        lp.bottomMargin = dp(10);
        lp.leftMargin = dp(40);
        tv.setLayoutParams(lp);
        tv.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                copy(text);
                Toast.makeText(AiChatActivity.this, "Copied", Toast.LENGTH_SHORT).show();
                return true;
            }
        });
        msgList.addView(tv);
        if (animate) {
            appear(tv, true);
            scrollDown();
        }
    }

    /** A bubble from the assistant: avatar, formatted selectable text, and a Copy button. */
    private void addBotBubble(final String text, boolean typeOut) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rl.bottomMargin = dp(12);
        row.setLayoutParams(rl);

        ImageView av = new ImageView(this);
        av.setImageResource(R.drawable.ic_robot);
        av.setBackgroundResource(R.drawable.bg_robot_avatar);
        av.setPadding(dp(3), dp(3), dp(3), dp(3));
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(34), dp(34));
        al.rightMargin = dp(8);
        al.topMargin = dp(2);
        row.addView(av, al);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tv = new TextView(this);
        final CharSequence full = MarkdownLite.format(text);
        tv.setTextSize(15);
        tv.setTextColor(0xFF111B33);
        tv.setLineSpacing(0, 1.18f);
        tv.setBackgroundResource(R.drawable.bg_ai_bubble);
        tv.setPadding(dp(14), dp(11), dp(14), dp(11));
        tv.setTextIsSelectable(true);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tl.rightMargin = dp(24);
        tv.setLayoutParams(tl);
        col.addView(tv);

        final TextView copyChip = new TextView(this);
        copyChip.setText("Copy");
        copyChip.setTextColor(0xFF315CC7);
        copyChip.setTextSize(12);
        copyChip.setTypeface(Typeface.DEFAULT_BOLD);
        copyChip.setBackgroundResource(R.drawable.bg_copy_chip);
        copyChip.setPadding(dp(12), dp(5), dp(12), dp(5));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cl.topMargin = dp(6);
        cl.leftMargin = dp(4);
        copyChip.setLayoutParams(cl);
        copyChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy(text);
                copyChip.setText("Copied ✓");
                copyChip.animate().scaleX(1.12f).scaleY(1.12f).setDuration(120)
                        .withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                copyChip.animate().scaleX(1f).scaleY(1f).setDuration(160)
                                        .setInterpolator(new OvershootInterpolator()).start();
                            }
                        }).start();
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        copyChip.setText("Copy");
                    }
                }, 1600);
            }
        });
        col.addView(copyChip);
        row.addView(col);
        msgList.addView(row);

        if (!typeOut) {
            tv.setText(full);
            return;
        }
        copyChip.setVisibility(View.INVISIBLE);
        appear(row, false);
        typeInto(tv, full, copyChip);
    }

    /** Reveals the answer a few letters at a time, like it is being typed. */
    private void typeInto(final TextView tv, final CharSequence full, final View copyChip) {
        stopTyping();
        typingNow = tv;
        final int total = full.length();
        final int[] shown = {0};
        typeTask = new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) return;
                int step = Math.max(2, total / 110);        // long answers are revealed faster
                shown[0] = Math.min(total, shown[0] + step);
                tv.setText(full.subSequence(0, shown[0]));
                scrollDownIfNear();
                if (shown[0] < total) {
                    handler.postDelayed(this, 18);
                } else {
                    typeTask = null;
                    typingNow = null;
                    copyChip.setVisibility(View.VISIBLE);
                    copyChip.setAlpha(0f);
                    copyChip.animate().alpha(1f).setDuration(250).start();
                    scrollDown();
                }
            }
        };
        tv.setText("");
        handler.post(typeTask);
    }

    private void stopTyping() {
        if (typeTask != null) handler.removeCallbacks(typeTask);
        typeTask = null;
        typingNow = null;
    }

    private void addErrorBubble(String msg) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_hint_banner);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        box.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(msg);
        t.setTextColor(0xFFC52B43);
        t.setTextSize(14);
        box.addView(t);

        final TextView retry = new TextView(this);
        retry.setText("Try again");
        retry.setTextColor(0xFFFFFFFF);
        retry.setTextSize(13);
        retry.setTypeface(Typeface.DEFAULT_BOLD);
        retry.setBackgroundResource(R.drawable.bg_button);
        retry.setPadding(dp(18), dp(8), dp(18), dp(8));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rl.topMargin = dp(10);
        retry.setLayoutParams(rl);
        final View boxRef = box;
        retry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (waiting) return;
                msgList.removeView(boxRef);
                requestReply();
            }
        });
        box.addView(retry);
        msgList.addView(box);
        appear(box, false);
        scrollDown();
    }

    private void showTyping() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rl.bottomMargin = dp(12);
        row.setLayoutParams(rl);

        ImageView av = new ImageView(this);
        av.setImageResource(R.drawable.ic_robot);
        av.setBackgroundResource(R.drawable.bg_robot_avatar);
        av.setPadding(dp(3), dp(3), dp(3), dp(3));
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(34), dp(34));
        al.rightMargin = dp(8);
        row.addView(av, al);

        TypingDotsView dots = new TypingDotsView(this);
        dots.setBackgroundResource(R.drawable.bg_ai_bubble);
        row.addView(dots, new LinearLayout.LayoutParams(dp(64), dp(40)));

        typingRow = row;
        msgList.addView(row);
        appear(row, false);
        scrollDown();
    }

    private void hideTyping() {
        if (typingRow != null) {
            msgList.removeView(typingRow);
            typingRow = null;
        }
    }

    // ---------- helpers ----------

    private void copy(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Maison AI", text));
    }

    private void scrollDown() {
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private void scrollDownIfNear() {
        int bottom = msgList.getHeight() - scroll.getHeight();
        if (scroll.getScrollY() >= bottom - dp(160)) scrollDown();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etAsk.getWindowToken(), 0);
    }

    // ---------- keeping the conversation on the phone ----------

    private SharedPreferences prefs() {
        return getSharedPreferences("maisonmk_ai", MODE_PRIVATE);
    }

    private String key() {
        return "history_" + session.email().toLowerCase();
    }

    private void saveHistory() {
        try {
            JSONArray arr = new JSONArray();
            int from = Math.max(0, history.size() - MAX_KEPT);
            for (int i = from; i < history.size(); i++) {
                JSONObject o = new JSONObject();
                o.put("r", history.get(i)[0]);
                o.put("c", history.get(i)[1]);
                arr.put(o);
            }
            prefs().edit().putString(key(), arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private void restoreHistory() {
        history.clear();
        try {
            JSONArray arr = new JSONArray(prefs().getString(key(), "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                history.add(new String[]{o.getString("r"), o.getString("c")});
            }
        } catch (Exception ignored) {
        }
        if (history.isEmpty()) {
            showEmpty(true);
            return;
        }
        showEmpty(false);
        for (int i = 0; i < history.size(); i++) {
            String[] m = history.get(i);
            if ("user".equals(m[0])) addUserBubble(m[1], false);
            else addBotBubble(m[1], false);
        }
        scrollDown();
    }
}
