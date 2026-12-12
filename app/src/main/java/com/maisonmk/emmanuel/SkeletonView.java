package com.maisonmk.emmanuel;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/**
 * Shimmering placeholder shown while content loads. One view, several shapes
 * (variant) so each screen shows a placeholder that looks like what is coming.
 * Everything is drawn by hand; it only animates while it is on screen.
 */
public class SkeletonView extends View {

    public static final int LIST = 0;     // card: square picture + 2 lines (courses, videos, orders)
    public static final int BOOK = 1;     // card: tall cover + 3 lines (library)
    public static final int AVATAR = 2;   // round picture + name + preview (chat list)
    public static final int CHAT = 3;     // message bubbles
    public static final int COMMENT = 4;  // small avatar + text lines
    public static final int PAGE = 5;     // a document page full of text lines

    private static final int BASE = 0xFFE3E7F0;
    private static final int HIGHLIGHT = 0xFFF5F7FB;
    private static final int PERIOD_MS = 1400;

    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint card = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Matrix m = new Matrix();
    private final float d = getResources().getDisplayMetrics().density;

    private LinearGradient shader;
    private int shaderW = -1;
    private int variant = LIST;
    private float inset = 16;     // dp, left/right space

    public SkeletonView(Context c) { this(c, null); }

    public SkeletonView(Context c, int variant) {
        this(c, null);
        this.variant = variant;
    }

    public SkeletonView(Context c, AttributeSet a) {
        super(c, a);
        if (a != null) {
            TypedArray t = c.obtainStyledAttributes(a, R.styleable.SkeletonView);
            variant = t.getInt(R.styleable.SkeletonView_variant, LIST);
            inset = t.getDimension(R.styleable.SkeletonView_inset, 16 * d) / d;
            t.recycle();
        }
        card.setColor(0xFFFFFFFF);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(d);
        stroke.setColor(0xFFE6E8EF);
        setContentDescription("Loading");
    }

    /** Space to leave on the left and right (dp). Use 0 inside a padded container. */
    public SkeletonView withInset(int dp) {
        inset = dp;
        invalidate();
        return this;
    }

    private float stride() {
        switch (variant) {
            case BOOK: return 144 * d;
            case AVATAR: return 80 * d;
            case CHAT: return 62 * d;
            case COMMENT: return 92 * d;
            case PAGE: return 560 * d;
            default: return 94 * d;
        }
    }

    private int rows() {
        switch (variant) {
            case BOOK: return 4;
            case AVATAR: return 8;
            case CHAT: return 8;
            case COMMENT: return 6;
            case PAGE: return 1;
            default: return 6;
        }
    }

    @Override
    protected void onMeasure(int w, int h) {
        int desired = (int) (stride() * rows() + 16 * d);
        setMeasuredDimension(MeasureSpec.getSize(w), resolveSize(desired, h));
    }

    private void bar(Canvas c, float l, float t, float rt, float b, float radius) {
        r.set(l, t, rt, b);
        c.drawRoundRect(r, radius * d, radius * d, bar);
    }

    private void cardBg(Canvas c, float l, float t, float rt, float b) {
        r.set(l, t, rt, b);
        c.drawRoundRect(r, 16 * d, 16 * d, card);
        c.drawRoundRect(r, 16 * d, 16 * d, stroke);
    }

