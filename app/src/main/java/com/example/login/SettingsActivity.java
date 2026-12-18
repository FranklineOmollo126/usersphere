package com.example.login;

import android.os.Bundle;
import android.content.Intent;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Map;

public class SettingsActivity extends AppCompatActivity {

    private TextView tvSettingsEmail;

    private Button btnChangePassword;
    private Button btnResetPassword;
    private Button btnVerifyEmail;
    private Button btnDeleteAccount;
    private Button btnBackSettings;

    private FirebaseAuth mAuth;

    private FirebaseFirestore db;
    private Button btnChangeEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance("default");

        // Connect interface components
        tvSettingsEmail = findViewById(R.id.tvSettingsEmail);

        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        btnVerifyEmail = findViewById(R.id.btnVerifyEmail);
        btnDeleteAccount = findViewById(R.id.btnDeleteAccount);
        btnBackSettings = findViewById(R.id.btnBackSettings);
        btnChangeEmail = findViewById(R.id.btnChangeEmail);

        // Change Email Address
        btnChangeEmail.setOnClickListener(v -> {
            Intent intent = new Intent(
                    SettingsActivity.this,
                    ChangeEmailActivity.class
            );
            startActivity(intent);
        });

        loadAccountInformation();

        // Change Password
        btnChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(
                    SettingsActivity.this,
                    ChangePasswordActivity.class
            );
            startActivity(intent);
        });

        // Forgot Password
        btnResetPassword.setOnClickListener(v -> resetPassword());

        // Email Verification
        btnVerifyEmail.setOnClickListener(v -> verifyEmail());

        // Delete Account
        btnDeleteAccount.setOnClickListener(v -> confirmAccountDeletion());

        // Back to Dashboard
        btnBackSettings.setOnClickListener(v -> finish());
    }

    private void loadAccountInformation() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            finish();
            return;
        }

        String email = currentUser.getEmail();

        if (email != null) {
            tvSettingsEmail.setText("Email: " + email);
        } else {
            tvSettingsEmail.setText("Email unavailable");
        }

        updateVerificationStatus(currentUser);
    }

    // Check and display email verification status
    private void updateVerificationStatus(FirebaseUser user) {

        if (user.isEmailVerified()) {
            btnVerifyEmail.setText("Email Verified");
            btnVerifyEmail.setEnabled(false);
        } else {
            btnVerifyEmail.setText("Verify Email Address");
            btnVerifyEmail.setEnabled(true);
        }
    }

    // Send Email Verification Link
    private void verifyEmail() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            showMessage("Please log in again.");
            return;
        }

        if (currentUser.isEmailVerified()) {
            showMessage("Your email is already verified.");
            updateVerificationStatus(currentUser);
            return;
        }

        btnVerifyEmail.setEnabled(false);
        btnVerifyEmail.setText("Sending...");

        currentUser.sendEmailVerification()
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {
                        Toast.makeText(
                                SettingsActivity.this,
                                "Verification link sent. Check your email.",
                                Toast.LENGTH_LONG
                        ).show();

                    } else {
                        Toast.makeText(
                                SettingsActivity.this,
                                "Unable to send verification email. Please try again.",
                                Toast.LENGTH_LONG
                        ).show();
                    }

                    updateVerificationStatus(currentUser);
                });
    }

    // Refresh verification status when returning to Settings
    @Override
    protected void onResume() {
        super.onResume();

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {

            currentUser.reload()
                    .addOnCompleteListener(task -> {

                        if (task.isSuccessful()) {

                            FirebaseUser refreshedUser = mAuth.getCurrentUser();

                            if (refreshedUser != null) {

                                // Refresh the displayed email address
                                String email = refreshedUser.getEmail();

                                if (email != null) {
                                    tvSettingsEmail.setText("Email: " + email);

                                    // Synchronize email with Firestore
                                    synchronizeEmailWithFirestore(
                                            refreshedUser.getUid(),
                                            email
                                    );
                                }

                                // Refresh email verification status
                                updateVerificationStatus(refreshedUser);
                            }

                        } else {
                            showMessage(
                                    "Unable to refresh account information."
                            );
                        }
                    });
        }
    }


    // Send Password Reset Email
    private void resetPassword() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            showMessage("Please log in again.");
            return;
        }

        String email = currentUser.getEmail();

        if (email == null || email.trim().isEmpty()) {
            showMessage("Email address is unavailable.");
            return;
        }

        btnResetPassword.setEnabled(false);
        btnResetPassword.setText("Sending...");

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {

                    btnResetPassword.setEnabled(true);
                    btnResetPassword.setText("Forgot Password");

                    if (task.isSuccessful()) {

                        Toast.makeText(
                                SettingsActivity.this,
                                "Password reset link sent to " + email,
                                Toast.LENGTH_LONG
                        ).show();

                    } else {

                        Toast.makeText(
                                SettingsActivity.this,
                                "Unable to send reset email. Please try again.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Display account deletion confirmation dialog
    private void confirmAccountDeletion() {

        EditText passwordInput = new EditText(this);

        passwordInput.setHint("Enter your current password");
        passwordInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        passwordInput.setPadding(padding, padding, padding, padding);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage(
                        "Are you sure you want to permanently delete your account? " +
                                "This action cannot be undone."
                )
                .setView(passwordInput)
                .setPositiveButton("Delete Account", null)
                .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String password = passwordInput.getText()
                                .toString().trim();

                        if (password.isEmpty()) {
                            passwordInput.setError("Enter your password");
                            return;
                        }

                        dialog.dismiss();
                        deleteAccount(password);
                    });
        });

        dialog.show();
    }

    // Re-authenticate the user before deleting the account
    private void deleteAccount(String password) {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            showMessage("Please log in again.");
            return;
        }

        String email = currentUser.getEmail();

        if (email == null || email.trim().isEmpty()) {
            showMessage("Unable to retrieve your email address.");
            return;
        }

        btnDeleteAccount.setEnabled(false);
        btnDeleteAccount.setText("Deleting...");

        AuthCredential credential =
                EmailAuthProvider.getCredential(email, password);

        currentUser.reauthenticate(credential)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        deleteFirestoreProfile(currentUser);

                    } else {

                        resetDeleteButton();

                        showMessage(
                                "Incorrect password or re-authentication failed."
                        );
                    }
                });
    }

    // Delete the Firestore profile before deleting the Firebase account
    private void deleteFirestoreProfile(FirebaseUser user) {

        String uid = user.getUid();

        DocumentReference profileRef = db.collection("users")
                .document(uid);

        profileRef.get()
                .addOnSuccessListener(snapshot -> {

                    Map<String, Object> profileData = snapshot.getData();

                    profileRef.delete()
                            .addOnSuccessListener(unused -> {

                                deleteFirebaseAccount(
                                        user,
                                        profileRef,
                                        snapshot.exists() ? profileData : null
                                );

                            })
                            .addOnFailureListener(error -> {

                                resetDeleteButton();

                                showMessage(
                                        "Unable to delete your profile. Please try again."
                                );
                            });
                })
                .addOnFailureListener(error -> {

                    resetDeleteButton();

                    showMessage(
                            "Unable to access your profile. Please try again."
                    );
                });
    }

    // Delete the Firebase Authentication account
    private void deleteFirebaseAccount(
            FirebaseUser user,
            DocumentReference profileRef,
            Map<String, Object> profileData
    ) {

        user.delete()
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        mAuth.signOut();

                        Toast.makeText(
                                SettingsActivity.this,
                                "Your account has been permanently deleted.",
                                Toast.LENGTH_LONG
                        ).show();

                        Intent intent = new Intent(
                                SettingsActivity.this,
                                MainActivity.class
                        );

                        intent.setFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK |
                                        Intent.FLAG_ACTIVITY_CLEAR_TASK
                        );

                        startActivity(intent);
                        finish();

                    } else {

                        // Restore the Firestore profile if account deletion fails
                        if (profileData != null) {

                            profileRef.set(profileData)
                                    .addOnCompleteListener(restoreTask -> {

                                        resetDeleteButton();

                                        if (restoreTask.isSuccessful()) {
                                            showMessage(
                                                    "Account deletion failed. Your profile has been restored."
                                            );
                                        } else {
                                            showMessage(
                                                    "Account deletion failed and profile restoration was unsuccessful. Please contact support."
                                            );
                                        }
                                    });

                        } else {

                            resetDeleteButton();

                            showMessage(
                                    "Unable to delete your account. Please try again."
                            );
                        }
                    }
                });
    }

    // Restore Delete Account button
    private void resetDeleteButton() {

        btnDeleteAccount.setEnabled(true);
        btnDeleteAccount.setText("Delete Account");
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
    // Synchronize the Firebase Authentication email with Firestore
    private void synchronizeEmailWithFirestore(String uid, String authEmail) {

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {

                        String firestoreEmail = document.getString("email");

                        if (firestoreEmail == null ||
                                !firestoreEmail.equalsIgnoreCase(authEmail)) {

                            db.collection("users")
                                    .document(uid)
                                    .update(
                                            "email", authEmail,
                                            "updatedAt",
                                            com.google.firebase.firestore.FieldValue.serverTimestamp()
                                    )
                                    .addOnFailureListener(error ->
                                            showMessage(
                                                    "Unable to synchronize your email with your profile."
                                            )
                                    );
                        }
                    }
                })
                .addOnFailureListener(error ->
                        showMessage("Could not check your profile information.")
                );
    }
}
