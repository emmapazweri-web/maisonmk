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
 * Custom floating bottom navigation bar.
 * Call attach() right after setContentView(). It overlays a rounded floating pill
 * above the screen content so layout files do not need bottom padding changes.
 */
public final class BottomNav {

    private static final String[] LABELS = {"Home", "Videos", "Library", "Chat", "Profile"};
    private static final Class<?>[] SCREENS = {
            DashboardActivity.class, VideosActivity.class, LibraryActivity.class,
            ChatListActivity.class, ProfileActivity.class};

    /** Extra bottom inset applied to the original content so lists clear the floating bar. */
    private static final int CONTENT_BOTTOM_PAD_DP = 88;

    private BottomNav() {
    }

    public static void attach(final Activity act, final int selected) {
        final ViewGroup content = (ViewGroup) act.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) return;
        final float d = act.getResources().getDisplayMetrics().density;

        View screen = content.getChildAt(0);
        content.removeViewAt(0);

        // Root fills the window; content sits full-size; bar floats on top.
        FrameLayout root = new FrameLayout(act);
        root.setTag("nav_root");

        // Give original content bottom padding so the last items stay above the bar.
        int padBottom = (int) (CONTENT_BOTTOM_PAD_DP * d);
        screen.setPadding(
                screen.getPaddingLeft(),
                screen.getPaddingTop(),
                screen.getPaddingRight(),
                screen.getPaddingBottom() + padBottom);

        root.addView(screen, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // Floating bar container (margins create the float effect)
        LinearLayout bar = new LinearLayout(act);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundResource(R.drawable.bg_floating_nav);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int hPad = (int) (8 * d);
        int vPad = (int) (8 * d);
        bar.setPadding(hPad, vPad, hPad, vPad + (int) (2 * d));
        bar.setElevation(12 * d);
        bar.setClipToPadding(false);

        for (int i = 0; i < LABELS.length; i++) {
            final int index = i;
            boolean on = i == selected;

            int color = on
                    ? act.getResources().getColor(R.color.nav_icon_active)
                    : act.getResources().getColor(R.color.nav_icon_idle);

            LinearLayout item = new LinearLayout(act);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding((int) (4 * d), (int) (6 * d), (int) (4 * d), (int) (6 * d));
            if (on) {
                item.setBackgroundResource(R.drawable.bg_nav_item_active);
            } else {
                item.setBackgroundResource(R.drawable.bg_nav_item_press);
            }

            TabIconView icon = new TabIconView(act, i);
            icon.setColor(color);
            icon.setFilled(on);
            if (on) Anim.pop(icon, 120);
            item.addView(icon, new LinearLayout.LayoutParams((int) (22 * d), (int) (22 * d)));

            TextView label = new TextView(act);
            label.setText(LABELS[i]);
            label.setTextSize(10.5f);
            label.setTextColor(color);
            label.setGravity(Gravity.CENTER);
            if (on) {
                label.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            }
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            llp.topMargin = (int) (3 * d);
            item.addView(label, llp);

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
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = (int) (2 * d);
            lp.rightMargin = (int) (2 * d);
            bar.addView(item, lp);
        }

        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        int side = (int) (14 * d);
        int bottom = (int) (14 * d);
        barLp.leftMargin = side;
        barLp.rightMargin = side;
        barLp.bottomMargin = bottom;
        root.addView(bar, barLp);

        content.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Shows the number of unread chat messages on the Chat tab (0 clears it). */
    public static void setChatUnread(Activity act, int n) {
        View item = act.findViewById(android.R.id.content).findViewWithTag("nav_3");
        if (!(item instanceof LinearLayout)) return;
        View label = ((LinearLayout) item).getChildAt(1);
        if (!(label instanceof TextView)) return;
        ((TextView) label).setText(n > 0 ? "Chat (" + n + ")" : "Chat");
        if (n > 0) {
            ((TextView) label).setTextColor(act.getResources().getColor(R.color.accent));
        }
    }

    private static void go(Activity act, int from, int to) {
        if (from == to) return;
        Context ctx = act;
        Intent i = new Intent(ctx, SCREENS[to]);
        if (to == 0) {
            // Home is always the bottom of the stack.
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            act.startActivity(i);
        } else {
            act.startActivity(i);
            if (from != 0) act.finish(); // tabs replace each other; Back returns to Home
        }
        act.overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
    }
}
