package com.example.login;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class loginActivity extends AppCompatActivity {

    EditText etEmail, etPassword;
    Button btnSubmit;
    TextView tvRegister;
    TextView tvTogglePassword;

    // Firebase Authentication
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();

        // Link Java variables to XML components
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnSubmit = findViewById(R.id.btnSubmit);
        tvRegister = findViewById(R.id.tvRegister);

        // Login button functionality
        btnSubmit.setOnClickListener(v -> {

            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString();

            // Check empty fields
            if (email.isEmpty() || password.isEmpty()) {

                Toast.makeText(this,
                        "Please fill in all fields",
                        Toast.LENGTH_SHORT).show();

                return;
            }

            // Validate email format
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

                Toast.makeText(this,
                        "Please enter a valid email",
                        Toast.LENGTH_SHORT).show();

                return;
            }

            // Prevent multiple login requests
            btnSubmit.setEnabled(false);
            btnSubmit.setText("LOGGING IN...");

            // Authenticate user using Firebase
            mAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {

                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("LOGIN");

                        if (task.isSuccessful()) {

                            Toast.makeText(this,
                                    "Login successful!",
                                    Toast.LENGTH_SHORT).show();

                            Intent intent = new Intent(
                                    loginActivity.this,
                                    welcomeActivity.class
                            );

                            intent.putExtra("USER_EMAIL", email);

                            startActivity(intent);
                            finish();

                        } else {

                            String errorMessage =
                                    task.getException() != null
                                            ? task.getException().getMessage()
                                            : "Login failed";

                            Toast.makeText(this,
                                    errorMessage,
                                    Toast.LENGTH_LONG).show();

                            etPassword.setText("");
                        }
                    });
        });

        // Navigate to registration page

        tvRegister.setOnClickListener(v -> {
        Intent intent = new Intent(
                loginActivity.this,
                RegisterActivity.class
        );
        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();

        });
        tvTogglePassword = findViewById(R.id.tvTogglePassword);

        tvTogglePassword.setOnClickListener(v -> {

            if (etPassword.getTransformationMethod()
                    instanceof PasswordTransformationMethod) {

                // Show password
                etPassword.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance()
                );

                tvTogglePassword.setContentDescription("Hide password");

            } else {

                // Hide password
                etPassword.setTransformationMethod(
                        PasswordTransformationMethod.getInstance()
                );

                tvTogglePassword.setContentDescription("Show password");
            }

            // Keep cursor at the end of the password
            etPassword.setSelection(etPassword.getText().length());
        });
    }
}
