package com.maisonmk.emmanuel;

import android.app.Activity;
import android.graphics.Bitmap;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Loads a picture from the web into an ImageView, with a small memory cache. */
public class ImageLoader {

    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>(Math.max(2 * 1024 * 1024,
                    (int) (Runtime.getRuntime().maxMemory() / 8))) {
                @Override
                protected int sizeOf(String key, Bitmap b) {
                    return b.getRowBytes() * b.getHeight();
                }
            };

    // A few downloads at a time, so a long list doesn't open dozens of connections.
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);

    /**
     * Shows "placeholder" first (can be null), then the real picture when it arrives.
     * maxSide = the biggest size in pixels worth keeping in memory.
     */
    public static void load(final Activity act, final ImageView iv, final String url,
                            final int maxSide, Bitmap placeholder) {
        final String key = maxSide + "|" + url;
        iv.setTag(key);

        Bitmap hit = CACHE.get(key);
        if (hit != null) {
            iv.setImageBitmap(hit);
            return;
        }
        if (placeholder != null) iv.setImageBitmap(placeholder);

        POOL.execute(new Runnable() {
            @Override
            public void run() {
                final Bitmap b = ApiClient.downloadBitmapScaled(url, maxSide);
                if (b == null) return;
                CACHE.put(key, b);
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        // Only show it if this ImageView still wants this picture.
                        if (!act.isFinishing() && key.equals(iv.getTag())) {
                            iv.setImageBitmap(b);
                        }
                    }
                });
            }
        });
    }

    /** Same as load(), but the picture is cropped to a circle (profile pictures in the chat). */
    public static void loadCircle(final Activity act, final ImageView iv, final String url,
                                  final int maxSide, Bitmap placeholder) {
        final String key = "c" + maxSide + "|" + url;
        iv.setTag(key);

        Bitmap hit = CACHE.get(key);
        if (hit != null) {
            iv.setImageBitmap(hit);
            return;
        }
        if (placeholder != null) iv.setImageBitmap(placeholder);

        POOL.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap raw = ApiClient.downloadBitmapScaled(url, maxSide);
                if (raw == null) return;
                final Bitmap b = ImageUtil.circle(raw);
                CACHE.put(key, b);
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!act.isFinishing() && key.equals(iv.getTag())) {
                            iv.setImageBitmap(b);
                        }
                    }
                });
            }
        });
    }
}
