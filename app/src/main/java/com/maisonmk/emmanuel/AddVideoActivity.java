package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.format.Formatter;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Admin only: publish a new video lesson (file from the phone, or a direct link). */
public class AddVideoActivity extends MkActivity {

    private static final int REQ_PICK = 21;

    private Session session;
    private EditText etTitle;
    private EditText etCaption;
    private EditText etLink;
    private Button btnPick;
    private Button btnPublish;
    private TextView tvPicked;
    private TextView tvUploadStatus;
    private TextView tvUploadPercent;
    private ProgressBar uploadBar;
    private View uploadBox;

    private Uri pickedUri;
    private String pickedName = "";
    private long pickedSize = -1;
    private String pickedMime = "video/mp4";

    private volatile boolean busy = false;
    private volatile boolean cancelled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn() || !session.isAdmin()) {
            Toast.makeText(this, LanguageManager.tr(this, "Only the administrator can add videos."), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_add_video);

        etTitle = (EditText) findViewById(R.id.etTitle);
        etCaption = (EditText) findViewById(R.id.etCaption);
        etLink = (EditText) findViewById(R.id.etLink);
        btnPick = (Button) findViewById(R.id.btnPick);
        btnPublish = (Button) findViewById(R.id.btnPublish);
        tvPicked = (TextView) findViewById(R.id.tvPicked);
        tvUploadStatus = (TextView) findViewById(R.id.tvUploadStatus);
        tvUploadPercent = (TextView) findViewById(R.id.tvUploadPercent);
        uploadBar = (ProgressBar) findViewById(R.id.uploadBar);
        uploadBox = findViewById(R.id.uploadBox);

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        btnPick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("video/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                try {
                    startActivityForResult(Intent.createChooser(i, "Choose a video"), REQ_PICK);
                } catch (Exception e) {
                    Toast.makeText(AddVideoActivity.this, LanguageManager.tr(AddVideoActivity.this, "No app found to pick a video."), Toast.LENGTH_LONG).show();
                }
            }
        });

        btnPublish.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                publish();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        pickedUri = data.getData();
        pickedName = "";
        pickedSize = -1;
        String type = getContentResolver().getType(pickedUri);
        pickedMime = (type != null && type.startsWith("video/")) ? type : "video/mp4";

        Cursor c = null;
        try {
            c = getContentResolver().query(pickedUri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int s = c.getColumnIndex(OpenableColumns.SIZE);
                if (n >= 0) pickedName = c.getString(n);
                if (s >= 0 && !c.isNull(s)) pickedSize = c.getLong(s);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        if (pickedSize <= 0) {
            try {
                AssetFileDescriptor fd = getContentResolver().openAssetFileDescriptor(pickedUri, "r");
                if (fd != null) {
                    pickedSize = fd.getLength();
                    fd.close();
                }
            } catch (Exception ignored) {
            }
        }
        if (pickedName == null || pickedName.length() == 0) {
            pickedName = "video";
        }
        pickedName = withExtension(pickedName, pickedMime);

        if (pickedSize <= 0) {
            pickedUri = null;
            tvPicked.setText("Can't read this file. Try another one.");
            return;
        }
        tvPicked.setText(pickedName + "  (" + Formatter.formatShortFileSize(this, pickedSize) + ")");
        etLink.setText("");
    }

    /** Makes sure the name ends in an extension the server accepts. */
    private static String withExtension(String name, String mime) {
        String lower = name.toLowerCase(Locale.US);
        if (lower.endsWith(".mp4") || lower.endsWith(".m4v")
                || lower.endsWith(".3gp") || lower.endsWith(".webm")) {
            return name;
        }
        if (mime.contains("webm")) return name + ".webm";
        if (mime.contains("3gp")) return name + ".3gp";
        return name + ".mp4";
    }

    private void publish() {
        if (busy) return;

        final String title = etTitle.getText().toString().trim();
        final String caption = etCaption.getText().toString().trim();
        final String link = etLink.getText().toString().trim();

        if (title.length() < 2) {
            etTitle.setError(LanguageManager.tr(this, "Enter a title"));
            return;
        }
        if (pickedUri == null && link.length() == 0) {
            Toast.makeText(this, LanguageManager.tr(this, "Choose a video or paste a link."), Toast.LENGTH_LONG).show();
            return;
        }
        if (pickedUri == null && !link.toLowerCase(Locale.US).startsWith("http")) {
            etLink.setError(LanguageManager.tr(this, "The link must start with https://"));
            return;
        }

        final Map<String, String> fields = new HashMap<String, String>();
        fields.put("title", title);
        fields.put("caption", caption);
        final String token = session.token();

        setBusy(true);
        cancelled = false;

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (pickedUri != null) {
                        InputStream in = getContentResolver().openInputStream(pickedUri);
                        if (in == null) throw new ApiClient.ApiException("Can't read this file.", 0);
                        ApiClient.postMultipart("upload_video.php", token, fields, "video",
                                pickedName, pickedMime, in, pickedSize, new ApiClient.UploadListener() {
                                    private int lastShown = -1;

                                    @Override
                                    public boolean onProgress(long sent, long total) {
                                        final int pct = total > 0 ? (int) (sent * 100 / total) : 0;
                                        if (pct != lastShown) {
                                            lastShown = pct;
                                            runOnUiThread(new Runnable() {
                                                @Override
                                                public void run() {
                                                    showProgress(pct);
                                                }
                                            });
                                        }
                                        return !cancelled;
                                    }
                                });
                    } else {
                        fields.put("video_url", link);
                        ApiClient.post("upload_video.php", token, fields);
                    }
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(AddVideoActivity.this, LanguageManager.tr(AddVideoActivity.this, "Video published. Students can watch it now."), Toast.LENGTH_LONG).show();
                            busy = false;
                            finish();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    fail(e.code == -1 ? null : e.getMessage());
                } catch (Exception e) {
                    fail("Something went wrong while uploading.");
                }
            }
        }).start();
    }

    private void fail(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                setBusy(false);
                if (message != null) {
                    Toast.makeText(AddVideoActivity.this, LanguageManager.tr(AddVideoActivity.this, message) , Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void showProgress(int pct) {
        uploadBar.setProgress(pct);
        tvUploadPercent.setText(pct + "%");
        tvUploadStatus.setText(pct >= 100 ? "Almost done..." : "Uploading your video...");
    }

    private void setBusy(boolean b) {
        busy = b;
        btnPublish.setEnabled(!b);
        btnPick.setEnabled(!b);
        etTitle.setEnabled(!b);
        etCaption.setEnabled(!b);
        etLink.setEnabled(!b);
        btnPublish.setText(b ? "Please wait..." : "Publish video");
        uploadBox.setVisibility(b ? View.VISIBLE : View.GONE);
        if (b) showProgress(0);
    }

    @Override
    public void onBackPressed() {
        if (!busy) {
            super.onBackPressed();
            return;
        }
        new LanguageManager.Builder(this)
                .setTitle("Cancel upload?")
                .setMessage("The video will not be published.")
                .setPositiveButton("Cancel upload", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cancelled = true;
                    }
                })
                .setNegativeButton("Keep uploading", null)
                .show();
    }
}
