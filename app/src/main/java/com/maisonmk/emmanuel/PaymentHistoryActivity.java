package com.maisonmk.emmanuel;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** Lumicash payment history: status, receipt fields, refresh/retry. */
public class PaymentHistoryActivity extends MkActivity {

    private Session session;
    private LinearLayout list;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_payment_history);
        list = (LinearLayout) findViewById(R.id.list);
        Anim.listTransition(list);
        tvEmpty = (TextView) findViewById(R.id.tvEmpty);
        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        load();
    }

    private void load() {
        tvEmpty.setVisibility(View.GONE);
        list.removeAllViews();
        list.addView(new SkeletonView(this, SkeletonView.LIST).withInset(0));
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("payments.php", token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            render(r.optJSONArray("payments"));
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            list.removeAllViews();
                            tvEmpty.setVisibility(View.VISIBLE);
                            tvEmpty.setText(e.getMessage() != null ? e.getMessage() : "Could not load payments.");
                        }
                    });
                }
            }
        }).start();
    }

    private void render(JSONArray arr) {
        list.removeAllViews();
        if (arr == null || arr.length() == 0) {
            tvEmpty.setText("No payments yet. Your Premium payments will appear here.");
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvEmpty.setVisibility(View.GONE);
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject p = arr.optJSONObject(i);
            if (p == null) continue;
            list.addView(card(p));
        }
    }

    private View card(final JSONObject p) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int pad = dp(14);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        String status = p.optString("status", "");
        TextView tStatus = label(statusLabel(status), 15, true);
        tStatus.setTextColor(statusColor(status));
        card.addView(tStatus);

        card.addView(label(amountOf(p) + " · " + methodOf(p), 14, false));
        card.addView(label("Order: " + p.optString("order_id", ""), 12, false));
        String phone = p.optString("phone", "");
        if (phone.length() > 0) card.addView(label("Phone: " + phone, 12, false));
        String ref = p.optString("transaction_ref", "");
        if (ref.length() > 0) card.addView(label("Receipt: " + ref, 12, false));
        card.addView(label(p.optString("created_at", ""), 11, false));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = dp(8);
        actions.setLayoutParams(alp);

        Button refresh = new Button(this);
        refresh.setText("Refresh status");
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshOrder(p.optString("order_id", ""));
            }
        });
        actions.addView(refresh, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (p.optBoolean("can_retry", false)) {
            Button retry = new Button(this);
            retry.setText("Retry payment");
            retry.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(PaymentHistoryActivity.this, PremiumActivity.class));
                }
            });
            actions.addView(retry, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        card.addView(actions);
        if ("COMPLETED".equals(status)) {
            Button receipt = new Button(this);
            receipt.setText("View receipt");
            receipt.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showReceipt(p);
                }
            });
            card.addView(receipt);
        }
        return card;
    }

    private void refreshOrder(final String orderId) {
        if (orderId.length() == 0) return;
        Toast.makeText(this, LanguageManager.tr(this, "Checking…"), Toast.LENGTH_SHORT).show();
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("action", "refresh");
                    f.put("order_id", orderId);
                    final JSONObject r = ApiClient.post("payments.php", token, f);
                    JSONObject user = r.optJSONObject("user");
                    if (user != null) session.saveUser(user);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(PaymentHistoryActivity.this, LanguageManager.tr(PaymentHistoryActivity.this, "Status: ") + r.optJSONObject("payment").optString("status", ""),
                                    Toast.LENGTH_SHORT).show();
                            load();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(PaymentHistoryActivity.this, LanguageManager.tr(PaymentHistoryActivity.this, e.getMessage() != null ? e.getMessage() : "Failed") ,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private static String amountOf(JSONObject p) {
        String text = p.optString("amount_text", "");
        return text.length() > 0 ? text : formatAmount(p.optInt("amount_bif", 0)) + " BIF";
    }

    private static String methodOf(JSONObject p) {
        return p.optString("method", "Lumicash");
    }

    private void showReceipt(JSONObject p) {
        final String text = "MAISON MK - PAYMENT RECEIPT\n\n"
                + "Status: PAID\n"
                + "Item: Premium access\n"
                + "Amount: " + amountOf(p) + "\n"
                + "Method: " + methodOf(p) + "\n"
                + "Date: " + p.optString("created_at") + "\n"
                + "Name: " + session.name() + "\n"
                + "Email: " + session.email() + "\n"
                + "Order: " + p.optString("order_id") + "\n"
                + "Reference: " + p.optString("transaction_ref", "-");
        new android.app.AlertDialog.Builder(this)
                .setMessage(text)
                .setNegativeButton("Close", null)
                .setPositiveButton("Share", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        Intent i = new Intent(Intent.ACTION_SEND);
                        i.setType("text/plain");
                        i.putExtra(Intent.EXTRA_TEXT, text);
                        startActivity(Intent.createChooser(i, "Share receipt"));
                    }
                })
                .show();
    }

    private static String statusLabel(String s) {
        if ("COMPLETED".equals(s)) return "Paid";
        if ("REQUIRES_REVIEW".equals(s)) return "Under review";
        if ("FAILED".equals(s)) return "Failed";
        if ("PROCESSING".equals(s) || "PENDING_PAYMENT".equals(s)) return "Processing";
        return s.length() == 0 ? "Unknown" : s;
    }

    private int statusColor(String s) {
        if ("COMPLETED".equals(s)) return getResources().getColor(R.color.free_green);
        if ("FAILED".equals(s)) return getResources().getColor(R.color.accent);
        if ("REQUIRES_REVIEW".equals(s)) return getResources().getColor(R.color.pro_gold);
        return getResources().getColor(R.color.text_dark);
    }

    private static String formatAmount(int n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder();
        int c = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            if (c > 0 && c % 3 == 0) b.insert(0, ',');
            b.insert(0, s.charAt(i));
            c++;
        }
        return b.toString();
    }

    private TextView label(String text, float size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(getResources().getColor(R.color.text_dark));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(2);
        t.setLayoutParams(lp);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
