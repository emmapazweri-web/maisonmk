package com.maisonmk.emmanuel;

import androidx.appcompat.app.AppCompatActivity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

/** Settings: account, contact the developers, report a bug, storage, about, log out. */
public class SettingsActivity extends AppCompatActivity {

    /** The developers' addresses. Used here and by the bug report. */
    public static final String[] DEV_EMAILS = {
            "emmapazweri@gmail.com",
            "tresormayuto1962@gmail.com"
    };

    private Session session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_settings);
        Anim.cascadeScreen(this);

        ((TextView) findViewById(R.id.tvBack)).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.rowEditProfile).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, ProfileActivity.class));
            }
        });
        findViewById(R.id.rowPayments).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, PaymentHistoryActivity.class));
            }
        });
        findViewById(R.id.rowCertificates).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, CertificatesActivity.class));
            }
        });

        findViewById(R.id.rowDownloads).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, DownloadsActivity.class));
            }
        });
        findViewById(R.id.rowWifiOnly).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                session.setWifiOnlyDownloads(!session.wifiOnlyDownloads());
                showWifiOnly();
            }
        });
        showWifiOnly();

        findViewById(R.id.rowReportBug).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, ReportBugActivity.class));
            }
        });

        findViewById(R.id.rowDev1).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                emailDeveloper(DEV_EMAILS[0]);
            }
        });

        findViewById(R.id.rowDev2).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                emailDeveloper(DEV_EMAILS[1]);
            }
        });

        findViewById(R.id.rowPrivacy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openLegal(LegalActivity.PAGE_PRIVACY);
            }
        });

        findViewById(R.id.rowTerms).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openLegal(LegalActivity.PAGE_TERMS);
            }
        });

        findViewById(R.id.rowClearCache).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                session.setCachedCourses("");
                java.io.File[] pdfs = PdfViewerActivity.cacheDir(SettingsActivity.this).listFiles();
                if (pdfs != null) {
                    for (int i = 0; i < pdfs.length; i++) pdfs[i].delete();
                }
                Toast.makeText(SettingsActivity.this,
                        "Saved course list and downloaded PDFs cleared. They will reload from the server.",
                        Toast.LENGTH_LONG).show();
            }
        });

        ((Button) findViewById(R.id.btnSettingsLogout))
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmLogout();
                    }
                });

        ((TextView) findViewById(R.id.tvVersion)).setText(
                getString(R.string.app_name) + "  -  version " + versionName());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session == null || !session.isLoggedIn()) return;
        ((TextView) findViewById(R.id.tvAccountName)).setText(session.name());
        ((TextView) findViewById(R.id.tvAccountEmail)).setText(session.email());
    }

    private void showWifiOnly() {
        ((TextView) findViewById(R.id.rowWifiOnly)).setText(session.wifiOnlyDownloads()
                ? "Ask before downloading on mobile data: ON (tap to change)"
                : "Ask before downloading on mobile data: OFF (tap to change)");
    }

    private void openLegal(String page) {
        Intent i = new Intent(this, LegalActivity.class);
        i.putExtra(LegalActivity.EXTRA_PAGE, page);
        startActivity(i);
    }

    private String versionName() {
        try {
            PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0);
            return p.versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private void emailDeveloper(String address) {
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + address));
        i.putExtra(Intent.EXTRA_SUBJECT, "Maison MK app");
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No email app found on this phone.", Toast.LENGTH_LONG).show();
        }
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setMessage("Log out of Maison MK?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        logout();
                    }
                })
                .show();
    }

    private void logout() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    ApiClient.post("logout.php", token, null);
                } catch (Exception ignored) {
                }
            }
        }).start();
        AvatarLoader.cacheFile(this).delete();
        Downloads.clearAll(this);
        session.clear();

        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
