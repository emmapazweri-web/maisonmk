package com.maisonmk.emmanuel;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Premium activation via Lumicash (BitLibera): request OTP, pay 150,000 BIF, auto-activate.
 */
public class PremiumActivity extends MkActivity {

    public static final String EXTRA_NAME = "name";

    private Session session;
    private TextView tvStatus;
    private EditText etPhone;
    private EditText etOtp;
    private Button btnSendCode;
    private Button btnPayActivate;
    private Button btnRefresh;
    private TextView tvPrice;

    private String otpRequestId = "";
    private String lastPhone = "";

    public static void open(Activity from, String itemName) {
        Intent i = new Intent(from, PremiumActivity.class);
        i.putExtra(EXTRA_NAME, itemName == null ? "" : itemName);
        from.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_premium);

        Anim.cascadeChildren((ViewGroup) findViewById(R.id.tvBack).getParent().getParent(), 0);
        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        String name = getIntent().getStringExtra(EXTRA_NAME);
        TextView tvName = (TextView) findViewById(R.id.tvLockedName);
        if (name != null && name.length() > 0) {
            tvName.setText("Locked: \"" + name + "\"");
        } else {
            tvName.setVisibility(View.GONE);
        }

        tvStatus = (TextView) findViewById(R.id.tvStatus);
        etPhone = (EditText) findViewById(R.id.etPhone);
        etOtp = (EditText) findViewById(R.id.etOtp);
        btnSendCode = (Button) findViewById(R.id.btnSendCode);
        btnPayActivate = (Button) findViewById(R.id.btnPayActivate);
        btnRefresh = (Button) findViewById(R.id.btnRefresh);
        tvPrice = (TextView) findViewById(R.id.tvPrice);
        showPrice(session.premiumPrice());      // last known price, then the current one
        loadPrice();

