package com.maisonmk.emmanuel;

import androidx.appcompat.app.AppCompatActivity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** Admin: the requests for physical copies. Tap one to change its state. */
public class BookOrdersActivity extends AppCompatActivity {

    private static final String[] STATES = {"new", "confirmed", "delivered", "cancelled"};
    private static final String[] LABELS = {"New", "Confirmed", "Delivered", "Cancelled"};

    private Session session;
    private LinearLayout list;
    private View scroll;
    private View loadingBox;
    private View messageBox;
    private TextView tvMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn() || !session.isAdmin()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_book_orders);
        list = (LinearLayout) findViewById(R.id.listContainer);
        Anim.listTransition(list);
        scroll = findViewById(R.id.scroll);
        loadingBox = findViewById(R.id.loadingBox);
        messageBox = findViewById(R.id.messageBox);
        tvMessage = (TextView) findViewById(R.id.tvMessage);

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnRetry).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load();
            }
        });
        load();
    }

    private void show(boolean loading, boolean message, String msg) {
        loadingBox.setVisibility(loading ? View.VISIBLE : View.GONE);
        messageBox.setVisibility(message ? View.VISIBLE : View.GONE);
        scroll.setVisibility(!loading && !message ? View.VISIBLE : View.GONE);
        if (msg != null) tvMessage.setText(msg);
    }

    private void load() {
        show(true, false, null);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String problem = null;
                JSONArray arr = null;
                try {
                    arr = ApiClient.get("book_orders.php", token).getJSONArray("orders");
                } catch (ApiClient.ApiException e) {
                    problem = e.getMessage();
                } catch (Exception e) {
                    problem = "Unexpected reply from the server.";
                }
                final String err = problem;
                final JSONArray orders = arr;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (err != null) {
                            show(false, true, err + "\nTap to try again.");
                        } else {
                            render(orders);
                        }
                    }
                });
            }
        }).start();
    }

    private void render(JSONArray orders) {
        list.removeAllViews();
        if (orders.length() == 0) {
            show(false, true, "No requests yet.");
            findViewById(R.id.btnRetry).setVisibility(View.GONE);
            return;
        }
        findViewById(R.id.btnRetry).setVisibility(View.VISIBLE);
        for (int i = 0; i < orders.length(); i++) {
            JSONObject o = orders.optJSONObject(i);
            if (o != null) list.addView(buildRow(o));
        }
        show(false, false, null);
    }

    private View buildRow(final JSONObject o) {
        final int id = o.optInt("id");
        String status = o.optString("status", "new");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        TextView tvBook = new TextView(this);
        tvBook.setText(o.optString("book", ""));
        tvBook.setTextSize(16);
        tvBook.setTypeface(null, Typeface.BOLD);
        tvBook.setTextColor(getResources().getColor(R.color.text_dark));
        card.addView(tvBook);

        TextView tvState = new TextView(this);
        tvState.setText(label(status));
        tvState.setTextSize(13);
        tvState.setTypeface(null, Typeface.BOLD);
        tvState.setTextColor(getResources().getColor(
                "delivered".equals(status) ? R.color.free_green
                        : "cancelled".equals(status) ? R.color.accent : R.color.pro_gold));
        card.addView(tvState);

        addLine(card, o.optString("name", "") + "  (" + o.optString("email", "") + ")", null);
        final String phone = o.optString("phone", "");
        addLine(card, "Phone: " + phone, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone))));
                } catch (Exception ignored) {
                }
            }
        });
        addLine(card, "Deliver to: " + o.optString("address", ""), null);
        String note = o.optString("note", "");
        if (note.length() > 0) addLine(card, "Note: " + note, null);
        String when = o.optString("created_at", "");
        addLine(card, when.length() > 16 ? when.substring(0, 16) : when, null);

        TextView change = new TextView(this);
        change.setText("Change state");
        change.setTextSize(13);
        change.setTextColor(getResources().getColor(R.color.primary));
        change.setPadding(0, dp(8), 0, 0);
        change.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseState(id);
            }
        });
        card.addView(change);
        return card;
    }

    private void addLine(LinearLayout card, String text, View.OnClickListener click) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setPadding(0, dp(3), 0, 0);
        if (click != null) {
            t.setTextColor(getResources().getColor(R.color.primary));
            t.setOnClickListener(click);
        } else {
            t.setTextColor(getResources().getColor(R.color.text_muted));
        }
        card.addView(t);
    }

    private static String label(String status) {
        for (int i = 0; i < STATES.length; i++) {
            if (STATES[i].equals(status)) return LABELS[i];
        }
        return status;
    }

    private void chooseState(final int id) {
        new AlertDialog.Builder(this)
                .setTitle("State of this request")
                .setItems(LABELS, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        setState(id, STATES[which]);
                    }
                })
                .show();
    }

    private void setState(final int id, final String state) {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("id", String.valueOf(id));
                    f.put("status", state);
                    ApiClient.post("book_order_status.php", token, f);
                } catch (ApiClient.ApiException e) {
                    err = e.getMessage();
                }
                final String msg = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (msg != null) Toast.makeText(BookOrdersActivity.this, msg, Toast.LENGTH_LONG).show();
                        load();
                    }
                });
            }
        }).start();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
