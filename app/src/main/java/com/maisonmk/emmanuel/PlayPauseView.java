package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/** A round play / pause button drawn by hand. */
public class PlayPauseView extends View {

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tri = new Path();
    private boolean playing = false;

    public PlayPauseView(Context context) {
        super(context);
        init();
    }

    public PlayPauseView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        bg.setStyle(Paint.Style.FILL);
        fg.setStyle(Paint.Style.FILL);
        bg.setColor(0xFF23409A);
        fg.setColor(0xFFFFFFFF);
    }

    public void setColors(int background, int foreground) {
        bg.setColor(background);
        fg.setColor(foreground);
        invalidate();
    }

    /** true = show the pause icon (video is playing). */
    public void setPlaying(boolean playing) {
        if (this.playing != playing) {
            this.playing = playing;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float r = Math.min(w, h) / 2f;
        float cx = w / 2f;
        float cy = h / 2f;
        canvas.drawCircle(cx, cy, r, bg);

        if (playing) {
            float bar = r * 0.20f;
            float gap = r * 0.16f;
            float half = r * 0.38f;
            canvas.drawRect(cx - gap - bar, cy - half, cx - gap, cy + half, fg);
            canvas.drawRect(cx + gap, cy - half, cx + gap + bar, cy + half, fg);
        } else {
            float s = r * 0.46f;
            float shift = r * 0.07f; // optical centering of the triangle
            tri.reset();
            tri.moveTo(cx - s * 0.7f + shift, cy - s);
            tri.lineTo(cx + s + shift, cy);
            tri.lineTo(cx - s * 0.7f + shift, cy + s);
            tri.close();
            canvas.drawPath(tri, fg);
        }
    }
}
