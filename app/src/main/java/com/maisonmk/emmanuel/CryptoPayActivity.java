package com.maisonmk.emmanuel;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** Premium activation with BTC, BNB, SOL, USDT or TRX through NOWPayments (the server does the work). */
public class CryptoPayActivity extends MkActivity {

    private static final String[] COINS = {"btc", "bnb", "sol", "usdt", "trx"};
    private static final String[] NAMES = {"Bitcoin (BTC)", "BNB (BEP20 / BSC)", "Solana (SOL)",
            "USDT (TRC20 / Tron)", "Tron (TRX)"};
    private static final int[] ICONS = {R.drawable.coin_btc, R.drawable.coin_bnb, R.drawable.coin_sol,
            R.drawable.coin_usdt, R.drawable.coin_trx};

    private Session session;
    private LinearLayout details;
    private TextView tvStatus;
    private boolean busy;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(32));
        page.addView(text("Pay with crypto", 22));
        page.addView(text("Choose a coin", 14));

        for (int i = 0; i < COINS.length; i++) {
            final String coin = COINS[i];
            TextView row = text(NAMES[i], 16);
            row.setCompoundDrawablePadding(dp(14));
            android.graphics.drawable.Drawable icon = getResources().getDrawable(ICONS[i]);
            icon.setBounds(0, 0, dp(36), dp(36));
            row.setCompoundDrawables(icon, null, null, null);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_field);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    create(coin);
                }
            });
            page.addView(row);
        }

        tvStatus = text("", 15);
        page.addView(tvStatus);
        details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        page.addView(details);
        page.addView(button("I have paid - check now", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                check();
            }
        }));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundResource(R.color.background);
        scroll.addView(page);
        setContentView(scroll);
        check();
    }

    private void create(String coin) {
        Map<String, String> f = new HashMap<String, String>();
        f.put("coin", coin);
        request("crypto_create.php", f);
    }

    private void check() {
        request("crypto_status.php", null);
    }

    private void request(final String endpoint, final Map<String, String> fields) {
        if (busy) return;
        busy = true;
        tvStatus.setText("Please wait...");
        if (fields != null) details.removeAllViews();
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                JSONObject answer = null;
                String error = null;
                try {
                    answer = fields == null ? ApiClient.get(endpoint, token)
                            : ApiClient.post(endpoint, token, fields);
                    if (answer.optBoolean("premium")) {
                        JSONObject user = ApiClient.get("me.php", token).optJSONObject("user");
                        if (user != null) session.saveUser(user);
                    }
                } catch (Exception e) {
                    error = e.getMessage();
                }
                final JSONObject r = answer;
                final String problem = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (isFinishing()) return;
                        if (r == null || !r.optBoolean("ok")) {
                            tvStatus.setText(problem != null ? problem
                                    : r == null ? "Network error" : r.optString("message"));
                        } else if (r.optBoolean("premium")) {
                            details.removeAllViews();
                            tvStatus.setText("Premium is active on your account.");
                        } else {
                            show(r.optJSONObject("payment"));
                        }
                    }
                });
            }
        }).start();
    }

    private void show(JSONObject p) {
        details.removeAllViews();
        if (p == null) {
            tvStatus.setText("No payment in progress");
            return;
        }
        String status = p.optString("status");
        String coin = p.optString("coin");
        String name = coin;
        for (int i = 0; i < COINS.length; i++) if (COINS[i].equals(coin)) name = NAMES[i];
        if ("expired".equals(status) || "failed".equals(status) || "refunded".equals(status)) {
            tvStatus.setText("Last payment " + status + ". Choose a coin to start again.");
            return;
        }
        if ("partially_paid".equals(status)) {
            tvStatus.setText("The amount received is too low. Do not pay again; contact maisonmk@maisonmk.online");
            return;
        }
        if (!"waiting".equals(status)) {
            tvStatus.setText("Payment detected (" + status + "). Wait for confirmation, then check again.");
            return;
        }
        tvStatus.setText("Send exactly this amount of " + name + ". Use only this network.");
        copyable("Amount", p.optString("pay_amount"));
        copyable("Address", p.optString("pay_address"));
        String extra = p.optString("extra_id");
        if (extra.length() > 0) copyable("Memo (required)", extra);
    }

    private void copyable(final String label, final String value) {
        details.addView(text(label + "\n" + value, 16));
        details.addView(button("Copy " + label.toLowerCase(java.util.Locale.US), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager c = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                c.setPrimaryClip(ClipData.newPlainText(label, value));
                Toast.makeText(CryptoPayActivity.this, "Copied", Toast.LENGTH_SHORT).show();
            }
        }));
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int sp) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(getResources().getColor(R.color.text_dark));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        t.setLayoutParams(lp);
        return t;
    }

    private Button button(String label, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(action);
        return b;
    }
}
