package com.example.todoapp.presentation;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.todoapp.R;
import com.example.todoapp.data.database.AppDatabase;
import com.example.todoapp.data.repository.UserRepository;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {
    private EditText etEmail, etPassword;
    private TextInputLayout tilEmail, tilPassword;
    private Button btnLogin;
    private TextView tvSignup;
    private UserRepository userRepository;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        btnLogin = findViewById(R.id.btn_login);
        tvSignup = findViewById(R.id.tv_signup);

        userRepository = new UserRepository(AppDatabase.getInstance(this));
        sessionManager = new SessionManager(this);

        // Already logged in -> go straight to tasks
        if (sessionManager.isLoggedIn()) {
            openTaskList();
            return;
        }

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvSignup.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, SignupActivity.class));
        });
    }

    private void attemptLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.field_required));
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.invalid_email));
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.field_required));
            etPassword.requestFocus();
            return;
        }

        tilEmail.setError(null);
        tilPassword.setError(null);

        if (userRepository.validateCredentials(email, password)) {
            com.example.todoapp.domain.model.User user = userRepository.getUserByEmail(email);
            sessionManager.createSession(user);
            Toast.makeText(this, getString(R.string.welcome, user.getName()), Toast.LENGTH_SHORT).show();
            openTaskList();
        } else {
            Toast.makeText(this, getString(R.string.login_failed), Toast.LENGTH_SHORT).show();
        }
    }

    private void openTaskList() {
        startActivity(new Intent(LoginActivity.this, TaskListActivity.class));
        finish();
    }
}
