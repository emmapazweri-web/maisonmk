package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.TextView;

/** The small FREE / PRO tag shown on courses and PDFs. */
public final class ProBadge {

    private ProBadge() {
    }

    public static TextView create(Context ctx, boolean pro) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView t = new TextView(ctx);
        t.setText(pro ? "PRO" : "FREE");
        t.setTextColor(pro ? 0xFFC66A00 : 0xFFFFFFFF);
        t.setTextSize(11);
        t.setTypeface(t.getTypeface(), Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundResource(pro ? R.drawable.bg_badge_pro_light : R.drawable.bg_badge_free);
        t.setPadding((int) (8 * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
        if (pro) {
            t.setCompoundDrawables(Icons.diamond(ctx, 14), null, null, null);
            t.setCompoundDrawablePadding((int) (4 * d));
        }
        return t;
    }
}
