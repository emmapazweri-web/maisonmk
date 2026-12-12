package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** The thin progress line with a dot, shown inside a voice message. */
public class VoiceBarView extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint done = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float progress = 0f;

    public VoiceBarView(Context c) { super(c); init(); }
    public VoiceBarView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        track.setStyle(Paint.Style.FILL);
        done.setStyle(Paint.Style.FILL);
        setColors(0x66FFFFFF, 0xFFFFFFFF);
    }

    public void setColors(int trackColor, int fillColor) {
        track.setColor(trackColor);
        done.setColor(fillColor);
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
        float d = getResources().getDisplayMetrics().density;
        float dot = 5f * d;
        float thick = 3f * d;
        float left = getPaddingLeft() + dot;
        float right = getWidth() - getPaddingRight() - dot;
        float cy = getHeight() / 2f;

        rect.set(left, cy - thick / 2f, right, cy + thick / 2f);
        canvas.drawRoundRect(rect, thick / 2f, thick / 2f, track);

        float x = left + (right - left) * progress;
        rect.set(left, cy - thick / 2f, x, cy + thick / 2f);
        canvas.drawRoundRect(rect, thick / 2f, thick / 2f, done);
        canvas.drawCircle(x, cy, dot, done);
    }
}
