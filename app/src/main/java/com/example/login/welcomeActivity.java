package com.example.login;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ProgressBar;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

public class welcomeActivity extends AppCompatActivity {

    private Button btnQuickEditProfile, btnQuickSettings, btnQuickLogout;
    private Button btnBackToTop;
    private android.widget.ScrollView dashboardScrollView;
    private Button btnRefreshDashboard;
    private TextView tvWelcome, tvEmail, tvAccountStatus, tvPhone;
    private TextView tvEmailVerification;
    private ImageView ivProfileAvatar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private TextView tvProfileCompletion, tvProfileCompletionHint;
    private TextView tvMemberSince;
    private TextView tvAccountNotifications;
    private android.widget.LinearLayout layoutNotificationItems;
    private TextView tvLastRefreshed;
    private ProgressBar progressProfileCompletion;
    private ProgressBar progressDashboardRefresh;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);
        dashboardScrollView = findViewById(R.id.dashboardScrollView);
        btnBackToTop = findViewById(R.id.btnBackToTop);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance("default");

        // Connect dashboard views

        btnQuickEditProfile = findViewById(R.id.btnQuickEditProfile);
        btnQuickSettings = findViewById(R.id.btnQuickSettings);
        btnQuickLogout = findViewById(R.id.btnQuickLogout);
        btnRefreshDashboard = findViewById(R.id.btnRefreshDashboard);
        progressDashboardRefresh = findViewById(R.id.progressDashboardRefresh);
        tvLastRefreshed = findViewById(R.id.tvLastRefreshed);

        tvWelcome = findViewById(R.id.tvWelcome);
        tvEmail = findViewById(R.id.tvEmail);
        tvPhone = findViewById(R.id.tvPhone);
        tvAccountStatus = findViewById(R.id.tvAccountStatus);
        tvMemberSince = findViewById(R.id.tvMemberSince);
        tvAccountNotifications = findViewById(R.id.tvAccountNotifications);
        layoutNotificationItems = findViewById(R.id.layoutNotificationItems);
        tvEmailVerification = findViewById(R.id.tvEmailVerification);

        // Connect profile photo ImageView
        ivProfileAvatar = findViewById(R.id.ivProfileAvatar);
        tvProfileCompletion = findViewById(R.id.tvProfileCompletion);
        tvProfileCompletionHint = findViewById(R.id.tvProfileCompletionHint);
        progressProfileCompletion = findViewById(R.id.progressProfileCompletion);


        // Account Settings
        // Quick Action: Edit Profile
        btnQuickEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(
                    welcomeActivity.this,
                    EditProfileActivity.class
            );
            startActivity(intent);
        });

// Quick Action: Account Settings
        btnQuickSettings.setOnClickListener(v -> {
            Intent intent = new Intent(
                    welcomeActivity.this,
                    SettingsActivity.class
            );
            startActivity(intent);
        });

