package com.maisonmk.emmanuel;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class ImageUtil {

    /** Crops the picture to a centred circle. */
    public static Bitmap circle(Bitmap src) {
        int size = Math.min(src.getWidth(), src.getHeight());
        Bitmap square = Bitmap.createBitmap(src, (src.getWidth() - size) / 2,
                (src.getHeight() - size) / 2, size, size);
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        return out;
    }

    /** A round placeholder with the user's initials. */
    public static Bitmap initials(String name, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.parseColor("#B1282F"));
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bg);

        String text = "";
        String[] parts = name == null ? new String[0] : name.trim().split("\\s+");
        for (int i = 0; i < parts.length && text.length() < 2; i++) {
            if (parts[i].length() > 0) {
                text += parts[i].substring(0, 1).toUpperCase();
            }
        }
        if (text.length() == 0) text = "MK";

        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(Color.WHITE);
        tp.setTextSize(size * 0.4f);
        tp.setFakeBoldText(true);
        tp.setTextAlign(Paint.Align.CENTER);
        float y = size / 2f - (tp.descent() + tp.ascent()) / 2f;
        canvas.drawText(text, size / 2f, y, tp);
        return out;
    }

    /** Reads a picture chosen from the gallery, scaled down so its longest side is maxSide. */
    public static Bitmap decodeScaled(ContentResolver cr, Uri uri, int maxSide) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        InputStream in = cr.openInputStream(uri);
        try {
            BitmapFactory.decodeStream(in, null, o);
        } finally {
            if (in != null) in.close();
        }

        int sample = 1;
        while (o.outWidth / sample > maxSide * 2 || o.outHeight / sample > maxSide * 2) {
            sample *= 2;
        }
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;

        Bitmap b;
        in = cr.openInputStream(uri);
        try {
            b = BitmapFactory.decodeStream(in, null, o);
        } finally {
            if (in != null) in.close();
        }
        if (b == null) return null;

        float scale = Math.min(1f, (float) maxSide / Math.max(b.getWidth(), b.getHeight()));
        if (scale < 1f) {
            b = Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * scale),
                    Math.round(b.getHeight() * scale), true);
        }
        return b;
    }

    /** A rounded square with the first letter of a title: shown when a course has no picture yet. */
    public static Bitmap tile(String title, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);

        String text = (title == null || title.trim().length() == 0)
                ? "M" : title.trim().substring(0, 1).toUpperCase();

        // Each letter gets its own gradient, so the course list is no longer one flat blue.
        int[][] palette = {
                {0xFF173B8F, 0xFF4D74E0}, {0xFF0F766E, 0xFF34B8A8}, {0xFF7C3AED, 0xFFA78BFA},
                {0xFFC52B43, 0xFFF0707F}, {0xFFB45309, 0xFFF5A524}, {0xFF0369A1, 0xFF38BDF8}};
        int[] pair = palette[Math.abs(text.charAt(0)) % palette.length];

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new android.graphics.LinearGradient(0, 0, size, size,
                pair[0], pair[1], Shader.TileMode.CLAMP));
        float r = size * 0.26f;
        canvas.drawRoundRect(new RectF(0, 0, size, size), r, r, bg);

        // Soft highlight circle in the corner.
        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        glow.setColor(0x24FFFFFF);
        canvas.save();
        canvas.clipRect(0, 0, size, size);
        canvas.drawCircle(size * 0.95f, size * 0.05f, size * 0.42f, glow);
        canvas.restore();

        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(Color.WHITE);
        tp.setTextSize(size * 0.46f);
        tp.setFakeBoldText(true);
        tp.setTextAlign(Paint.Align.CENTER);
        float y = size / 2f - (tp.descent() + tp.ascent()) / 2f;
        canvas.drawText(text, size / 2f, y, tp);
        return out;
    }

    /**
     * Like decodeScaled, but also turns the picture upright if the phone stored it sideways
     * (only the three plain rotations are handled; mirrored photos are left as they are).
     */
    public static Bitmap decodeOriented(ContentResolver cr, Uri uri, int maxSide) throws IOException {
        Bitmap b = decodeScaled(cr, uri, maxSide);
        if (b == null) return null;

        int orientation = 1;
        InputStream in = cr.openInputStream(uri);
        try {
            if (in != null) orientation = ExifUtil.orientation(in);
        } finally {
            if (in != null) in.close();
        }
        float degrees = 0;
        if (orientation == 3) degrees = 180;
        else if (orientation == 6) degrees = 90;
        else if (orientation == 8) degrees = 270;
        if (degrees == 0) return b;

        Matrix m = new Matrix();
        m.postRotate(degrees);
        Bitmap rotated = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        if (rotated != b) b.recycle();
        return rotated;
    }

    public static byte[] toJpeg(Bitmap b, int quality) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, quality, out);
        return out.toByteArray();
    }

    public static void saveJpeg(Bitmap b, File file) {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(file);
            b.compress(Bitmap.CompressFormat.JPEG, 90, fos);
        } catch (IOException ignored) {
        } finally {
            try {
                if (fos != null) fos.close();
            } catch (IOException ignored) {
            }
        }
    }
}
