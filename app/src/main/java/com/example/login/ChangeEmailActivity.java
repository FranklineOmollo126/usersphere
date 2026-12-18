package com.example.login;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChangeEmailActivity extends AppCompatActivity {

    private TextView tvCurrentEmail;
    private EditText etNewEmail;
    private EditText etCurrentPassword;
    private Button btnSubmitEmailChange;
    private Button btnCancelEmailChange;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_email);

        mAuth = FirebaseAuth.getInstance();

        tvCurrentEmail = findViewById(R.id.tvCurrentEmail);
        etNewEmail = findViewById(R.id.etNewEmail);
        etCurrentPassword = findViewById(R.id.etCurrentPassword);
        btnSubmitEmailChange = findViewById(R.id.btnSubmitEmailChange);
        btnCancelEmailChange = findViewById(R.id.btnCancelEmailChange);

        loadCurrentEmail();

        btnCancelEmailChange.setOnClickListener(v -> finish());

        btnSubmitEmailChange.setOnClickListener(v -> changeEmail());
    }

    // Display the currently registered email
    private void loadCurrentEmail() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            showMessage("Please log in again.");
            finish();
            return;
        }

        String email = currentUser.getEmail();

        if (email != null) {
            tvCurrentEmail.setText(email);
        } else {
            tvCurrentEmail.setText("Email unavailable");
        }
    }

    // Validate input and begin email change
    private void changeEmail() {

        String newEmail = etNewEmail.getText().toString().trim();
        String password = etCurrentPassword.getText().toString();

        if (newEmail.isEmpty()) {
            etNewEmail.setError("Enter your new email address");
            etNewEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            etNewEmail.setError("Enter a valid email address");
            etNewEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            etCurrentPassword.setError("Enter your current password");
            etCurrentPassword.requestFocus();
            return;
        }

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            showMessage("Please log in again.");
            finish();
            return;
        }

        String currentEmail = currentUser.getEmail();

        if (currentEmail == null) {
            showMessage("Unable to retrieve your current email.");
            return;
        }

        if (currentEmail.equalsIgnoreCase(newEmail)) {
            etNewEmail.setError("This is already your registered email");
            etNewEmail.requestFocus();
            return;
        }

        btnSubmitEmailChange.setEnabled(false);
        btnSubmitEmailChange.setText("Processing...");

        // Re-authenticate using the current password
        AuthCredential credential =
                EmailAuthProvider.getCredential(currentEmail, password);

        currentUser.reauthenticate(credential)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        sendEmailVerification(currentUser, newEmail);

                    } else {

                        resetSubmitButton();

                        showMessage(
                                "Incorrect password or authentication failed."
                        );
                    }
                });
    }

    // Send verification link to the new email address
    private void sendEmailVerification(
            FirebaseUser user,
            String newEmail
    ) {

        user.verifyBeforeUpdateEmail(newEmail)
                .addOnCompleteListener(task -> {

                    resetSubmitButton();

                    if (task.isSuccessful()) {

                        etNewEmail.setText("");
                        etCurrentPassword.setText("");

                        Toast.makeText(
                                ChangeEmailActivity.this,
                                "Verification link sent to " + newEmail +
                                        ". Verify it to complete your email change.",
                                Toast.LENGTH_LONG
                        ).show();

                    } else {

                        showMessage(
                                "Unable to send verification link. " +
                                        "Check the email address and try again."
                        );
                    }
                });
    }

    // Restore the submit button
    private void resetSubmitButton() {

        btnSubmitEmailChange.setEnabled(true);
        btnSubmitEmailChange.setText("UPDATE EMAIL ADDRESS");
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
