package com.maisonmk.emmanuel;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;

/** Our own camera: live preview, shutter, flash, front / back switch, then "Retake" or "Use photo". */
public class CameraActivity extends MkActivity {

    public static final String EXTRA_PATH = "path";
    private static final int REQ_CAMERA = 41;

    private PreviewView preview;
    private ProcessCameraProvider provider;
    private ImageCapture capture;
    private int lens = CameraSelector.LENS_FACING_BACK;
    private int flash = ImageCapture.FLASH_MODE_OFF;
    private boolean taking = false;

    private ChatIconView btnFlash;
    private ChatIconView btnFlip;
    private View shutter;
    private View liveControls;
    private FrameLayout reviewBox;
    private ImageView reviewImage;
    private File shot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF000000);
        getWindow().setNavigationBarColor(0xFF000000);
        buildUi();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_CAMERA) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            Toast.makeText(this, LanguageManager.tr(this, "Allow the camera to take photos."), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);

        preview = new PreviewView(this);
        preview.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        root.addView(preview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // ---- live controls
        FrameLayout live = new FrameLayout(this);
        liveControls = live;
        root.addView(live, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView close = new TextView(this);
        close.setText("\u2715");
        close.setTextColor(0xFFFFFFFF);
        close.setTextSize(18);
        close.setGravity(Gravity.CENTER);
        close.setBackgroundResource(R.drawable.bg_circle_dark);
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.TOP | Gravity.LEFT);
        cl.topMargin = dp(36);
        cl.leftMargin = dp(16);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        live.addView(close, cl);

        btnFlash = new ChatIconView(this);
        btnFlash.setIcon(ChatIconView.FLASH_OFF);
        btnFlash.setBackgroundResource(R.drawable.bg_circle_dark);
        btnFlash.setPadding(dp(11), dp(11), dp(11), dp(11));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.TOP | Gravity.RIGHT);
        fl.topMargin = dp(36);
        fl.rightMargin = dp(16);
        btnFlash.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cycleFlash();
            }
        });
        live.addView(btnFlash, fl);

        shutter = new View(this);
        shutter.setBackgroundResource(R.drawable.bg_shutter);
        shutter.setClickable(true);
        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(dp(78), dp(78),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        sl.bottomMargin = dp(40);
        shutter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                takePhoto();
            }
        });
        live.addView(shutter, sl);

        btnFlip = new ChatIconView(this);
        btnFlip.setIcon(ChatIconView.FLIP);
        btnFlip.setBackgroundResource(R.drawable.bg_circle_dark);
        btnFlip.setPadding(dp(12), dp(12), dp(12), dp(12));
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(dp(52), dp(52),
                Gravity.BOTTOM | Gravity.RIGHT);
        fp.bottomMargin = dp(52);
        fp.rightMargin = dp(32);
        btnFlip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                lens = (lens == CameraSelector.LENS_FACING_BACK)
                        ? CameraSelector.LENS_FACING_FRONT : CameraSelector.LENS_FACING_BACK;
                bindCamera();
            }
        });
        live.addView(btnFlip, fp);

        // ---- review ("Retake" / "Use photo")
        reviewBox = new FrameLayout(this);
        reviewBox.setBackgroundColor(0xFF000000);
        reviewBox.setVisibility(View.GONE);
        reviewImage = new ImageView(this);
        reviewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        reviewBox.addView(reviewImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView retake = new TextView(this);
        retake.setText("Retake");
        retake.setTextColor(0xFFFFFFFF);
        retake.setTextSize(16);
        retake.setGravity(Gravity.CENTER);
        retake.setBackgroundResource(R.drawable.bg_pill_dark);
        FrameLayout.LayoutParams rl = new FrameLayout.LayoutParams(dp(110), dp(48),
                Gravity.BOTTOM | Gravity.LEFT);
        rl.bottomMargin = dp(40);
        rl.leftMargin = dp(24);
        retake.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                discardShot();
            }
        });
        reviewBox.addView(retake, rl);

        TextView use = new TextView(this);
        use.setText("Use photo");
        use.setTextColor(0xFFFFFFFF);
        use.setTextSize(16);
        use.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        use.setGravity(Gravity.CENTER);
        use.setBackgroundResource(R.drawable.bg_button);
        FrameLayout.LayoutParams ul = new FrameLayout.LayoutParams(dp(140), dp(52),
                Gravity.BOTTOM | Gravity.RIGHT);
        ul.bottomMargin = dp(38);
        ul.rightMargin = dp(24);
        use.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (shot == null) return;
                Intent r = new Intent();
                r.putExtra(EXTRA_PATH, shot.getAbsolutePath());
                setResult(RESULT_OK, r);
                shot = null;
                finish();
            }
        });
        reviewBox.addView(use, ul);
        root.addView(reviewBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
    }

    // ---------- camera ----------

    private void startCamera() {
        final ListenableFuture<ProcessCameraProvider> f = ProcessCameraProvider.getInstance(this);
        f.addListener(new Runnable() {
            @Override
            public void run() {
                try {
                    provider = f.get();
                    bindCamera();
                } catch (Exception e) {
                    Toast.makeText(CameraActivity.this, LanguageManager.tr(CameraActivity.this, "Can't start the camera."), Toast.LENGTH_LONG).show();
                    finish();
                }
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCamera() {
        if (provider == null) return;
        try {
            provider.unbindAll();
            Preview p = new Preview.Builder().build();
            p.setSurfaceProvider(preview.getSurfaceProvider());
            capture = new ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(flash)
                    .build();
            CameraSelector sel = new CameraSelector.Builder().requireLensFacing(lens).build();
            provider.bindToLifecycle(this, sel, p, capture);
        } catch (Exception e) {
            // this phone has no such camera (for example no front camera)
            if (lens == CameraSelector.LENS_FACING_FRONT) {
                lens = CameraSelector.LENS_FACING_BACK;
                Toast.makeText(this, LanguageManager.tr(this, "No front camera on this phone."), Toast.LENGTH_SHORT).show();
                bindCamera();
            } else {
                Toast.makeText(this, LanguageManager.tr(this, "Can't start the camera."), Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void cycleFlash() {
        if (flash == ImageCapture.FLASH_MODE_OFF) {
            flash = ImageCapture.FLASH_MODE_AUTO;
            btnFlash.setIcon(ChatIconView.FLASH);
            btnFlash.setColor(0xFFFFFFFF);
        } else if (flash == ImageCapture.FLASH_MODE_AUTO) {
            flash = ImageCapture.FLASH_MODE_ON;
            btnFlash.setIcon(ChatIconView.FLASH);
            btnFlash.setColor(0xFFFFD54A);
        } else {
            flash = ImageCapture.FLASH_MODE_OFF;
            btnFlash.setIcon(ChatIconView.FLASH_OFF);
            btnFlash.setColor(0xFFFFFFFF);
        }
        if (capture != null) capture.setFlashMode(flash);
    }

    private void takePhoto() {
        if (taking || capture == null) return;
        taking = true;
        File dir = new File(getCacheDir(), "chat_camera");
        if (!dir.exists()) dir.mkdirs();
        final File f = new File(dir, "shot_" + System.currentTimeMillis() + ".jpg");
        ImageCapture.Metadata md = new ImageCapture.Metadata();
        md.setReversedHorizontal(lens == CameraSelector.LENS_FACING_FRONT);
        ImageCapture.OutputFileOptions opts = new ImageCapture.OutputFileOptions.Builder(f)
                .setMetadata(md).build();
        capture.takePicture(opts, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(ImageCapture.OutputFileResults r) {
                        taking = false;
                        showReview(f);
                    }

                    @Override
                    public void onError(ImageCaptureException e) {
                        taking = false;
                        f.delete();
                        Toast.makeText(CameraActivity.this, LanguageManager.tr(CameraActivity.this, "Could not take the photo. Try again."),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showReview(File f) {
        try {
            Bitmap b = ImageUtil.decodeOriented(getContentResolver(), Uri.fromFile(f), 1600);
            if (b == null) throw new Exception("empty");
            reviewImage.setImageBitmap(b);
        } catch (Exception e) {
            f.delete();
            Toast.makeText(this, LanguageManager.tr(this, "Could not open the photo. Try again."), Toast.LENGTH_LONG).show();
            return;
        }
        shot = f;
        reviewBox.setVisibility(View.VISIBLE);
        liveControls.setVisibility(View.GONE);
    }

    private void discardShot() {
        if (shot != null) shot.delete();
        shot = null;
        reviewImage.setImageDrawable(null);
        reviewBox.setVisibility(View.GONE);
        liveControls.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (shot != null) shot.delete();   // not used: throw it away
    }
}
