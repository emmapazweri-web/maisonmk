package com.maisonmk.emmanuel;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Movie;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** Plays the logo animation once when the app is opened, then goes to Login. */
public class SplashActivity extends Activity {

    private static final int FALLBACK_MS = 3000;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable openApp = new Runnable() {
        @Override
        public void run() {
            Intent next = new Intent(SplashActivity.this, LoginActivity.class);
            if (getIntent().getExtras() != null) next.putExtras(getIntent().getExtras());
            startActivity(next);
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }
    };
    private int duration = FALLBACK_MS;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Movie movie = loadGif();
        if (movie != null && movie.duration() > 0) duration = movie.duration();
        GifView view = new GifView(this, movie);
        view.setBackgroundColor(Color.BLACK);
        setContentView(view);
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.postDelayed(openApp, duration);
    }

    @Override
    protected void onStop() {
        // Leaving during the animation must not open Login in the background.
        handler.removeCallbacks(openApp);
        super.onStop();
    }

    private Movie loadGif() {
        try (InputStream in = getResources().openRawResource(R.raw.splash)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            byte[] data = out.toByteArray();
            return Movie.decodeByteArray(data, 0, data.length);
        } catch (Exception e) {
            return null;
        }
    }

    /** Draws the GIF centred, scaled to fit the screen (works from Android 5). */
    private static class GifView extends View {
        private final Movie movie;
        private long start;

        GifView(Context context, Movie movie) {
            super(context);
            this.movie = movie;
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (movie == null || movie.width() == 0 || movie.duration() == 0) return;
            long now = SystemClock.uptimeMillis();
            if (start == 0) start = now;
            int time = (int) Math.min(now - start, movie.duration() - 1);
            movie.setTime(time);
            float scale = Math.min((float) getWidth() / movie.width(),
                    (float) getHeight() / movie.height());
            canvas.translate((getWidth() - movie.width() * scale) / 2f,
                    (getHeight() - movie.height() * scale) / 2f);
            canvas.scale(scale, scale);
            movie.draw(canvas, 0, 0);
            if (time < movie.duration() - 1) invalidate();
        }
    }
}
