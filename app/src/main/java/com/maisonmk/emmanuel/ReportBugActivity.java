package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Bug report by email: a short summary, details and up to 5 screenshots.
 * The phone's email app opens with everything filled in, ready to send to both developers.
 */
public class ReportBugActivity extends MkActivity {

    private static final int PICK_SHOTS = 201;
    private static final int MAX_SHOTS = 5;

    private Session session;
    private EditText etTitle;
    private EditText etDetails;
    private TextView tvShotsLabel;
    private TextView tvShotsHint;
    private HorizontalScrollView shotsScroll;
    private LinearLayout shotsRow;
    private Button btnAdd;

    // The screenshots copied into our private cache (shared with the mail app by ShareProvider).
    private final List<File> shots = new ArrayList<File>();
    private final List<Bitmap> thumbs = new ArrayList<Bitmap>();
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_report_bug);

        etTitle = (EditText) findViewById(R.id.etBugTitle);
        etDetails = (EditText) findViewById(R.id.etBugDetails);
        tvShotsLabel = (TextView) findViewById(R.id.tvShotsLabel);
        tvShotsHint = (TextView) findViewById(R.id.tvShotsHint);
        shotsScroll = (HorizontalScrollView) findViewById(R.id.shotsScroll);
        shotsRow = (LinearLayout) findViewById(R.id.shotsRow);
        btnAdd = (Button) findViewById(R.id.btnAddShots);
        Button btnSend = (Button) findViewById(R.id.btnSendBug);

        // Remove screenshots left over from an earlier report.
        File[] old = ShareProvider.dir(this).listFiles();
        if (old != null) {
            for (int i = 0; i < old.length; i++) old[i].delete();
        }

        ((TextView) findViewById(R.id.tvBack)).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickShots();
            }
        });

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                send();
            }
        });

        refreshShots();
    }

    private void pickShots() {
        if (busy) return;
        if (shots.size() >= MAX_SHOTS) {
            Toast.makeText(this, LanguageManager.tr(this, "You can attach up to ") + MAX_SHOTS + " screenshots.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        if (Build.VERSION.SDK_INT >= 18) {
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        try {
            startActivityForResult(Intent.createChooser(i, "Choose screenshots"), PICK_SHOTS);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, LanguageManager.tr(this, "No gallery app found."), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_SHOTS || resultCode != RESULT_OK || data == null) return;

        final List<Uri> picked = new ArrayList<Uri>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri u = clip.getItemAt(i).getUri();
                if (u != null) picked.add(u);
            }
        } else if (data.getData() != null) {
            picked.add(data.getData());
        }
        if (picked.isEmpty()) return;

        busy = true;
        btnAdd.setEnabled(false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                int skipped = 0;
                for (int i = 0; i < picked.size(); i++) {
                    if (shots.size() >= MAX_SHOTS) {
                        skipped++;
                        continue;
                    }
                    try {
                        // Keep the screenshot readable but small enough for any mail app.
                        Bitmap full = ImageUtil.decodeOriented(getContentResolver(), picked.get(i), 1600);
                        if (full == null) {
                            skipped++;
                            continue;
                        }
                        File f = new File(ShareProvider.dir(ReportBugActivity.this),
                                "screenshot_" + System.currentTimeMillis() + "_" + i + ".jpg");
                        ImageUtil.saveJpeg(full, f);

                        int max = Math.max(full.getWidth(), full.getHeight());
                        float s = 220f / max;
                        Bitmap thumb = Bitmap.createScaledBitmap(full,
                                Math.max(1, Math.round(full.getWidth() * s)),
                                Math.max(1, Math.round(full.getHeight() * s)), true);
                        if (thumb != full) full.recycle();

                        synchronized (shots) {
                            shots.add(f);
                            thumbs.add(thumb);
                        }
                    } catch (Exception e) {
                        skipped++;
                    }
                }
                final int bad = skipped;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        btnAdd.setEnabled(true);
                        refreshShots();
                        if (bad > 0) {
                            Toast.makeText(ReportBugActivity.this, LanguageManager.tr(ReportBugActivity.this, bad + " picture(s) could not be added (limit is " + MAX_SHOTS + ").") ,
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private void refreshShots() {
        tvShotsLabel.setText("Screenshots (" + shots.size() + "/" + MAX_SHOTS + ")");
        shotsRow.removeAllViews();
        boolean any = shots.size() > 0;
        shotsScroll.setVisibility(any ? View.VISIBLE : View.GONE);
        tvShotsHint.setVisibility(any ? View.VISIBLE : View.GONE);
        btnAdd.setText(any ? "Add more screenshots" : "Add screenshots");

        for (int i = 0; i < thumbs.size(); i++) {
            final int index = i;
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(90), dp(120));
            lp.rightMargin = dp(8);
            iv.setLayoutParams(lp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundResource(R.drawable.bg_card);
            iv.setImageBitmap(thumbs.get(i));
            iv.setContentDescription("Screenshot " + (i + 1));
            iv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmRemove(index);
                }
            });
            shotsRow.addView(iv);
        }
    }

    private void confirmRemove(final int index) {
        new LanguageManager.Builder(this)
                .setMessage("Remove this screenshot?")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Remove", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        synchronized (shots) {
                            if (index < shots.size()) {
                                shots.get(index).delete();
                                shots.remove(index);
                                thumbs.remove(index);
                            }
                        }
                        refreshShots();
                    }
                })
                .show();
    }

    private void send() {
        if (busy) {
            Toast.makeText(this, LanguageManager.tr(this, "Please wait, adding screenshots..."), Toast.LENGTH_SHORT).show();
            return;
        }
        String title = etTitle.getText().toString().trim();
        String details = etDetails.getText().toString().trim();
        if (title.length() == 0) {
            etTitle.setError(LanguageManager.tr(this, "Write a short summary"));
            etTitle.requestFocus();
            return;
        }
        if (details.length() == 0) {
            etDetails.setError(LanguageManager.tr(this, "Describe what happened"));
            etDetails.requestFocus();
            return;
        }

        String subject = "[Maison MK bug] " + title;
        String body = details
                + "\n\n----------------------------------------\n"
                + "App: Maison MK " + versionName() + "\n"
                + "Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "Phone: " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + "Account: " + session.email() + "\n"
                + "Screenshots attached: " + shots.size() + "\n";

        Intent intent;
        if (shots.size() == 0) {
            intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
        } else {
            intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            intent.setType("message/rfc822");
        }
        intent.putExtra(Intent.EXTRA_EMAIL, SettingsActivity.DEV_EMAILS);
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_TEXT, body);

        ArrayList<Uri> uris = new ArrayList<Uri>();
        for (int i = 0; i < shots.size(); i++) uris.add(ShareProvider.uriFor(shots.get(i)));

        if (uris.size() > 0) {
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
            ClipData clip = ClipData.newUri(getContentResolver(), "screenshots", uris.get(0));
            for (int i = 1; i < uris.size(); i++) clip.addItem(new ClipData.Item(uris.get(i)));
            intent.setClipData(clip);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            // Give every mail app that could handle this permission to read the screenshots.
            List<ResolveInfo> apps = getPackageManager().queryIntentActivities(intent, 0);
            for (int a = 0; a < apps.size(); a++) {
                String pkg = apps.get(a).activityInfo.packageName;
                for (int i = 0; i < uris.size(); i++) {
                    try {
                        grantUriPermission(pkg, uris.get(i), Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        try {
            startActivity(Intent.createChooser(intent, "Send report with"));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, LanguageManager.tr(this, "No email app found on this phone. Please write to ")
                    + SettingsActivity.DEV_EMAILS[0] + " directly.", Toast.LENGTH_LONG).show();
        }
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
