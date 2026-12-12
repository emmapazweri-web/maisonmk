package com.maisonmk.emmanuel;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.util.LruCache;
import android.util.Size;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Our own gallery: a grid of the phone's pictures (newest first), a camera tile, albums,
 * and several pictures can be ticked and sent together. Returns EXTRA_URIS (a list of strings).
 */
public class ImagePickerActivity extends AppCompatActivity {

    public static final String EXTRA_URIS = "uris";
    public static final int MAX_PICK = 6;

    private static final int REQ_PERM = 31;
    private static final int REQ_CAMERA = 32;
    private static final int REQ_SYSTEM = 33;
    private static final int MAX_LOADED = 1500;

    private static class Item {
        long id;
        Uri uri;
        String bucket;
    }

    private final Handler ui = new Handler();
    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private final LruCache<Long, Bitmap> cache = new LruCache<Long, Bitmap>(
            (int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
        @Override
        protected int sizeOf(Long key, Bitmap b) {
            return b.getByteCount() / 1024;
        }
    };

    private final List<Item> all = new ArrayList<Item>();
    private final List<Item> shown = new ArrayList<Item>();
    private final ArrayList<Item> selected = new ArrayList<Item>();
    private String bucket = null;      // null = all pictures

    private GridView grid;
    private TextView tvTitle;
    private TextView btnSend;
    private LinearLayout deniedBox;
    private BaseAdapter adapter;
    private int cell;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        if (hasPermission()) {
            loadPictures();
        } else {
            requestPermissions(new String[]{permission()}, REQ_PERM);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }

    private String permission() {
        return Build.VERSION.SDK_INT >= 33
                ? "android.permission.READ_MEDIA_IMAGES"
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private boolean hasPermission() {
        return Build.VERSION.SDK_INT < 23
                || ContextCompat.checkSelfPermission(this, permission()) == PackageManager.PERMISSION_GRANTED;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    // ---------- screen ----------

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFFFF);

        // header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.bg_header_modern);
        header.setPadding(dp(12), dp(34), dp(16), dp(14));

        TextView back = new TextView(this);
        back.setText("‹ Back");
        back.setTextColor(0xFFFFFFFF);
        back.setTextSize(16);
        back.setPadding(dp(6), dp(6), dp(10), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setResult(RESULT_CANCELED);
                finish();
            }
        });
        header.addView(back);

