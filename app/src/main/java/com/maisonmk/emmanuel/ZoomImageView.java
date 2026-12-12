package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;

/** An image you can pinch to zoom, drag, and double-tap to zoom in or back out. */
public class ZoomImageView extends ImageView {

    private static final float MAX_ZOOM = 6f;      // times the "fit on screen" size
    private static final float DOUBLE_TAP_ZOOM = 2.5f;

    private final Matrix matrix = new Matrix();
    private final float[] vals = new float[9];
    private final RectF rect = new RectF();
    private float fitScale = 1f;
    private ScaleGestureDetector scaleDetector;
    private GestureDetector gestureDetector;

    public ZoomImageView(Context context) {
        super(context);
        init(context);
    }

    public ZoomImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        setScaleType(ScaleType.MATRIX);

        scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector d) {
                        zoomBy(d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                        return true;
                    }
                });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (!scaleDetector.isInProgress()) {
                    matrix.postTranslate(-dx, -dy);
                    apply();
                }
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (currentScale() > fitScale * 1.05f) {
                    fit();
                } else {
                    zoomBy(DOUBLE_TAP_ZOOM, e.getX(), e.getY());
                }
                return true;
            }
        });
    }

    @Override
    public void setImageBitmap(android.graphics.Bitmap bm) {
        super.setImageBitmap(bm);
        fit();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fit();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        return true;
    }

    private float currentScale() {
        matrix.getValues(vals);
        return vals[Matrix.MSCALE_X];
    }

    /** Shows the whole image, centered. */
    private void fit() {
        Drawable d = getDrawable();
        int vw = getWidth();
        int vh = getHeight();
        if (d == null || vw == 0 || vh == 0) return;
        int dw = d.getIntrinsicWidth();
        int dh = d.getIntrinsicHeight();
        if (dw <= 0 || dh <= 0) return;
        fitScale = Math.min((float) vw / dw, (float) vh / dh);
        matrix.reset();
        matrix.postScale(fitScale, fitScale);
        matrix.postTranslate((vw - dw * fitScale) / 2f, (vh - dh * fitScale) / 2f);
        setImageMatrix(matrix);
    }

    private void zoomBy(float factor, float px, float py) {
        float cur = currentScale();
        float target = Math.max(fitScale, Math.min(cur * factor, fitScale * MAX_ZOOM));
        float f = target / cur;
        matrix.postScale(f, f, px, py);
        apply();
    }

    /** Keeps the picture from being dragged out of view, then draws it. */
    private void apply() {
        Drawable d = getDrawable();
        if (d != null) {
            rect.set(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
            matrix.mapRect(rect);
            float vw = getWidth();
            float vh = getHeight();
            float dx = 0;
            float dy = 0;
            if (rect.width() <= vw) {
                dx = (vw - rect.width()) / 2f - rect.left;
            } else if (rect.left > 0) {
                dx = -rect.left;
            } else if (rect.right < vw) {
                dx = vw - rect.right;
            }
            if (rect.height() <= vh) {
                dy = (vh - rect.height()) / 2f - rect.top;
            } else if (rect.top > 0) {
                dy = -rect.top;
            } else if (rect.bottom < vh) {
                dy = vh - rect.bottom;
            }
            matrix.postTranslate(dx, dy);
        }
        setImageMatrix(matrix);
    }
}
