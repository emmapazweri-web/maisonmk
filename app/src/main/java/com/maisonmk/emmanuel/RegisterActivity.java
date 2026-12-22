package com.maisonmk.emmanuel;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends MkActivity {

    private EditText etName;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etConfirm;
    private Button btnRegister;
    private Session session;
    private TextView tvCountry;
    private String countryCode = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        Anim.cascadeScreen(this);

        session = new Session(this);

        etName = (EditText) findViewById(R.id.etName);
        etEmail = (EditText) findViewById(R.id.etEmail);
        etPassword = (EditText) findViewById(R.id.etPassword);
        PasswordEye.attach(etPassword);
        etConfirm = (EditText) findViewById(R.id.etConfirm);
        PasswordEye.attach(etConfirm);
        btnRegister = (Button) findViewById(R.id.btnRegister);
        TextView tvGoLogin = (TextView) findViewById(R.id.tvGoLogin);
        TextView tvLanguage = (TextView) findViewById(R.id.tvLanguage);
        tvLanguage.setText(LanguageManager.languageButtonLabel(this));
        tvLanguage.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { LanguageManager.showLanguagePicker(RegisterActivity.this); }
        });

        tvCountry = (TextView) findViewById(R.id.tvCountry);
        tvCountry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickCountry();
            }
        });

        setupAgreement((TextView) findViewById(R.id.tvAgree));

        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptRegister();
            }
        });

        tvGoLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    /** "By registering you agree to the Terms of Service and the Privacy Policy" with two links. */
    private void setupAgreement(TextView tv) {
        String pre = "By registering you agree to the ";
        String mid = " and the ";
        String end = ".";
        String terms = LanguageManager.tr(this, "Terms of Service");
        String privacy = LanguageManager.tr(this, "Privacy Policy");
        String language = LanguageManager.getLanguage(this);
        if ("fr".equals(language)) {
            pre = "En vous inscrivant, vous acceptez les "; mid = " et la ";
        } else if ("sw".equals(language)) {
            pre = "Kwa kujisajili, unakubali "; mid = " na ";
        } else if ("rn".equals(language)) {
            pre = "Mu kwiyandikisha, wemera "; mid = " hamwe n'";
        }
        SpannableString s = new SpannableString(pre + terms + mid + privacy + end);

        int a = pre.length();
        int b = a + terms.length();
        int c = b + mid.length();
        int d = c + privacy.length();
        s.setSpan(legalLink(LegalActivity.PAGE_TERMS), a, b, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(legalLink(LegalActivity.PAGE_PRIVACY), c, d, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        tv.setText(s);
        tv.setMovementMethod(LinkMovementMethod.getInstance());
    }

    private ClickableSpan legalLink(final String page) {
        return new ClickableSpan() {
            @Override
            public void onClick(View widget) {
                Intent i = new Intent(RegisterActivity.this, LegalActivity.class);
                i.putExtra(LegalActivity.EXTRA_PAGE, page);
                startActivity(i);
            }

            @Override
            public void updateDrawState(TextPaint ds) {
                ds.setColor(0xFF23409A);
                ds.setUnderlineText(true);
            }
        };
    }

    private void attemptRegister() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirm.getText().toString();

        if (name.length() < 2) {
            etName.setError(LanguageManager.tr(this, "Enter your full name"));
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(LanguageManager.tr(this, "Enter a valid email"));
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

        if (countryCode.length() == 0) {
            Toast.makeText(this, LanguageManager.tr(this, "Select your country"), Toast.LENGTH_SHORT).show();
            pickCountry();
            return;
        }

        final Map<String, String> fields = new HashMap<String, String>();
        fields.put("country", countryCode);
        fields.put("name", name);
        fields.put("email", email);
        fields.put("password", password);

        setBusy(true);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.post("register.php", null, fields);
                    session.saveLogin(r.getString("token"), r.getJSONObject("user"));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(RegisterActivity.this, LanguageManager.tr(RegisterActivity.this, "Welcome to Maison MK!"), Toast.LENGTH_LONG).show();
                            Intent i = new Intent(RegisterActivity.this, DashboardActivity.class);
                            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(i);
                            finish();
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

    /** A searchable list: type a name or a dialling code. */
    private void pickCountry() {
        final android.widget.EditText search = new android.widget.EditText(this);
        search.setHint("Search");
        search.setSingleLine(true);
        final android.widget.ListView list = new android.widget.ListView(this);
        final java.util.ArrayList<String> rows = new java.util.ArrayList<String>();
        final java.util.ArrayList<String> codes = new java.util.ArrayList<String>();
        final android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>(
                this, android.R.layout.simple_list_item_1, rows);
        list.setAdapter(adapter);

        final Runnable filter = new Runnable() {
            @Override
            public void run() {
                String q = search.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
                rows.clear();
                codes.clear();
                for (String entry : Countries.ALL) {
                    String[] p = entry.split("\\|");
                    if ((p[0] + " " + p[2]).toLowerCase(java.util.Locale.ROOT).contains(q)) {
                        rows.add(p[0] + " (" + p[2] + ")");
                        codes.add(p[1]);
                    }
                }
                adapter.notifyDataSetChanged();
            }
        };
        filter.run();
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { filter.run(); }
            @Override public void afterTextChanged(android.text.Editable s) { }
        });

        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.addView(search);
        box.addView(list);
        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle(LanguageManager.tr(this, "Select your country"))
                .setView(box)
                .create();
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View v, int position, long id) {
                countryCode = codes.get(position);
                tvCountry.setText(rows.get(position));
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    private void showError(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                setBusy(false);
                Toast.makeText(RegisterActivity.this, LanguageManager.tr(RegisterActivity.this, message) , Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setBusy(boolean busy) {
        btnRegister.setEnabled(!busy);
        btnRegister.setText(busy ? "Please wait..." : getString(R.string.btn_register));
    }
}
