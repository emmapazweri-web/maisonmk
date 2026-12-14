package com.maisonmk.emmanuel;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/** Lists official completion certificates and opens/shares them. */
public class CertificatesActivity extends MkActivity {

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
        setContentView(R.layout.activity_certificates);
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
                    final JSONObject r = ApiClient.get("certificates.php", token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            render(r.optJSONArray("certificates"));
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            list.removeAllViews();
                            tvEmpty.setVisibility(View.VISIBLE);
                            tvEmpty.setText(e.getMessage() != null ? e.getMessage() : "Could not load certificates.");
                        }
                    });
                }
            }
        }).start();
    }

    private void render(JSONArray arr) {
        list.removeAllViews();
        if (arr == null || arr.length() == 0) {
            tvEmpty.setText("No certificates yet. Complete a course at 100% to receive your official certificat de réussite.");
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvEmpty.setVisibility(View.GONE);
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject c = arr.optJSONObject(i);
            if (c == null) continue;
            list.addView(card(c));
        }
    }

    private View card(final JSONObject c) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int pad = dp(14);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        TextView title = new TextView(this);
        title.setText("Certificat de réussite");
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(getResources().getColor(R.color.primary));
        card.addView(title);

        card.addView(line(c.optString("student_name", "")));
        String course = c.optString("course_title", "");
        if (course.length() > 0) card.addView(line(course));
        card.addView(line("N° " + c.optString("cert_number", "")));
        card.addView(line("Délivré le " + c.optString("issued_at", "")));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = dp(8);
        actions.setLayoutParams(alp);

        Button open = new Button(this);
        open.setText("Open");
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openCert(c);
            }
        });
        actions.addView(open, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button share = new Button(this);
        share.setText("Share");
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareCert(c);
            }
        });
        actions.addView(share, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(actions);
        return card;
    }

    private void openCert(JSONObject c) {
        String url = c.optString("download_url", "");
        if (url.length() == 0) return;
        // Authenticated download via ApiClient into cache then view
        final int id = c.optInt("id", 0);
        final String token = session.token();
        Toast.makeText(this, LanguageManager.tr(this, "Opening…"), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    java.io.File dir = ShareProvider.certsDir(CertificatesActivity.this);
                    if (!dir.exists()) dir.mkdirs();
                    java.io.File dest = new java.io.File(dir, "cert_" + id + ".jpg");
                    ApiClient.downloadToFile("certificate_file.php?id=" + id, token, dest);
                    final Uri uri = ShareProvider.uriFor(CertificatesActivity.this, dest);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Intent i = new Intent(Intent.ACTION_VIEW);
                            i.setDataAndType(uri, "image/jpeg");
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            try {
                                startActivity(i);
                            } catch (Exception e) {
                                Toast.makeText(CertificatesActivity.this, LanguageManager.tr(CertificatesActivity.this, "No app to open image"), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CertificatesActivity.this, LanguageManager.tr(CertificatesActivity.this, e.getMessage() != null ? e.getMessage() : "Download failed") ,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void shareCert(JSONObject c) {
        final int id = c.optInt("id", 0);
        final String token = session.token();
        final String number = c.optString("cert_number", "");
        Toast.makeText(this, LanguageManager.tr(this, "Preparing…"), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    java.io.File dir = ShareProvider.certsDir(CertificatesActivity.this);
                    if (!dir.exists()) dir.mkdirs();
                    java.io.File dest = new java.io.File(dir, "cert_" + id + ".jpg");
                    ApiClient.downloadToFile("certificate_file.php?id=" + id, token, dest);
                    final Uri uri = ShareProvider.uriFor(CertificatesActivity.this, dest);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Intent i = new Intent(Intent.ACTION_SEND);
                            i.setType("image/jpeg");
                            i.putExtra(Intent.EXTRA_STREAM, uri);
                            i.putExtra(Intent.EXTRA_SUBJECT, "Certificat Maison MK " + number);
                            i.putExtra(Intent.EXTRA_TEXT, "Mon certificat de réussite — Maison MK");
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(Intent.createChooser(i, "Share certificate"));
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CertificatesActivity.this, LanguageManager.tr(CertificatesActivity.this, e.getMessage() != null ? e.getMessage() : "Share failed") ,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private TextView line(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text_dark));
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
