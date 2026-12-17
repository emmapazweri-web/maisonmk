package com.maisonmk.emmanuel;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** "Update app" screen for everyone; the administrator also publishes new APKs here. */
public class AppUpdateActivity extends Activity {

    private static final int PICK_APK = 41;
    private static boolean offered = false;

    private Session session;
    private TextView title, subtitle, notes, button, later, publish;
    private EditText notesInput;
    private CheckBox required;
    private ClipDrawable fill;
    private JSONObject update;
    private File ready;
    private boolean busy, mustUpdate;

    /** Opens this screen once per app start when a newer version is published. */
    static void check(final Activity a) {
        final Session s = new Session(a);
        if (offered || !s.isLoggedIn()) return;
        new Thread(() -> {
            try {
                JSONObject u = ApiClient.get("app_update.php", s.token()).optJSONObject("update");
                if (u == null || u.optInt("version_code") <= versionCode(a)) return;
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || offered) return;
                    offered = true;
                    a.startActivity(new Intent(a, AppUpdateActivity.class));
                });
            } catch (Exception ignored) {
            }
        }).start();
    }

    static int versionCode(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private TextView text(LinearLayout parent, String value, int sp, int colorRes, boolean bold, int top) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(getResources().getColor(colorRes));
        t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        parent.addView(t, p);
        return t;
    }

    private TextView pill(LinearLayout parent, String value, int top) {
        TextView t = text(parent, value, 16, R.color.card, true, top);
        t.setBackground(round(getResources().getColor(R.color.primary), 28));
        t.setPadding(dp(16), dp(16), dp(16), dp(16));
        return t;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(getResources().getColor(R.color.background));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(48), dp(24), dp(32));
        scroll.addView(root);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.emo_rocket);
        icon.setBackground(round(getResources().getColor(R.color.primary_soft), 60));
        icon.setPadding(dp(28), dp(28), dp(28), dp(28));
        root.addView(icon, new LinearLayout.LayoutParams(dp(120), dp(120)));
        icon.animate().translationY(-dp(8)).setDuration(700).withEndAction(() ->
                icon.animate().translationY(0).setDuration(700));

        title = text(root, "Checking for updates...", 24, R.color.text_dark, true, 24);
        subtitle = text(root, "", 14, R.color.text_muted, false, 6);
        notes = text(root, "", 15, R.color.text_dark, false, 20);
        notes.setGravity(Gravity.START);
        notes.setBackground(round(getResources().getColor(R.color.card), 16));
        notes.setPadding(dp(18), dp(16), dp(18), dp(16));
        notes.setVisibility(View.GONE);

        button = pill(root, "Update now", 24);
        fill = new ClipDrawable(round(getResources().getColor(R.color.primary), 28),
                Gravity.START, ClipDrawable.HORIZONTAL);
        button.setBackground(new LayerDrawable(new android.graphics.drawable.Drawable[]{
                round(getResources().getColor(R.color.primary_mid), 28), fill}));
        button.setPadding(dp(16), dp(16), dp(16), dp(16));
        fill.setLevel(10000);
        button.setVisibility(View.GONE);
        button.setOnClickListener(v -> {
            if (busy) return;
            if (ready != null) install();
            else download();
        });
        later = text(root, "Later", 15, R.color.text_muted, false, 8);
        later.setPadding(dp(12), dp(12), dp(12), dp(12));
        later.setOnClickListener(v -> finish());

        if (session.isAdmin()) {
            text(root, "Publish a new version", 17, R.color.text_dark, true, 36);
            notesInput = new EditText(this);
            notesInput.setHint("What is new in this version?");
            notesInput.setMinLines(3);
            notesInput.setGravity(Gravity.TOP);
            notesInput.setTextColor(getResources().getColor(R.color.text_dark));
            notesInput.setBackground(round(getResources().getColor(R.color.card), 16));
            notesInput.setPadding(dp(16), dp(14), dp(16), dp(14));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.topMargin = dp(12);
            root.addView(notesInput, p);
            required = new CheckBox(this);
            required.setText("Required update (students cannot skip)");
            required.setTextColor(getResources().getColor(R.color.text_muted));
            root.addView(required);
            publish = pill(root, "Choose APK and publish", 12);
            publish.setOnClickListener(v -> {
                if (busy) return;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("*/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(i, "Choose APK"), PICK_APK);
            });
        }
        setContentView(scroll);
        load();
    }

    private void load() {
        new Thread(() -> {
            try {
                final JSONObject u = ApiClient.get("app_update.php", session.token()).optJSONObject("update");
                runOnUiThread(() -> show(u));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    title.setText("Could not check");
                    subtitle.setText(e.getMessage());
                });
            }
        }).start();
    }

    private void show(JSONObject u) {
        int mine = versionCode(this);
        if (u == null || u.optInt("version_code") <= mine) {
            title.setText("You are up to date");
            subtitle.setText("Installed build " + mine);
            button.setVisibility(View.GONE);
            notes.setVisibility(View.GONE);
            later.setText("Close");
            return;
        }
        update = u;
        mustUpdate = u.optBoolean("required") && !session.isAdmin();
        title.setText("A new version is ready");
        subtitle.setText("Version " + u.optString("version_name") + "  \u2022  "
                + String.format(java.util.Locale.US, "%.1f MB", u.optLong("size") / 1048576.0));
        if (u.optString("notes").length() > 0) {
            notes.setText(u.optString("notes"));
            notes.setVisibility(View.VISIBLE);
        }
        button.setVisibility(View.VISIBLE);
        later.setVisibility(mustUpdate ? View.GONE : View.VISIBLE);
    }

    private void download() {
        busy = true;
        fill.setLevel(0);
        button.setText("Downloading...");
        new Thread(() -> {
            try {
                File dest = new File(ShareProvider.updatesDir(this), "update.apk");
                final int[] last = {-1};
                ApiClient.downloadUrlToFile(update.optString("url"), dest, (got, total) -> {
                    final int pct = total > 0 ? (int) (got * 100 / total) : 0;
                    if (pct != last[0]) {
                        last[0] = pct;
                        runOnUiThread(() -> {
                            fill.setLevel(pct * 100);
                            button.setText("Downloading " + pct + "%");
                        });
                    }
                    return !isFinishing();
                });
                if (!sha256(dest).equals(update.optString("sha256"))) {
                    dest.delete();
                    throw new Exception("The download was damaged. Please try again.");
                }
                runOnUiThread(() -> {
                    busy = false;
                    ready = dest;
                    fill.setLevel(10000);
                    button.setText("Install update");
                    install();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    busy = false;
                    fill.setLevel(10000);
                    button.setText("Try again");
                    toast(e.getMessage());
                });
            }
        }).start();
    }

    private void install() {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            toast("Allow Maison MK to install updates, then come back and tap Install.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        Intent i = new Intent(Intent.ACTION_VIEW);
        Uri uri = Build.VERSION.SDK_INT >= 24 ? ShareProvider.uriFor(ready) : Uri.fromFile(ready);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (Exception e) {
            toast("Could not open the installer.");
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_APK || result != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        final String what = notesInput.getText().toString().trim();
        final boolean must = required.isChecked();
        busy = true;
        publish.setText("Checking APK...");
        new Thread(() -> {
            File tmp = new File(getCacheDir(), "publish.apk");
            String message;
            try {
                try (InputStream in = getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }
                PackageInfo apk = getPackageManager().getPackageArchiveInfo(
                        tmp.getPath(), PackageManager.GET_SIGNATURES);
                if (apk == null || !getPackageName().equals(apk.packageName)) {
                    throw new Exception("This is not a Maison MK APK.");
                }
                Signature[] mine = getPackageManager().getPackageInfo(
                        getPackageName(), PackageManager.GET_SIGNATURES).signatures;
                if (apk.signatures != null && !Arrays.equals(mine, apk.signatures)) {
                    throw new Exception("This APK has a different signature; phones could not install it.");
                }
                Map<String, String> f = new HashMap<String, String>();
                f.put("version_code", String.valueOf(apk.versionCode));
                f.put("version_name", apk.versionName);
                f.put("notes", what);
                f.put("required", must ? "1" : "0");
                final int[] last = {-1};
                ApiClient.postMultipart("app_update.php", session.token(), f, "apk", "app.apk",
                        "application/vnd.android.package-archive", new FileInputStream(tmp), tmp.length(),
                        (sent, total) -> {
                            final int pct = (int) (sent * 100 / total);
                            if (pct != last[0]) {
                                last[0] = pct;
                                runOnUiThread(() -> publish.setText("Uploading " + pct + "%"));
                            }
                            return true;
                        });
                message = "Published version " + apk.versionName + ". Students are being notified.";
            } catch (Exception e) {
                message = e.getMessage();
            }
            tmp.delete();
            final String done = message;
            runOnUiThread(() -> {
                busy = false;
                publish.setText("Choose APK and publish");
                toast(done);
                load();
            });
        }).start();
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
        }
        StringBuilder s = new StringBuilder();
        for (byte b : md.digest()) s.append(String.format("%02x", b & 0xff));
        return s.toString();
    }

    private void toast(String m) {
        Toast.makeText(this, LanguageManager.tr(this, m == null ? "Something went wrong." : m),
                Toast.LENGTH_LONG).show();
    }

    @Override
    public void onBackPressed() {
        if (mustUpdate) moveTaskToBack(true);
        else super.onBackPressed();
    }
}
