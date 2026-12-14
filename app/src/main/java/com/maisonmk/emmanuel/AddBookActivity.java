package com.maisonmk.emmanuel;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Admin: add a PDF book (with an optional cover) to the library. */
public class AddBookActivity extends MkActivity {

    private static final int REQ_PDF = 51;
    private static final int REQ_COVER = 52;
    private static final long MAX_PDF = 50L * 1024 * 1024;

    private Session session;
    private EditText etTitle, etAuthor, etDescription, etPrice;
    private CheckBox cbPremium, cbPhysical;
    private TextView tvPdfPicked;
    private ImageView ivCover;
    private Button btnPickPdf, btnPickCover, btnPublish;

    private Uri pdfUri;
    private PdfUpload.Info pdfInfo;
    private Uri coverUri;
    private volatile boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn() || !session.isAdmin()) {
            Toast.makeText(this, LanguageManager.tr(this, "Only the administrator can add books."), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_add_book);

        etTitle = (EditText) findViewById(R.id.etTitle);
        etAuthor = (EditText) findViewById(R.id.etAuthor);
        etDescription = (EditText) findViewById(R.id.etDescription);
        etPrice = (EditText) findViewById(R.id.etPrice);
        cbPremium = (CheckBox) findViewById(R.id.cbPremium);
        cbPhysical = (CheckBox) findViewById(R.id.cbPhysical);
        tvPdfPicked = (TextView) findViewById(R.id.tvPdfPicked);
        ivCover = (ImageView) findViewById(R.id.ivCover);
        btnPickPdf = (Button) findViewById(R.id.btnPickPdf);
        btnPickCover = (Button) findViewById(R.id.btnPickCover);
        btnPublish = (Button) findViewById(R.id.btnPublish);

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });
        btnPickPdf.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick("application/pdf", "Choose the PDF", REQ_PDF);
            }
        });
        btnPickCover.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick("image/*", "Choose a cover", REQ_COVER);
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
    public void onBackPressed() {
        if (busy) {
            Toast.makeText(this, LanguageManager.tr(this, "Please wait, the upload is running."), Toast.LENGTH_SHORT).show();
            return;
        }
        super.onBackPressed();
    }

    private void pick(String type, String chooser, int req) {
        if (busy) return;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType(type);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, chooser), req);
        } catch (Exception e) {
            Toast.makeText(this, LanguageManager.tr(this, "No app found to pick files."), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_PDF) {
            PdfUpload.Info info = PdfUpload.read(getContentResolver(), uri);
            if (info.size <= 0) {
                Toast.makeText(this, LanguageManager.tr(this, "Can't read this file."), Toast.LENGTH_LONG).show();
                return;
            }
            if (info.size > MAX_PDF) {
                Toast.makeText(this, LanguageManager.tr(this, "This PDF is over 50 MB."), Toast.LENGTH_LONG).show();
                return;
            }
            pdfUri = uri;
            pdfInfo = info;
            tvPdfPicked.setText(info.name + "  (" + android.text.format.Formatter.formatShortFileSize(this, info.size) + ")");
            btnPickPdf.setText("Choose another PDF");
            if (etTitle.getText().toString().trim().length() == 0) {
                etTitle.setText(info.name.replaceAll("(?i)\\.pdf$", "").replaceAll("[_\\s]+", " ").trim());
            }
        } else if (requestCode == REQ_COVER) {
            try {
                Bitmap preview = ImageUtil.decodeOriented(getContentResolver(), uri, 300);
                if (preview == null) throw new Exception();
                coverUri = uri;
                ivCover.setImageBitmap(preview);
                ivCover.setVisibility(View.VISIBLE);
                btnPickCover.setText("Choose another cover");
            } catch (Exception e) {
                Toast.makeText(this, LanguageManager.tr(this, "Can't read this picture."), Toast.LENGTH_LONG).show();
            } catch (OutOfMemoryError e) {
                Toast.makeText(this, LanguageManager.tr(this, "This picture is too big."), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void publish() {
        if (busy) return;
        final String title = etTitle.getText().toString().trim();
        if (title.length() < 2) {
            etTitle.setError(LanguageManager.tr(this, "Enter the title"));
            etTitle.requestFocus();
            return;
        }
        if (pdfUri == null || pdfInfo == null) {
            Toast.makeText(this, LanguageManager.tr(this, "Choose the PDF of the book first."), Toast.LENGTH_LONG).show();
            return;
        }

        final Map<String, String> fields = new HashMap<String, String>();
        fields.put("title", title);
        fields.put("author", etAuthor.getText().toString().trim());
        fields.put("description", etDescription.getText().toString().trim());
        fields.put("price", etPrice.getText().toString().trim());
        fields.put("premium", cbPremium.isChecked() ? "1" : "0");
        fields.put("physical", cbPhysical.isChecked() ? "1" : "0");

        final String token = session.token();
        final Uri pdf = pdfUri;
        final PdfUpload.Info info = pdfInfo;
        final Uri cover = coverUri;
        setBusy(true);

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    List<ApiClient.FilePart> parts = new ArrayList<ApiClient.FilePart>();
                    if (cover != null) {
                        Bitmap b = ImageUtil.decodeOriented(getContentResolver(), cover, 1000);
                        if (b != null) {
                            byte[] jpg = ImageUtil.toJpeg(b, 85);
                            b.recycle();
                            parts.add(new ApiClient.FilePart("cover", "cover.jpg", "image/jpeg", jpg));
                        }
                    }
                    InputStream in = getContentResolver().openInputStream(pdf);
                    if (in == null) throw new ApiClient.ApiException("Can't read the PDF.", 0);

                    JSONObject r = ApiClient.postMultipartMixed("add_book.php", token, fields, parts,
                            "pdf", info.name, "application/pdf", in, info.size,
                            new ApiClient.UploadListener() {
                                private int last = -1;

                                @Override
                                public boolean onProgress(long sent, long total) {
                                    final int pct = total > 0 ? (int) (sent * 100 / total) : 0;
                                    if (pct != last) {
                                        last = pct;
                                        runOnUiThread(new Runnable() {
                                            @Override
                                            public void run() {
                                                btnPublish.setText("Uploading... " + pct + "%");
                                            }
                                        });
                                    }
                                    return true;
                                }
                            });
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            busy = false;
                            Toast.makeText(AddBookActivity.this, LanguageManager.tr(AddBookActivity.this, "Book added. Students can read it now."), Toast.LENGTH_LONG).show();
                            finish();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    fail(e.getMessage());
                } catch (OutOfMemoryError e) {
                    fail("Not enough memory for this cover. Try a smaller picture.");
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
                Toast.makeText(AddBookActivity.this, LanguageManager.tr(AddBookActivity.this, message == null ? "Upload stopped." : message) ,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setBusy(boolean b) {
        busy = b;
        btnPublish.setEnabled(!b);
        btnPickPdf.setEnabled(!b);
        btnPickCover.setEnabled(!b);
        btnPublish.setText(b ? "Uploading..." : "Add to the library");
    }
}
