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
import androidx.savedstate.ViewTreeSavedStateRegistryOwner;

import com.example.tibimarche.data.SessionManager;
import com.example.tibimarche.data.UserRepository;
import com.example.tibimarche.models.Role;
import com.example.tibimarche.models.User;

public class MainActivity extends AppCompatActivity {

    Button btnLogin;
    private EditText etAccount, etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        etAccount = findViewById(R.id.etAccount);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);

        btnLogin.setOnClickListener(v -> login());
    }

    private void login() {
        String account = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString();

        // fields required
        if (account.isEmpty()){
            etAccount.setError("Enter your account name");
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(account).matches()){
            etAccount.setError("This is not a valid Email");
            return;
        }
        if (password.isEmpty()){
            etPassword.setError("Enter your password");
            return;
        }

        //look for the account
        User user = UserRepository.getInstance().login(account,password);;
        if (user == null){
            Toast.makeText(this, "Wrong account name or password", Toast.LENGTH_SHORT).show();
            return;
        }

        //remember session
        SessionManager.getInstance().setCurrentUser(user);

        //open the screen depending on the role
        Intent intent;
        if (user.getRole() == Role.ADMIN){
            intent = new Intent(this, AdminHomeActivity.class);
        } else {
            intent = new Intent(this, BuyerHomeActivity.class);
        }
        startActivity(intent);

        etPassword.setText("");
    }
}