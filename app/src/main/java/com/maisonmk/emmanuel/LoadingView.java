package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/**
 * Maison MK loading animation: two arcs spinning in opposite directions
 * around a softly pulsing "MK". Drawn by hand, no image files needed.
 * The animation only runs while the view is visible.
 */
public class LoadingView extends View {

    private final Paint outer = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final RectF box2 = new RectF();

    public LoadingView(Context context) {
        super(context);
        init();
    }

    public LoadingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        outer.setStyle(Paint.Style.STROKE);
        outer.setStrokeCap(Paint.Cap.ROUND);
        inner.setStyle(Paint.Style.STROKE);
        inner.setStrokeCap(Paint.Cap.ROUND);
        ring.setStyle(Paint.Style.STROKE);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        setOnDark(false);
    }

    /** Use light colours when the view sits on a dark background (the video player). */
    public void setOnDark(boolean onDark) {
        if (onDark) {
            outer.setColor(0xFF8EA2F5);
            inner.setColor(0xFFE0565C);
            ring.setColor(0x22FFFFFF);
            text.setColor(0xFFFFFFFF);
        } else {
            outer.setColor(0xFF23409A);
            inner.setColor(0xFFB8222F);
            ring.setColor(0x182E4399);
            text.setColor(0xFF23409A);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        float size = Math.min(w, h);
        if (size <= 0) return;

        float stroke = size * 0.07f;
        outer.setStrokeWidth(stroke);
        inner.setStrokeWidth(stroke * 0.8f);
        ring.setStrokeWidth(stroke);

        float cx = w / 2f;
        float cy = h / 2f;
        float r1 = size / 2f - stroke;
        float r2 = r1 - stroke * 2.2f;
        box.set(cx - r1, cy - r1, cx + r1, cy + r1);
        box2.set(cx - r2, cy - r2, cx + r2, cy + r2);

        long t = SystemClock.uptimeMillis();
        float a1 = (t % 1300) / 1300f * 360f;
        float a2 = 360f - (t % 2100) / 2100f * 360f;
        float sweep1 = 100f + 70f * (float) Math.sin(t / 450.0);
        float sweep2 = 70f + 40f * (float) Math.sin(t / 600.0 + 1.5);
        float pulse = 1f + 0.09f * (float) Math.sin(t / 260.0);

        canvas.drawCircle(cx, cy, r1, ring);
        canvas.drawArc(box, a1, sweep1, false, outer);
        canvas.drawArc(box2, a2, sweep2, false, inner);

        text.setTextSize(r2 * 0.95f * pulse);
        float baseline = cy - (text.descent() + text.ascent()) / 2f;
        canvas.drawText("MK", cx, baseline, text);

        // Keep animating only while we are on screen.
        postInvalidateOnAnimation();
    }
}
