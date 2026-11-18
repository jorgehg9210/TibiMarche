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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        etAccount = findViewById(R.id.etAccount);
        etPassword = findViewById(R.id.etPassword);
        Button btnLogin = findViewById(R.id.btnLogin);
        TextView tvRegister = findViewById(R.id.tvRegister);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        btnLogin.setOnClickListener(v -> login());

        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        // Real password reset comes with Firebase (it sends the reset email for us)
        tvForgotPassword.setOnClickListener(v ->
                Toast.makeText(this, "Password reset will be available soon", Toast.LENGTH_SHORT).show());
    }

    private void login() {
        String email = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString();

        // 1. Both fields are required, and the email must look like an email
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

        // 2. Look for the account
        User user = UserRepository.getInstance().login(email, password);
        if (user == null) {
            Toast.makeText(this, "Wrong email or password", Toast.LENGTH_SHORT).show();
            return;
        }

        // 3. Remember who logged in
        SessionManager.getInstance().setCurrentUser(user);

        // 4. Open the right screen for the role
        Intent intent;
        if (user.getRole() == Role.ADMIN) {
            intent = new Intent(this, AdminHomeActivity.class);
        } else {
            intent = new Intent(this, BuyerHomeActivity.class);
        }
        startActivity(intent);

        // Clear the password so it's empty if the user comes back to this screen
        etPassword.setText("");
    }
}