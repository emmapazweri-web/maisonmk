package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.format.Formatter;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Admin only: publish a new course with 1 to 5 pictures, optional contact info
 * and an optional video (a file from the phone, or a link).
 */
public class AddCourseActivity extends MkActivity {

    private static final int REQ_IMAGES = 31;
    private static final int REQ_VIDEO = 32;
    private static final int REQ_PDF = 33;
    private static final int MAX_IMAGES = 5;
    private static final long MAX_VIDEO_BYTES = 200L * 1024 * 1024;

    private Session session;
    private EditText etTitle;
    private EditText etDescription;
    private EditText etPhone;
    private EditText etWhatsapp;
    private EditText etEmail;
    private EditText etWebsite;
    private EditText etNote;
    private EditText etVideoLink;
    private Button btnPickImages;
    private Button btnPickVideo;
    private Button btnPublish;
    private android.widget.CheckBox cbPremiumCourse;
    private android.widget.CheckBox cbPremiumPdfs;
    private Button btnPickPdf;
    private LinearLayout pdfPickedList;
    private TextView tvImageCount;
    private TextView tvVideoPicked;
    private TextView tvUploadStatus;
    private TextView tvUploadPercent;
    private ProgressBar uploadBar;
    private View uploadBox;
    private View imageScroll;
    private LinearLayout imageStrip;

    // The chosen pictures (and small previews of them, same order).
    private final ArrayList<Uri> pictures = new ArrayList<Uri>();
    private final ArrayList<Bitmap> previews = new ArrayList<Bitmap>();

    // The chosen PDF documents (sent one by one after the course is created).
    private final ArrayList<Uri> pdfUris = new ArrayList<Uri>();
    private final ArrayList<PdfUpload.Info> pdfInfos = new ArrayList<PdfUpload.Info>();

    private Uri videoUri;
    private String videoName = "";
    private long videoSize = -1;
    private String videoMime = "video/mp4";

