package com.example.tibimarche;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.tibimarche.data.SessionManager;
import com.example.tibimarche.data.UserRepository;
import com.example.tibimarche.models.Buyer;

/**
 * Register screen: creates a BUYER account (admins are never created here).
 * If everything is valid, the buyer is logged in and goes straight to the market.
 */
public class RegisterActivity extends AppCompatActivity {

    /** Firebase Authentication requires at least 6 characters, so we use the same rule now. */
    private static final int MIN_PASSWORD_LENGTH = 6;

    private EditText etAccount, etPassword, etConfirmPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        etAccount = findViewById(R.id.etAccount);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        Button btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> register());
    }

    private void register() {
        String email = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirmPassword.getText().toString();

        // 1. Check every field
        if (email.isEmpty()) {
            etAccount.setError("Enter your email");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etAccount.setError("This is not a valid email");
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            etPassword.setError("At least " + MIN_PASSWORD_LENGTH + " characters");
            return;
        }
        if (!password.equals(confirm)) {
            etConfirmPassword.setError("Passwords don't match");
            return;
        }

        // 2. Create the account (null = this email is already used)
        Buyer buyer = UserRepository.getInstance().registerBuyer(email, password);
        if (buyer == null) {
            etAccount.setError("An account with this email already exists");
            return;
        }

        // 3. Log the new buyer in and open the market
        SessionManager.getInstance().setCurrentUser(buyer);
        Toast.makeText(this, "Account created", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, BuyerHomeActivity.class));
        finish();
    }
}