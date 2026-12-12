package com.maisonmk.emmanuel;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import org.json.JSONObject;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Admin helper: reads a PDF the admin picked and uploads it to a course. */
public final class PdfUpload {

    public static final int MAX_PDFS = 5;
    public static final long MAX_BYTES = 20L * 1024 * 1024;

    private PdfUpload() {
    }

    /** Name and size of a picked file. */
    public static class Info {
        public String name = "document.pdf";
        public long size = -1;
    }

    public static Info read(ContentResolver cr, Uri uri) {
        Info info = new Info();
        Cursor c = null;
        try {
            c = cr.query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int s = c.getColumnIndex(OpenableColumns.SIZE);
                if (n >= 0 && c.getString(n) != null) info.name = c.getString(n);
                if (s >= 0 && !c.isNull(s)) info.size = c.getLong(s);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        if (info.size <= 0) {
            try {
                AssetFileDescriptor fd = cr.openAssetFileDescriptor(uri, "r");
                if (fd != null) {
                    info.size = fd.getLength();
                    fd.close();
                }
            } catch (Exception ignored) {
            }
        }
        if (!info.name.toLowerCase(java.util.Locale.US).endsWith(".pdf")) info.name += ".pdf";
        return info;
    }

    /** A readable reason this file can't be sent, or null if it is fine. */
    public static String problem(Info info) {
        if (info.size <= 0) return "Can't read this file.";
        if (info.size > MAX_BYTES) return "Over 20 MB.";
        return null;
    }

    /** Uploads one PDF to a course. Returns the updated course. Call from a background thread. */
    public static JSONObject upload(Context ctx, String token, int courseId, Uri uri, Info info,
                                    ApiClient.UploadListener listener) throws ApiClient.ApiException {
        return upload(ctx, token, courseId, uri, info, false, listener);
    }

    /** Same, and marks the PDF as PRO (paid) when premium is true. */
    public static JSONObject upload(Context ctx, String token, int courseId, Uri uri, Info info,
                                    boolean premium, ApiClient.UploadListener listener) throws ApiClient.ApiException {
        InputStream in = null;
        try {
            in = ctx.getContentResolver().openInputStream(uri);
        } catch (Exception ignored) {
        }
        if (in == null) throw new ApiClient.ApiException("Can't read " + info.name + ".", 0);

        Map<String, String> fields = new HashMap<String, String>();
        fields.put("course_id", String.valueOf(courseId));
        fields.put("premium", premium ? "1" : "0");
        JSONObject r = ApiClient.postMultipart("add_course_pdf.php", token, fields,
                "pdf", info.name, "application/pdf", in, info.size, listener);
        return r.optJSONObject("course");
    }
}
