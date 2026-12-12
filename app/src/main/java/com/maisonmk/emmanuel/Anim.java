package com.maisonmk.emmanuel;

import android.animation.LayoutTransition;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.AbsSeekBar;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;

/** Small, reusable animations used across the app. */
public final class Anim {

    private Anim() {
    }

    private static float dp(View v, float n) {
        return n * v.getResources().getDisplayMetrics().density;
    }

    // ------------------------------------------------------------ entrances

    /** Fades and slides the visible children of a screen in, one after the other. */
    public static void cascadeChildren(ViewGroup g, int from) {
        if (g == null) return;
        int n = 0;
        for (int i = from; i < g.getChildCount() && n < 10; i++) {
            View c = g.getChildAt(i);
            if (c.getVisibility() != View.VISIBLE) continue;
            c.setAlpha(0f);
            c.setTranslationY(dp(c, 22));
            c.animate().alpha(1f).translationY(0f)
                    .setStartDelay(n * 55L).setDuration(380)
                    .setInterpolator(new DecelerateInterpolator(1.8f)).start();
            n++;
        }
    }

    /** Finds the main column of a screen (skipping wrappers) and cascades it in. */
    public static void cascadeScreen(Activity a) {
        View root = a.findViewById(android.R.id.content);
        if (!(root instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) root;
        for (int guard = 0; guard < 6 && g.getChildCount() > 0; guard++) {
            View first = g.getChildAt(0);
            boolean wrapper = "nav_root".equals(g.getTag()) || g.getChildCount() == 1;
            if (wrapper && first instanceof ViewGroup) {
                g = (ViewGroup) first;
            } else {
                break;
            }
        }
        cascadeChildren(g, 0);
    }

    /** Items added to this container fade and rise in, one after the other. */
    public static void listTransition(ViewGroup g) {
        if (g == null) return;
        float d = g.getResources().getDisplayMetrics().density;
        LayoutTransition t = new LayoutTransition();
        ObjectAnimator in = ObjectAnimator.ofPropertyValuesHolder((Object) null,
                PropertyValuesHolder.ofFloat("alpha", 0f, 1f),
                PropertyValuesHolder.ofFloat("translationY", 26 * d, 0f));
        in.setInterpolator(new DecelerateInterpolator(1.8f));
        t.setAnimator(LayoutTransition.APPEARING, in);
        t.setDuration(LayoutTransition.APPEARING, 380);
        t.setStagger(LayoutTransition.APPEARING, 55);
        t.disableTransitionType(LayoutTransition.DISAPPEARING);
        t.disableTransitionType(LayoutTransition.CHANGE_APPEARING);
        t.disableTransitionType(LayoutTransition.CHANGE_DISAPPEARING);
        t.disableTransitionType(LayoutTransition.CHANGING);
        g.setLayoutTransition(t);
    }

    // ------------------------------------------------------------ feedback

    /** A quick sideways shake: "this input is wrong". */
    public static void shake(View v) {
        if (v == null) return;
        float d = dp(v, 1);
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "translationX",
                0, -12 * d, 12 * d, -9 * d, 9 * d, -4 * d, 4 * d, 0);
        a.setDuration(420);
        a.start();
    }

    /** Pops a view in from small, with a little overshoot. */
    public static void pop(View v, long delay) {
        if (v == null) return;
        v.setScaleX(0.55f);
        v.setScaleY(0.55f);
        v.animate().scaleX(1f).scaleY(1f).setStartDelay(delay).setDuration(420)
                .setInterpolator(new OvershootInterpolator(2.6f)).start();
    }

    /** Text that changes: fades and slides in. */
    public static void swap(View v) {
        if (v == null) return;
        v.setAlpha(0f);
        v.setTranslationY(dp(v, 8));
        v.animate().alpha(1f).translationY(0f).setStartDelay(0).setDuration(260)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    /** Spins a view half a turn (the settings gear). */
    public static void spin(final View v) {
        if (v == null) return;
        v.animate().rotation(180f).setDuration(420)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        v.setRotation(0f);
                    }
                }).start();
    }

    // ------------------------------------------------------------ numbers

    private static final WeakHashMap<TextView, Long> LAST = new WeakHashMap<TextView, Long>();
    private static final WeakHashMap<TextView, ValueAnimator> RUNNING =
            new WeakHashMap<TextView, ValueAnimator>();

    private static String fmt(long v, String suffix) {
        return String.format(Locale.US, "%,d", v) + suffix;
    }

    /** Counts a number up (or down) to its new value, e.g. 0 -> 150,000 BIF. */
    public static void countUp(final TextView tv, final long to, final String suffix) {
        Long prev = LAST.get(tv);
        final long from = prev == null ? 0 : prev;
        LAST.put(tv, to);
        ValueAnimator old = RUNNING.get(tv);
        if (old != null) old.cancel();
        if (from == to) {
            tv.setText(fmt(to, suffix));
            return;
        }
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(800);
        a.setInterpolator(new DecelerateInterpolator(2f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator va) {
                float f = (Float) va.getAnimatedValue();
                tv.setText(fmt(from + (long) ((to - from) * f), suffix));
            }
        });
        RUNNING.put(tv, a);
        a.start();
    }

    /** Fills a progress bar from 0 to its value. */
    public static void progress(ProgressBar bar, int value) {
        if (bar == null || value <= 0) return;
        bar.setProgress(0);
        ObjectAnimator a = ObjectAnimator.ofInt(bar, "progress", 0, value);
        a.setDuration(800);
        a.setStartDelay(250);
        a.setInterpolator(new DecelerateInterpolator(1.8f));
        a.start();
    }

    // ------------------------------------------------------------ press effect

    private static final Set<View> PRESSED_SET =
            Collections.newSetFromMap(new WeakHashMap<View, Boolean>());

    /** Gives every tappable button and card a small "squish" when pressed. */
    public static void attachPress(View root) {
        if (root == null) return;
        int area = root.getWidth() * root.getHeight();
        walk(root, area);
    }

    private static void walk(View v, int rootArea) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), rootArea);
        }
        if (PRESSED_SET.contains(v)) return;
        if (!v.hasOnClickListeners()) return;
        if (v instanceof EditText || v instanceof AbsSeekBar) return;
        if (rootArea > 0 && (long) v.getWidth() * v.getHeight() > rootArea * 0.45f) return;
        PRESSED_SET.add(v);
        v.setOnTouchListener(PRESS);
    }

    private static final View.OnTouchListener PRESS = new View.OnTouchListener() {
        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.96f).scaleY(0.96f).setStartDelay(0).setDuration(90)
                            .setInterpolator(new DecelerateInterpolator()).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(240)
                            .setInterpolator(new OvershootInterpolator(2.4f)).start();
                    break;
                default:
                    break;
            }
            return false;   // never swallow the touch: clicks keep working
        }
    };
}
