package com.example.login;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.AuthCredential;

public class ChangePasswordActivity extends AppCompatActivity {

    private EditText etCurrentPassword;
    private EditText etNewPassword;
    private EditText etConfirmNewPassword;

    private Button btnUpdatePassword;
    private Button btnCancelPassword;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        mAuth = FirebaseAuth.getInstance();

        // Connect interface components
        etCurrentPassword = findViewById(R.id.etCurrentPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmNewPassword = findViewById(R.id.etConfirmNewPassword);

        btnUpdatePassword = findViewById(R.id.btnUpdatePassword);
        btnCancelPassword = findViewById(R.id.btnCancelPassword);

        // Check authentication
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this,
                    "Please log in first",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnUpdatePassword.setOnClickListener(v -> updatePassword());

        btnCancelPassword.setOnClickListener(v -> finish());
    }

    private void updatePassword() {

        String currentPassword =
                etCurrentPassword.getText().toString();

        String newPassword =
                etNewPassword.getText().toString();

        String confirmPassword =
                etConfirmNewPassword.getText().toString();

        // Validate empty fields
        if (TextUtils.isEmpty(currentPassword)) {
            etCurrentPassword.setError("Enter your current password");
            etCurrentPassword.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(newPassword)) {
            etNewPassword.setError("Enter a new password");
            etNewPassword.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            etConfirmNewPassword.setError("Confirm your new password");
            etConfirmNewPassword.requestFocus();
            return;
        }

        // Validate new password length
        if (newPassword.length() < 6) {
            etNewPassword.setError(
                    "Password must contain at least 6 characters");
            etNewPassword.requestFocus();
            return;
        }

        // Ensure new passwords match
        if (!newPassword.equals(confirmPassword)) {
            etConfirmNewPassword.setError("Passwords do not match");
            etConfirmNewPassword.requestFocus();
            return;
        }

        // Prevent using the same password
        if (currentPassword.equals(newPassword)) {
            etNewPassword.setError(
                    "Choose a password different from your current one");
            etNewPassword.requestFocus();
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null || user.getEmail() == null) {
            Toast.makeText(this,
                    "Unable to identify your account",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnUpdatePassword.setEnabled(false);
        btnUpdatePassword.setText("UPDATING...");

        // Re-authenticate the user
        AuthCredential credential = EmailAuthProvider
                .getCredential(user.getEmail(), currentPassword);

        user.reauthenticate(credential)
                .addOnSuccessListener(unused -> {

                    // Update Firebase Authentication password
                    user.updatePassword(newPassword)
                            .addOnSuccessListener(task -> {

                                Toast.makeText(this,
                                        "Password changed successfully",
                                        Toast.LENGTH_LONG).show();

                                finish();
                            })
                            .addOnFailureListener(e -> {

                                resetButton();

                                Toast.makeText(this,
                                        "Password update failed: "
                                                + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {

                    resetButton();

                    Toast.makeText(this,
                            "Current password is incorrect or "
                                    + "reauthentication failed",
                            Toast.LENGTH_LONG).show();
                });
    }

    private void resetButton() {
        btnUpdatePassword.setEnabled(true);
        btnUpdatePassword.setText("UPDATE PASSWORD");
    }
}
