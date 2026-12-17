package com.maisonmk.emmanuel;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;


import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/** The notification centre: grouped by day, coloured by type, tap to jump to the right screen. */
public class NotificationsActivity extends MkActivity {

    private Session session;
    private LinearLayout list;
    private TextView tvSubtitle;
    private TextView tvMarkAll;
    private final List<JSONObject> items = new ArrayList<JSONObject>();
    private String filter = "all";
    private boolean loading = true;
    private boolean failed = false;
    private final HashMap<String, TextView> chips = new HashMap<String, TextView>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.background));

        // ---- header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.bg_header_modern);
        header.setPadding(dp(16), dp(34), dp(16), dp(22));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("\u2039 Back");
        back.setTextColor(Color.WHITE);
        back.setTextSize(16);
        back.setPadding(dp(6), dp(6), dp(6), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        top.addView(back, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView refresh = new TextView(this);
        refresh.setText("\u21BB");
        refresh.setTextColor(Color.WHITE);
        refresh.setTextSize(22);
        refresh.setPadding(dp(10), dp(2), dp(10), dp(2));
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load();
            }
        });
        top.addView(refresh);
        tvMarkAll = new TextView(this);
        tvMarkAll.setText("Mark all read");
        tvMarkAll.setTextColor(Color.WHITE);
        tvMarkAll.setTextSize(13);
        tvMarkAll.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(20));
        pill.setColor(0x33FFFFFF);
        tvMarkAll.setBackgroundDrawable(pill);
        tvMarkAll.setPadding(dp(14), dp(7), dp(14), dp(7));
        tvMarkAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                markAllRead();
            }
        });
        top.addView(tvMarkAll);
        header.addView(top);

        TextView title = new TextView(this);
        title.setText("Notifications");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setPadding(dp(6), dp(14), 0, 0);
        header.addView(title);
        tvSubtitle = new TextView(this);
        tvSubtitle.setTextColor(0xCCFFFFFF);
        tvSubtitle.setTextSize(14);
        tvSubtitle.setPadding(dp(6), dp(2), 0, 0);
        header.addView(tvSubtitle);
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- filter chips
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(dp(16), dp(14), dp(8), dp(4));
        String[][] defs = {{"all", "All"}, {"unread", "Unread"}, {"learning", "Learning"},
                {"chat", "Chat"}, {"pro", "PRO & payments"}};
        for (int i = 0; i < defs.length; i++) {
            TextView c = chip(defs[i][1], defs[i][0]);
            chips.put(defs[i][0], c);
            chipRow.addView(c);
        }
        hs.addView(chipRow);
        root.addView(hs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- list
        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), dp(6), dp(16), dp(28));
        scroll.addView(list, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list != null) load();
    }

    // ------------------------------------------------------------------ data

    private void load() {
        loading = items.isEmpty();
        failed = false;
        if (loading) render();
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                JSONObject r = null;
                try {
                    r = ApiClient.get("notifications.php", token);
                } catch (Exception ignored) {
                }
                final JSONObject res = r;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        loading = false;
                        JSONArray arr = res == null ? null : res.optJSONArray("notifications");
                        if (arr == null) {
                            failed = items.isEmpty();
                        } else {
                            items.clear();
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject o = arr.optJSONObject(i);
                                if (o != null) items.add(o);
                            }
                        }
                        render();
                    }
                });
            }
        }).start();
    }

    private void markRead(final String ids) {
        if (ids.length() == 0) return;
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HashMap<String, String> f = new HashMap<String, String>();
                    f.put("ids", ids);
                    ApiClient.post("notifications.php", token, f);
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private void markAllRead() {
        StringBuilder sb = new StringBuilder();
        for (JSONObject o : items) {
            if (!o.optBoolean("is_read", false)) {
                if (sb.length() > 0) sb.append(',');
                sb.append(o.optInt("id"));
                try {
                    o.put("is_read", true);
                } catch (Exception ignored) {
                }
            }
        }
        markRead(sb.toString());
        render();
    }

    private int unreadCount() {
        int n = 0;
        for (JSONObject o : items) if (!o.optBoolean("is_read", false)) n++;
        return n;
    }

    // ------------------------------------------------------------------ view

    private TextView chip(String text, final String value) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13.5f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(8), dp(16), dp(8));
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                filter = value;
                render();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private boolean matches(JSONObject o) {
        String type = o.optString("type", "");
        if ("all".equals(filter)) return true;
        if ("unread".equals(filter)) return !o.optBoolean("is_read", false);
        if ("chat".equals(filter)) return "chat".equals(type);
        if ("pro".equals(filter)) return "premium".equals(type);
        return "video".equals(type) || "course".equals(type) || "certificate".equals(type) || "live".equals(type);
    }

    private void render() {
        for (String k : chips.keySet()) {
            boolean on = k.equals(filter);
            TextView c = chips.get(k);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(20));
            g.setColor(on ? 0xFF173B8F : 0xFFE9EDF7);
            c.setBackgroundDrawable(g);
            c.setTextColor(on ? Color.WHITE : 0xFF4A5470);
        }
        int unread = unreadCount();
        tvSubtitle.setText(loading ? "Loading..." : (unread > 0
                ? "You have " + unread + " new " + (unread == 1 ? "notification" : "notifications")
                : "You are all caught up"));
        tvMarkAll.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);

        list.removeAllViews();
        if (loading) {
            for (int i = 0; i < 5; i++) list.addView(skeleton(i));
            return;
        }
        if (failed) {
            list.addView(emptyState("\uD83D\uDCF6", "Can't reach the server",
                    "Check your connection, then tap \u21BB at the top to try again."));
            return;
        }

        int shown = 0;
        String lastGroup = "";
        for (JSONObject o : items) {
            if (!matches(o)) continue;
            String group = groupOf(o.optLong("ts") * 1000L);
            if (!group.equals(lastGroup)) {
                lastGroup = group;
                list.addView(groupLabel(group));
            }
            View card = buildCard(o);
            list.addView(card);
            card.setAlpha(0f);
            card.setTranslationY(dp(22));
            card.animate().alpha(1f).translationY(0f).setDuration(320)
                    .setStartDelay(Math.min(shown, 8) * 50L).start();
            shown++;
        }
        if (shown == 0) {
            if ("all".equals(filter)) {
                list.addView(emptyState("\uD83D\uDD14", "No notifications yet",
                        "New lessons, messages, certificates and payment updates will appear here."));
            } else {
                list.addView(emptyState("\u2728", "Nothing here",
                        "No notifications match this filter. Try another one."));
            }
        } else {
            list.addView(settingsLink());
        }
    }

    private String groupOf(long ms) {
        Calendar now = Calendar.getInstance();
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(ms);
        if (sameDay(now, t)) return "Today";
        now.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(now, t)) return "Yesterday";
        return "Earlier";
    }

    private boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private String ago(long ms) {
        long diff = System.currentTimeMillis() - ms;
        long min = diff / 60000L;
        if (min < 1) return "Just now";
        if (min < 60) return min + " min ago";
        long h = min / 60;
        if (h < 24) return h + " h ago";
        long days = h / 24;
        if (days == 1) return "Yesterday";
        if (days < 7) return days + " days ago";
        return new SimpleDateFormat("d MMM", Locale.getDefault()).format(new Date(ms));
    }

    private TextView groupLabel(String text) {
        TextView t = new TextView(this);
        t.setText(text.toUpperCase(Locale.US));
        t.setTextSize(12);
        t.setLetterSpacing(0.08f);
        t.setTextColor(getResources().getColor(R.color.text_muted));
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(dp(4), dp(16), 0, dp(8));
        return t;
    }

    private View buildCard(final JSONObject o) {
        final int id = o.optInt("id");
        final String type = o.optString("type", "");
        final boolean unread = !o.optBoolean("is_read", false);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(22));
        bg.setColor(unread ? 0xFFF1F5FF : 0xFFFFFFFF);
        if (unread) bg.setStroke(dp(1), 0xFFD6E0FF);
        card.setBackgroundDrawable(bg);
        card.setElevation(unread ? dp(3) : dp(1));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        String symbol;
        int[] colors;
        if ("chat".equals(type)) {
            symbol = "\uD83D\uDCAC";
            colors = new int[]{0xFF173B8F, 0xFF4D74E0};
        } else if ("video".equals(type)) {
            symbol = "\u25B6";
            colors = new int[]{0xFF7C3AED, 0xFFA78BFA};
        } else if ("course".equals(type)) {
            symbol = "\uD83D\uDCDA";
            colors = new int[]{0xFF0F766E, 0xFF34B8A8};
        } else if ("live".equals(type)) {
            symbol = "\uD83C\uDFA5";
            colors = new int[]{0xFFC52B43, 0xFFF0707F};
        } else if ("quiz".equals(type)) {
            symbol = "\uD83E\uDDE0";
            colors = new int[]{0xFF173B8F, 0xFF4D74E0};
        } else if ("certificate".equals(type)) {
            symbol = "\uD83C\uDF93";
            colors = new int[]{0xFF16845B, 0xFF34C38F};
        } else if ("premium".equals(type)) {
            symbol = "\u2B50";
            colors = new int[]{0xFFB45309, 0xFFF5A524};
        } else {
            symbol = "\uD83D\uDD14";
            colors = new int[]{0xFF475569, 0xFF94A3B8};
        }
        TextView icon = new TextView(this);
        icon.setText(symbol);
        icon.setGravity(Gravity.CENTER);
        icon.setTextSize(20);
        icon.setTextColor(Color.WHITE);
        GradientDrawable chip = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        chip.setCornerRadius(dp(16));
        icon.setBackgroundDrawable(chip);
        card.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(12);
        card.addView(col, colLp);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(o.optString("title", "Maison MK"));
        tvTitle.setTextSize(15.5f);
        tvTitle.setMaxLines(2);
        tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tvTitle.setTextColor(getResources().getColor(R.color.text_dark));
        tvTitle.setTypeface(Typeface.create(unread ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        col.addView(tvTitle);

        String body = o.optString("body", "");
        if (body.contains(ChatUtil.IMG_PREFIX)) body = "Sent you a photo";
        if (body.length() > 0) {
            TextView tvBody = new TextView(this);
            tvBody.setText(body);
            tvBody.setTextSize(13.5f);
            tvBody.setMaxLines(3);
            tvBody.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tvBody.setTextColor(getResources().getColor(R.color.text_muted));
            tvBody.setPadding(0, dp(2), 0, 0);
            col.addView(tvBody);
        }

        TextView tvTime = new TextView(this);
        tvTime.setText(ago(o.optLong("ts") * 1000L));
        tvTime.setTextSize(12);
        tvTime.setTextColor(unread ? 0xFF173B8F : 0xFF8A93A8);
        tvTime.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTime.setPadding(0, dp(6), 0, 0);
        col.addView(tvTime);

        if (unread) {
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(0xFFE5334B);
            dot.setBackgroundDrawable(g);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(10), dp(10));
            dlp.leftMargin = dp(8);
            card.addView(dot, dlp);
        }

        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!o.optBoolean("is_read", false)) {
                    try {
                        o.put("is_read", true);
                    } catch (Exception ignored) {
                    }
                    markRead(String.valueOf(id));
                }
                open(type);
            }
        });
        return card;
    }

    private void open(String type) {
        Class<?> target;
        if ("chat".equals(type)) target = ChatListActivity.class;
        else if ("live".equals(type)) target = LiveClassesActivity.class;
        else if ("video".equals(type)) target = VideosActivity.class;
        else if ("certificate".equals(type)) target = CertificatesActivity.class;
        else if ("premium".equals(type)) target = PaymentHistoryActivity.class;
        else target = DashboardActivity.class;
        Intent i = new Intent(this, target);
        if (target == DashboardActivity.class) {
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        startActivity(i);
    }

    private View skeleton(int index) {
        View v = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(22));
        g.setColor(0xFFE9EDF7);
        v.setBackgroundDrawable(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(78));
        lp.topMargin = dp(10);
        v.setLayoutParams(lp);
        v.setAlpha(0.5f);
        v.animate().alpha(1f).setDuration(700).setStartDelay(index * 90L).start();
        return v;
    }

    private View emptyState(String emoji, String title, String text) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(28), dp(56), dp(28), 0);

        TextView e = new TextView(this);
        e.setText(emoji);
        e.setGravity(Gravity.CENTER);
        e.setTextSize(44);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFE3EAFB, 0xFFF5F8FF});
        g.setShape(GradientDrawable.OVAL);
        e.setBackgroundDrawable(g);
        box.addView(e, new LinearLayout.LayoutParams(dp(112), dp(112)));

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
        s.setLineSpacing(dp(3), 1f);
        s.setTextColor(getResources().getColor(R.color.text_muted));
        box.addView(s);

        box.setAlpha(0f);
        box.animate().alpha(1f).setDuration(400).start();
        return box;
    }

    private View settingsLink() {
        TextView t = new TextView(this);
        t.setText("\u2699  Notification and reminder settings");
        t.setTextSize(14);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(getResources().getColor(R.color.primary));
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(0, dp(18), 0, dp(6));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(NotificationsActivity.this, SettingsActivity.class));
            }
        });
        return t;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
