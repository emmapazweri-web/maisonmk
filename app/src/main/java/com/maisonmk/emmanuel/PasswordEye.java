package com.maisonmk.emmanuel;

import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;

/** Puts an eye at the right of a password box; tapping it shows or hides the text. */
final class PasswordEye {

    static void attach(final EditText field) {
        field.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_eye, 0);
        field.setOnTouchListener(new View.OnTouchListener() {
            private boolean visible;
            private boolean pressedEye;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int eyeWidth = (int) (48 * v.getResources().getDisplayMetrics().density);
                boolean onEye = event.getX() >= v.getWidth() - eyeWidth;
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    pressedEye = onEye;
                    return onEye;
                }
                if (!pressedEye) return false;
                if (event.getAction() == MotionEvent.ACTION_UP && onEye) {
                    visible = !visible;
                    int cursor = field.getSelectionEnd();
                    field.setTransformationMethod(visible
                            ? HideReturnsTransformationMethod.getInstance()
                            : PasswordTransformationMethod.getInstance());
                    if (cursor >= 0) field.setSelection(cursor);
                    field.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                            visible ? R.drawable.ic_eye_off : R.drawable.ic_eye, 0);
                }
                return true;
            }
        });
    }
}
