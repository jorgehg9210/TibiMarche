package com.example.tibimarche;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.tibimarche.data.SessionManager;
import com.example.tibimarche.data.UserRepository;
import com.example.tibimarche.models.User;

/**
 * Buyer home (the market).
 * For now: shows who is logged in + Logout. The example card stays fixed in the XML;
 * the real item list comes in a later step.
 */
public class BuyerHomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buyer_home);

        User user = SessionManager.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        TextView tvWelcome = findViewById(R.id.tvWelcomeUser);
        tvWelcome.setText("Welcome, " + user.getEmail());

        Button btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> {
            UserRepository.getInstance().logout();   // Firebase sign-out
            SessionManager.getInstance().logout();   // forget the user in the app
            finish();                                // back to the login screen
        });
    }
}