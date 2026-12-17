package com.maisonmk.emmanuel;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Shares files from cache (bug screenshots, certificates) with other apps via content:// URIs.
 */
public class ShareProvider extends ContentProvider {

    public static final String AUTHORITY = "com.maisonmk.emmanuel.share";
    public static final String DIR = "bug_shots";
    public static final String CERTS = "certs";

    public static File dir(Context c) {
        File d = new File(c.getCacheDir(), DIR);
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File certsDir(Context c) {
        File d = new File(c.getCacheDir(), CERTS);
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File updatesDir(Context c) {
        File d = new File(c.getCacheDir(), "updates");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static Uri uriFor(File f) {
        // Prefix encodes which folder
        String name = f.getName();
        File parent = f.getParentFile();
        if (parent != null && CERTS.equals(parent.getName())) {
            return Uri.parse("content://" + AUTHORITY + "/certs/" + name);
        }
        if (parent != null && "updates".equals(parent.getName())) {
            return Uri.parse("content://" + AUTHORITY + "/updates/" + name);
        }
        return Uri.parse("content://" + AUTHORITY + "/" + name);
    }

    /** @deprecated use uriFor(File) */
    public static Uri uriFor(Context ignored, File f) {
        return uriFor(f);
    }

    private File resolve(Uri uri) throws FileNotFoundException {
        String path = uri.getPath();
        if (path == null) throw new FileNotFoundException("empty");
        if (path.startsWith("/")) path = path.substring(1);
        if (path.equals("updates/update.apk")) {
            File f = new File(updatesDir(getContext()), "update.apk");
            if (!f.exists()) throw new FileNotFoundException("update.apk");
            return f;
        }
        if (path.startsWith("certs/")) {
            String name = path.substring("certs/".length());
            if (name.contains("/") || name.contains("..")) throw new FileNotFoundException("Bad name");
            File f = new File(certsDir(getContext()), name);
            if (!f.exists()) throw new FileNotFoundException(name);
            return f;
        }
        String name = uri.getLastPathSegment();
        if (name == null || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException("Bad name");
        }
        File f = new File(dir(getContext()), name);
        if (!f.exists()) throw new FileNotFoundException(name);
        return f;
    }

    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(resolve(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        try {
            File f = resolve(uri);
            String[] cols = {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
            MatrixCursor c = new MatrixCursor(cols);
            c.addRow(new Object[]{f.getName(), f.length()});
            return c;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override public String getType(Uri uri) {
        return String.valueOf(uri.getPath()).endsWith(".apk")
                ? "application/vnd.android.package-archive" : "image/jpeg";
    }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
