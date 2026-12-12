package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.widget.TextView;

/** The diamond (PRO / premium) and PDF pictures, sized in dp. */
public final class Icons {

    private Icons() {
    }

    private static Drawable load(Context ctx, int resId, int sizeDp) {
        float d = ctx.getResources().getDisplayMetrics().density;
        Drawable dr = ctx.getResources().getDrawable(resId);
        int px = (int) (sizeDp * d);
        dr.setBounds(0, 0, px, px);
        return dr;
    }

    public static Drawable diamond(Context ctx, int sizeDp) {
        return load(ctx, R.drawable.ic_diamond, sizeDp);
    }

    public static Drawable pdf(Context ctx, int sizeDp) {
        return load(ctx, R.drawable.ic_pdf, sizeDp);
    }

    /** Puts the PDF picture at the start of a text. */
    public static void pdfBefore(TextView t, int sizeDp) {
        Context ctx = t.getContext();
        t.setCompoundDrawables(pdf(ctx, sizeDp), null, null, null);
        t.setCompoundDrawablePadding((int) (6 * ctx.getResources().getDisplayMetrics().density));
    }
}
