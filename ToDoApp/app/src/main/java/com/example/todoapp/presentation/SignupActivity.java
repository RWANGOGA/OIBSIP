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

public class SignupActivity extends AppCompatActivity {
    private EditText etName, etEmail, etPassword;
    private TextInputLayout tilName, tilEmail, tilPassword;
    private Button btnRegister;
    private TextView tvLogin;
    private UserRepository userRepository;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        tilName = findViewById(R.id.til_name);
        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        btnRegister = findViewById(R.id.btn_register);
        tvLogin = findViewById(R.id.tv_login);

        userRepository = new UserRepository(AppDatabase.getInstance(this));
        sessionManager = new SessionManager(this);

        btnRegister.setOnClickListener(v -> attemptRegister());
        tvLogin.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (TextUtils.isEmpty(name)) {
            tilName.setError(getString(R.string.field_required));
            etName.requestFocus();
            return;
        }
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
        if (password.length() < 6) {
            tilPassword.setError(getString(R.string.weak_password));
            etPassword.requestFocus();
            return;
        }

        tilName.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);

        Long id = userRepository.createUser(name, email, password);
        if (id == -1L) {
            Toast.makeText(this, getString(R.string.user_exists), Toast.LENGTH_SHORT).show();
            return;
        }

        com.example.todoapp.domain.model.User user = userRepository.getUserByEmail(email);
        sessionManager.createSession(user);
        Toast.makeText(this, getString(R.string.welcome, user.getName()), Toast.LENGTH_SHORT).show();
        startActivity(new Intent(SignupActivity.this, TaskListActivity.class));
        finish();
    }
}
