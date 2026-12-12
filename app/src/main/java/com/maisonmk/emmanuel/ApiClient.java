package com.maisonmk.emmanuel;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;

/**
 * Talks to the Maison MK server. All methods BLOCK, so call them
 * from a background thread, never from the UI thread.
 */
public class ApiClient {

    public static final String BASE_URL = "https://maisonmk.alwaysdata.net/api/";

    /** Called while a file uploads. Return false to cancel the upload. */
    public interface UploadListener {
        boolean onProgress(long sent, long total);
    }

    /** A small file (a picture) that is already in memory, sent as one part of a form. */
    public static class FilePart {
        public final String field;
        public final String fileName;
        public final String mime;
        public final byte[] bytes;

        public FilePart(String field, String fileName, String mime, byte[] bytes) {
            this.field = field;
            this.fileName = fileName;
            this.mime = mime;
            this.bytes = bytes;
        }
    }

    public static class ApiException extends Exception {
        public final int code;

        public ApiException(String message, int code) {
            super(message);
            this.code = code;
        }
    }

    private static HttpURLConnection open(String fullUrl, String token) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(fullUrl).openConnection();
        if (c instanceof HttpsURLConnection && Build.VERSION.SDK_INT < 21) {
            try {
                SSLContext ctx = SSLContext.getInstance("TLSv1.2");
                ctx.init(null, null, null);
                ((HttpsURLConnection) c).setSSLSocketFactory(new Tls12SocketFactory(ctx.getSocketFactory()));
            } catch (Exception ignored) {
            }
        }
        c.setConnectTimeout(15000);
        c.setReadTimeout(25000);
        c.setRequestProperty("Accept", "application/json");
        if (token != null && token.length() > 0) {
            c.setRequestProperty("X-Auth-Token", token);
        }
        return c;
    }

    public static JSONObject get(String endpoint, String token) throws ApiException {
        HttpURLConnection c = null;
        try {
            c = open(BASE_URL + endpoint, token);
            c.setRequestMethod("GET");
            return readJson(c);
        } catch (IOException e) {
            throw new ApiException(networkMessage(), 0);
        } finally {
            if (c != null) c.disconnect();
        }
    }

    public static JSONObject post(String endpoint, String token, Map<String, String> fields) throws ApiException {
        return post(endpoint, token, fields, 25000);
    }

    /** Same, with a longer wait for the answer (the AI assistant can take a while). */
    public static JSONObject post(String endpoint, String token, Map<String, String> fields,
                                  int readTimeoutMs) throws ApiException {
        HttpURLConnection c = null;
        try {
            StringBuilder body = new StringBuilder();
            if (fields != null) {
                for (Map.Entry<String, String> e : fields.entrySet()) {
                    if (body.length() > 0) body.append('&');
                    String value = e.getValue() == null ? "" : e.getValue();
                    body.append(URLEncoder.encode(e.getKey(), "UTF-8"));
                    body.append('=');
                    body.append(URLEncoder.encode(value, "UTF-8"));
                }
            }
            byte[] data = body.toString().getBytes("UTF-8");

            c = open(BASE_URL + endpoint, token);
            c.setReadTimeout(readTimeoutMs);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(data.length);
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            OutputStream os = c.getOutputStream();
            try {
                os.write(data);
                os.flush();
            } finally {
                os.close();
            }
            return readJson(c);
        } catch (IOException e) {
            throw new ApiException(networkMessage(), 0);
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** Uploads one file as multipart/form-data. */
    public static JSONObject postFile(String endpoint, String token, String fieldName,
                                      String fileName, byte[] fileBytes) throws ApiException {
        HttpURLConnection c = null;
        try {
            String boundary = "----MaisonMK" + System.currentTimeMillis();
            String head = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + fileName + "\"\r\n"
                    + "Content-Type: image/jpeg\r\n\r\n";
            String tail = "\r\n--" + boundary + "--\r\n";

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            bos.write(head.getBytes("UTF-8"));
            bos.write(fileBytes);
            bos.write(tail.getBytes("UTF-8"));
            byte[] data = bos.toByteArray();

            c = open(BASE_URL + endpoint, token);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(data.length);
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            OutputStream os = c.getOutputStream();
            try {
                os.write(data);
                os.flush();
            } finally {
                os.close();
            }
            return readJson(c);
        } catch (IOException e) {
            throw new ApiException(networkMessage(), 0);
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /**
     * Uploads one (possibly large) file plus text fields as multipart/form-data.
     * The file is streamed from "in", so it never has to fit in memory.
     */
    public static JSONObject postMultipart(String endpoint, String token, Map<String, String> fields,
                                           String fileField, String fileName, String mime,
                                           InputStream in, long fileLength,
                                           UploadListener listener) throws ApiException {
        HttpURLConnection c = null;
        try {
            String boundary = "----MaisonMK" + System.currentTimeMillis();
            ByteArrayOutputStream hb = new ByteArrayOutputStream();
            if (fields != null) {
                for (Map.Entry<String, String> e : fields.entrySet()) {
                    String value = e.getValue() == null ? "" : e.getValue();
                    hb.write(("--" + boundary + "\r\n"
                            + "Content-Disposition: form-data; name=\"" + e.getKey() + "\"\r\n\r\n")
                            .getBytes("UTF-8"));
                    hb.write(value.getBytes("UTF-8"));
                    hb.write("\r\n".getBytes("UTF-8"));
                }
            }
            String safeName = fileName.replace("\"", "_").replace("\r", "_").replace("\n", "_");
            hb.write(("--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"" + fileField + "\"; filename=\"" + safeName + "\"\r\n"
                    + "Content-Type: " + mime + "\r\n\r\n").getBytes("UTF-8"));
            byte[] head = hb.toByteArray();
            byte[] tail = ("\r\n--" + boundary + "--\r\n").getBytes("UTF-8");
            long total = head.length + fileLength + tail.length;

            c = open(BASE_URL + endpoint, token);
            c.setReadTimeout(120000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            if (Build.VERSION.SDK_INT >= 19) {
                c.setFixedLengthStreamingMode(total);
            } else if (total < Integer.MAX_VALUE) {
                c.setFixedLengthStreamingMode((int) total);
            } else {
                throw new ApiException("This video is too big to upload from this Android version.", 0);
            }
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

            OutputStream os = c.getOutputStream();
            try {
                os.write(head);
                long sent = head.length;
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) != -1) {
                    os.write(buf, 0, n);
                    sent += n;
                    if (listener != null && !listener.onProgress(sent, total)) {
                        throw new ApiException("Upload cancelled.", -1);
                    }
                }
                os.write(tail);
                os.flush();
                if (listener != null) listener.onProgress(total, total);
            } finally {
                try {
                    os.close();
                } catch (IOException ignored) {
                }
            }
            return readJson(c);
        } catch (IOException e) {
            throw new ApiException(networkMessage(), 0);
        } finally {
            try {
                if (in != null) in.close();
            } catch (IOException ignored) {
            }
            if (c != null) c.disconnect();
        }
    }

    private static byte[] partHead(String boundary, String field, String fileName, String mime)
            throws IOException {
        String safeName = fileName.replace("\"", "_").replace("\r", "_").replace("\n", "_");
        return ("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + field + "\"; filename=\"" + safeName + "\"\r\n"
                + "Content-Type: " + mime + "\r\n\r\n").getBytes("UTF-8");
    }

    /**
     * Sends text fields, several small files (pictures) and, optionally, one big file that is
     * streamed from "streamIn" (a video), all in a single multipart/form-data request.
     * Pass streamIn = null to send no big file.
     */
    public static JSONObject postMultipartMixed(String endpoint, String token, Map<String, String> fields,
                                                List<FilePart> parts,
                                                String streamField, String streamName, String streamMime,
                                                InputStream streamIn, long streamLength,
                                                UploadListener listener) throws ApiException {
        HttpURLConnection c = null;
        try {
            String boundary = "----MaisonMK" + System.currentTimeMillis();
            ByteArrayOutputStream pre = new ByteArrayOutputStream();
            if (fields != null) {
                for (Map.Entry<String, String> e : fields.entrySet()) {
                    String value = e.getValue() == null ? "" : e.getValue();
                    pre.write(("--" + boundary + "\r\n"
                            + "Content-Disposition: form-data; name=\"" + e.getKey() + "\"\r\n\r\n")
                            .getBytes("UTF-8"));
                    pre.write(value.getBytes("UTF-8"));
                    pre.write("\r\n".getBytes("UTF-8"));
                }
            }
            if (parts != null) {
                for (FilePart p : parts) {
                    pre.write(partHead(boundary, p.field, p.fileName, p.mime));
                    pre.write(p.bytes);
                    pre.write("\r\n".getBytes("UTF-8"));
                }
            }
            byte[] prelude = pre.toByteArray();

            byte[] streamHead = null;
            byte[] tail;
            long total = prelude.length;
            if (streamIn != null) {
                streamHead = partHead(boundary, streamField, streamName, streamMime);
                tail = ("\r\n--" + boundary + "--\r\n").getBytes("UTF-8");
                total += streamHead.length + streamLength;
            } else {
                tail = ("--" + boundary + "--\r\n").getBytes("UTF-8");
            }
            total += tail.length;

            c = open(BASE_URL + endpoint, token);
            c.setReadTimeout(120000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            if (Build.VERSION.SDK_INT >= 19) {
                c.setFixedLengthStreamingMode(total);
            } else if (total < Integer.MAX_VALUE) {
                c.setFixedLengthStreamingMode((int) total);
            } else {
                throw new ApiException("This video is too big to upload from this Android version.", 0);
            }
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

            OutputStream os = c.getOutputStream();
            try {
                os.write(prelude);
                long sent = prelude.length;
                if (listener != null && !listener.onProgress(sent, total)) {
                    throw new ApiException("Upload cancelled.", -1);
                }
                if (streamIn != null) {
                    os.write(streamHead);
                    sent += streamHead.length;
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = streamIn.read(buf)) != -1) {
                        os.write(buf, 0, n);
                        sent += n;
                        if (listener != null && !listener.onProgress(sent, total)) {
                            throw new ApiException("Upload cancelled.", -1);
                        }
                    }
                }
                os.write(tail);
                os.flush();
                if (listener != null) listener.onProgress(total, total);
            } finally {
                try {
                    os.close();
                } catch (IOException ignored) {
                }
            }
            return readJson(c);
        } catch (IOException e) {
            throw new ApiException(networkMessage(), 0);
        } finally {
            try {
                if (streamIn != null) streamIn.close();
            } catch (IOException ignored) {
            }
            if (c != null) c.disconnect();
        }
    }

    /**
     * Downloads a file that needs the login (a private voice message) into "dest".
     * The file only appears at "dest" when it was downloaded completely.
     */
    public static void downloadToFile(String endpoint, String token, File dest) throws ApiException {
        HttpURLConnection c = null;
        InputStream in = null;
        OutputStream out = null;
        File tmp = new File(dest.getPath() + ".part");
        try {
            c = open(BASE_URL + endpoint, token);
            c.setRequestMethod("GET");
            c.setReadTimeout(60000);
            int code = c.getResponseCode();
            if (code != 200) {
                String text = readAll(c.getErrorStream());
                String msg = "Server error (" + code + "). Please try again.";
                try {
                    msg = new JSONObject(text).optString("message", msg);
                } catch (Exception ignored) {
                }
                throw new ApiException(msg, code);
            }
            in = c.getInputStream();
            out = new FileOutputStream(tmp);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            out.close();
            out = null;
            if (dest.exists()) dest.delete();
            if (!tmp.renameTo(dest)) {
                throw new ApiException("Could not save the voice message on this phone.", 0);
            }
        } catch (IOException e) {
            throw new ApiException(networkMessage(), 0);
        } finally {
            try {
                if (in != null) in.close();
            } catch (IOException ignored) {
            }
            try {
                if (out != null) out.close();
            } catch (IOException ignored) {
            }
            if (tmp.exists()) tmp.delete();
            if (c != null) c.disconnect();
        }
    }

    /**
     * Downloads a public file (a course PDF) from a full address into "dest", reporting progress.
     * The file only appears at "dest" when it was downloaded completely. Return false from the
     * listener to cancel.
     */
    public static void downloadUrlToFile(String fullUrl, File dest, UploadListener listener)
            throws ApiException {
        HttpURLConnection c = null;
        InputStream in = null;
        OutputStream out = null;
        File tmp = new File(dest.getPath() + ".part");
        try {
            c = open(fullUrl, null);
            c.setRequestMethod("GET");
            c.setRequestProperty("Accept", "application/pdf,*/*");
            c.setReadTimeout(60000);
            int code = c.getResponseCode();
            if (code != 200) {
                throw new ApiException(code == 404
                        ? "This document is no longer on the server."
                        : "Server error (" + code + "). Please try again.", code);
            }
            long total = c.getContentLength();
            in = c.getInputStream();
            out = new FileOutputStream(tmp);
            byte[] buf = new byte[16384];
            long got = 0;
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                got += n;
                if (listener != null && !listener.onProgress(got, total)) {
                    throw new ApiException("Download cancelled.", -1);
                }
            }
            out.close();
            out = null;
            if (dest.exists()) dest.delete();
            if (!tmp.renameTo(dest)) {
                throw new ApiException("Could not save the document on this phone.", 0);
            }
        } catch (IOException e) {
            throw new ApiException(networkMessage(), 0);
        } finally {
            try {
                if (in != null) in.close();
            } catch (IOException ignored) {
            }
            try {
                if (out != null) out.close();
            } catch (IOException ignored) {
            }
            if (tmp.exists()) tmp.delete();
            if (c != null) c.disconnect();
        }
    }

    /**
     * Downloads a big file (a video lesson) and can pick up where it stopped. The bytes go to
     * "dest.part"; if the connection drops the .part file is kept, and the next call asks the
     * server for only the missing rest (HTTP Range). When the file is complete it becomes "dest".
     * The listener returns false to cancel (the .part file is kept; the caller decides).
     */
    public static void downloadResumable(String fullUrl, File dest, UploadListener listener)
            throws ApiException {
        File tmp = new File(dest.getPath() + ".part");
        boolean retriedFromZero = false;
        while (true) {
            HttpURLConnection c = null;
            InputStream in = null;
            OutputStream out = null;
            try {
                long have = tmp.exists() ? tmp.length() : 0;
                c = open(fullUrl, null);
                c.setRequestMethod("GET");
                c.setRequestProperty("Accept", "*/*");
                c.setRequestProperty("Accept-Encoding", "identity");
                c.setReadTimeout(30000);
                if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
                int code = c.getResponseCode();

                if (code == 416) {
                    // Our partial copy does not fit the file on the server any more: start again.
                    tmp.delete();
                    if (retriedFromZero) throw new ApiException("Download failed. Please try again.", code);
                    retriedFromZero = true;
                    continue;
                }
                if (code != 200 && code != 206) {
                    throw new ApiException(code == 404
                            ? "This lesson is no longer on the server."
                            : "Server error (" + code + "). Please try again.", code);
                }

                boolean append = code == 206 && have > 0;
                long total;
                if (append) {
                    total = -1;
                    String range = c.getHeaderField("Content-Range");   // "bytes 100-999/1000"
                    if (range != null && range.indexOf('/') > 0) {
                        try {
                            total = Long.parseLong(range.substring(range.indexOf('/') + 1).trim());
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    if (total < 0 && c.getContentLength() > 0) total = have + c.getContentLength();
                } else {
                    have = 0;                                   // the server sent the whole file
                    total = c.getContentLength();
                }

                in = c.getInputStream();
                out = new FileOutputStream(tmp, append);
                byte[] buf = new byte[65536];
                long got = have;
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    got += n;
                    if (listener != null && !listener.onProgress(got, total)) {
                        throw new ApiException("Download cancelled.", -1);
                    }
                }
                out.close();
                out = null;

                if (total > 0 && got < total) {
                    throw new ApiException(networkMessage(), 0);   // ended early: resume next time
                }
                if (dest.exists()) dest.delete();
                if (!tmp.renameTo(dest)) {
                    throw new ApiException("Could not save the lesson on this phone.", 0);
                }
                return;
            } catch (IOException e) {
                File parent = dest.getParentFile();
                if (parent != null && parent.getUsableSpace() < 1024 * 1024) {
                    throw new ApiException("Not enough storage space on this phone.", 0);
                }
                throw new ApiException(networkMessage(), 0);
            } finally {
                try {
                    if (in != null) in.close();
                } catch (IOException ignored) {
                }
                try {
                    if (out != null) out.close();
                } catch (IOException ignored) {
                }
                if (c != null) c.disconnect();
            }
        }
    }

    /** Downloads a picture, scaled down while decoding so it never uses too much memory. Null if it fails. */
    public static Bitmap downloadBitmapScaled(String url, int maxSide) {
        HttpURLConnection c = null;
        InputStream in = null;
        try {
            c = open(url, null);
            c.setRequestMethod("GET");
            if (c.getResponseCode() != 200) return null;
            in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            byte[] data = out.toByteArray();

            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            int sample = 1;
            while (o.outWidth / sample > maxSide * 2 || o.outHeight / sample > maxSide * 2) {
                sample *= 2;
            }
            o.inJustDecodeBounds = false;
            o.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o);
        } catch (Exception e) {
            return null;
        } catch (OutOfMemoryError e) {
            return null;
        } finally {
            try {
                if (in != null) in.close();
            } catch (IOException ignored) {
            }
            if (c != null) c.disconnect();
        }
    }

    /** Returns null if the picture can't be downloaded. */
    public static Bitmap downloadBitmap(String url) {
        HttpURLConnection c = null;
        InputStream in = null;
        try {
            c = open(url, null);
            c.setRequestMethod("GET");
            if (c.getResponseCode() != 200) return null;
            in = c.getInputStream();
            return BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        } finally {
            try {
                if (in != null) in.close();
            } catch (IOException ignored) {
            }
            if (c != null) c.disconnect();
        }
    }

    private static JSONObject readJson(HttpURLConnection c) throws IOException, ApiException {
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String text = readAll(in);
        JSONObject json = null;
        try {
            json = new JSONObject(text);
        } catch (Exception e) {
            // The server sometimes prints a PHP warning in front of the JSON: use the JSON part.
            int a = text.indexOf('{');
            int b = text.lastIndexOf('}');
            if (a >= 0 && b > a) {
                try {
                    json = new JSONObject(text.substring(a, b + 1));
                } catch (Exception ignored) {
                }
            }
        }
        if (json == null) {
            if (code == 413) {
                throw new ApiException("This video is larger than the server allows.", code);
            }
            throw new ApiException(describeBadReply(c, code, text), code);
        }
        if (!json.optBoolean("ok", false)) {
            throw new ApiException(json.optString("message", "Request failed."), code);
        }
        return json;
    }

    /** "Server error (404) - chat_messages.php: <what the server really said>" */
    private static String describeBadReply(HttpURLConnection c, int code, String text) {
        String where = "";
        try {
            String path = c.getURL().getPath();
            where = path.substring(path.lastIndexOf('/') + 1);
        } catch (Exception ignored) {
        }
        String seen = text == null ? "" : text.replaceAll("(?s)<(script|style).*?</\\1>", " ")
                .replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
        if (seen.length() > 160) seen = seen.substring(0, 160) + "...";
        if (seen.length() == 0) seen = "the server sent an empty reply";
        return "Server error (" + code + ")" + (where.length() > 0 ? " - " + where : "") + ": " + seen;
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), "UTF-8");
        } finally {
            in.close();
        }
    }

    private static String networkMessage() {
        return "Can't reach the server. Check your internet connection and try again.";
    }
}
