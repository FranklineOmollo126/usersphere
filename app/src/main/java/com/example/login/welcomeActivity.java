package com.example.login;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class welcomeActivity extends AppCompatActivity {

    Button btnLogout;
    TextView tvWelcome, tvEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        btnLogout = findViewById(R.id.btnLogout);
        tvWelcome = findViewById(R.id.tvWelcome);
        tvEmail = findViewById(R.id.tvEmail);

        // Receive email from loginActivity

        Intent intent = getIntent();

        String email = intent.getStringExtra("email");
        String name = intent.getStringExtra("name");

        if (name != null && !name.isEmpty()) {
            tvWelcome.setText("Welcome, " + name + "!");
        } else {
            tvWelcome.setText("Welcome!");
        }

        if (email != null && !email.isEmpty()) {
            tvEmail.setText(email);
        } else {
            tvEmail.setText("No user email available");
        }

        // Logout functionality
        btnLogout.setOnClickListener(v -> {

            Intent logoutIntent = new Intent(
                    welcomeActivity.this,
                    MainActivity.class
            );

            logoutIntent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(logoutIntent);
        });
    }
}
