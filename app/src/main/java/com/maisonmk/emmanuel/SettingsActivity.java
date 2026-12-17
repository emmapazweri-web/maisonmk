package com.maisonmk.emmanuel;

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
public class SettingsActivity extends MkActivity {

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

        findViewById(R.id.rowLanguage).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new LanguageManager.Builder(SettingsActivity.this)
                    .setTitle(R.string.choose_language)
                    .setSingleChoiceItems(LanguageManager.NAMES, languageIndex(), new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {
                            LanguageManager.setLanguage(SettingsActivity.this, LanguageManager.CODES[which]);
                            dialog.dismiss();
                            recreate();
                        }
                    }).setNegativeButton(android.R.string.cancel, null).show();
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

        findViewById(R.id.rowNotes).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, NotesActivity.class));
            }
        });
        findViewById(R.id.rowReminder).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Reminder.set(SettingsActivity.this, !Reminder.isEnabled(SettingsActivity.this),
                        Reminder.hour(SettingsActivity.this), Reminder.minute(SettingsActivity.this));
                showReminder();
            }
        });
        findViewById(R.id.rowReminderTime).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new android.app.TimePickerDialog(SettingsActivity.this,
                        new android.app.TimePickerDialog.OnTimeSetListener() {
                            @Override
                            public void onTimeSet(android.widget.TimePicker p, int h, int m) {
                                Reminder.set(SettingsActivity.this, true, h, m);
                                showReminder();
                            }
                        }, Reminder.hour(SettingsActivity.this), Reminder.minute(SettingsActivity.this), true).show();
            }
        });
        showReminder();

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

        findViewById(R.id.rowUpdate).setOnClickListener(
                v -> startActivity(new Intent(this, AppUpdateActivity.class)));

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
                Toast.makeText(SettingsActivity.this, LanguageManager.tr(SettingsActivity.this, "Saved course list and downloaded PDFs cleared. They will reload from the server."),
                        Toast.LENGTH_LONG).show();
            }
        });

        findViewById(R.id.btnSettingsLogout)
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmLogout();
                    }
                });

        ((TextView) findViewById(R.id.tvVersion)).setText(
                getString(R.string.app_name) + "  -  " + LanguageManager.tr(this, "version") + " " + versionName());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session == null || !session.isLoggedIn()) return;
        ((TextView) findViewById(R.id.tvAccountName)).setText(session.name());
        String who = session.name() == null ? "" : session.name().trim();
        ((TextView) findViewById(R.id.tvInitial)).setText(who.isEmpty()
                ? "M" : who.substring(0, who.offsetByCodePoints(0, 1)).toUpperCase());
        ((TextView) findViewById(R.id.tvAccountEmail)).setText(session.email());
    }

    private int languageIndex() {
        String code = LanguageManager.getLanguage(this);
        for (int i = 0; i < LanguageManager.CODES.length; i++) if (LanguageManager.CODES[i].equals(code)) return i;
        return 0;
    }

    private void showReminder() {
        boolean on = Reminder.isEnabled(this);
        ((TextView) findViewById(R.id.rowReminder)).setText(
                LanguageManager.tr(this, "🔔  Daily study reminder: ")
                        + LanguageManager.tr(this, on ? "ON" : "OFF") + " "
                        + LanguageManager.tr(this, "(tap to change)"));
        TextView t = (TextView) findViewById(R.id.rowReminderTime);
        t.setText(LanguageManager.tr(this, "⏰  Remind me at ")
                + String.format(java.util.Locale.US, "%02d:%02d", Reminder.hour(this), Reminder.minute(this))
                + " " + LanguageManager.tr(this, "(tap to change)"));
        t.setAlpha(on ? 1f : 0.5f);
    }

    private void showWifiOnly() {
        ((TextView) findViewById(R.id.rowWifiOnly)).setText(
                LanguageManager.tr(this, "Ask before downloading on mobile data: ")
                        + LanguageManager.tr(this, session.wifiOnlyDownloads() ? "ON" : "OFF")
                        + " " + LanguageManager.tr(this, "(tap to change)"));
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
            Toast.makeText(this, LanguageManager.tr(this, "No email app found on this phone."), Toast.LENGTH_LONG).show();
        }
    }

    private void confirmLogout() {
        new LanguageManager.Builder(this)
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
        LiveReminder.clear(this);
        session.clear();

        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
