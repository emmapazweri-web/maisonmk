package com.maisonmk.emmanuel;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import java.io.File;

/** Shows the profile picture: from the phone's cache if possible, otherwise downloads it. */
public class AvatarLoader {

    public static File cacheFile(Activity act) {
        return new File(act.getCacheDir(), "avatar.jpg");
    }

    public static void show(final Activity act, final ImageView iv, final Session session) {
        final File cache = cacheFile(act);
        final String url = session.photoUrl();

        if (url.length() == 0) {
            iv.setImageBitmap(ImageUtil.initials(session.name(), 256));
            return;
        }

        if (cache.exists() && url.equals(session.cachedAvatarUrl())) {
            Bitmap cached = BitmapFactory.decodeFile(cache.getAbsolutePath());
            if (cached != null) {
                iv.setImageBitmap(ImageUtil.circle(cached));
                return;
            }
        }

        iv.setImageBitmap(ImageUtil.initials(session.name(), 256));

        new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap downloaded = ApiClient.downloadBitmap(url);
                if (downloaded == null) return;
                ImageUtil.saveJpeg(downloaded, cache);
                session.setCachedAvatarUrl(url);
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!act.isFinishing()) {
                            iv.setImageBitmap(ImageUtil.circle(downloaded));
                        }
                    }
                });
            }
        }).start();
    }
}
