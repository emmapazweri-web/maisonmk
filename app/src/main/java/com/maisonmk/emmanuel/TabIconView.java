package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * The five bottom-bar icons, drawn in code (no image files).
 * Supports outline (idle) and filled (active) styles.
 */
public class TabIconView extends View {

    public static final int HOME = 0, VIDEOS = 1, LIBRARY = 2, CHAT = 3, PROFILE = 4;

    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final int type;
    private int color = 0xFF7B8296;
    private boolean filled = false;

    public TabIconView(Context c, int type) {
        super(c);
        this.type = type;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        fill.setStyle(Paint.Style.FILL);
    }

    public void setColor(int color) {
        this.color = color;
        invalidate();
    }

    /** When true, icons render filled for the active tab. */
    public void setFilled(boolean filled) {
        this.filled = filled;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        float ox = (getWidth() - s) / 2f;
        float oy = (getHeight() - s) / 2f;
        float u = s / 24f;
        stroke.setColor(color);
        fill.setColor(color);
        stroke.setStrokeWidth(2f * u);
        path.reset();

        switch (type) {
            case HOME:
                // Roof
                path.moveTo(ox + 3.5f * u, oy + 11f * u);
                path.lineTo(ox + 12f * u, oy + 3.8f * u);
                path.lineTo(ox + 20.5f * u, oy + 11f * u);
                // Body
                path.moveTo(ox + 5.5f * u, oy + 9.6f * u);
                path.lineTo(ox + 5.5f * u, oy + 20f * u);
                path.lineTo(ox + 18.5f * u, oy + 20f * u);
                path.lineTo(ox + 18.5f * u, oy + 9.6f * u);
                if (filled) {
                    Path body = new Path();
                    body.moveTo(ox + 3.5f * u, oy + 11f * u);
                    body.lineTo(ox + 12f * u, oy + 3.8f * u);
                    body.lineTo(ox + 20.5f * u, oy + 11f * u);
                    body.lineTo(ox + 18.5f * u, oy + 11f * u);
                    body.lineTo(ox + 18.5f * u, oy + 20f * u);
                    body.lineTo(ox + 5.5f * u, oy + 20f * u);
                    body.lineTo(ox + 5.5f * u, oy + 11f * u);
                    body.close();
                    c.drawPath(body, fill);
                    // Door cutout as lighter? keep solid for simplicity
                } else {
                    c.drawPath(path, stroke);
                }
                break;

            case VIDEOS:
                rect.set(ox + 3f * u, oy + 4.5f * u, ox + 21f * u, oy + 19.5f * u);
                if (filled) {
                    c.drawRoundRect(rect, 4f * u, 4f * u, fill);
                    // Play triangle in contrasting? Use stroke white-ish via alpha overlay — keep simple: invert play
                    Paint invert = new Paint(Paint.ANTI_ALIAS_FLAG);
                    invert.setColor(0xFFFFFFFF);
                    invert.setStyle(Paint.Style.FILL);
                    Path play = new Path();
                    play.moveTo(ox + 10f * u, oy + 9f * u);
                    play.lineTo(ox + 15.5f * u, oy + 12f * u);
                    play.lineTo(ox + 10f * u, oy + 15f * u);
                    play.close();
                    c.drawPath(play, invert);
                } else {
                    c.drawRoundRect(rect, 4f * u, 4f * u, stroke);
                    path.moveTo(ox + 10f * u, oy + 9f * u);
                    path.lineTo(ox + 15.5f * u, oy + 12f * u);
                    path.lineTo(ox + 10f * u, oy + 15f * u);
                    path.close();
                    c.drawPath(path, stroke);
                }
                break;

            case LIBRARY:
                // Open book
                path.moveTo(ox + 12f * u, oy + 6.5f * u);
                path.cubicTo(ox + 9.5f * u, oy + 4.5f * u, ox + 6f * u, oy + 4.5f * u, ox + 3.5f * u, oy + 5.5f * u);
                path.lineTo(ox + 3.5f * u, oy + 19f * u);
                path.cubicTo(ox + 6f * u, oy + 18f * u, ox + 9.5f * u, oy + 18f * u, ox + 12f * u, oy + 20f * u);
                path.cubicTo(ox + 14.5f * u, oy + 18f * u, ox + 18f * u, oy + 18f * u, ox + 20.5f * u, oy + 19f * u);
                path.lineTo(ox + 20.5f * u, oy + 5.5f * u);
                path.cubicTo(ox + 18f * u, oy + 4.5f * u, ox + 14.5f * u, oy + 4.5f * u, ox + 12f * u, oy + 6.5f * u);
                path.lineTo(ox + 12f * u, oy + 20f * u);
                if (filled) {
                    // Left page
                    Path left = new Path();
                    left.moveTo(ox + 12f * u, oy + 6.5f * u);
                    left.cubicTo(ox + 9.5f * u, oy + 4.5f * u, ox + 6f * u, oy + 4.5f * u, ox + 3.5f * u, oy + 5.5f * u);
                    left.lineTo(ox + 3.5f * u, oy + 19f * u);
                    left.cubicTo(ox + 6f * u, oy + 18f * u, ox + 9.5f * u, oy + 18f * u, ox + 12f * u, oy + 20f * u);
                    left.close();
                    c.drawPath(left, fill);
                    // Right page
                    Path right = new Path();
                    right.moveTo(ox + 12f * u, oy + 6.5f * u);
                    right.cubicTo(ox + 14.5f * u, oy + 4.5f * u, ox + 18f * u, oy + 4.5f * u, ox + 20.5f * u, oy + 5.5f * u);
                    right.lineTo(ox + 20.5f * u, oy + 19f * u);
                    right.cubicTo(ox + 18f * u, oy + 18f * u, ox + 14.5f * u, oy + 18f * u, ox + 12f * u, oy + 20f * u);
                    right.close();
                    c.drawPath(right, fill);
                } else {
                    c.drawPath(path, stroke);
                }
                break;

            case CHAT:
                rect.set(ox + 3f * u, oy + 4f * u, ox + 21f * u, oy + 17f * u);
                path.moveTo(ox + 8f * u, oy + 17f * u);
                path.lineTo(ox + 8f * u, oy + 21f * u);
                path.lineTo(ox + 12.5f * u, oy + 17f * u);
                if (filled) {
                    c.drawRoundRect(rect, 5f * u, 5f * u, fill);
                    c.drawPath(path, fill);
                } else {
                    c.drawRoundRect(rect, 5f * u, 5f * u, stroke);
                    c.drawPath(path, stroke);
                }
                break;

            default: // PROFILE
                if (filled) {
                    c.drawCircle(ox + 12f * u, oy + 8f * u, 4.2f * u, fill);
                    // Body arc filled as semi-circle
                    rect.set(ox + 4f * u, oy + 13f * u, ox + 20f * u, oy + 28f * u);
                    c.drawArc(rect, 200f, 140f, true, fill);
                } else {
                    c.drawCircle(ox + 12f * u, oy + 8f * u, 4f * u, stroke);
                    rect.set(ox + 4.5f * u, oy + 13.5f * u, ox + 19.5f * u, oy + 27f * u);
                    c.drawArc(rect, 200f, 140f, false, stroke);
                }
                break;
        }
    }
}
