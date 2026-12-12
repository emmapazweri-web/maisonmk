package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** Small icons for the chat (microphone, send arrow, cross) drawn in code: no image files. */
public class ChatIconView extends View {

    public static final int MIC = 0;
    public static final int SEND = 1;
    public static final int CLOSE = 2;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private int icon = MIC;

    public ChatIconView(Context c) { super(c); init(); }
    public ChatIconView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        fill.setStyle(Paint.Style.FILL);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        setColor(0xFFFFFFFF);
    }

    public void setIcon(int icon) {
        this.icon = icon;
        invalidate();
    }

    public void setColor(int color) {
        fill.setColor(color);
        line.setColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        float h = getHeight() - getPaddingTop() - getPaddingBottom();
        float u = Math.min(w, h) / 2f;
        float cx = getPaddingLeft() + w / 2f;
        float cy = getPaddingTop() + h / 2f;

        if (icon == MIC) {
            float a = 0.30f * u;
            rect.set(cx - a, cy - 0.85f * u, cx + a, cy + 0.10f * u);
            canvas.drawRoundRect(rect, a, a, fill);

            line.setStrokeWidth(0.14f * u);
            float arcMid = cy - 0.12f * u;
            rect.set(cx - 0.52f * u, arcMid - 0.62f * u, cx + 0.52f * u, arcMid + 0.62f * u);
            canvas.drawArc(rect, 0, 180, false, line);
            canvas.drawLine(cx, arcMid + 0.62f * u, cx, cy + 0.82f * u, line);
            canvas.drawLine(cx - 0.32f * u, cy + 0.84f * u, cx + 0.32f * u, cy + 0.84f * u, line);
        } else if (icon == SEND) {
            path.reset();
            path.moveTo(cx - 0.70f * u + 0.10f * u, cy - 0.72f * u);
            path.lineTo(cx + 0.85f * u, cy);
            path.lineTo(cx - 0.70f * u + 0.10f * u, cy + 0.72f * u);
            path.lineTo(cx - 0.30f * u, cy);
            path.close();
            canvas.drawPath(path, fill);
        } else {
            line.setStrokeWidth(0.20f * u);
            canvas.drawLine(cx - 0.55f * u, cy - 0.55f * u, cx + 0.55f * u, cy + 0.55f * u, line);
            canvas.drawLine(cx + 0.55f * u, cy - 0.55f * u, cx - 0.55f * u, cy + 0.55f * u, line);
        }
    }
}
