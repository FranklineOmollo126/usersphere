package com.example.login;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "REGISTER_DEBUG";
    private static final long TIMEOUT_MS = 30000;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private EditText etName, etEmail;
    private EditText etPassword, etConfirmPassword;
    private Button btnRegister;
    private TextView tvLogin;
    private TextView tvTogglePassword;
    private TextView tvToggleConfirmPassword;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable timeoutRunnable;

    private boolean registrationInProgress = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance("default");

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);
        tvTogglePassword = findViewById(R.id.tvTogglePassword);
        tvToggleConfirmPassword = findViewById(R.id.tvToggleConfirmPassword);
        // Show or hide the main password
        tvTogglePassword.setOnClickListener(v -> {

            if (etPassword.getTransformationMethod()
                    instanceof PasswordTransformationMethod) {

                etPassword.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance()
                );

                tvTogglePassword.setContentDescription("Hide password");

            } else {

                etPassword.setTransformationMethod(
                        PasswordTransformationMethod.getInstance()
                );

                tvTogglePassword.setContentDescription("Show password");
            }

            etPassword.setSelection(etPassword.getText().length());
        });


// Show or hide the confirm password
        tvToggleConfirmPassword.setOnClickListener(v -> {

            if (etConfirmPassword.getTransformationMethod()
                    instanceof PasswordTransformationMethod) {

                etConfirmPassword.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance()
                );

                tvToggleConfirmPassword.setContentDescription(
                        "Hide confirm password"
                );

            } else {

                etConfirmPassword.setTransformationMethod(
                        PasswordTransformationMethod.getInstance()
                );

                tvToggleConfirmPassword.setContentDescription(
                        "Show confirm password"
                );
            }

            etConfirmPassword.setSelection(
                    etConfirmPassword.getText().length()
            );
        });
        btnRegister.setOnClickListener(v -> registerUser());

        tvLogin.setOnClickListener(v -> {
            startActivity(new Intent(
                    RegisterActivity.this,
                    loginActivity.class
            ));
            finish();
        });
    }

    private void registerUser() {

        if (registrationInProgress) {
            return;
        }

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword =
                etConfirmPassword.getText().toString();

        // Validate name
        if (TextUtils.isEmpty(name)) {
            etName.setError("Enter your full name");
            etName.requestFocus();
            return;
        }

        // Validate email
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Enter your email address");
            etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Enter a password");
            etPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            etPassword.setError(
                    "Password must contain at least 6 characters"
            );
            etPassword.requestFocus();
            return;
        }

        // Confirm password
        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return;
        }

        registrationInProgress = true;
        btnRegister.setEnabled(false);
        btnRegister.setText("REGISTERING...");

        Log.d(TAG, "Starting Firebase registration");

        // Start timeout protection
        timeoutRunnable = () -> {
            if (registrationInProgress) {
                Log.e(TAG, "Registration timed out");

                resetRegisterButton();

                Toast.makeText(
                        RegisterActivity.this,
                        "Request timed out. Check your internet connection and try again.",
                        Toast.LENGTH_LONG
                ).show();
            }
        };

        handler.postDelayed(timeoutRunnable, TIMEOUT_MS);

        // Create Firebase Authentication account
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, authTask -> {

                    if (!authTask.isSuccessful()) {

                        Log.e(TAG,
                                "Authentication failed",
                                authTask.getException());

                        resetRegisterButton();

                        String error = authTask.getException() != null
                                ? authTask.getException().getMessage()
                                : "Registration failed";

                        Toast.makeText(
                                RegisterActivity.this,
                                error,
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    Log.d(TAG, "Authentication account created");

                    FirebaseUser firebaseUser = mAuth.getCurrentUser();

                    if (firebaseUser == null) {
                        resetRegisterButton();

                        Toast.makeText(
                                this,
                                "Account created, but user information could not be retrieved.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    String uid = firebaseUser.getUid();

                    saveUserToFirestore(uid, name, email);
                });
    }

    private void saveUserToFirestore(
            String uid,
            String name,
            String email
    ) {

        Log.d(TAG, "Starting Firestore profile save for UID: " + uid);

        Map<String, Object> user = new HashMap<>();

        user.put("uid", uid);
        user.put("name", name);
        user.put("email", email);
        user.put("createdAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(uid)
                .set(user)
                .addOnSuccessListener(unused -> {

                    Log.d(TAG,
                            "Firestore profile saved successfully");

                    if (!registrationInProgress) {
                        return;
                    }

                    resetRegisterButton();

                    Toast.makeText(
                            RegisterActivity.this,
                            "Registration successful!",
                            Toast.LENGTH_SHORT
                    ).show();

                    Intent intent = new Intent(
                            RegisterActivity.this,
                            welcomeActivity.class
                    );

                    intent.putExtra("name", name);
                    intent.putExtra("email", email);

                    startActivity(intent);
                    finish();

                })
                .addOnFailureListener(e -> {

                    Log.e(TAG,
                            "Firestore profile save failed",
                            e);

                    resetRegisterButton();

                    Toast.makeText(
                            RegisterActivity.this,
                            "Profile saving failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                })
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {
                        Log.d(TAG, "Firestore operation completed");
                    } else {
                        Log.e(TAG,
                                "Firestore operation unsuccessful",
                                task.getException());
                    }
                });
    }

    private void resetRegisterButton() {

        registrationInProgress = false;

        if (timeoutRunnable != null) {
            handler.removeCallbacks(timeoutRunnable);
        }

        btnRegister.setEnabled(true);
        btnRegister.setText("REGISTER");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (timeoutRunnable != null) {
            handler.removeCallbacks(timeoutRunnable);
        }
    }
}
