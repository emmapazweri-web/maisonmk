package com.maisonmk.emmanuel;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;

/** Base activity applying the saved language to every Maison MK screen. */
public abstract class MkActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LanguageManager.wrap(newBase));
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        translateCurrentScreen();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) getWindow().getDecorView().post(new Runnable() {
            @Override public void run() { translateCurrentScreen(); }
        });
    }

    protected final void translateCurrentScreen() {
        View decor = getWindow() == null ? null : getWindow().getDecorView();
        LanguageManager.translateTree(decor, this);
    }
}
