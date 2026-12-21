package com.example.todoapp.presentation;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;

import com.example.todoapp.R;
import com.example.todoapp.data.database.AppDatabase;
import com.example.todoapp.data.repository.TaskRepository;
import com.example.todoapp.domain.model.Task;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {
    private ListView lvHistory;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(R.string.history);
        toolbar.setNavigationOnClickListener(v -> finish());

        lvHistory = findViewById(R.id.lv_history);
        tvEmpty = findViewById(R.id.tv_history_empty);

        SessionManager sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        long userId = sessionManager.getUserId();

        TaskRepository repository = new TaskRepository(AppDatabase.getInstance(this));
        List<Task> completed = repository.getCompletedTasks(userId);

        if (completed.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            lvHistory.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            lvHistory.setVisibility(View.VISIBLE);
            java.util.List<Task> items = new java.util.ArrayList<>(completed);
            lvHistory.setAdapter(new android.widget.ArrayAdapter<Task>(this, R.layout.item_history, R.id.tv_history_title, items) {
                @Override
                public View getView(int position, View convertView, android.view.ViewGroup parent) {
                    View view = convertView != null ? convertView : LayoutInflater.from(getContext()).inflate(R.layout.item_history, parent, false);
                    Task t = getItem(position);
                    TextView title = view.findViewById(R.id.tv_history_title);
                    TextView completedTv = view.findViewById(R.id.tv_history_completed);
                    TextView dueTv = view.findViewById(R.id.tv_history_due);
                    title.setText(t.getTitle());
                    SimpleDateFormat fmt = new SimpleDateFormat("EEE, MMM d yyyy 'at' HH:mm", Locale.getDefault());
                    completedTv.setText(getString(R.string.completed_at) + ": " + fmt.format(new java.util.Date(t.getCompletedAt())));
                    if (t.getDueDate() != 0) {
                        dueTv.setVisibility(View.VISIBLE);
                        dueTv.setText(getString(R.string.due) + ": " + fmt.format(new java.util.Date(t.getDueDate())));
                    } else {
                        dueTv.setVisibility(View.GONE);
                    }
                    return view;
                }
            });
        }
    }
}
