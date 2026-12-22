package com.maisonmk.emmanuel;

import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

/** Two steps: 1) ask for the email, 2) enter the emailed code and a new password. */
public class ForgotPasswordActivity extends MkActivity {

    private LinearLayout stepEmail;
    private LinearLayout stepReset;
    private EditText etEmail;
    private EditText etCode;
    private EditText etPassword;
    private EditText etConfirm;
    private Button btnSend;
    private Button btnReset;
    private TextView tvInfo;
    private TextView tvResend;
    private CountDownTimer timer;

    private String email = "";
    private boolean resendReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot);
        Anim.cascadeScreen(this);

        stepEmail = (LinearLayout) findViewById(R.id.stepEmail);
        stepReset = (LinearLayout) findViewById(R.id.stepReset);
        etEmail = (EditText) findViewById(R.id.etEmail);
        etCode = (EditText) findViewById(R.id.etCode);
        etPassword = (EditText) findViewById(R.id.etPassword);
        PasswordEye.attach(etPassword);
        etConfirm = (EditText) findViewById(R.id.etConfirm);
        PasswordEye.attach(etConfirm);
        btnSend = (Button) findViewById(R.id.btnSend);
        btnReset = (Button) findViewById(R.id.btnReset);
        tvInfo = (TextView) findViewById(R.id.tvInfo);
        tvResend = (TextView) findViewById(R.id.tvResend);
        TextView tvBack = (TextView) findViewById(R.id.tvBack);
        TextView tvChangeEmail = (TextView) findViewById(R.id.tvChangeEmail);

        String prefill = getIntent().getStringExtra("email");
        if (prefill != null) {
            etEmail.setText(prefill);
        }

        tvBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestCode(true);
            }
        });

        tvResend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (resendReady) {
                    requestCode(false);
                }
            }
        });

        tvChangeEmail.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (timer != null) timer.cancel();
                stepReset.setVisibility(View.GONE);
                stepEmail.setVisibility(View.VISIBLE);
            }
        });

        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetPassword();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }

    /** Step 1: ask the server to email a code. */
    private void requestCode(final boolean firstTime) {
        final String typed = etEmail.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(typed).matches()) {
            etEmail.setError(LanguageManager.tr(this, "Enter a valid email"));
            return;
        }

        final Map<String, String> fields = new HashMap<String, String>();
        fields.put("email", typed);

        btnSend.setEnabled(false);
        btnSend.setText("Please wait...");
        resendReady = false;

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    ApiClient.post("forgot_password.php", null, fields);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            email = typed;
                            btnSend.setEnabled(true);
                            btnSend.setText("Send code");
                            tvInfo.setText("If an account exists for " + email
                                    + ", we have sent a 6-digit code. It expires in 15 minutes. "
                                    + "Check your spam folder too.");
                            stepEmail.setVisibility(View.GONE);
                            stepReset.setVisibility(View.VISIBLE);
                            etCode.requestFocus();
                            startCooldown();
                            if (!firstTime) {
                                Toast.makeText(ForgotPasswordActivity.this, LanguageManager.tr(ForgotPasswordActivity.this, "Code sent again"), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            btnSend.setEnabled(true);
                            btnSend.setText("Send code");
                            Toast.makeText(ForgotPasswordActivity.this, LanguageManager.tr(ForgotPasswordActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    /** Step 2: send code + new password. */
    private void resetPassword() {
        String code = etCode.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirm.getText().toString();

        if (code.length() != 6) {
            etCode.setError(LanguageManager.tr(this, "Enter the 6-digit code"));
            return;
        }
        if (password.length() < 6) {
            etPassword.setError(LanguageManager.tr(this, "At least 6 characters"));
            return;
        }
        if (!password.equals(confirm)) {
            etConfirm.setError(LanguageManager.tr(this, "Passwords do not match"));
            return;
        }

        final Map<String, String> fields = new HashMap<String, String>();
        fields.put("email", email);
        fields.put("code", code);
        fields.put("password", password);

        btnReset.setEnabled(false);
        btnReset.setText("Please wait...");

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    ApiClient.post("reset_password.php", null, fields);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(ForgotPasswordActivity.this, LanguageManager.tr(ForgotPasswordActivity.this, "Password changed. Please log in."), Toast.LENGTH_LONG).show();
                            finish();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            btnReset.setEnabled(true);
                            btnReset.setText("Reset password");
                            Toast.makeText(ForgotPasswordActivity.this, LanguageManager.tr(ForgotPasswordActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    /** "Resend code" is locked for 60 seconds after each send. */
    private void startCooldown() {
        if (timer != null) timer.cancel();
        resendReady = false;
        tvResend.setTextColor(Color.parseColor("#5D6478"));
        timer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                tvResend.setText("Resend code (" + (millisUntilFinished / 1000) + "s)");
            }

            @Override
            public void onFinish() {
                resendReady = true;
                tvResend.setText("Resend code");
                tvResend.setTextColor(Color.parseColor("#23409A"));
            }
        }.start();
    }
}
