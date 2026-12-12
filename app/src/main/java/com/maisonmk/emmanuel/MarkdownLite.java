package com.maisonmk.emmanuel;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;

/** Turns the few markdown marks the assistant uses into styled text: **bold**, `code`, # titles, - lists. */
public final class MarkdownLite {

    private MarkdownLite() {
    }

    public static CharSequence format(String src) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        String[] lines = src.replace("\r", "").split("\n", -1);
        boolean inCode = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line.trim().startsWith("```")) {
                inCode = !inCode;
                continue;
            }
            int start = out.length();
            if (inCode) {
                out.append(line);
                out.setSpan(new TypefaceSpan("monospace"), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new BackgroundColorSpan(0xFFEEF2FA), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else {
                String t = line;
                boolean heading = false;
                if (t.startsWith("### ")) { t = t.substring(4); heading = true; }
                else if (t.startsWith("## ")) { t = t.substring(3); heading = true; }
                else if (t.startsWith("# ")) { t = t.substring(2); heading = true; }
                else if (t.startsWith("- ") || t.startsWith("* ")) { t = "•  " + t.substring(2); }
                else if (t.startsWith("  - ") || t.startsWith("  * ")) { t = "     ◦  " + t.substring(4); }
                inline(out, t);
                if (heading) {
                    out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new RelativeSizeSpan(1.1f), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
            if (i < lines.length - 1) out.append('\n');
        }
        // no empty lines at the very end
        while (out.length() > 0 && out.charAt(out.length() - 1) == '\n') {
            out.delete(out.length() - 1, out.length());
        }
        return out;
    }

    private static void inline(SpannableStringBuilder out, String t) {
        int i = 0;
        while (i < t.length()) {
            int bold = t.indexOf("**", i);
            int code = t.indexOf('`', i);
            int next;
            boolean isBold;
            if (bold < 0 && code < 0) {
                out.append(t.substring(i));
                return;
            }
            if (code < 0 || (bold >= 0 && bold < code)) {
                next = bold;
                isBold = true;
            } else {
                next = code;
                isBold = false;
            }
            int close = isBold ? t.indexOf("**", next + 2) : t.indexOf('`', next + 1);
            if (close < 0) {
                out.append(t.substring(i));
                return;
            }
            out.append(t.substring(i, next));
            int from = out.length();
            String inner = isBold ? t.substring(next + 2, close) : t.substring(next + 1, close);
            out.append(inner);
            if (isBold) {
                out.setSpan(new StyleSpan(Typeface.BOLD), from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else {
                out.setSpan(new TypefaceSpan("monospace"), from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new BackgroundColorSpan(0xFFEEF2FA), from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            i = close + (isBold ? 2 : 1);
        }
    }
}
