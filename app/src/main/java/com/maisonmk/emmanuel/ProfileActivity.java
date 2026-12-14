package com.maisonmk.emmanuel;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends MkActivity {

    private static final int PICK_IMAGE = 101;

    private Session session;
    private ImageView ivAvatar;
    private EditText etName;
    private EditText etPhone;
    private EditText etCity;
    private EditText etProfession;
    private EditText etBio;
    private Button btnSave;
    private Button btnPhoto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_profile);
        BottomNav.attach(this, 4);
        Anim.cascadeScreen(this);

        ivAvatar = (ImageView) findViewById(R.id.ivAvatar);
        etName = (EditText) findViewById(R.id.etName);
        etPhone = (EditText) findViewById(R.id.etPhone);
        etCity = (EditText) findViewById(R.id.etCity);
        etProfession = (EditText) findViewById(R.id.etProfession);
        etBio = (EditText) findViewById(R.id.etBio);
        btnSave = (Button) findViewById(R.id.btnSave);
        btnPhoto = (Button) findViewById(R.id.btnPhoto);
        TextView tvEmail = (TextView) findViewById(R.id.tvEmail);
        TextView tvBack = (TextView) findViewById(R.id.tvBack);

        tvEmail.setText(session.email());
        etName.setText(session.name());
        etPhone.setText(session.phone());
        etCity.setText(session.city());
        etProfession.setText(session.profession());
        etBio.setText(session.bio());
        AvatarLoader.show(this, ivAvatar, session);

        tvBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        View.OnClickListener pick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        };
        btnPhoto.setOnClickListener(pick);
        ivAvatar.setOnClickListener(pick);

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveProfile();
            }
        });
    }

    private void pickImage() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(i, "Choose a photo"), PICK_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            uploadPhoto(data.getData());
        }
    }

    private void uploadPhoto(final Uri uri) {
        setBusy(true);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final Bitmap bmp = ImageUtil.decodeScaled(getContentResolver(), uri, 600);
                    if (bmp == null) {
                        showMessage("Could not read that picture.");
                        return;
                    }
                    byte[] jpeg = ImageUtil.toJpeg(bmp, 85);
                    JSONObject r = ApiClient.postFile("upload_photo.php", token, "photo", "photo.jpg", jpeg);
                    session.saveUser(r.getJSONObject("user"));

                    // Keep the new picture on the phone so it shows instantly everywhere.
                    ImageUtil.saveJpeg(bmp, AvatarLoader.cacheFile(ProfileActivity.this));
                    session.setCachedAvatarUrl(session.photoUrl());

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            ivAvatar.setImageBitmap(ImageUtil.circle(bmp));
                            setBusy(false);
                            Toast.makeText(ProfileActivity.this, LanguageManager.tr(ProfileActivity.this, "Photo updated"), Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    showMessage(e.getMessage());
                } catch (Exception e) {
                    showMessage("Could not upload the picture.");
                }
            }
        }).start();
    }

    private void saveProfile() {
        String name = etName.getText().toString().trim();
        if (name.length() < 2) {
            etName.setError(LanguageManager.tr(this, "Enter your full name"));
            return;
        }

        final Map<String, String> fields = new HashMap<String, String>();
        fields.put("name", name);
        fields.put("phone", etPhone.getText().toString().trim());
        fields.put("city", etCity.getText().toString().trim());
        fields.put("profession", etProfession.getText().toString().trim());
        fields.put("bio", etBio.getText().toString().trim());

        setBusy(true);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject r = ApiClient.post("profile.php", token, fields);
                    session.saveUser(r.getJSONObject("user"));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(ProfileActivity.this, LanguageManager.tr(ProfileActivity.this, "Profile saved"), Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    showMessage(e.getMessage());
                } catch (Exception e) {
                    showMessage("Unexpected reply from the server.");
                }
            }
        }).start();
    }

    private void showMessage(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                setBusy(false);
                Toast.makeText(ProfileActivity.this, LanguageManager.tr(ProfileActivity.this, message) , Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setBusy(boolean busy) {
        btnSave.setEnabled(!busy);
        btnPhoto.setEnabled(!busy);
        btnSave.setText(busy ? "Please wait..." : "Save profile");
    }
}
