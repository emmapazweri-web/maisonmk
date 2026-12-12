package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** A small hand-drawn magnifier (no image files, no emoji). */
public class SearchIconView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SearchIconView(Context c) { this(c, null); }

    public SearchIconView(Context c, AttributeSet a) {
        super(c, a);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF8C93A6);
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        float sw = s * 0.11f;
        p.setStrokeWidth(sw);
        float r = s * 0.31f;
        float cx = getWidth() / 2f - s * 0.06f;
        float cy = getHeight() / 2f - s * 0.06f;
        c.drawCircle(cx, cy, r, p);
        float k = r * 0.72f;
        c.drawLine(cx + k, cy + k, cx + r + s * 0.2f, cy + r + s * 0.2f, p);
    }
}
