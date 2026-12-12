package com.maisonmk.emmanuel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Three dots that bounce one after the other ("Maison AI is typing"). */
public class TypingDotsView extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator anim;
    private float t;

    public TypingDotsView(Context c) { super(c); init(); }
    public TypingDotsView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        p.setColor(0xFF315CC7);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(1100);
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

    @Override
    protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        float r = 4f * d;
        float gap = 7f * d;
        float total = 3 * 2 * r + 2 * gap;
        float x0 = (getWidth() - total) / 2f + r;
        float cy = getHeight() / 2f;
        for (int i = 0; i < 3; i++) {
            float q = (t - i * 0.16f);
            q = q - (float) Math.floor(q);
            float up = q < 0.5f ? (float) Math.sin(q * 2f * Math.PI) : 0f;
            p.setAlpha((int) (110 + 145 * up));
            canvas.drawCircle(x0 + i * (2 * r + gap), cy - up * 5f * d, r, p);
        }
    }
}
