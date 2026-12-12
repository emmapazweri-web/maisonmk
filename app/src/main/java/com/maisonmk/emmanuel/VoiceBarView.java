package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * The waveform shown inside a voice message: a row of rounded bars. The bars already played are
 * drawn in the bright colour. The shape comes from the message id, so it is the same every time.
 */
public class VoiceBarView extends View {

    private static final int BARS = 34;

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint done = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float[] heights = new float[BARS];
    private float progress = 0f;

    public VoiceBarView(Context c) { super(c); init(); }
    public VoiceBarView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        track.setStyle(Paint.Style.FILL);
        done.setStyle(Paint.Style.FILL);
        setColors(0x66FFFFFF, 0xFFFFFFFF);
        setSeed(1);
    }

    public void setColors(int trackColor, int fillColor) {
        track.setColor(trackColor);
        done.setColor(fillColor);
        invalidate();
    }

    /** Gives this message its own waveform shape. */
    public void setSeed(int seed) {
        long x = (seed * 2654435761L) ^ 0x5DEECE66DL;
        float prev = 0.5f;
        for (int i = 0; i < BARS; i++) {
            x = (x * 6364136223846793005L + 1442695040888963407L);
            float r = ((x >>> 33) & 0x3FF) / 1023f;           // 0..1
            float h = 0.22f + 0.78f * r;
            h = 0.55f * h + 0.45f * prev;                      // smooth neighbours
            // taller in the middle, softer on the edges
            float edge = 1f - Math.abs((i - BARS / 2f) / (BARS / 2f)) * 0.35f;
            heights[i] = Math.max(0.18f, Math.min(1f, h * edge * 1.15f));
            prev = h;
        }
        invalidate();
    }

    /** 0 to 1 */
    public void setProgress(float p) {
        if (p < 0f) p = 0f;
        if (p > 1f) p = 1f;
        if (p != progress) {
            progress = p;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float left = getPaddingLeft();
        float width = getWidth() - left - getPaddingRight();
        float height = getHeight() - getPaddingTop() - getPaddingBottom();
        if (width <= 0 || height <= 0) return;
        float slot = width / BARS;
        float barW = slot * 0.58f;
        float cy = getPaddingTop() + height / 2f;
        int played = Math.round(progress * BARS);

        for (int i = 0; i < BARS; i++) {
            float h = Math.max(barW, heights[i] * height);
            float x = left + i * slot + (slot - barW) / 2f;
            rect.set(x, cy - h / 2f, x + barW, cy + h / 2f);
            canvas.drawRoundRect(rect, barW / 2f, barW / 2f, i < played ? done : track);
        }
    }
}
