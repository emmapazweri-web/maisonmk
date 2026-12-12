package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** Hand-drawn heart and comment-bubble icons (no image files). */
public class ActionIconView extends View {

    public static final int HEART = 0;
    public static final int COMMENT = 1;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private int kind = HEART;
    private boolean active = false;
    private int idleColor = 0xFF5D6478;
    private int activeColor = 0xFFB8222F;

    public ActionIconView(Context c) { this(c, null); }

    public ActionIconView(Context c, AttributeSet a) {
        super(c, a);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setKind(int kind) {
        this.kind = kind;
        invalidate();
    }

    /** Heart: filled red when active. */
    public void setActive(boolean active) {
        this.active = active;
        invalidate();
    }

    public void setIdleColor(int color) {
        idleColor = color;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        float s = Math.min(w, h);
        float ox = (w - s) / 2f;
        float oy = (h - s) / 2f;
        float sw = s * 0.09f;
        p.setStrokeWidth(sw);
        if (kind == HEART) {
            int col = active ? activeColor : idleColor;
            p.setColor(col);
            p.setStyle(active ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
            path.reset();
            float pad = sw;
            float a = s - 2 * pad;
            float x0 = ox + pad;
            float y0 = oy + pad;
            path.moveTo(x0 + 0.5f * a, y0 + 0.92f * a);
            path.cubicTo(x0 + 0.05f * a, y0 + 0.60f * a, x0 + 0.00f * a, y0 + 0.22f * a, x0 + 0.27f * a, y0 + 0.14f * a);
            path.cubicTo(x0 + 0.40f * a, y0 + 0.10f * a, x0 + 0.48f * a, y0 + 0.18f * a, x0 + 0.50f * a, y0 + 0.27f * a);
            path.cubicTo(x0 + 0.52f * a, y0 + 0.18f * a, x0 + 0.60f * a, y0 + 0.10f * a, x0 + 0.73f * a, y0 + 0.14f * a);
            path.cubicTo(x0 + 1.00f * a, y0 + 0.22f * a, x0 + 0.95f * a, y0 + 0.60f * a, x0 + 0.50f * a, y0 + 0.92f * a);
            path.close();
            c.drawPath(path, p);
        } else {
            p.setColor(idleColor);
            p.setStyle(Paint.Style.STROKE);
            float pad = sw;
            r.set(ox + pad, oy + pad + s * 0.04f, ox + s - pad, oy + s * 0.74f);
            path.reset();
            path.addRoundRect(r, s * 0.2f, s * 0.2f, Path.Direction.CW);
            c.drawPath(path, p);
            // little tail
            path.reset();
            path.moveTo(ox + s * 0.3f, oy + s * 0.72f);
            path.lineTo(ox + s * 0.28f, oy + s * 0.93f);
            path.lineTo(ox + s * 0.52f, oy + s * 0.74f);
            c.drawPath(path, p);
        }
    }
}