        View contact = findViewById(R.id.tvContactHelp);
        if (contact != null) {
            contact.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        Intent i = new Intent(Intent.ACTION_SENDTO);
                        i.setData(android.net.Uri.parse("mailto:maisonmk@maisonmk.online"));
                        i.putExtra(Intent.EXTRA_SUBJECT, "Maison MK - payment issue");
                        startActivity(i);
                    } catch (Exception e) {
                        Toast.makeText(PremiumActivity.this, LanguageManager.tr(PremiumActivity.this, "Contact: maisonmk@maisonmk.online"), Toast.LENGTH_LONG).show();
                    }
                }
            });
        }

        // Prefill with profile phone if available
        String phone = session.phone();
        if (phone != null && phone.length() > 0) {
            etPhone.setText(phone.replaceAll("\\D+", "").replaceFirst("^257", ""));
        }

        if (session.isPremium()) {
            status("Your account is already PRO.", 0xFF218765);
            btnSendCode.setEnabled(false);
            btnPayActivate.setEnabled(false);
        }

        if (!session.isPremium()) loadLastPayment();

        findViewById(R.id.btnCrypto).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PremiumActivity.this, CryptoPayActivity.class));
            }
        });

        btnSendCode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestOtp();
            }
        });
        btnPayActivate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activate();
            }
        });
        btnRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshAccount();
            }
        });
        View hist = findViewById(R.id.btnPaymentHistory);
        if (hist != null) {
            hist.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(PremiumActivity.this, PaymentHistoryActivity.class));
                }
            });
        }
    }

    /** "150,000 BIF" */
    public static String formatPrice(long bif) {
        return String.format(java.util.Locale.US, "%,d BIF", bif);
    }

    private void showPrice(long bif) {
        Anim.countUp(tvPrice, bif, " BIF");
        btnPayActivate.setText("Pay " + formatPrice(bif));
    }

    /** Asks the server for the current price (the admin can change it). */
    private void loadPrice() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final long price = ApiClient.get("premium_price.php", token).optLong("price_bif", 0);
                    if (price <= 0) return;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            session.setPremiumPrice(price);
                            showPrice(price);
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private void status(String msg, int color) {
        tvStatus.setText(msg);
        Anim.swap(tvStatus);
        tvStatus.setTextColor(color);
    }

    /** Shows an earlier payment that is still pending or has failed. */
    private void loadLastPayment() {
        final String token = session.token();
        final CharSequence initial = tvStatus.getText();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    org.json.JSONArray a = ApiClient.get("payments.php", token).optJSONArray("payments");
                    if (a == null || a.length() == 0) return;
                    final String s = a.getJSONObject(0).optString("status");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!initial.toString().equals(tvStatus.getText().toString())) return;
                            if ("REQUIRES_REVIEW".equals(s) || "PROCESSING".equals(s)) {
                                status("Last payment is being checked. See Payment history before paying again.", 0xFF9A6700);
                            } else if ("FAILED".equals(s)) {
                                status("Last payment failed. You can try again.", 0xFFB8222F);
                            }
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private void setBusy(boolean busy) {
        btnSendCode.setEnabled(!busy);
        btnPayActivate.setEnabled(!busy);
        btnRefresh.setEnabled(!busy);
    }

    private void requestOtp() {
        final String phone = etPhone.getText().toString().trim();
        if (phone.length() < 8) {
            Anim.shake(etPhone);
            Toast.makeText(this, LanguageManager.tr(this, "Enter your Lumicash number"), Toast.LENGTH_SHORT).show();
            return;
        }
        setBusy(true);
        status("Sending code…", 0xFF23409A);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("phone", phone);
                    final JSONObject r = ApiClient.post("premium_request_otp.php", token, f);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setBusy(false);
                            if (r.optBoolean("already_premium", false)) {
                                onPremiumOk(r.optString("message", "Already PRO."));
                                return;
                            }
                            if (!r.optBoolean("ok", false)) {
                                status(r.optString("message", "Could not send code."), 0xFFB8222F);
                                Toast.makeText(PremiumActivity.this, LanguageManager.tr(PremiumActivity.this, r.optString("message", "Failed")) , Toast.LENGTH_LONG).show();
                                return;
                            }
                            otpRequestId = r.optString("otp_request_id", "");
                            lastPhone = r.optString("phone", phone);
                            status("Code sent. Enter it below, then pay.", 0xFF23409A);
                            etOtp.requestFocus();
                            Toast.makeText(PremiumActivity.this, LanguageManager.tr(PremiumActivity.this, "Code sent to your phone"), Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setBusy(false);
                            String msg = e.getMessage() != null ? e.getMessage() : "Network error";
                            status(msg, 0xFFB8222F);
                            Toast.makeText(PremiumActivity.this, LanguageManager.tr(PremiumActivity.this, msg) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void activate() {
        final String phone = etPhone.getText().toString().trim();
        final String otp = etOtp.getText().toString().trim();
        if (otpRequestId.length() == 0) {
            Anim.shake(btnSendCode);
            Toast.makeText(this, LanguageManager.tr(this, "Request a code first"), Toast.LENGTH_SHORT).show();
            return;
        }
        if (otp.length() < 4) {
            Anim.shake(etOtp);
            Toast.makeText(this, LanguageManager.tr(this, "Enter the SMS code"), Toast.LENGTH_SHORT).show();
            return;
        }
        setBusy(true);
        status("Processing payment…", 0xFF23409A);
        final String token = session.token();
        final String phoneToSend = lastPhone.length() > 0 ? lastPhone : phone;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("phone", phoneToSend);
                    f.put("otp", otp);
                    f.put("otp_request_id", otpRequestId);
                    final JSONObject r = ApiClient.post("premium_activate.php", token, f);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setBusy(false);
                            if (r.optBoolean("ok", false) && (r.optBoolean("premium", false)
                                    || r.optBoolean("already_premium", false))) {
                                JSONObject user = r.optJSONObject("user");
                                if (user != null) {
                                    session.saveUser(user);
                                } else {
                                    // force local premium flag until next profile fetch
                                    try {
                                        org.json.JSONObject u = new org.json.JSONObject();
                                        u.put("name", session.name());
                                        u.put("username", session.username());
                                        u.put("email", session.email());
                                        u.put("phone", session.phone());
                                        u.put("city", session.city());
                                        u.put("profession", session.profession());
                                        u.put("bio", session.bio());
                                        u.put("photo_url", session.photoUrl());
                                        u.put("role", session.role());
                                        u.put("premium", true);
                                        session.saveUser(u);
                                    } catch (Exception ignored) {
                                    }
                                }
                                onPremiumOk(r.optString("message", "Premium activated."));
                                return;
                            }
                            if (r.optBoolean("pending", false)) {
                                status(r.optString("message", "Payment under review. Check later."), 0xFF9A6700);
                                return;
                            }
                            String msg = r.optString("message", "Payment failed.");
                            status(msg, 0xFFB8222F);
                            Toast.makeText(PremiumActivity.this, LanguageManager.tr(PremiumActivity.this, msg) , Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setBusy(false);
                            String msg = e.getMessage() != null ? e.getMessage() : "Network error";
                            // ApiClient may put server message in exception
                            status(msg, 0xFFB8222F);
                            Toast.makeText(PremiumActivity.this, LanguageManager.tr(PremiumActivity.this, msg) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void refreshAccount() {
        setBusy(true);
        status("Checking account…", 0xFF23409A);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("me.php", token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setBusy(false);
                            JSONObject user = r.optJSONObject("user");
                            if (user != null) {
                                session.saveUser(user);
                            }
                            if (session.isPremium()) {
                                onPremiumOk("Premium is active on your account.");
                            } else {
                                status("Not premium yet. Complete the payment above.", 0xFF9A6700);
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setBusy(false);
                            status(e.getMessage() != null ? e.getMessage() : "Check failed", 0xFFB8222F);
                        }
                    });
                }
            }
        }).start();
    }

    private void onPremiumOk(String msg) {
        status(msg, 0xFF218765);
        btnSendCode.setEnabled(false);
        btnPayActivate.setEnabled(false);
        Toast.makeText(this, LanguageManager.tr(this, msg) , Toast.LENGTH_LONG).show();
        // Let caller refresh; go back after a short moment
        tvStatus.postDelayed(new Runnable() {
            @Override
            public void run() {
                setResult(RESULT_OK);
                finish();
            }
        }, 1200);
    }
}
