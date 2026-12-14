package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/** A notification bell drawn in code, with a red unread badge. Call ring() to make it swing. */
public class BellView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int count = 0;
    private int color = 0xFFFFFFFF;

    public BellView(Context c) { super(c); init(); }
    public BellView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        paint.setStyle(Paint.Style.FILL);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(0xFFFFFFFF);
    }

    public void setColor(int color) {
        this.color = color;
        invalidate();
    }

    public void setCount(int n) {
        if (n == count) return;
        boolean more = n > count;
        count = n;
        invalidate();
        if (more) ring();
    }

    public int getCount() {
        return count;
    }

    /** A short bell-swing animation. */
    public void ring() {
        setPivotX(getWidth() / 2f);
        setPivotY(getHeight() * 0.25f);
        animate().cancel();
        animate().rotation(16f).setDuration(90).withEndAction(new Runnable() {
            @Override
            public void run() {
                animate().rotation(-14f).setDuration(120).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        animate().rotation(8f).setDuration(100).withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                animate().rotation(0f).setDuration(90).start();
                            }
                        }).start();
                    }
                }).start();
            }
        }).start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        float h = getHeight() - getPaddingTop() - getPaddingBottom();
        float u = Math.min(w, h) / 2f;
        float cx = getPaddingLeft() + w / 2f;
        float cy = getPaddingTop() + h / 2f - u * 0.06f;

        path.reset();
        path.moveTo(cx - 0.78f * u, cy + 0.50f * u);
        path.cubicTo(cx - 0.52f * u, cy + 0.30f * u, cx - 0.52f * u, cy - 0.05f * u, cx - 0.50f * u, cy - 0.20f * u);
        path.cubicTo(cx - 0.48f * u, cy - 0.58f * u, cx + 0.48f * u, cy - 0.58f * u, cx + 0.50f * u, cy - 0.20f * u);
        path.cubicTo(cx + 0.52f * u, cy - 0.05f * u, cx + 0.52f * u, cy + 0.30f * u, cx + 0.78f * u, cy + 0.50f * u);
        path.close();
        paint.setColor(color);
        canvas.drawPath(path, paint);
        canvas.drawCircle(cx, cy - 0.66f * u, 0.12f * u, paint);      // top knob
        canvas.drawCircle(cx, cy + 0.74f * u, 0.17f * u, paint);      // clapper

        if (count > 0) {
            float r = 8f * d;
            float bx = getWidth() - 12f * d;
            float by = 11f * d;
            badge.setColor(0xFFFFFFFF);
            canvas.drawCircle(bx, by, r + 1.6f * d, badge);
            badge.setColor(0xFFE5334B);
            canvas.drawCircle(bx, by, r, badge);
            String s = count > 9 ? "9+" : String.valueOf(count);
            text.setTextSize((count > 9 ? 8.5f : 10f) * d);
            canvas.drawText(s, bx, by + 3.5f * d, text);
        }
    }
}