    private volatile boolean busy = false;
    private volatile boolean cancelled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn() || !session.isAdmin()) {
            Toast.makeText(this, LanguageManager.tr(this, "Only the administrator can add courses."), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_add_course);

        etTitle = (EditText) findViewById(R.id.etTitle);
        etDescription = (EditText) findViewById(R.id.etDescription);
        etPhone = (EditText) findViewById(R.id.etPhone);
        etWhatsapp = (EditText) findViewById(R.id.etWhatsapp);
        etEmail = (EditText) findViewById(R.id.etEmail);
        etWebsite = (EditText) findViewById(R.id.etWebsite);
        etNote = (EditText) findViewById(R.id.etNote);
        etVideoLink = (EditText) findViewById(R.id.etVideoLink);
        btnPickImages = (Button) findViewById(R.id.btnPickImages);
        btnPickVideo = (Button) findViewById(R.id.btnPickVideo);
        btnPublish = (Button) findViewById(R.id.btnPublish);
        cbPremiumCourse = (android.widget.CheckBox) findViewById(R.id.cbPremiumCourse);
        cbPremiumPdfs = (android.widget.CheckBox) findViewById(R.id.cbPremiumPdfs);
        btnPickPdf = (Button) findViewById(R.id.btnPickPdf);
        pdfPickedList = (LinearLayout) findViewById(R.id.pdfPickedList);
        tvImageCount = (TextView) findViewById(R.id.tvImageCount);
        tvVideoPicked = (TextView) findViewById(R.id.tvVideoPicked);
        tvUploadStatus = (TextView) findViewById(R.id.tvUploadStatus);
        tvUploadPercent = (TextView) findViewById(R.id.tvUploadPercent);
        uploadBar = (ProgressBar) findViewById(R.id.uploadBar);
        uploadBox = findViewById(R.id.uploadBox);
        imageScroll = findViewById(R.id.imageScroll);
        imageStrip = (LinearLayout) findViewById(R.id.imageStrip);

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        btnPickImages.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pictures.size() >= MAX_IMAGES) {
                    Toast.makeText(AddCourseActivity.this, LanguageManager.tr(AddCourseActivity.this, "You can add up to ") + MAX_IMAGES + " pictures. Remove one first.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                if (Build.VERSION.SDK_INT >= 18) {
                    i.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
                }
                try {
                    startActivityForResult(Intent.createChooser(i, "Choose pictures"), REQ_IMAGES);
                } catch (Exception e) {
                    Toast.makeText(AddCourseActivity.this, LanguageManager.tr(AddCourseActivity.this, "No app found to pick pictures."), Toast.LENGTH_LONG).show();
                }
            }
        });

        btnPickVideo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("video/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                try {
                    startActivityForResult(Intent.createChooser(i, "Choose a video"), REQ_VIDEO);
                } catch (Exception e) {
                    Toast.makeText(AddCourseActivity.this, LanguageManager.tr(AddCourseActivity.this, "No app found to pick a video."), Toast.LENGTH_LONG).show();
                }
            }
        });

        btnPickPdf.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pdfUris.size() >= PdfUpload.MAX_PDFS) {
                    Toast.makeText(AddCourseActivity.this, LanguageManager.tr(AddCourseActivity.this, "You can add up to ") + PdfUpload.MAX_PDFS
                            + " PDFs. Remove one first.", Toast.LENGTH_LONG).show();
                    return;
                }
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("application/pdf");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                if (Build.VERSION.SDK_INT >= 18) {
                    i.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
                }
                try {
                    startActivityForResult(Intent.createChooser(i, "Choose PDF files"), REQ_PDF);
                } catch (Exception e) {
                    Toast.makeText(AddCourseActivity.this, LanguageManager.tr(AddCourseActivity.this, "No app found to pick files."), Toast.LENGTH_LONG).show();
                }
            }
        });

        btnPublish.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                publish();
            }
        });

        refreshPictures();
        refreshPdfs();
    }

    // ---------------------------------------------------------------- pictures

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == REQ_IMAGES) {
            int skipped = 0;
            ClipData clip = data.getClipData();
            if (clip != null && clip.getItemCount() > 0) {
                for (int i = 0; i < clip.getItemCount(); i++) {
                    Uri u = clip.getItemAt(i).getUri();
                    if (u != null && !addPicture(u)) skipped++;
                }
            } else if (data.getData() != null) {
                if (!addPicture(data.getData())) skipped++;
            }
            refreshPictures();
            if (skipped > 0) {
                Toast.makeText(this, LanguageManager.tr(this, skipped + " picture(s) were not added (maximum "
                        + MAX_IMAGES + ", or the file can't be read).") , Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_VIDEO && data.getData() != null) {
            readPickedVideo(data.getData());
        } else if (requestCode == REQ_PDF) {
            int skipped = 0;
            ClipData clip = data.getClipData();
            if (clip != null && clip.getItemCount() > 0) {
                for (int i = 0; i < clip.getItemCount(); i++) {
                    Uri u = clip.getItemAt(i).getUri();
                    if (u != null && !addPdf(u)) skipped++;
                }
            } else if (data.getData() != null) {
                if (!addPdf(data.getData())) skipped++;
            }
            refreshPdfs();
            if (skipped > 0) {
                Toast.makeText(this, LanguageManager.tr(this, skipped + " file(s) were not added (maximum " + PdfUpload.MAX_PDFS
                        + " PDFs, 20 MB each, and the file must be readable).") , Toast.LENGTH_LONG).show();
            }
        }
    }

    // -------------------------------------------------------------------- PDFs

    /** Returns false if the file could not be added. */
    private boolean addPdf(Uri uri) {
        if (pdfUris.size() >= PdfUpload.MAX_PDFS) return false;
        for (int i = 0; i < pdfUris.size(); i++) {
            if (pdfUris.get(i).equals(uri)) return true;   // same file chosen twice: ignore
        }
        PdfUpload.Info info = PdfUpload.read(getContentResolver(), uri);
        if (PdfUpload.problem(info) != null) return false;
        pdfUris.add(uri);
        pdfInfos.add(info);
        return true;
    }

    private void refreshPdfs() {
        pdfPickedList.removeAllViews();
        for (int i = 0; i < pdfUris.size(); i++) {
            final int index = i;
            PdfUpload.Info info = pdfInfos.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, 0);

            TextView name = new TextView(this);
            name.setText(info.name + "  (" + Formatter.formatShortFileSize(this, info.size) + ")");
            name.setTextSize(14);
            name.setTextColor(getResources().getColor(R.color.text_dark));
            Icons.pdfBefore(name, 22);
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView x = new TextView(this);
            x.setText("Remove");
            x.setTextSize(13);
            x.setTextColor(getResources().getColor(R.color.accent));
            x.setPadding(dp(10), dp(6), dp(4), dp(6));
            x.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (busy) return;
                    pdfUris.remove(index);
                    pdfInfos.remove(index);
                    refreshPdfs();
                }
            });
            row.addView(x);
            pdfPickedList.addView(row);
        }
        btnPickPdf.setText(pdfUris.size() == 0 ? "Add PDF documents"
                : (pdfUris.size() >= PdfUpload.MAX_PDFS ? "Maximum reached" : "Add more PDFs"));
    }

    /** Returns false if the picture could not be added. */
    private boolean addPicture(Uri uri) {
        if (pictures.size() >= MAX_IMAGES) return false;
        for (int i = 0; i < pictures.size(); i++) {
            if (pictures.get(i).equals(uri)) return true;   // same picture chosen twice: ignore
        }
        try {
            Bitmap preview = ImageUtil.decodeOriented(getContentResolver(), uri, 200);
            if (preview == null) return false;
            pictures.add(uri);
            previews.add(preview);
            return true;
        } catch (Exception e) {
            return false;
        } catch (OutOfMemoryError e) {
            return false;
        }
    }

    private void removePicture(int index) {
        if (busy || index < 0 || index >= pictures.size()) return;
        pictures.remove(index);
        Bitmap b = previews.remove(index);
        if (b != null) b.recycle();
        refreshPictures();
    }

    private void refreshPictures() {
        imageStrip.removeAllViews();
        int n = pictures.size();
        imageScroll.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        tvImageCount.setText(n == 0 ? "No pictures yet (add at least 1)"
                : n + " of " + MAX_IMAGES + " pictures");
        btnPickImages.setText(n == 0 ? "Add pictures"
                : (n >= MAX_IMAGES ? "Maximum reached" : "Add more pictures"));

        int size = dp(88);
        for (int i = 0; i < n; i++) {
            final int index = i;
            FrameLayout cell = new FrameLayout(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.rightMargin = dp(10);
            cell.setLayoutParams(lp);

            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(previews.get(i));
            cell.addView(iv, new FrameLayout.LayoutParams(size, size));

            TextView x = new TextView(this);
            x.setText("\u2715");
            x.setTextColor(0xFFFFFFFF);
            x.setTextSize(13);
            x.setGravity(Gravity.CENTER);
            x.setBackgroundResource(R.drawable.bg_badge);
            FrameLayout.LayoutParams xlp = new FrameLayout.LayoutParams(dp(28), dp(28));
            xlp.gravity = Gravity.TOP | Gravity.RIGHT;
            xlp.topMargin = dp(4);
            xlp.rightMargin = dp(4);
            x.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    removePicture(index);
                }
            });
            cell.addView(x, xlp);
            imageStrip.addView(cell);
        }
    }

    // ------------------------------------------------------------------- video

    private void readPickedVideo(Uri uri) {
        videoUri = uri;
        videoName = "";
        videoSize = -1;
        String type = getContentResolver().getType(uri);
        videoMime = (type != null && type.startsWith("video/")) ? type : "video/mp4";

        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int s = c.getColumnIndex(OpenableColumns.SIZE);
                if (n >= 0) videoName = c.getString(n);
                if (s >= 0 && !c.isNull(s)) videoSize = c.getLong(s);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        if (videoSize <= 0) {
            try {
                AssetFileDescriptor fd = getContentResolver().openAssetFileDescriptor(uri, "r");
                if (fd != null) {
                    videoSize = fd.getLength();
                    fd.close();
                }
            } catch (Exception ignored) {
            }
        }
        if (videoName == null || videoName.length() == 0) videoName = "video";
        videoName = withExtension(videoName, videoMime);

        if (videoSize <= 0) {
            videoUri = null;
            tvVideoPicked.setText("Can't read this file. Try another one.");
            return;
        }
        if (videoSize > MAX_VIDEO_BYTES) {
            videoUri = null;
            tvVideoPicked.setText("This video is over 200 MB. Choose a smaller one or paste a link.");
            return;
        }
        tvVideoPicked.setText(videoName + "  (" + Formatter.formatShortFileSize(this, videoSize) + ")");
        etVideoLink.setText("");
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

    // ----------------------------------------------------------------- publish

    private void publish() {
        if (busy) return;

        final String title = etTitle.getText().toString().trim();
        final String description = etDescription.getText().toString().trim();
        final String phone = etPhone.getText().toString().trim();
        final String whatsapp = etWhatsapp.getText().toString().trim();
        final String email = etEmail.getText().toString().trim();
        final String website = etWebsite.getText().toString().trim();
        final String note = etNote.getText().toString().trim();
        final String link = etVideoLink.getText().toString().trim();

        if (title.length() < 2) {
            etTitle.setError(LanguageManager.tr(this, "Enter a title"));
            etTitle.requestFocus();
            return;
        }
        if (pictures.size() < 1) {
            Toast.makeText(this, LanguageManager.tr(this, "Add at least one picture (up to ") + MAX_IMAGES + ").",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (email.length() > 0 && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(LanguageManager.tr(this, "This email does not look right"));
            etEmail.requestFocus();
            return;
        }
        if (videoUri == null && link.length() > 0 && !link.toLowerCase(Locale.US).startsWith("http")) {
            etVideoLink.setError(LanguageManager.tr(this, "The link must start with https://"));
            etVideoLink.requestFocus();
            return;
        }

        final Map<String, String> fields = new HashMap<String, String>();
        fields.put("title", title);
        fields.put("description", description);
        fields.put("phone", phone);
        fields.put("whatsapp", whatsapp);
        fields.put("email", email);
        fields.put("website", website);
        fields.put("note", note);
        if (videoUri == null && link.length() > 0) fields.put("video_url", link);
        fields.put("premium", cbPremiumCourse.isChecked() ? "1" : "0");
        final boolean pdfsPremium = cbPremiumPdfs.isChecked();

        final String token = session.token();
        final List<Uri> toSend = new ArrayList<Uri>(pictures);
        final List<Uri> pdfsToSend = new ArrayList<Uri>(pdfUris);
        final List<PdfUpload.Info> pdfInfosToSend = new ArrayList<PdfUpload.Info>(pdfInfos);

        setBusy(true);
        cancelled = false;

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // 1) Prepare the pictures: upright, max 1280 px, JPEG.
                    List<ApiClient.FilePart> parts = new ArrayList<ApiClient.FilePart>();
                    for (int i = 0; i < toSend.size(); i++) {
                        Bitmap b = ImageUtil.decodeOriented(getContentResolver(), toSend.get(i), 1280);
                        if (b == null) {
                            throw new ApiClient.ApiException("Can't read picture " + (i + 1) + ".", 0);
                        }
                        byte[] jpg = ImageUtil.toJpeg(b, 85);
                        b.recycle();
                        parts.add(new ApiClient.FilePart("image" + (i + 1),
                                "picture" + (i + 1) + ".jpg", "image/jpeg", jpg));
                    }

                    // 2) Send everything (and the video, if there is one) in one request.
                    InputStream in = null;
                    if (videoUri != null) {
                        in = getContentResolver().openInputStream(videoUri);
                        if (in == null) throw new ApiClient.ApiException("Can't read the video file.", 0);
                    }
                    JSONObject created = ApiClient.postMultipartMixed("add_course.php", token, fields, parts,
                            "video", videoName, videoMime, in, videoSize,
                            new ApiClient.UploadListener() {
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

                    // 3) The course exists now: send its PDFs one at a time (each is streamed,
                    //    so even 20 MB files never have to fit in memory).
                    int pdfFailed = 0;
                    String pdfProblem = "";
                    JSONObject createdCourse = created.optJSONObject("course");
                    int courseId = createdCourse == null ? 0 : createdCourse.optInt("id");
                    if (courseId <= 0 && pdfsToSend.size() > 0) {
                        pdfFailed = pdfsToSend.size();
                        pdfProblem = "the server did not confirm the course";
                    }
                    for (int i = 0; courseId > 0 && i < pdfsToSend.size(); i++) {
                        final int number = i + 1;
                        final int count = pdfsToSend.size();
                        try {
                            PdfUpload.upload(AddCourseActivity.this, token, courseId, pdfsToSend.get(i),
                                    pdfInfosToSend.get(i), pdfsPremium, new ApiClient.UploadListener() {
                                        private int lastPct = -1;

                                        @Override
                                        public boolean onProgress(long sent, long total) {
                                            final int pct = total > 0 ? (int) (sent * 100 / total) : 0;
                                            if (pct != lastPct) {
                                                lastPct = pct;
                                                runOnUiThread(new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        showProgress(pct, "Uploading PDF " + number
                                                                + " of " + count + "...");
                                                    }
                                                });
                                            }
                                            return !cancelled;
                                        }
                                    });
                        } catch (ApiClient.ApiException e) {
                            pdfFailed++;
                            pdfProblem = e.code == -1 ? "upload cancelled" : e.getMessage();
                            if (e.code == -1) {
                                pdfFailed = pdfsToSend.size() - i;
                                break;
                            }
                        }
                    }
                    final int failedCount = pdfFailed;
                    final String failedWhy = pdfProblem;

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String msg = "Course published. Students can see it now.";
                            if (failedCount > 0) {
                                msg = "Course published, but " + failedCount + " PDF(s) were not added ("
                                        + failedWhy + "). Open the course and tap \"Add a PDF\" to try again.";
                            }
                            Toast.makeText(AddCourseActivity.this, LanguageManager.tr(AddCourseActivity.this, msg) , Toast.LENGTH_LONG).show();
                            busy = false;
                            finish();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    fail(e.code == -1 ? null : e.getMessage());
                } catch (OutOfMemoryError e) {
                    fail("Not enough memory for these pictures. Try fewer or smaller ones.");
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
                    Toast.makeText(AddCourseActivity.this, LanguageManager.tr(AddCourseActivity.this, message) , Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void showProgress(int pct) {
        showProgress(pct, pct >= 100 ? "Almost done..." : "Uploading your course...");
    }

    private void showProgress(int pct, String status) {
        uploadBar.setProgress(pct);
        tvUploadPercent.setText(pct + "%");
        tvUploadStatus.setText(status);
    }

    private void setBusy(boolean b) {
        busy = b;
        btnPublish.setEnabled(!b);
        btnPickImages.setEnabled(!b);
        btnPickVideo.setEnabled(!b);
        btnPickPdf.setEnabled(!b);
        etTitle.setEnabled(!b);
        etDescription.setEnabled(!b);
        etPhone.setEnabled(!b);
        etWhatsapp.setEnabled(!b);
        etEmail.setEnabled(!b);
        etWebsite.setEnabled(!b);
        etNote.setEnabled(!b);
        etVideoLink.setEnabled(!b);
        btnPublish.setText(b ? "Please wait..." : "Publish course");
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
                .setMessage("The course will not be published.")
                .setPositiveButton("Cancel upload", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cancelled = true;
                    }
                })
                .setNegativeButton("Keep uploading", null)
                .show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
