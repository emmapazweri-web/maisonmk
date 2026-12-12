package com.maisonmk.emmanuel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * The Maison AI robot, drawn in code so it can move: it floats, blinks, waves, and when it is
 * "thinking" its eyes look side to side while the speech bubble shimmers.
 */
public class RobotView extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private ValueAnimator anim;
    private float t = 0f;
    private boolean thinking = false;
    private boolean showBubble = true;

    public RobotView(Context c) { super(c); }
    public RobotView(Context c, AttributeSet a) { super(c, a); }

    public void setThinking(boolean on) {
        thinking = on;
    }

    public void setShowBubble(boolean on) {
        showBubble = on;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(4000);
        anim.setInterpolator(new LinearInterpolator());
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                t = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (anim != null) anim.cancel();
    }

    private void fill(int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float s = Math.min(w, h) / 512f;
        if (s <= 0) return;
        double tau = Math.PI * 2;

        canvas.save();
        canvas.translate((w - 512f * s) / 2f, (h - 512f * s) / 2f);
        canvas.scale(s, s);

        // ---- the robot floats up and down
        float bob = (float) Math.sin(t * tau) * 7f;
        canvas.save();
        canvas.translate(0f, bob);

        // ears
        fill(0xFFB0C9DF);
        r.set(8, 145, 80, 265);
        canvas.drawOval(r, p);
        r.set(330, 145, 402, 265);
        canvas.drawOval(r, p);

        // body (under the head)
        fill(0xFFC0DAF0);
        r.set(60, 300, 350, 504);
        canvas.drawRoundRect(r, 100, 100, p);
        fill(0xFF19386B);
        canvas.drawCircle(205, 410, 34, p);

        // arms
        float wavePhase = (t - 0.30f) / 0.30f;
        float wave = (!thinking && wavePhase > 0f && wavePhase < 1f)
                ? (float) Math.sin(wavePhase * tau * 2) * 18f : 0f;
        fill(0xFFD9E8FC);
        canvas.save();
        canvas.rotate(14f, 43, 400);
        r.set(10, 358, 76, 478);
        canvas.drawOval(r, p);
        canvas.restore();
        canvas.save();
        canvas.rotate(-14f + wave, 367, 372);
        r.set(334, 358, 400, 478);
        canvas.drawOval(r, p);
        canvas.restore();

        // head
        fill(0xFFD9E8FC);
        r.set(42, 77, 367, 333);
        canvas.drawRoundRect(r, 78, 78, p);
        fill(0xFF19386B);
        r.set(77, 145, 333, 298);
        canvas.drawRoundRect(r, 46, 46, p);

        // eyes: blink now and then, look around while thinking
        float phase = t % 1f;
        float blink = 1f;
        if (phase > 0.78f && phase < 0.86f) {
            blink = Math.max(0.1f, 1f - (float) Math.sin((phase - 0.78f) / 0.08f * Math.PI));
        }
        float look = thinking ? (float) Math.sin(t * tau * 3) * 11f : 0f;
        fill(0xFF22DDE0);
        for (int i = 0; i < 2; i++) {
            float cx = (i == 0 ? 132f : 277f) + look;
            r.set(cx - 21, 200 - 21 * blink, cx + 21, 200 + 21 * blink);
            canvas.drawOval(r, p);
        }
        // smile (a half circle); wider when thinking
        float sw = thinking ? 21f : 25f;
        r.set(205 - sw, 214, 205 + sw, 214 + sw * 2f);
        path.reset();
        path.addArc(r, 0, 180);
        path.close();
        canvas.drawPath(path, p);

        canvas.restore();   // end of float

        // ---- speech bubble
        if (showBubble) {
            float pulse = 1f + 0.035f * (float) Math.sin(t * tau * 2);
            canvas.save();
            canvas.scale(pulse, pulse, 392, 100);
            fill(0xFF6CC47B);
            r.set(282, 8, 503, 195);
            canvas.drawRoundRect(r, 24, 24, p);
            path.reset();
            path.moveTo(410, 188);
            path.lineTo(468, 238);
            path.lineTo(468, 188);
            path.close();
            canvas.drawPath(path, p);

            int base = 0xFF559E60;
            float[] ends = {469f, 469f, 443f};
            float[] ys = {59f, 102f, 145f};
            for (int i = 0; i < 3; i++) {
                float len = ends[i] - 316f;
                if (thinking) {
                    // the lines "type" themselves one after the other
                    float q = (t * 3f - i * 0.25f) % 1f;
                    len = len * (0.35f + 0.65f * (float) Math.abs(Math.sin(q * Math.PI)));
                }
                fill(base);
                r.set(316, ys[i] - 9, 316 + len, ys[i] + 9);
                canvas.drawRoundRect(r, 9, 9, p);
            }
            canvas.restore();
        }
        canvas.restore();
    }
}
