package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/** A small gear icon drawn in code (no image files, works on every Android version). */
public class GearView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int color = 0xFFFFFFFF;

    public GearView(Context c) { super(c); init(); }
    public GearView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        paint.setStyle(Paint.Style.FILL);
    }

    public void setColor(int color) {
        this.color = color;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        float h = getHeight() - getPaddingTop() - getPaddingBottom();
        float size = Math.min(w, h);
        float cx = getPaddingLeft() + w / 2f;
        float cy = getPaddingTop() + h / 2f;
        float outer = size / 2f;
        float inner = outer * 0.76f;
        int teeth = 8;

        path.reset();
        for (int i = 0; i < teeth; i++) {
            double base = i * 2 * Math.PI / teeth;
            double step = Math.PI / teeth;
            double[] ang = {base - step * 0.38, base - step * 0.26, base + step * 0.26, base + step * 0.38};
            float[] rad = {inner, outer, outer, inner};
            for (int k = 0; k < 4; k++) {
                float x = cx + (float) (rad[k] * Math.cos(ang[k]));
                float y = cy + (float) (rad[k] * Math.sin(ang[k]));
                if (i == 0 && k == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
        }
        path.close();
        // Even-odd fill: the circle inside the gear becomes a real see-through hole.
        path.addCircle(cx, cy, outer * 0.32f, Path.Direction.CW);
        path.setFillType(Path.FillType.EVEN_ODD);

        paint.setColor(color);
        canvas.drawPath(path, paint);
    }
}
