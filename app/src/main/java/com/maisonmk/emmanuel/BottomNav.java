package com.maisonmk.emmanuel;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Modern floating dock. The active tab grows into a blue pill with icon + label;
 * the other tabs show only their icon. Unread chat messages show as a red badge.
 * Call attach() right after setContentView().
 */
public final class BottomNav {

    private static final String[] LABELS = {"Home", "Videos", "Library", "Chat", "Profile"};
    private static final Class<?>[] SCREENS = {
            DashboardActivity.class, VideosActivity.class, LibraryActivity.class,
            ChatListActivity.class, ProfileActivity.class};

    /** Extra bottom inset so lists clear the floating dock. */
    private static final int CONTENT_BOTTOM_PAD_DP = 100;

    private BottomNav() {
    }

    public static void attach(final Activity act, final int selected) {
        final ViewGroup content = (ViewGroup) act.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) return;
        final float d = act.getResources().getDisplayMetrics().density;

        View screen = content.getChildAt(0);
        content.removeViewAt(0);

        FrameLayout root = new FrameLayout(act);
        root.setTag("nav_root");

        screen.setPadding(screen.getPaddingLeft(), screen.getPaddingTop(),
                screen.getPaddingRight(),
                screen.getPaddingBottom() + (int) (CONTENT_BOTTOM_PAD_DP * d));
        root.addView(screen, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout bar = new LinearLayout(act);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundResource(R.drawable.bg_nav_dock);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = (int) (6 * d);
        bar.setPadding(pad, pad, pad, pad);
        bar.setElevation(16 * d);

        for (int i = 0; i < LABELS.length; i++) {
            final int index = i;
            boolean on = i == selected;
            int color = on ? 0xFFFFFFFF : act.getResources().getColor(R.color.nav_icon_idle);

            LinearLayout item = new LinearLayout(act);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding((int) (10 * d), (int) (12 * d), (int) (10 * d), (int) (12 * d));
            item.setBackgroundResource(on ? R.drawable.bg_nav_pill_active
                    : R.drawable.bg_nav_item_press);

            // Icon + badge holder
            FrameLayout iconBox = new FrameLayout(act);
            TabIconView icon = new TabIconView(act, i);
            icon.setColor(color);
            icon.setFilled(false);
            if (on) Anim.pop(icon, 120);
            iconBox.addView(icon, new FrameLayout.LayoutParams((int) (24 * d), (int) (24 * d),
                    Gravity.CENTER));

            TextView badge = new TextView(act);
            badge.setTag("nav_badge_" + i);
            badge.setTextColor(0xFFFFFFFF);
            badge.setTextSize(9f);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            badge.setGravity(Gravity.CENTER);
            badge.setBackgroundResource(R.drawable.bg_nav_badge);
            badge.setMinWidth((int) (17 * d));
            badge.setMinHeight((int) (17 * d));
            badge.setPadding((int) (3 * d), 0, (int) (3 * d), 0);
            badge.setVisibility(View.GONE);
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.RIGHT);
            blp.topMargin = (int) (-6 * d);
            blp.rightMargin = (int) (-8 * d);
            iconBox.addView(badge, blp);
            item.addView(iconBox, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            if (on) {
                TextView label = new TextView(act);
                label.setText(LABELS[i]);
                label.setTextSize(13f);
                label.setTextColor(0xFFFFFFFF);
                label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                label.setSingleLine(true);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                llp.leftMargin = (int) (8 * d);
                item.addView(label, llp);
            }

            item.setTag("nav_" + i);
            item.setContentDescription(LABELS[i]);
            item.setClickable(true);
            item.setFocusable(true);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    go(act, selected, index);
                }
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, on ? 2.5f : 1f);
            lp.leftMargin = (int) (2 * d);
            lp.rightMargin = (int) (2 * d);
            bar.addView(item, lp);
        }

        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        barLp.leftMargin = (int) (16 * d);
        barLp.rightMargin = (int) (16 * d);
        barLp.bottomMargin = (int) (16 * d);
        root.addView(bar, barLp);

        content.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Shows the number of unread chat messages as a badge on the Chat tab (0 clears it). */
    public static void setChatUnread(Activity act, int n) {
        View root = act.findViewById(android.R.id.content);
        if (root == null) return;
        View badge = root.findViewWithTag("nav_badge_3");
        if (badge instanceof TextView) {
            ((TextView) badge).setText(n > 9 ? "9+" : String.valueOf(n));
            badge.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        }
        View item = root.findViewWithTag("nav_3");
        if (item != null) {
            item.setContentDescription(n > 0 ? "Chat, " + n + " unread" : "Chat");
        }
    }

    private static void go(Activity act, int from, int to) {
        if (from == to) return;
        Context ctx = act;
        Intent i = new Intent(ctx, SCREENS[to]);
        if (to == 0) {
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            act.startActivity(i);
        } else {
            act.startActivity(i);
            if (from != 0) act.finish(); // tabs replace each other; Back returns to Home
        }
        act.overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
    }
}
