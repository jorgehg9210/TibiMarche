package com.example.tibimarche;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.tibimarche.data.SessionManager;
import com.example.tibimarche.data.UserRepository;
import com.example.tibimarche.models.Role;
import com.example.tibimarche.models.User;

/** Login screen. Admin -> AdminDeliveriesActivity, Buyer -> BuyerHomeActivity, "Register" -> RegisterActivity. */
import com.example.tibimarche.Services.AuthService;
import com.example.tibimarche.Services.ServiceLocator;
import com.example.tibimarche.Services.StubAuthService;
import com.example.tibimarche.ui.admin.AdminDeliveriesActivity;

public class MainActivity extends AppCompatActivity {

    private EditText etAccount, etPassword;
    private Button btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        etAccount = findViewById(R.id.etAccount);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        TextView tvRegister = findViewById(R.id.tvRegister);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        btnLogin.setOnClickListener(v -> login());
        tvRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        tvForgotPassword.setOnClickListener(v -> forgotPassword());
    }

    private void login() {
        String email = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty()) {
            etAccount.setError("Enter your email");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etAccount.setError("This is not a valid email");
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError("Enter your password");
            return;
        }

        // Firebase takes a moment: block the button so it isn't pressed twice
        btnLogin.setEnabled(false);

        UserRepository.getInstance().login(email, password, new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(User user) {
                btnLogin.setEnabled(true);
                SessionManager.getInstance().setCurrentUser(user);

                Intent intent;
                // 2026-12-02 (B, agreed with the project owner): after sign-in, admins open the Deliveries
                // screen, which carries the admin bottom navigation bar. Buyers open BuyerHomeActivity
                // (changed by the project owner, 2026-12-17). J's AdminHomeActivity is kept, just not opened here.
                if (user.getRole() == Role.ADMIN) {
                    intent = new Intent(MainActivity.this, AdminDeliveriesActivity.class);
                } else {
                    intent = new Intent(MainActivity.this, BuyerHomeActivity.class);
                }
                startActivity(intent);
                etPassword.setText("");
            }

            @Override
            public void onError(String message) {
                btnLogin.setEnabled(true);
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Sends the reset email to the address typed in the email field. */
    private void forgotPassword() {
        String email = etAccount.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etAccount.setError("Type your email first");
            return;
        }
        UserRepository.getInstance().sendPasswordReset(email, new UserRepository.SimpleCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(MainActivity.this,
                        "If this email has an account, a reset link was sent", Toast.LENGTH_LONG).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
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
            startActivity(new Intent(this, BuyerHomeActivity.class));
        }
    }

    private String textOf(int editTextId) {
        EditText editText = findViewById(editTextId);
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}