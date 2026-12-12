package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.widget.ImageView;

/** An ImageView with rounded corners (any picture set on it is clipped). */
public class RoundedImageView extends ImageView {
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private float radius;

    public RoundedImageView(Context c, float radiusDp) {
        super(c);
        radius = radiusDp * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        rect.set(0, 0, getWidth(), getHeight());
        path.reset();
        path.addRoundRect(rect, radius, radius, Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(path);
        super.onDraw(canvas);
        canvas.restoreToCount(save);
    }
}
