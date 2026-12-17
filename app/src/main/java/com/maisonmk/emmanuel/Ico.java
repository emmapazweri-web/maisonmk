package com.maisonmk.emmanuel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ImageSpan;
import android.util.SparseIntArray;
import android.widget.TextView;

/**
 * Emoji are never shown by the app. Every emoji found in a TextView is swapped for one of our own
 * vector icons (res/drawable/emo_*.xml, and the padlock picture), drawn in line with the text.
 * Applied automatically on every screen by LanguageManager.translateTree().
 */
public final class Ico {

    private static final SparseIntArray MAP = new SparseIntArray();

    static {
        MAP.put(0x2728, R.drawable.emo_sparkle);
        MAP.put(0x1F525, R.drawable.emo_flame);
        MAP.put(0x1F516, R.drawable.emo_bookmark);
        MAP.put(0x1F9E0, R.drawable.emo_bulb);
        MAP.put(0x2705, R.drawable.emo_check);
        MAP.put(0x1F4DD, R.drawable.emo_note);
        MAP.put(0x1F4C4, R.drawable.emo_doc);
        MAP.put(0x1F514, R.drawable.emo_bell);
        MAP.put(0x1F4F6, R.drawable.emo_signal);
        MAP.put(0x1F4AC, R.drawable.emo_chat);
        MAP.put(0x1F4DA, R.drawable.emo_books);
        MAP.put(0x1F3A5, R.drawable.emo_movie);
        MAP.put(0x1F393, R.drawable.emo_graduation);
        MAP.put(0x2B50, R.drawable.emo_star);
        MAP.put(0x2699, R.drawable.emo_gear);
        MAP.put(0x1F680, R.drawable.emo_rocket);
        MAP.put(0x1F389, R.drawable.emo_party);
        MAP.put(0x1F4AA, R.drawable.emo_bolt);
        MAP.put(0x1F3C6, R.drawable.emo_trophy);
        MAP.put(0x1F4C5, R.drawable.emo_calendar);
        MAP.put(0x1F512, R.drawable.emo_lock);
        MAP.put(0x23F3, R.drawable.emo_hourglass);
        MAP.put(0x23F1, R.drawable.emo_timer);
        MAP.put(0x1F310, R.drawable.emo_globe);
        MAP.put(0x23F0, R.drawable.emo_alarm);
        MAP.put(0x26A0, R.drawable.emo_warning);
    }

    private Ico() {
    }

    /** Draws the picture centred on the text line, and does not change the line height. */
    private static final class InlineIcon extends ImageSpan {
        InlineIcon(Drawable d) {
            super(d, ImageSpan.ALIGN_BASELINE);
        }

        @Override
        public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
            return getDrawable().getBounds().right;
        }

        @Override
        public void draw(Canvas canvas, CharSequence text, int start, int end, float x,
                         int top, int y, int bottom, Paint paint) {
            Drawable d = getDrawable();
            Paint.FontMetricsInt f = paint.getFontMetricsInt();
            float centre = y + (f.ascent + f.descent) / 2f;
            canvas.save();
            canvas.translate(x, centre - d.getBounds().height() / 2f);
            d.draw(canvas);
            canvas.restore();
        }
    }

    /** True when the text has an emoji that we know how to draw. */
    public static boolean has(CharSequence s) {
        if (s == null) return false;
        int n = s.length();
        for (int i = 0; i < n; ) {
            int cp = Character.codePointAt(s, i);
            if (MAP.indexOfKey(cp) >= 0) return true;
            i += Character.charCount(cp);
        }
        return false;
    }

    /** Returns the text with every known emoji replaced by its icon (same object if there is none). */
    public static CharSequence convert(TextView tv, CharSequence s) {
        if (!has(s)) return s;
        Context c = tv.getContext();
        int size = Math.max((int) (12 * c.getResources().getDisplayMetrics().density),
                Math.round(tv.getTextSize() * 1.15f));
        SpannableStringBuilder sb = new SpannableStringBuilder(s);
        for (int i = sb.length() - 1; i >= 0; i--) {
            int start = i;
            if (Character.isLowSurrogate(sb.charAt(i)) && i > 0 && Character.isHighSurrogate(sb.charAt(i - 1))) start = i - 1;
            int cp = Character.codePointAt(sb, start);
            int res = MAP.get(cp, 0);
            if (res == 0) continue;
            int end = start + Character.charCount(cp);
            if (end < sb.length() && sb.charAt(end) == '\uFE0F') end++;     // emoji variation selector
            Drawable d = c.getResources().getDrawable(res).mutate();
            d.setBounds(0, 0, size, size);
            sb.replace(start, end, "\uFFFC");
            sb.setSpan(new InlineIcon(d), start, start + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            i = start;
        }
        return sb;
    }
}
