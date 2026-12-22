package com.example.todoapp.presentation;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.todoapp.R;
import com.example.todoapp.data.database.AppDatabase;
import com.example.todoapp.data.repository.TaskRepository;
import com.example.todoapp.data.repository.UserRepository;
import com.example.todoapp.domain.model.Task;
import com.example.todoapp.domain.model.User;

import java.util.List;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {
    private TextView tvAvatar, tvName, tvMail, tvTotal, tvDone, tvOpen;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        tvAvatar = findViewById(R.id.tv_profile_avatar);
        tvName = findViewById(R.id.tv_profile_name);
        tvMail = findViewById(R.id.tv_profile_mail);
        tvTotal = findViewById(R.id.tv_stat_total);
        tvDone = findViewById(R.id.tv_stat_done);
        tvOpen = findViewById(R.id.tv_stat_open);

        TextView tvWelcome = findViewById(R.id.tv_welcome);
        TextView tvTopAvatar = findViewById(R.id.tv_top_avatar);
        TextView drawerUserName = findViewById(R.id.drawer_user_name);
        TextView drawerUserMail = findViewById(R.id.drawer_user_mail);

        String sessionName = sessionManager.getUserName();
        String sessionMail = sessionManager.getUserEmail();
        if (sessionName == null) sessionName = "";
        if (sessionMail == null) sessionMail = "";
        drawerUserName.setText(sessionName.trim().isEmpty() ? getString(R.string.app_title) : sessionName);
        drawerUserMail.setText(sessionMail);
        tvWelcome.setText(getString(R.string.welcome, sessionName));
        String initial = sessionName.trim().isEmpty() ? "?" : sessionName.trim().substring(0, 1).toUpperCase(Locale.getDefault());
        tvTopAvatar.setText(initial);

        TextView navList = findViewById(R.id.drawer_list);
        TextView navCalendar = findViewById(R.id.drawer_calendar);
        TextView navHistory = findViewById(R.id.drawer_history);
        TextView navMap = findViewById(R.id.drawer_map);
        TextView navProfile = findViewById(R.id.drawer_profile);
        setActiveNav(navProfile);
        navList.setOnClickListener(v -> { startActivity(new Intent(this, TaskListActivity.class)); finish(); });
        navCalendar.setOnClickListener(v -> startActivity(new Intent(this, CalendarActivity.class)));
        navHistory.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        navMap.setOnClickListener(v -> startActivity(new Intent(this, MapActivity.class)));
        navProfile.setOnClickListener(v -> { });
        findViewById(R.id.btn_logout).setOnClickListener(v -> {
            sessionManager.clearSession();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        long userId = sessionManager.getUserId();
        User user = new UserRepository(AppDatabase.getInstance(this)).getUserById(userId);
        String name = user != null ? user.getName() : sessionName;
        String mail = user != null ? user.getEmail() : sessionMail;
        if (name == null) name = "";
        if (mail == null) mail = "";

        tvAvatar.setText(name.trim().isEmpty() ? "?" : name.trim().substring(0, 1).toUpperCase(Locale.getDefault()));
        tvName.setText(name);
        tvMail.setText(mail);

        List<Task> tasks = new TaskRepository(AppDatabase.getInstance(this)).getTasksByUser(userId);
        int done = 0;
        for (Task t : tasks) if (t.isCompleted()) done++;
        tvTotal.setText(String.valueOf(tasks.size()));
        tvDone.setText(String.valueOf(done));
        tvOpen.setText(String.valueOf(tasks.size() - done));
    }

    private void setActiveNav(TextView active) {
        int[] ids = {R.id.drawer_list, R.id.drawer_calendar, R.id.drawer_history, R.id.drawer_map, R.id.drawer_profile};
        for (int id : ids) {
            TextView v = findViewById(id);
            boolean isActive = (v == active);
            v.setBackgroundResource(isActive ? R.drawable.bg_sidebar_active : R.drawable.bg_sidebar_item);
            int color = ContextCompat.getColor(this, isActive ? R.color.colorOnPrimary : R.color.colorSidebarText);
            v.setTextColor(color);
            v.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(color));
        }
    }
}
