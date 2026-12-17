package com.maisonmk.emmanuel;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewTreeObserver;

/** Adds the press effect to every screen's buttons and cards, including ones added later. */
public class MkApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Reminder.schedule(this);
        NotificationHelper.ensureChannel(this);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityStarted(Activity a) {
                final View decor = a.getWindow().getDecorView();
                if (decor.getTag(R.id.press_hooked) != null) return;
                decor.setTag(R.id.press_hooked, Boolean.TRUE);
                final Handler h = new Handler(Looper.getMainLooper());
                final Runnable run = new Runnable() {
                    @Override
                    public void run() {
                        LanguageManager.translateTree(decor, a);
                        Anim.attachPress(decor);
                    }
                };
                decor.getViewTreeObserver().addOnGlobalLayoutListener(
                        new ViewTreeObserver.OnGlobalLayoutListener() {
                            @Override
                            public void onGlobalLayout() {
                                h.removeCallbacks(run);
                                h.postDelayed(run, 120);   // wait until the layout settles
                            }
                        });
            }

            @Override public void onActivityCreated(Activity a, Bundle b) { }
            @Override public void onActivityResumed(Activity a) {
                LanguageManager.translateTree(a.getWindow().getDecorView(), a);
            }
            @Override public void onActivityPaused(Activity a) { }
            @Override public void onActivityStopped(Activity a) { }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
            @Override public void onActivityDestroyed(Activity a) { }
        });
    }
}
