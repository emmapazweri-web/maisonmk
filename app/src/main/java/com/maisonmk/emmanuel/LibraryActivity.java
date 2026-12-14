package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.Formatter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The library: PDF books to read, and a button to ask for a physical copy. */
public class LibraryActivity extends MkActivity {

    private Session session;
    private LinearLayout list;
    private View scroll;
    private View loadingBox;
    private View messageBox;
    private TextView tvMessage;
    private EditText etSearch;
    private JSONArray books = new JSONArray();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_library);
        BottomNav.attach(this, 2);

        list = (LinearLayout) findViewById(R.id.listContainer);
        Anim.listTransition(list);
        scroll = findViewById(R.id.scroll);
        loadingBox = findViewById(R.id.loadingBox);
        messageBox = findViewById(R.id.messageBox);
        tvMessage = (TextView) findViewById(R.id.tvMessage);
        etSearch = (EditText) findViewById(R.id.etSearch);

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

        View btnAdd = findViewById(R.id.btnAdd);
        View btnOrders = findViewById(R.id.btnOrders);
        if (session.isAdmin()) {
            btnAdd.setVisibility(View.VISIBLE);
            btnAdd.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(LibraryActivity.this, AddBookActivity.class));
                }
            });
            btnOrders.setVisibility(View.VISIBLE);
            btnOrders.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(LibraryActivity.this, BookOrdersActivity.class));
                }
            });
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                render();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session != null && session.isLoggedIn()) load();
    }

    // ------------------------------------------------------------------ loading

    private void load() {
        if (books.length() == 0) show(true, false, null);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONArray arr = ApiClient.get("books.php", token).getJSONArray("books");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            books = arr;
                            render();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    problem(e.getMessage());
                } catch (Exception e) {
                    problem("Unexpected reply from the server.");
                }
            }
        }).start();
    }

    private void problem(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) return;
                if (books.length() == 0) {
                    messageBox.findViewById(R.id.btnRetry).setVisibility(View.VISIBLE);
                    show(false, true, msg + "\nTap to try again.");
                }
                else Toast.makeText(LibraryActivity.this, LanguageManager.tr(LibraryActivity.this, msg) , Toast.LENGTH_LONG).show();
            }
        });
    }

    /** loading = spinner, msg = text in the middle, otherwise the list. */
    private void show(boolean loading, boolean message, String msg) {
        loadingBox.setVisibility(loading ? View.VISIBLE : View.GONE);
        messageBox.setVisibility(message ? View.VISIBLE : View.GONE);
        scroll.setVisibility(!loading && !message ? View.VISIBLE : View.GONE);
        if (msg != null) tvMessage.setText(msg);
    }

    // ---------------------------------------------------------------- rendering

    private void render() {
        String q = etSearch.getText().toString().trim().toLowerCase(Locale.US);
        list.removeAllViews();
        int shown = 0;
        for (int i = 0; i < books.length(); i++) {
            JSONObject b = books.optJSONObject(i);
            if (b == null) continue;
            if (q.length() > 0 && !(b.optString("title", "").toLowerCase(Locale.US).contains(q)
                    || b.optString("author", "").toLowerCase(Locale.US).contains(q))) continue;
            list.addView(buildCard(b));
            shown++;
        }
        if (shown == 0) {
            show(false, true, books.length() == 0
                    ? (session.isAdmin() ? "The library is empty. Tap \"+ Add\" to add the first book."
                    : "No books yet. Check back soon.")
                    : "No book matches your search.");
            messageBox.findViewById(R.id.btnRetry).setVisibility(View.GONE);
        } else {
            messageBox.findViewById(R.id.btnRetry).setVisibility(View.VISIBLE);
            show(false, false, null);
        }
    }

    private View buildCard(final JSONObject b) {
        final int id = b.optInt("id");
        final String title = b.optString("title", "");
        final boolean paid = b.optBoolean("premium", false);
        final boolean physical = b.optBoolean("physical", false);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = dp(12);
        card.setLayoutParams(clp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(top);

        ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setLayoutParams(new LinearLayout.LayoutParams(dp(84), dp(116)));
        Bitmap placeholder = ImageUtil.tile(title, 168);
        String coverUrl = b.optString("cover_url", "");
        if (coverUrl.length() > 0) ImageLoader.load(this, cover, coverUrl, 300, placeholder);
        else cover.setImageBitmap(placeholder);
        top.addView(cover);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(14);
        col.setLayoutParams(colLp);
        top.addView(col);

        // Admin sees FREE or PRO on every book; students see PRO on the paid ones.
        if (paid || session.isAdmin()) {
            TextView badge = ProBadge.create(this, paid);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.bottomMargin = dp(4);
            col.addView(badge, blp);
        }

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(getResources().getColor(R.color.text_dark));
        tvTitle.setMaxLines(2);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(tvTitle);

        String author = b.optString("author", "");
        if (author.length() > 0) {
            TextView tvAuthor = new TextView(this);
            tvAuthor.setText(author);
            tvAuthor.setTextSize(13);
            tvAuthor.setTextColor(getResources().getColor(R.color.primary));
            col.addView(tvAuthor);
        }

        String desc = b.optString("description", "");
        if (desc.length() > 0) {
            TextView tvDesc = new TextView(this);
            tvDesc.setText(desc);
            tvDesc.setTextSize(13);
            tvDesc.setTextColor(getResources().getColor(R.color.text_muted));
            tvDesc.setMaxLines(3);
            tvDesc.setEllipsize(TextUtils.TruncateAt.END);
            tvDesc.setPadding(0, dp(4), 0, 0);
            col.addView(tvDesc);
        }

        long size = b.optLong("pdf_size", 0);
        String price = b.optString("price", "");
        String meta = "PDF" + (size > 0 ? " - " + Formatter.formatShortFileSize(this, size) : "");   // the PDF picture is added in front
        if (physical && price.length() > 0) meta += "   |   Physical copy: " + price;
        TextView tvMeta = new TextView(this);
        tvMeta.setText(meta);
        tvMeta.setTextSize(12);
        tvMeta.setTextColor(getResources().getColor(R.color.text_muted));
        tvMeta.setPadding(0, dp(6), 0, 0);
        Icons.pdfBefore(tvMeta, 16);
        col.addView(tvMeta);

        // ---- buttons: read the PDF / get a physical copy
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp2.topMargin = dp(12);
        card.addView(buttons, blp2);

        Button read = new Button(this);
        read.setBackgroundResource(R.drawable.bg_button);
        read.setAllCaps(false);
        read.setTextColor(0xFFFFFFFF);
        read.setTextSize(14);
        read.setText(b.optBoolean("locked", false) ? "Unlock (PRO)" : "Read the PDF");
        buttons.addView(read, new LinearLayout.LayoutParams(0, dp(44), 1f));
        read.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                readBook(b);
            }
        });

        if (physical) {
            final String state = b.optString("my_order", "");
            boolean open = "new".equals(state) || "confirmed".equals(state);

            Button order = new Button(this);
            order.setBackgroundResource(R.drawable.bg_button_outline);
            order.setAllCaps(false);
            order.setTextColor(getResources().getColor(R.color.primary));
            order.setTextSize(14);
            if ("new".equals(state)) order.setText("Requested");
            else if ("confirmed".equals(state)) order.setText("Request confirmed");
            else order.setText("Get a physical copy");
            order.setEnabled(!open);
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, dp(44), 1f);
            olp.leftMargin = dp(10);
            buttons.addView(order, olp);
            order.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    askOrder(id, title);
                }
            });
        }

        if (session.isAdmin()) {
            LinearLayout admin = new LinearLayout(this);
            admin.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.topMargin = dp(6);
            card.addView(admin, alp);

            admin.addView(adminLink(paid ? "Make FREE" : "Make PRO", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    changeBook(id, "premium", paid ? "0" : "1");
                }
            }, false));
            admin.addView(adminLink(physical ? "Turn physical copy off" : "Turn physical copy on",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            changeBook(id, "physical", physical ? "0" : "1");
                        }
                    }, false));
            admin.addView(adminLink("Delete", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(id, title);
                }
            }, true));
        }
        return card;
    }

    private TextView adminLink(String text, View.OnClickListener click, boolean danger) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(danger ? R.color.accent : R.color.primary));
        t.setPadding(0, dp(6), dp(16), dp(4));
        t.setOnClickListener(click);
        return t;
    }

    // ------------------------------------------------------------------ reading

    private void readBook(JSONObject b) {
        String title = b.optString("title", "Book");
        if (b.optBoolean("locked", false)) {
            PremiumActivity.open(this, title);
            return;
        }
        String url = b.optString("pdf_url", "");
        if (url.length() == 0) return;
        if (Build.VERSION.SDK_INT >= 21) {
            Intent i = new Intent(this, PdfViewerActivity.class);
            i.putExtra(PdfViewerActivity.EXTRA_URL, url);
            i.putExtra(PdfViewerActivity.EXTRA_TITLE, title);
            startActivity(i);
        } else {
            Toast.makeText(this, LanguageManager.tr(this, "This Android version can't show PDFs inside the app. ")
                    + "Opening it with another app.", Toast.LENGTH_LONG).show();
            PdfViewerActivity.openElsewhere(this, url);
        }
    }

    // -------------------------------------------------------- physical copy order

    private void askOrder(final int bookId, String title) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);

        final EditText etPhone = new EditText(this);
        etPhone.setHint("Your phone number");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        etPhone.setText(session.phone());
        form.addView(etPhone);

        final EditText etAddress = new EditText(this);
        etAddress.setHint("Delivery address (city, street...)");
        etAddress.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etAddress.setText(session.city());
        form.addView(etAddress);

        final EditText etNote = new EditText(this);
        etNote.setHint("Note (optional)");
        etNote.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        form.addView(etNote);

        new LanguageManager.Builder(this)
                .setTitle("Physical copy")
                .setMessage("\"" + title + "\"\nWe will contact you to confirm the order.")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send request", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        sendOrder(bookId, etPhone.getText().toString().trim(),
                                etAddress.getText().toString().trim(), etNote.getText().toString().trim());
                    }
                })
                .show();
    }

    private void sendOrder(final int bookId, final String phone, final String address, final String note) {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String msg;
                JSONObject updated = null;
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("book_id", String.valueOf(bookId));
                    f.put("phone", phone);
                    f.put("address", address);
                    f.put("note", note);
                    JSONObject r = ApiClient.post("book_order.php", token, f);
                    updated = r.optJSONObject("book");
                    msg = "Request sent. We will contact you soon.";
                } catch (ApiClient.ApiException e) {
                    msg = e.getMessage();
                }
                final String shown = msg;
                final JSONObject book = updated;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (book != null) replaceBook(book);
                        Toast.makeText(LibraryActivity.this, LanguageManager.tr(LibraryActivity.this, shown) , Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    // -------------------------------------------------------------------- admin

    private void changeBook(final int id, final String field, final String value) {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("id", String.valueOf(id));
                    f.put(field, value);
                    final JSONObject b = ApiClient.post("set_book.php", token, f).optJSONObject("book");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing() && b != null) replaceBook(b);
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(LibraryActivity.this, LanguageManager.tr(LibraryActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void replaceBook(JSONObject updated) {
        JSONArray out = new JSONArray();
        for (int i = 0; i < books.length(); i++) {
            JSONObject b = books.optJSONObject(i);
            if (b == null) continue;
            out.put(b.optInt("id") == updated.optInt("id") ? updated : b);
        }
        books = out;
        render();
    }

    private void confirmDelete(final int id, String title) {
        new LanguageManager.Builder(this)
                .setTitle("Delete book?")
                .setMessage("\"" + title + "\" and its physical copy requests will be removed.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        deleteBook(id);
                    }
                })
                .show();
    }

    private void deleteBook(final int id) {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, String> f = new HashMap<String, String>();
                    f.put("id", String.valueOf(id));
                    ApiClient.post("delete_book.php", token, f);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            JSONArray out = new JSONArray();
                            for (int i = 0; i < books.length(); i++) {
                                JSONObject b = books.optJSONObject(i);
                                if (b != null && b.optInt("id") != id) out.put(b);
                            }
                            books = out;
                            render();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(LibraryActivity.this, LanguageManager.tr(LibraryActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