        tvTitle = new TextView(this);
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(17);
        tvTitle.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        tvTitle.setSingleLine(true);
        tvTitle.setPadding(dp(8), dp(6), dp(8), dp(6));
        tvTitle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseAlbum();
            }
        });
        header.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView files = new TextView(this);
        files.setText("Files");
        files.setTextColor(0xFFFFFFFF);
        files.setTextSize(15);
        files.setBackgroundResource(R.drawable.bg_pill_dark);
        files.setPadding(dp(14), dp(7), dp(14), dp(7));
        files.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSystemPicker();
            }
        });
        header.addView(files);
        root.addView(header);

        FrameLayout body = new FrameLayout(this);
        root.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        int gap = dp(2);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        cell = (screenW - gap * 2) / 3;

        grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(gap);
        grid.setVerticalSpacing(gap);
        grid.setStretchMode(GridView.NO_STRETCH);
        grid.setColumnWidth(cell);
        grid.setVerticalScrollBarEnabled(false);
        adapter = new GridAdapter();
        grid.setAdapter(adapter);
        body.addView(grid, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // shown when the permission is refused
        deniedBox = new LinearLayout(this);
        deniedBox.setOrientation(LinearLayout.VERTICAL);
        deniedBox.setGravity(Gravity.CENTER);
        deniedBox.setPadding(dp(32), dp(32), dp(32), dp(32));
        deniedBox.setVisibility(View.GONE);
        TextView msg = new TextView(this);
        msg.setText("Allow access to your photos to pick them here. You can still take a picture or choose from Files.");
        msg.setTextColor(0xFF59657D);
        msg.setTextSize(15);
        msg.setGravity(Gravity.CENTER);
        deniedBox.addView(msg);
        TextView allow = new TextView(this);
        allow.setText("Allow access");
        allow.setTextColor(0xFFFFFFFF);
        allow.setTextSize(15);
        allow.setGravity(Gravity.CENTER);
        allow.setBackgroundResource(R.drawable.bg_button);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(200), dp(48));
        al.topMargin = dp(18);
        allow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestPermissions(new String[]{permission()}, REQ_PERM);
            }
        });
        deniedBox.addView(allow, al);
        TextView cam = new TextView(this);
        cam.setText("Open camera");
        cam.setTextColor(0xFF173B8F);
        cam.setTextSize(15);
        cam.setGravity(Gravity.CENTER);
        cam.setPadding(dp(12), dp(12), dp(12), dp(12));
        cam.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openCamera();
            }
        });
        deniedBox.addView(cam);
        body.addView(deniedBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // send bar
        btnSend = new TextView(this);
        btnSend.setTextColor(0xFFFFFFFF);
        btnSend.setTextSize(16);
        btnSend.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        btnSend.setGravity(Gravity.CENTER);
        btnSend.setBackgroundResource(R.drawable.bg_button);
        btnSend.setVisibility(View.GONE);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        sl.setMargins(dp(16), dp(10), dp(16), dp(14));
        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishWithSelection();
            }
        });
        root.addView(btnSend, sl);

        setContentView(root);
        updateHeader();
    }

    private void updateHeader() {
        tvTitle.setText((bucket == null ? "Recent photos" : bucket) + " ▾");
        if (selected.isEmpty()) {
            btnSend.setVisibility(View.GONE);
        } else {
            btnSend.setVisibility(View.VISIBLE);
            btnSend.setText("Send " + selected.size() + (selected.size() == 1 ? " photo" : " photos"));
        }
    }

    // ---------- loading the pictures ----------

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_PERM) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            deniedBox.setVisibility(View.GONE);
            grid.setVisibility(View.VISIBLE);
            loadPictures();
        } else {
            grid.setVisibility(View.GONE);
            deniedBox.setVisibility(View.VISIBLE);
        }
    }

    private void loadPictures() {
        pool.execute(new Runnable() {
            @Override
            public void run() {
                final List<Item> found = new ArrayList<Item>();
                Cursor c = null;
                try {
                    c = getContentResolver().query(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            new String[]{MediaStore.Images.Media._ID,
                                    MediaStore.Images.Media.BUCKET_DISPLAY_NAME},
                            null, null, MediaStore.Images.Media.DATE_ADDED + " DESC");
                    if (c != null) {
                        int iId = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                        int iB = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME);
                        while (c.moveToNext() && found.size() < MAX_LOADED) {
                            Item it = new Item();
                            it.id = c.getLong(iId);
                            it.uri = ContentUris.withAppendedId(
                                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, it.id);
                            it.bucket = c.getString(iB) == null ? "Other" : c.getString(iB);
                            found.add(it);
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    if (c != null) c.close();
                }
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        all.clear();
                        all.addAll(found);
                        applyBucket();
                    }
                });
            }
        });
    }

    private void applyBucket() {
        shown.clear();
        for (int i = 0; i < all.size(); i++) {
            Item it = all.get(i);
            if (bucket == null || bucket.equals(it.bucket)) shown.add(it);
        }
        updateHeader();
        adapter.notifyDataSetChanged();
        grid.setSelection(0);
    }

    private void chooseAlbum() {
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < all.size(); i++) {
            String b = all.get(i).bucket;
            Integer n = counts.get(b);
            counts.put(b, n == null ? 1 : n + 1);
        }
        final String[] names = new String[counts.size() + 1];
        final String[] keys = new String[counts.size() + 1];
        names[0] = "Recent photos (" + all.size() + ")";
        keys[0] = null;
        int k = 1;
        for (java.util.Map.Entry<String, Integer> e : counts.entrySet()) {
            names[k] = e.getKey() + " (" + e.getValue() + ")";
            keys[k] = e.getKey();
            k++;
        }
        new AlertDialog.Builder(this)
                .setTitle("Albums")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        bucket = keys[which];
                        applyBucket();
                    }
                })
                .show();
    }

    // ---------- thumbnails ----------

    private Bitmap makeThumb(Item it) {
        ContentResolver cr = getContentResolver();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                return cr.loadThumbnail(it.uri, new Size(320, 320), null);
            }
            Bitmap b = MediaStore.Images.Thumbnails.getThumbnail(
                    cr, it.id, MediaStore.Images.Thumbnails.MINI_KIND, null);
            if (b != null) return b;
        } catch (Exception ignored) {
        }
        try {
            return ImageUtil.decodeScaled(cr, it.uri, 320);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- the grid ----------

    private class Holder {
        FrameLayout box;
        ImageView img;
        View dim;
        TextView badge;
        ChatIconView camera;
        long tag = -1;
    }

    private class GridAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shown.size() + 1;       // the first tile is the camera
        }

        @Override
        public Object getItem(int position) {
            return position == 0 ? null : shown.get(position - 1);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            Holder h;
            if (convertView == null) {
                h = new Holder();
                h.box = new FrameLayout(ImagePickerActivity.this);
                h.box.setLayoutParams(new GridView.LayoutParams(cell, cell));
                h.box.setBackgroundColor(0xFFE8ECF5);

                h.img = new ImageView(ImagePickerActivity.this);
                h.img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                h.box.addView(h.img, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

                h.dim = new View(ImagePickerActivity.this);
                h.dim.setBackgroundColor(0x66FFFFFF);
                h.box.addView(h.dim, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

                h.badge = new TextView(ImagePickerActivity.this);
                h.badge.setTextColor(0xFFFFFFFF);
                h.badge.setTextSize(12);
                h.badge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                h.badge.setGravity(Gravity.CENTER);
                FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(dp(24), dp(24),
                        Gravity.TOP | Gravity.RIGHT);
                bl.topMargin = dp(6);
                bl.rightMargin = dp(6);
                h.box.addView(h.badge, bl);

                h.camera = new ChatIconView(ImagePickerActivity.this);
                h.camera.setIcon(ChatIconView.CAMERA);
                h.camera.setColor(0xFF173B8F);
                h.camera.setPadding(dp(34), dp(34), dp(34), dp(34));
                h.box.addView(h.camera, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                h.box.setTag(h);
            } else {
                h = (Holder) convertView.getTag();
            }

            if (position == 0) {
                h.img.setImageDrawable(null);
                h.tag = -1;
                h.dim.setVisibility(View.GONE);
                h.badge.setVisibility(View.GONE);
                h.camera.setVisibility(View.VISIBLE);
                h.box.setBackgroundColor(0xFFE6ECFA);
                h.box.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openCamera();
                    }
                });
                return h.box;
            }

            final Item it = shown.get(position - 1);
            h.camera.setVisibility(View.GONE);
            h.box.setBackgroundColor(0xFFE8ECF5);
            bindThumb(h, it);
            bindSelection(h, it);
            h.box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggle(it);
                }
            });
            return h.box;
        }
    }

    private void bindThumb(final Holder h, final Item it) {
        h.tag = it.id;
        Bitmap hit = cache.get(it.id);
        if (hit != null) {
            h.img.setImageBitmap(hit);
            return;
        }
        h.img.setImageDrawable(null);
        pool.execute(new Runnable() {
            @Override
            public void run() {
                final Bitmap b = makeThumb(it);
                if (b == null) return;
                cache.put(it.id, b);
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (h.tag == it.id) h.img.setImageBitmap(b);
                    }
                });
            }
        });
    }

    private void bindSelection(Holder h, Item it) {
        int n = selected.indexOf(it);
        h.badge.setVisibility(View.VISIBLE);
        if (n >= 0) {
            h.badge.setBackgroundResource(R.drawable.bg_select_on);
            h.badge.setText(String.valueOf(n + 1));
            h.dim.setVisibility(View.VISIBLE);
        } else {
            h.badge.setBackgroundResource(R.drawable.bg_select_off);
            h.badge.setText("");
            h.dim.setVisibility(View.GONE);
        }
    }

    private void toggle(Item it) {
        int n = selected.indexOf(it);
        if (n >= 0) {
            selected.remove(n);
        } else {
            if (selected.size() >= MAX_PICK) {
                Toast.makeText(this, "You can send up to " + MAX_PICK + " photos at once.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            selected.add(it);
        }
        updateHeader();
        adapter.notifyDataSetChanged();     // numbers of the other pictures may change
    }

    // ---------- leaving ----------

    private void finishWithSelection() {
        ArrayList<String> out = new ArrayList<String>();
        for (int i = 0; i < selected.size(); i++) out.add(selected.get(i).uri.toString());
        returnUris(out);
    }

    private void returnUris(ArrayList<String> uris) {
        Intent r = new Intent();
        r.putStringArrayListExtra(EXTRA_URIS, uris);
        setResult(RESULT_OK, r);
        finish();
    }

    private void openCamera() {
        startActivityForResult(new Intent(this, CameraActivity.class), REQ_CAMERA);
    }

    private void openSystemPicker() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "Choose a photo"), REQ_SYSTEM);
        } catch (Exception e) {
            Toast.makeText(this, "No file app found.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        ArrayList<String> out = new ArrayList<String>();
        if (requestCode == REQ_CAMERA) {
            String path = data.getStringExtra(CameraActivity.EXTRA_PATH);
            if (path != null) out.add(Uri.fromFile(new File(path)).toString());
        } else if (requestCode == REQ_SYSTEM && data.getData() != null) {
            out.add(data.getData().toString());
        }
        if (!out.isEmpty()) returnUris(out);
    }
}
