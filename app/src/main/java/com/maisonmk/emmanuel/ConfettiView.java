package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/** A burst of confetti when the student passes. Draws itself for a few seconds, then stops. */
public class ConfettiView extends View {

    private static final int[] COLORS = {0xFF173B8F, 0xFFC52B43, 0xFFC58A20, 0xFF16845B, 0xFF315CC7, 0xFFFFC857};
    private static final int COUNT = 90;
    private static final long DURATION = 3200;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private float[] x = new float[COUNT], y = new float[COUNT], vx = new float[COUNT], vy = new float[COUNT];
    private float[] rot = new float[COUNT], vr = new float[COUNT], sz = new float[COUNT];
    private int[] col = new int[COUNT];
    private long start = 0;
    private long last = 0;
    private boolean running = false;

    public ConfettiView(Context c) { super(c); }
    public ConfettiView(Context c, AttributeSet a) { super(c, a); }

    public void burst() {
        float d = getResources().getDisplayMetrics().density;
        int w = Math.max(1, getWidth());
        for (int i = 0; i < COUNT; i++) {
            x[i] = w / 2f + (rnd.nextFloat() - 0.5f) * w * 0.3f;
            y[i] = -10 * d;
            vx[i] = (rnd.nextFloat() - 0.5f) * 520 * d;
            vy[i] = (160 + rnd.nextFloat() * 520) * d;
            rot[i] = rnd.nextFloat() * 360;
            vr[i] = (rnd.nextFloat() - 0.5f) * 720;
            sz[i] = (5 + rnd.nextFloat() * 6) * d;
            col[i] = COLORS[rnd.nextInt(COLORS.length)];
        }
        start = System.currentTimeMillis();
        last = start;
        running = true;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!running) return;
        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - last) / 1000f);
        last = now;
        float d = getResources().getDisplayMetrics().density;
        float fade = 1f - Math.max(0f, (now - start - (DURATION - 900)) / 900f);
        for (int i = 0; i < COUNT; i++) {
            vy[i] += 700 * d * dt;           // gravity
            vx[i] *= 0.992f;                 // a little air drag
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
            rot[i] += vr[i] * dt;
            paint.setColor(col[i]);
            paint.setAlpha((int) (255 * Math.max(0f, fade)));
            canvas.save();
            canvas.rotate(rot[i], x[i], y[i]);
            canvas.drawRect(x[i] - sz[i], y[i] - sz[i] / 2f, x[i] + sz[i], y[i] + sz[i] / 2f, paint);
            canvas.restore();
        }
        if (now - start < DURATION) {
            postInvalidateOnAnimation();
        } else {
            running = false;
        }
    }
}
