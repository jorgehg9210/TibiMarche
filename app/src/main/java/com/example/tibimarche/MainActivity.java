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

import com.example.tibimarche.data.SessionManager;
import com.example.tibimarche.data.UserRepository;
import com.example.tibimarche.models.Role;
import com.example.tibimarche.models.User;

/** Login screen. Admin -> AdminHomeActivity, Buyer -> BuyerHomeActivity, "Register" -> RegisterActivity. */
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
                if (user.getRole() == Role.ADMIN) {
                    intent = new Intent(MainActivity.this, AdminHomeActivity.class);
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
}