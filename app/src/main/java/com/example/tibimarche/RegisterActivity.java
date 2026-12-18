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
import com.example.tibimarche.models.User;

/** Register screen: creates a BUYER account in Firebase, logs it in and opens the market. */
public class RegisterActivity extends AppCompatActivity {

    /** Firebase Authentication requires at least 6 characters. */
    private static final int MIN_PASSWORD_LENGTH = 6;

    private EditText etAccount, etPassword, etConfirmPassword;
    private Button btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        etAccount = findViewById(R.id.etAccount);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> register());
    }

    private void register() {
        String email = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirmPassword.getText().toString();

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

        btnRegister.setEnabled(false);

        UserRepository.getInstance().registerBuyer(email, password, new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(User user) {
                SessionManager.getInstance().setCurrentUser(user);
                Toast.makeText(RegisterActivity.this, "Account created", Toast.LENGTH_SHORT).show();
                // New buyers open the Market, same as a buyer who logs in (MainActivity).
                startActivity(new Intent(RegisterActivity.this, MarketUser.class));
                finish();   // Back from the market returns to Login, not here
            }

            @Override
            public void onError(String message) {
                btnRegister.setEnabled(true);
                Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}