// Quick Action: Logout
        btnQuickLogout.setOnClickListener(v -> {
            mAuth.signOut();

            Toast.makeText(
                    this,
                    "Logged out successfully",
                    Toast.LENGTH_SHORT
            ).show();

            goToMainActivity();
        });
        // Open Edit Profile when profile photo is tapped
        ivProfileAvatar.setOnClickListener(v -> {
            Intent intent = new Intent(
                    welcomeActivity.this,
                    EditProfileActivity.class
            );
            startActivity(intent);
        });
        // Refresh dashboard information
        btnRefreshDashboard.setOnClickListener(v -> {
            progressDashboardRefresh.setVisibility(View.VISIBLE);
            btnRefreshDashboard.setEnabled(false);

            loadUserDetails();
        });
        // Return to the top of the dashboard
        btnBackToTop.setOnClickListener(v -> {
            dashboardScrollView.smoothScrollTo(0, 0);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserDetails();
    }

    // Refresh user information and synchronize email
    private void addNotificationItem(String message, Class<?> destinationActivity) {

        TextView notification = new TextView(this);

        notification.setText("• " + message + "  →");
        notification.setTextSize(14);
        notification.setTextColor(android.graphics.Color.rgb(21, 101, 192));
        notification.setPadding(8, 12, 8, 12);

        notification.setClickable(true);
        notification.setFocusable(true);

        notification.setBackgroundResource(
                android.R.drawable.list_selector_background
        );

        notification.setOnClickListener(v -> {
            Intent intent = new Intent(welcomeActivity.this, destinationActivity);
            startActivity(intent);
        });

        android.widget.LinearLayout.LayoutParams params =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                );

        layoutNotificationItems.addView(notification, params);
    }
    private void loadUserDetails() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            goToMainActivity();
            return;
        }

        currentUser.reload().addOnCompleteListener(task -> {

            FirebaseUser refreshedUser = mAuth.getCurrentUser();

            if (refreshedUser == null) {
                goToMainActivity();
                return;
            }

            if (!task.isSuccessful()) {
                Toast.makeText(
                        this,
                        "Could not refresh account information.",
                        Toast.LENGTH_SHORT
                ).show();
            }

            // Display the latest email from Firebase Authentication
            String email = refreshedUser.getEmail();

            if (email != null) {
                tvEmail.setText(email);

                // Synchronize the email with Firestore
                synchronizeEmail(refreshedUser.getUid(), email);

            } else {
                tvEmail.setText("Email unavailable");
            }

            tvAccountStatus.setText("Active");
            // Display email verification status
            if (refreshedUser.isEmailVerified()) {
                tvEmailVerification.setText("Verified");
                tvEmailVerification.setTextColor(
                        android.graphics.Color.parseColor("#2E7D32")
                );
            } else {
                tvEmailVerification.setText("Not Verified");
                tvEmailVerification.setTextColor(
                        android.graphics.Color.parseColor("#D32F2F")
                );
            }

            // Retrieve profile information from Firestore
            String uid = refreshedUser.getUid();

            db.collection("users")
                    .document(uid)
                    .get()
                    .addOnSuccessListener(document -> {
                        // Record successful dashboard refresh time
                        String refreshTime = android.text.format.DateFormat
                                .getTimeFormat(this)
                                .format(new java.util.Date());

                        tvLastRefreshed.setText("Last refreshed: " + refreshTime);

                        if (document.exists()) {
                            // Display account creation date
                            com.google.firebase.Timestamp createdAt =
                                    document.getTimestamp("createdAt");

                            if (createdAt != null) {
                                String memberSince = android.text.format.DateFormat
                                        .getMediumDateFormat(this)
                                        .format(createdAt.toDate());

                                tvMemberSince.setText(memberSince);
                            } else {
                                tvMemberSince.setText("Date unavailable");
                            }

                            // Display user's name
                            String name = document.getString("name");

                            if (name != null && !name.isEmpty()) {
                                tvWelcome.setText("Welcome, " + name + "!");
                            } else {
                                tvWelcome.setText("Welcome!");
                            }

                            // Display user's phone number
                            String phone = document.getString("phone");

                            if (phone != null && !phone.trim().isEmpty()) {
                                tvPhone.setText(phone);
                            } else {
                                tvPhone.setText("Not provided");
                            }

                            // Load profile photo from Cloudinary
                            String photoUrl = document.getString("profilePhotoUrl");
                            // Calculate profile completion
                            boolean emailVerified = refreshedUser.isEmailVerified();

                            updateProfileCompletion(name, emailVerified, phone, photoUrl);
                            // Generate actionable account notifications

                            // Remove previously generated notification items.
                            // Keep the original TextView at position 0.
                            for (int i = layoutNotificationItems.getChildCount() - 1; i >= 1; i--) {
                                layoutNotificationItems.removeViewAt(i);
                            }

                            boolean hasNotifications = false;

                            // Email verification notification
                            if (!emailVerified) {
                                hasNotifications = true;
                                addNotificationItem(
                                        "Verify your email address",
                                        SettingsActivity.class
                                );
                            }

                            // Full name notification
                            if (name == null || name.trim().isEmpty()) {
                                hasNotifications = true;
                                addNotificationItem(
                                        "Add your full name",
                                        EditProfileActivity.class
                                );
                            }

                            // Phone number notification
                            if (phone == null || phone.trim().isEmpty()) {
                                hasNotifications = true;
                                addNotificationItem(
                                        "Add your phone number",
                                        EditProfileActivity.class
                                );
                            }

                            // Profile photo notification
                            if (photoUrl == null || photoUrl.trim().isEmpty()) {
                                hasNotifications = true;
                                addNotificationItem(
                                        "Upload a profile photo",
                                        EditProfileActivity.class
                                );
                            }

                            // Display the appropriate notification state
                            if (hasNotifications) {
                                tvAccountNotifications.setVisibility(View.GONE);
                            } else {
                                tvAccountNotifications.setVisibility(View.VISIBLE);
                                tvAccountNotifications.setText(
                                        "✓ Your account is up to date. Your profile is complete!"
                                );
                            }

                            if (photoUrl != null && !photoUrl.trim().isEmpty()) {

                                Glide.with(welcomeActivity.this)
                                        .load(photoUrl)
                                        .placeholder(android.R.drawable.ic_menu_camera)
                                        .error(android.R.drawable.ic_menu_camera)
                                        .circleCrop()
                                        .into(ivProfileAvatar);

                            } else {
                                ivProfileAvatar.setImageResource(
                                        android.R.drawable.ic_menu_camera
                                );
                            }

                        }  else {
                        tvWelcome.setText("Welcome!");
                        tvPhone.setText("Not provided");

                        ivProfileAvatar.setImageResource(
                                android.R.drawable.ic_menu_camera
                        );

                        updateProfileCompletion(
                                null,
                                refreshedUser.isEmailVerified(),
                                null,
                                null
                        );
                    }
                        // Finish dashboard refresh
                        progressDashboardRefresh.setVisibility(View.GONE);
                        btnRefreshDashboard.setEnabled(true);
                    })

                    .addOnFailureListener(e -> {

                        tvWelcome.setText("Welcome!");
                        tvPhone.setText("Unavailable");

                        ivProfileAvatar.setImageResource(
                                android.R.drawable.ic_menu_camera
                        );

                        Toast.makeText(
                                this,
                                "Could not load your profile",
                                Toast.LENGTH_SHORT
                        ).show();
                        // Finish dashboard refresh
                        progressDashboardRefresh.setVisibility(View.GONE);
                        btnRefreshDashboard.setEnabled(true);
                    });
        });
    }
    // Calculate and display profile completion percentage
    private void updateProfileCompletion(
            String name,
            boolean emailVerified,
            String phone,
            String photoUrl) {

        int completion = 0;

        if (name != null && !name.trim().isEmpty()) {
            completion += 25;
        }

        if (emailVerified) {
            completion += 25;
        }

        if (phone != null && !phone.trim().isEmpty()) {
            completion += 25;
        }

        if (photoUrl != null && !photoUrl.trim().isEmpty()) {
            completion += 25;
        }

        progressProfileCompletion.setProgress(completion);

        tvProfileCompletion.setText(completion + "% Complete");

        if (name == null || name.trim().isEmpty()) {
            tvProfileCompletionHint.setText(
                    "Add your full name to improve your profile."
            );
        } else if (!emailVerified) {
            tvProfileCompletionHint.setText(
                    "Verify your email address to improve your profile."
            );
        } else if (phone == null || phone.trim().isEmpty()) {
            tvProfileCompletionHint.setText(
                    "Add your phone number to improve your profile."
            );
        } else if (photoUrl == null || photoUrl.trim().isEmpty()) {
            tvProfileCompletionHint.setText(
                    "Add a profile photo to complete your profile."
            );
        } else {
            tvProfileCompletionHint.setText(
                    "Your profile is complete. Great job!"
            );
        }
    }

    // Update Firestore email when it differs from Firebase Authentication
    private void synchronizeEmail(String uid, String authEmail) {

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
                                            "updatedAt", FieldValue.serverTimestamp()
                                    )
                                    .addOnFailureListener(e ->
                                            Toast.makeText(
                                                    this,
                                                    "Unable to synchronize your email with your profile.",
                                                    Toast.LENGTH_LONG
                                            ).show()
                                    );
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Could not check your profile information.",
                                Toast.LENGTH_SHORT
                        ).show()
                );
    }

    private void goToMainActivity() {

        Intent intent = new Intent(
                welcomeActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
