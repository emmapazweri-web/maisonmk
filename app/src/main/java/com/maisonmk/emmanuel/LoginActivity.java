package com.maisonmk.emmanuel;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends MkActivity {

    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private Session session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (session.isLoggedIn()) {
            openDashboard();
            return;
        }

        setContentView(R.layout.activity_login);
        Anim.cascadeScreen(this);

        etEmail = (EditText) findViewById(R.id.etEmail);
        etPassword = (EditText) findViewById(R.id.etPassword);
        PasswordEye.attach(etPassword);
        btnLogin = (Button) findViewById(R.id.btnLogin);
        TextView tvGoRegister = (TextView) findViewById(R.id.tvGoRegister);
        TextView tvLanguage = (TextView) findViewById(R.id.tvLanguage);
        tvLanguage.setText(LanguageManager.languageButtonLabel(this));
        tvLanguage.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { LanguageManager.showLanguagePicker(LoginActivity.this); }
        });

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });

        TextView tvForgot = (TextView) findViewById(R.id.tvForgot);
        tvForgot.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
                i.putExtra("email", etEmail.getText().toString().trim());
                startActivity(i);
            }
        });

        tvGoRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            }
        });
    }

    private void attemptLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.length() == 0) {
            etEmail.setError(LanguageManager.tr(this, "Enter your email"));
            return;
        }
        if (password.length() == 0) {
            etPassword.setError(LanguageManager.tr(this, "Enter your password"));
            return;
        }

        final Map<String, String> fields = new HashMap<String, String>();
        fields.put("email", email);
        fields.put("password", password);

        setBusy(true);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.post("login.php", null, fields);
                    session.saveLogin(r.getString("token"), r.getJSONObject("user"));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            openDashboard();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    showError(e.getMessage());
                } catch (Exception e) {
                    showError("Unexpected reply from the server.");
                }
            }
        }).start();
    }

    private void showError(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                setBusy(false);
                Toast.makeText(LoginActivity.this, LanguageManager.tr(LoginActivity.this, message) , Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setBusy(boolean busy) {
        btnLogin.setEnabled(!busy);
        btnLogin.setText(busy ? "Please wait..." : getString(R.string.btn_login));
    }

    private void openDashboard() {
        Intent i = new Intent(this, DashboardActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
