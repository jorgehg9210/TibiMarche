package com.example.tibimarche;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.StubAuthService;
import com.example.tibimarche.ui.admin.AdminDeliveriesActivity;

public class MainActivity extends AppCompatActivity {

    Button btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        btnLogin = findViewById(R.id.btnLogin);

        btnLogin.setOnClickListener(v -> logIn());
    }

    /**
     * S4: sends admins to Deliveries (their landing screen) and buyers to the Market.
     *
     * DEV ONLY until J's login (S2): typing a stub test account's email and
     * password signs in as it (admin@tibiamarche.test / Admin123! for the admin).
     * Leaving both fields empty keeps the current stub session (the buyer).
     * TODO(J - S2 "[Android] Auth: register, login, logout, login gate"): replace
     * with the real Firebase sign-in, then keep the role-based routing below.
     */
    private void logIn() {
        AuthService auth = ServiceLocator.auth();
        String email = textOf(R.id.etAccount);
        String password = textOf(R.id.etPassword);

        if (auth instanceof StubAuthService && !(email.isEmpty() && password.isEmpty())) {
            if (!((StubAuthService) auth).signInForDev(email, password)) {
                Toast.makeText(this, "Unknown test account or wrong password.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
        }
        if (!auth.isLoggedIn()) {
            Toast.makeText(this, "Enter a test account email and password.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (auth.isAdmin()) {
            // Admins start on Deliveries; clear the task so Back does not return here.
            Intent intent = new Intent(this, AdminDeliveriesActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } else {
            startActivity(new Intent(this, MarketUser.class));
        }
    }

    private String textOf(int editTextId) {
        EditText editText = findViewById(editTextId);
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}