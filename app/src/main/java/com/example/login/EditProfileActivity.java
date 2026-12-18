package com.example.login;

import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;
import android.database.Cursor;
import android.provider.OpenableColumns;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import android.view.View;
import android.widget.ProgressBar;
import androidx.activity.OnBackPressedCallback;
public class EditProfileActivity extends AppCompatActivity {

    private static final long MAX_PHOTO_SIZE =
            5L * 1024 * 1024; // 5 MB

    private EditText etEditName, etEditEmail, etEditPhone;

    private Button btnSaveProfile, btnCancelEdit;
    private Button btnChoosePhoto, btnRemovePhoto;

    private ImageView ivProfilePhoto;
    private TextView tvPhotoUploadStatus;
    private ProgressBar progressProfileLoading;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private String currentUid;
    private boolean hasProfilePhoto = false;
    private boolean isUploadingPhoto = false;
    private String originalName = "";
    private String originalPhone = "";
    private void setupBackNavigation() {

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {

                        String currentName =
                                etEditName.getText().toString().trim();

                        String currentPhone =
                                etEditPhone.getText().toString().trim();

                        boolean hasUnsavedChanges =
                                !currentName.equals(originalName) ||
                                        !currentPhone.equals(originalPhone);

                        if (hasUnsavedChanges) {

                            new androidx.appcompat.app.AlertDialog.Builder(
                                    EditProfileActivity.this
                            )
                                    .setTitle("Discard Changes?")
                                    .setMessage(
                                            "You have unsaved changes. Are you sure you want to leave?"
                                    )
                                    .setPositiveButton("Discard",
                                            (dialog, which) -> finish())
                                    .setNegativeButton("Stay",
                                            (dialog, which) -> dialog.dismiss())
                                    .setCancelable(false)
                                    .show();

                        } else {
                            finish();
                        }
                    }
                }
        );
    }

    private final ActivityResultLauncher<String> photoPicker =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null) {

                            String validationMessage =
                                    validateSelectedPhoto(uri);

                            if (validationMessage != null) {
                                tvPhotoUploadStatus.setText(
                                        validationMessage);

                                Toast.makeText(
                                        this,
                                        validationMessage,
                                        Toast.LENGTH_LONG
                                ).show();

                                return;
                            }

                            ivProfilePhoto.setImageURI(uri);
                            uploadProfilePhoto(uri);
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);
        setupBackNavigation();
        progressProfileLoading = findViewById(R.id.progressProfileLoading);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance("default");

        // Connect profile fields
        etEditName = findViewById(R.id.etEditName);
        etEditEmail = findViewById(R.id.etEditEmail);
        etEditPhone = findViewById(R.id.etEditPhone);

        // Connect buttons
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnCancelEdit = findViewById(R.id.btnCancelEdit);
        btnChoosePhoto = findViewById(R.id.btnChoosePhoto);
        btnRemovePhoto = findViewById(R.id.btnRemovePhoto);

        // Connect photo views
        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);
        tvPhotoUploadStatus = findViewById(R.id.tvPhotoUploadStatus);

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(
                    this,
                    "Please log in first",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        currentUid = currentUser.getUid();

        etEditEmail.setText(currentUser.getEmail());

        loadProfile();

        // Choose a new profile photo
        btnChoosePhoto.setOnClickListener(v ->
                photoPicker.launch("image/*"));

        // Remove existing profile photo
        btnRemovePhoto.setOnClickListener(v ->
                confirmRemovePhoto());

        // Save profile changes
        btnSaveProfile.setOnClickListener(v ->
                saveProfile());

        // Cancel editing
        btnCancelEdit.setOnClickListener(v ->
                finish());
        originalName = etEditName.getText().toString().trim();
        originalPhone = etEditPhone.getText().toString().trim();
    }

    // Validate image format and file size before uploading
    private String validateSelectedPhoto(Uri imageUri) {

        String mimeType = getContentResolver().getType(imageUri);

        if (mimeType == null) {
            return "Could not identify the image format. Please choose another image.";
        }

        mimeType = mimeType.toLowerCase(Locale.ROOT);

        if (!mimeType.equals("image/jpeg")
                && !mimeType.equals("image/png")
                && !mimeType.equals("image/webp")) {

            return "Unsupported image format. Choose a JPEG, PNG, or WebP image.";
        }

        long fileSize = getFileSize(imageUri);

        if (fileSize < 0) {
            return "Could not determine the image size. Please choose another image.";
        }

        if (fileSize > MAX_PHOTO_SIZE) {
            return "Image is too large. Maximum allowed size is 5 MB.";
        }

        return null;
    }

    // Get the selected image size in bytes
    private long getFileSize(Uri imageUri) {

        Cursor cursor = null;

        try {
            cursor = getContentResolver().query(
                    imageUri,
                    new String[]{OpenableColumns.SIZE},
                    null,
                    null,
                    null
            );

            if (cursor != null && cursor.moveToFirst()) {

                int sizeColumn =
                        cursor.getColumnIndex(OpenableColumns.SIZE);

                if (sizeColumn != -1 && !cursor.isNull(sizeColumn)) {

                    long size = cursor.getLong(sizeColumn);

                    if (size >= 0) {
                        return size;
                    }
                }
            }

        } catch (Exception e) {
            // Try reading the file if its size is unavailable.
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        // Fallback: count the bytes without loading the whole image
        try (InputStream input =
                     getContentResolver().openInputStream(imageUri)) {

            if (input == null) {
                return -1;
            }

            byte[] buffer = new byte[8192];
            long totalBytes = 0;
            int bytesRead;

            while ((bytesRead = input.read(buffer)) != -1) {

                totalBytes += bytesRead;

                // Stop counting once the 5 MB limit is exceeded
                if (totalBytes > MAX_PHOTO_SIZE) {
                    return totalBytes;
                }
            }

            return totalBytes;

        } catch (IOException e) {
            return -1;
        }
    }

    // Load existing profile information
    private void loadProfile() {
        progressProfileLoading.setVisibility(View.VISIBLE);

        btnSaveProfile.setEnabled(false);
        btnChoosePhoto.setEnabled(false);
        btnRemovePhoto.setEnabled(false);


        db.collection("users")
                .document(currentUid)
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {
                        progressProfileLoading.setVisibility(View.GONE);

                        btnSaveProfile.setEnabled(true);
                        btnChoosePhoto.setEnabled(true);
                        btnRemovePhoto.setEnabled(true);

                        String name = document.getString("name");
                        String phone = document.getString("phone");
                        String photoUrl =
                                document.getString("profilePhotoUrl");

                        if (name != null) {
                            etEditName.setText(name);
                        }

                        if (phone != null) {
                            etEditPhone.setText(phone);
                        }

                        // Display existing profile photo
                        if (photoUrl != null &&
                                !photoUrl.trim().isEmpty()) {

                            hasProfilePhoto = true;

                            Glide.with(EditProfileActivity.this)
                                    .load(photoUrl)
                                    .circleCrop()
                                    .placeholder(
                                            android.R.drawable.ic_menu_camera)
                                    .error(
                                            android.R.drawable.ic_menu_camera)
                                    .into(ivProfilePhoto);

                            tvPhotoUploadStatus.setText(
                                    "Profile photo available");

                        } else {

                            hasProfilePhoto = false;

                            ivProfilePhoto.setImageResource(
                                    android.R.drawable.ic_menu_camera);

                            tvPhotoUploadStatus.setText(
                                    "No profile photo selected");
                        }

                    } else {

                        Toast.makeText(
                                this,
                                "Profile information not found",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .addOnFailureListener(e -> {
                    progressProfileLoading.setVisibility(View.GONE);

                    btnSaveProfile.setEnabled(true);
                    btnChoosePhoto.setEnabled(true);
                    btnRemovePhoto.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Failed to load profile: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // Enable or disable controls during an upload
    private void setPhotoControlsEnabled(boolean enabled) {

        btnChoosePhoto.setEnabled(enabled);
        btnSaveProfile.setEnabled(enabled);
        btnRemovePhoto.setEnabled(enabled);
        btnCancelEdit.setEnabled(enabled);
    }

    // Upload selected photo to Cloudinary
    private void uploadProfilePhoto(Uri imageUri) {

        if (isUploadingPhoto) {
            return;
        }

        isUploadingPhoto = true;
        setPhotoControlsEnabled(false);

        tvPhotoUploadStatus.setText("Uploading photo...");

        MediaManager.get().upload(imageUri)
                .unsigned("profile_photos")
                .callback(new UploadCallback() {

                    @Override
                    public void onStart(String requestId) {
                        runOnUiThread(() ->
                                tvPhotoUploadStatus.setText(
                                        "Upload started..."));
                    }

                    @Override
                    public void onProgress(
                            String requestId,
                            long bytes,
                            long totalBytes) {

                        if (totalBytes <= 0) {
                            runOnUiThread(() ->
                                    tvPhotoUploadStatus.setText(
                                            "Uploading photo..."));
                            return;
                        }

                        int progress = (int)
                                ((bytes * 100) / totalBytes);

                        runOnUiThread(() ->
                                tvPhotoUploadStatus.setText(
                                        "Uploading: " + progress + "%"));
                    }

                    @Override
                    public void onSuccess(
                            String requestId,
                            Map resultData) {

                        String imageUrl =
                                (String) resultData.get("secure_url");

                        runOnUiThread(() -> {

                            if (imageUrl == null ||
                                    imageUrl.trim().isEmpty()) {

                                uploadFailed(
                                        "Cloudinary did not return an image URL");
                                return;
                            }

                            Map<String, Object> updates =
                                    new HashMap<>();

                            updates.put("profilePhotoUrl", imageUrl);
                            updates.put(
                                    "updatedAt",
                                    FieldValue.serverTimestamp());

                            db.collection("users")
                                    .document(currentUid)
                                    .update(updates)
                                    .addOnSuccessListener(unused -> {

                                        hasProfilePhoto = true;
                                        isUploadingPhoto = false;

                                        Glide.with(EditProfileActivity.this)
                                                .load(imageUrl)
                                                .circleCrop()
                                                .into(ivProfilePhoto);

                                        tvPhotoUploadStatus.setText(
                                                "Profile photo uploaded successfully");

                                        setPhotoControlsEnabled(true);

                                        Toast.makeText(
                                                EditProfileActivity.this,
                                                "Profile photo saved successfully",
                                                Toast.LENGTH_SHORT
                                        ).show();
                                    })
                                    .addOnFailureListener(e ->
                                            uploadFailed(
                                                    "Photo uploaded, but saving its URL failed: "
                                                            + e.getMessage()));
                        });
                    }

                    @Override
                    public void onError(
                            String requestId,
                            ErrorInfo error) {

                        runOnUiThread(() ->
                                uploadFailed(
                                        "Upload failed: "
                                                + error.getDescription()));
                    }

                    @Override
                    public void onReschedule(
                            String requestId,
                            ErrorInfo error) {

                        runOnUiThread(() ->
                                tvPhotoUploadStatus.setText(
                                        "Upload rescheduled. Waiting for connection..."));
                    }
                })
                .dispatch();
    }

    // Handle upload failure
    private void uploadFailed(String message) {

        isUploadingPhoto = false;

        tvPhotoUploadStatus.setText(message);

        setPhotoControlsEnabled(true);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // Ask the user to confirm photo removal
    private void confirmRemovePhoto() {

        if (!hasProfilePhoto) {

            Toast.makeText(
                    this,
                    "There is no profile photo to remove",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Remove Profile Photo")
                .setMessage(
                        "Are you sure you want to remove your profile photo?")
                .setPositiveButton("REMOVE", (dialog, which) ->
                        removeProfilePhoto())
                .setNegativeButton("CANCEL", (dialog, which) ->
                        dialog.dismiss())
                .show();
    }

    // Remove profile photo URL from Firestore
    private void removeProfilePhoto() {

        btnRemovePhoto.setEnabled(false);
        btnChoosePhoto.setEnabled(false);
        btnSaveProfile.setEnabled(false);

        tvPhotoUploadStatus.setText("Removing photo...");

        Map<String, Object> updates = new HashMap<>();

        updates.put("profilePhotoUrl", FieldValue.delete());
        updates.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(currentUid)
                .update(updates)
                .addOnSuccessListener(unused -> {

                    hasProfilePhoto = false;

                    // Restore default avatar
                    ivProfilePhoto.setImageResource(
                            android.R.drawable.ic_menu_camera);

                    tvPhotoUploadStatus.setText(
                            "Profile photo removed");

                    btnRemovePhoto.setEnabled(true);
                    btnChoosePhoto.setEnabled(true);
                    btnSaveProfile.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Profile photo removed successfully",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(e -> {

                    btnRemovePhoto.setEnabled(true);
                    btnChoosePhoto.setEnabled(true);
                    btnSaveProfile.setEnabled(true);

                    tvPhotoUploadStatus.setText(
                            "Failed to remove photo");

                    Toast.makeText(
                            this,
                            "Could not remove photo: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // Save name and phone number
    private void saveProfile() {

        String name = etEditName.getText().toString().trim();
        String phone = etEditPhone.getText().toString().trim();

        if (name.isEmpty()) {
            etEditName.setError("Please enter your full name");
            etEditName.requestFocus();
            return;
        }

        if (name.length() < 2) {
            etEditName.setError(
                    "Name must contain at least 2 characters");
            etEditName.requestFocus();
            return;
        }
        if (!name.matches("^[\\p{L}\\p{M}][\\p{L}\\p{M} .'-]*$")) {
            etEditName.setError(
                    "Enter a valid name using letters only");
            etEditName.requestFocus();
            return;
        }

        if (!phone.isEmpty() &&
                !Patterns.PHONE.matcher(phone).matches()) {

            etEditPhone.setError("Enter a valid phone number");
            etEditPhone.requestFocus();
            return;
        }

        if (!phone.isEmpty()) {

            String digitsOnly = phone.replaceAll("[^0-9]", "");

            if (digitsOnly.length() < 10 || digitsOnly.length() > 15) {

                etEditPhone.setError(
                        "Phone number must contain between 10 and 15 digits");
                etEditPhone.requestFocus();
                return;
            }
        }
        if (isUploadingPhoto) {
            Toast.makeText(
                    this,
                    "Please wait for the photo upload to finish.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        btnSaveProfile.setEnabled(false);
        btnSaveProfile.setText("SAVING...");

        Map<String, Object> updates = new HashMap<>();

        updates.put("name", name);
        updates.put("phone", phone);
        updates.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(currentUid)
                .update(updates)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Profile updated successfully",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();
                })
                .addOnFailureListener(e -> {

                    btnSaveProfile.setEnabled(true);
                    btnSaveProfile.setText("SAVE CHANGES");

                    Toast.makeText(
                            this,
                            "Update failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

}
