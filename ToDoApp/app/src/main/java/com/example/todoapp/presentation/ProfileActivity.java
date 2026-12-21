package com.example.todoapp.presentation;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;

import com.example.todoapp.R;
import com.example.todoapp.data.database.AppDatabase;
import com.example.todoapp.data.repository.TaskRepository;
import com.example.todoapp.data.repository.UserRepository;
import com.example.todoapp.domain.model.Task;
import com.example.todoapp.domain.model.User;

import java.util.List;

public class ProfileActivity extends AppCompatActivity {
    private TextView tvAvatar, tvName, tvMail, tvTotal, tvDone, tvOpen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(R.string.profile);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvAvatar = findViewById(R.id.tv_profile_avatar);
        tvName = findViewById(R.id.tv_profile_name);
        tvMail = findViewById(R.id.tv_profile_mail);
        tvTotal = findViewById(R.id.tv_stat_total);
        tvDone = findViewById(R.id.tv_stat_done);
        tvOpen = findViewById(R.id.tv_stat_open);

        findViewById(R.id.btn_profile_back).setOnClickListener(v -> finish());

        SessionManager sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new android.content.Intent(this, LoginActivity.class));
            finish();
            return;
        }
        long userId = sessionManager.getUserId();

        User user = new UserRepository(AppDatabase.getInstance(this)).getUserById(userId);
        String name = user != null ? user.getName() : sessionManager.getUserName();
        String mail = user != null ? user.getEmail() : sessionManager.getUserEmail();
        if (name == null) name = "";
        if (mail == null) mail = "";

        tvAvatar.setText(name.trim().isEmpty() ? "?" : name.trim().substring(0, 1).toUpperCase());
        tvName.setText(name);
        tvMail.setText(mail);

        List<Task> tasks = new TaskRepository(AppDatabase.getInstance(this)).getTasksByUser(userId);
        int done = 0;
        for (Task t : tasks) if (t.isCompleted()) done++;
        tvTotal.setText(String.valueOf(tasks.size()));
        tvDone.setText(String.valueOf(done));
        tvOpen.setText(String.valueOf(tasks.size() - done));
    }
}
