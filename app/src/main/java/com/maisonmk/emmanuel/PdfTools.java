package com.maisonmk.emmanuel;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Look and storage for the PDF viewer: toolbar, bottom sheets, reading colors, bookmarks. */
final class PdfTools {
    static final int[] THEMES = {0xFFFFFFFF, 0xFFBFE3C0, 0xFFF9DFBB, 0xFFD6C7A1, 0xFFC0C0C0, 0xFF000000};
    static final int BAR = 0xFF1F2430, TEXT = 0xFFFFFFFF;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("pdf_viewer", Context.MODE_PRIVATE);
    }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** White: untouched. Black: night mode (inverted). Others: tinted paper. */
    static ColorFilter filter(int color) {
        if (color == THEMES[0]) return null;
        if (color == THEMES[5]) {
            return new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                    -1, 0, 0, 0, 255, 0, -1, 0, 0, 255, 0, 0, -1, 0, 255, 0, 0, 0, 1, 0}));
        }
        ColorMatrix m = new ColorMatrix();
        m.setScale(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, 1);
        return new ColorMatrixColorFilter(m);
    }

    static TextView button(Context c, int icon, String label, View.OnClickListener l) {
        TextView t = new TextView(c);
        t.setText(LanguageManager.tr(c, label));
        t.setCompoundDrawablesWithIntrinsicBounds(0, icon, 0, 0);
        t.setCompoundDrawablePadding(dp(c, 4));
        t.setTextColor(TEXT);
        t.setTextSize(12);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 4), dp(c, 10), dp(c, 4), dp(c, 10));
        t.setOnClickListener(l);
        return t;
    }

    static void addEqual(LinearLayout row, View v) {
        row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    }

    /** A rounded panel that rises from the bottom of the screen. */
    static Dialog sheet(Activity a, String title, View body) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 18), dp(a, 16), dp(a, 18), dp(a, 20));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(BAR);
        float r = dp(a, 20);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        box.setBackground(bg);
        TextView h = new TextView(a);
        h.setText(LanguageManager.tr(a, title));
        h.setTextColor(TEXT);
        h.setTextSize(17);
        h.setPadding(0, 0, 0, dp(a, 12));
        box.addView(h);
        box.addView(body);
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setGravity(Gravity.BOTTOM);
        w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        d.show();
        return d;
    }

    static List<Integer> bookmarks(Context c, String url) {
        List<Integer> out = new ArrayList<Integer>();
        for (String s : prefs(c).getString("bm:" + url, "").split(",")) {
            if (s.length() > 0) out.add(Integer.valueOf(s));
        }
        return out;
    }

    /** Returns true if the page is now bookmarked, false if it was removed. */
    static boolean toggleBookmark(Context c, String url, int page) {
        List<Integer> list = bookmarks(c, url);
        boolean added = !list.remove(Integer.valueOf(page));
        if (added) list.add(page);
        Collections.sort(list);
        StringBuilder b = new StringBuilder();
        for (int p : list) b.append(p).append(',');
        prefs(c).edit().putString("bm:" + url, b.toString()).apply();
        return added;
    }
}