    private void shimmer(int w) {
        if (shader == null || shaderW != w) {
            float gw = Math.max(w * 0.7f, 200 * d);
            shader = new LinearGradient(0, 0, gw, 0,
                    new int[]{BASE, HIGHLIGHT, BASE}, new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP);
            shaderW = w;
        }
        float gw = Math.max(w * 0.7f, 200 * d);
        float t = (SystemClock.uptimeMillis() % PERIOD_MS) / (float) PERIOD_MS;
        float x = -gw + t * (w + gw * 2);
        m.setTranslate(x, 0);
        shader.setLocalMatrix(m);
        bar.setShader(shader);
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        shimmer(w);

        float pad = inset * d;
        float left = pad;
        float right = w - pad;
        float cw = right - left;
        float s = stride();

        for (int i = 0; ; i++) {
            float y = 8 * d + i * s;
            if (y >= h) break;
            switch (variant) {
                case BOOK:
                    cardBg(c, left, y, right, y + 132 * d);
                    bar(c, left + 14 * d, y + 14 * d, left + 98 * d, y + 118 * d, 10);
                    bar(c, left + 112 * d, y + 16 * d, left + 160 * d, y + 30 * d, 7);
                    bar(c, left + 112 * d, y + 40 * d, right - 40 * d, y + 56 * d, 8);
                    bar(c, left + 112 * d, y + 66 * d, left + 112 * d + cw * 0.38f, y + 78 * d, 6);
                    bar(c, left + 112 * d, y + 90 * d, right - 24 * d, y + 100 * d, 6);
                    break;
                case AVATAR:
                    c.drawCircle(left + 26 * d, y + 36 * d, 26 * d, bar);
                    bar(c, left + 66 * d, y + 22 * d, left + 66 * d + cw * (i % 2 == 0 ? 0.42f : 0.32f), y + 36 * d, 7);
                    bar(c, left + 66 * d, y + 46 * d, right - 56 * d, y + 58 * d, 6);
                    bar(c, right - 40 * d, y + 24 * d, right, y + 34 * d, 5);
                    break;
                case CHAT: {
                    boolean mine = (i % 3 == 1);
                    float bw = cw * (mine ? 0.5f : (i % 3 == 0 ? 0.62f : 0.46f));
                    float bh = (i % 4 == 2) ? 50 * d : 40 * d;
                    float bl = mine ? right - bw : left;
                    bar(c, bl, y + 4 * d, bl + bw, y + 4 * d + bh, 18);
                    break;
                }
                case COMMENT:
                    c.drawCircle(left + 18 * d, y + 20 * d, 18 * d, bar);
                    bar(c, left + 48 * d, y + 6 * d, left + 48 * d + cw * 0.3f, y + 18 * d, 6);
                    bar(c, left + 48 * d, y + 28 * d, right, y + 40 * d, 6);
                    bar(c, left + 48 * d, y + 48 * d, left + 48 * d + (cw - 48 * d) * 0.7f, y + 60 * d, 6);
                    break;
                case PAGE: {
                    cardBg(c, left, y, right, Math.min(y + s - 12 * d, h - 8 * d));
                    float ly = y + 28 * d;
                    float lx = left + 22 * d;
                    float rx = right - 22 * d;
                    bar(c, lx, ly, lx + (rx - lx) * 0.55f, ly + 18 * d, 7);   // title
                    ly += 40 * d;
                    int n = 0;
                    while (ly + 12 * d < Math.min(y + s - 30 * d, h - 30 * d)) {
                        boolean last = (n % 6 == 5);
                        bar(c, lx, ly, last ? lx + (rx - lx) * 0.45f : rx, ly + 11 * d, 5);
                        ly += last ? 34 * d : 22 * d;
                        n++;
                    }
                    break;
                }
                default: // LIST
                    cardBg(c, left, y, right, y + 82 * d);
                    bar(c, left + 14 * d, y + 14 * d, left + 68 * d, y + 68 * d, 10);
                    bar(c, left + 82 * d, y + 16 * d, left + 82 * d + (cw - 96 * d) * 0.32f, y + 28 * d, 6);
                    bar(c, left + 82 * d, y + 36 * d, right - 40 * d, y + 50 * d, 7);
                    bar(c, left + 82 * d, y + 58 * d, left + 82 * d + (cw - 96 * d) * 0.6f, y + 68 * d, 6);
                    break;
            }
        }
        postInvalidateOnAnimation();
    }
}
