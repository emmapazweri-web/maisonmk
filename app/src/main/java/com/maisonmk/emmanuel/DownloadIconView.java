package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Hand-drawn download button (no image files), like the one under a YouTube video:
 * an arrow in a circle, a progress ring with a stop square while saving, and a green
 * circle with a check mark once the video is saved inside the app.
 */
public class DownloadIconView extends View {

    public static final int IDLE = 0;      // arrow down
    public static final int SAVING = 1;    // ring + stop square (tap = cancel)
    public static final int SAVED = 2;     // green check (tap = remove)

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private int state = IDLE;
    private int percent = 0;               // 0 = waiting to start (spinner-like ring)
    private boolean locked = false;        // Premium feature not unlocked: small lock mark
    private int color = 0xFFFFFFFF;

    public DownloadIconView(Context c) { this(c, null); }

    public DownloadIconView(Context c, AttributeSet a) {
        super(c, a);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setColor(int color) {
        this.color = color;
        invalidate();
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
        invalidate();
    }

    public void setState(int state, int percent) {
        this.state = state;
        this.percent = Math.max(0, Math.min(100, percent));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        float s = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;
        float sw = s * 0.08f;
        float rad = s * 0.42f;
        r.set(cx - rad, cy - rad, cx + rad, cy + rad);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);

        if (state == SAVED) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF16845B);
            c.drawCircle(cx, cy, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFFFFFFF);
            p.setStrokeWidth(sw * 1.25f);
            path.reset();
            path.moveTo(cx - rad * 0.42f, cy + rad * 0.02f);
            path.lineTo(cx - rad * 0.10f, cy + rad * 0.36f);
            path.lineTo(cx + rad * 0.46f, cy - rad * 0.32f);
            c.drawPath(path, p);
            return;
        }

        if (state == SAVING) {
            p.setColor(0x55FFFFFF);
            c.drawCircle(cx, cy, rad, p);                       // empty ring
            p.setColor(0xFF6EA0FF);
            p.setStrokeWidth(sw * 1.25f);
            float sweep = percent <= 0 ? 60f : 360f * percent / 100f;
            c.drawArc(r, -90f, sweep, false, p);                // progress
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            float q = rad * 0.30f;
            c.drawRect(cx - q, cy - q, cx + q, cy + q, p);      // stop square
            return;
        }

        // IDLE: circle with an arrow pointing down onto a tray line
        p.setColor(color);
        c.drawCircle(cx, cy, rad, p);
        p.setStrokeWidth(sw * 1.15f);
        path.reset();
        path.moveTo(cx, cy - rad * 0.48f);
        path.lineTo(cx, cy + rad * 0.28f);
        path.moveTo(cx - rad * 0.36f, cy - rad * 0.06f);
        path.lineTo(cx, cy + rad * 0.30f);
        path.lineTo(cx + rad * 0.36f, cy - rad * 0.06f);
        path.moveTo(cx - rad * 0.42f, cy + rad * 0.56f);
        path.lineTo(cx + rad * 0.42f, cy + rad * 0.56f);
        c.drawPath(path, p);

        if (locked) {                                           // small gold padlock, top right
            float lx = cx + rad * 0.78f;
            float ly = cy - rad * 0.78f;
            float lw = rad * 0.34f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFF5A524);
            c.drawRoundRect(new RectF(lx - lw, ly - lw * 0.2f, lx + lw, ly + lw * 1.3f), lw * 0.3f, lw * 0.3f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw * 0.7f);
            c.drawArc(new RectF(lx - lw * 0.6f, ly - lw * 1.1f, lx + lw * 0.6f, ly + lw * 0.5f), 180f, 180f, false, p);
        }
    }
}
