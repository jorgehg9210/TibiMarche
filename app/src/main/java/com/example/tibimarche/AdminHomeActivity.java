package com.example.tibimarche;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.tibimarche.data.SessionManager;
import com.example.tibimarche.data.UserRepository;
import com.example.tibimarche.models.User;

/** Admin home. For now: shows who is logged in + Logout. Items list comes in a later step. */
public class AdminHomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_home);

        User user = SessionManager.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        TextView tvWelcome = findViewById(R.id.tvWelcomeAdmin);
        tvWelcome.setText("Welcome, " + user.getEmail());

        Button btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> {
            UserRepository.getInstance().logout();   // Firebase sign-out
            SessionManager.getInstance().logout();   // forget the user in the app
            finish();                                // back to the login screen
        });
    }
}