package com.maisonmk.emmanuel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** The quiz result: a ring that fills up to the student's score, with the pass mark marked on it. */
public class ScoreRingView extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();

    private int percent = 0;       // the real score
    private float shown = 0f;      // what is drawn right now (animated)
    private int passMark = 70;
    private String caption = "";

    public ScoreRingView(Context c) { super(c); init(); }
    public ScoreRingView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        float d = getResources().getDisplayMetrics().density;
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(14 * d);
        track.setColor(0xFFE2E7F1);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(14 * d);
        arc.setStrokeCap(Paint.Cap.ROUND);
        tick.setStyle(Paint.Style.STROKE);
        tick.setStrokeWidth(3 * d);
        tick.setColor(0xFF111B33);
        big.setTextAlign(Paint.Align.CENTER);
        big.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        big.setColor(0xFF111B33);
        big.setTextSize(44 * d);
        small.setTextAlign(Paint.Align.CENTER);
        small.setColor(0xFF59657D);
        small.setTextSize(13 * d);
    }

    /** Fills the ring up to "percent". Green when passed, red-ish when not. */
    public void show(int percent, int passMark, String caption) {
        this.percent = Math.max(0, Math.min(100, percent));
        this.passMark = passMark;
        this.caption = caption == null ? "" : caption;
        arc.setColor(percent >= passMark ? 0xFF16845B : 0xFFC52B43);
        ValueAnimator a = ValueAnimator.ofFloat(0f, this.percent);
        a.setDuration(1100);
        a.setInterpolator(new DecelerateInterpolator(1.6f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator va) {
                shown = (Float) va.getAnimatedValue();
                invalidate();
            }
        });
        a.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        float size = Math.min(getWidth(), getHeight());
        float pad = 10 * d;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = size / 2f - pad - 7 * d;
        box.set(cx - r, cy - r, cx + r, cy + r);
        canvas.drawOval(box, track);
        canvas.drawArc(box, -90, 360f * shown / 100f, false, arc);

        // the pass mark
        double ang = Math.toRadians(-90 + 360.0 * passMark / 100.0);
        float x1 = cx + (float) Math.cos(ang) * (r - 12 * d);
        float y1 = cy + (float) Math.sin(ang) * (r - 12 * d);
        float x2 = cx + (float) Math.cos(ang) * (r + 12 * d);
        float y2 = cy + (float) Math.sin(ang) * (r + 12 * d);
        canvas.drawLine(x1, y1, x2, y2, tick);

        canvas.drawText(Math.round(shown) + "%", cx, cy + 10 * d, big);
        canvas.drawText(caption, cx, cy + 34 * d, small);
    }
}
