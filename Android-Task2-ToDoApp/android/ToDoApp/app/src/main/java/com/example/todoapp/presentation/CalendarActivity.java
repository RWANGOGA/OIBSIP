package com.example.todoapp.presentation;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.google.android.material.appbar.MaterialToolbar;

import com.example.todoapp.R;
import com.example.todoapp.data.database.AppDatabase;
import com.example.todoapp.data.repository.TaskRepository;
import com.example.todoapp.domain.model.Task;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CalendarActivity extends AppCompatActivity {
    private GridLayout grid;
    private TextView tvTitle, tvDayTitle, tvDayEmpty;
    private ListView lvDayTasks;
    private TaskRepository taskRepository;
    private long userId;
    private final Map<Long, List<Task>> tasksByDay = new HashMap<>();
    private Calendar monthCal;
    private Calendar selectedDay;
    private TextView selectedCell;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(R.string.calendar);
        toolbar.setNavigationOnClickListener(v -> finish());

        grid = findViewById(R.id.calendar_grid);
        tvTitle = findViewById(R.id.tv_calendar_title);
        tvDayTitle = findViewById(R.id.tv_day_title);
        tvDayEmpty = findViewById(R.id.tv_day_empty);
        lvDayTasks = findViewById(R.id.lv_day_tasks);

        taskRepository = new TaskRepository(AppDatabase.getInstance(this));
        SessionManager sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        userId = sessionManager.getUserId();

        monthCal = Calendar.getInstance();
        selectedDay = Calendar.getInstance();

        findViewById(R.id.btn_cal_prev).setOnClickListener(v -> {
            monthCal.add(Calendar.MONTH, -1);
            selectedDay = firstDayOfMonth(monthCal);
            refresh();
        });
        findViewById(R.id.btn_cal_next).setOnClickListener(v -> {
            monthCal.add(Calendar.MONTH, 1);
            selectedDay = firstDayOfMonth(monthCal);
            refresh();
        });
        findViewById(R.id.btn_cal_today).setOnClickListener(v -> {
            monthCal = Calendar.getInstance();
            selectedDay = Calendar.getInstance();
            refresh();
        });

        loadTasks();
        refresh();
    }

    private void loadTasks() {
        tasksByDay.clear();
        List<Task> tasks = taskRepository.getTasksByUser(userId);
        for (Task task : tasks) {
            if (task.getDueDate() == 0) continue;
            long key = dayStart(task.getDueDate());
            tasksByDay.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(task);
        }
    }

    private void refresh() {
        tvTitle.setText(new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(monthCal.getTime()));
        buildGrid();
        if (selectedDay.get(Calendar.YEAR) != monthCal.get(Calendar.YEAR)
                || selectedDay.get(Calendar.MONTH) != monthCal.get(Calendar.MONTH)) {
            selectedDay = firstDayOfMonth(monthCal);
        }
        loadDayTasks();
    }

    private void buildGrid() {
        grid.removeAllViews();
        Calendar first = firstDayOfMonth(monthCal);
        int leading = (first.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7;
        int daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int total = leading + daysInMonth;

        for (int i = 0; i < total; i++) {
            if (i < leading) {
                grid.addView(emptyCell());
                continue;
            }
            int day = i - leading + 1;
            Calendar dayCal = Calendar.getInstance();
            dayCal.set(monthCal.get(Calendar.YEAR), monthCal.get(Calendar.MONTH), day, 0, 0, 0);
            dayCal.set(Calendar.MILLISECOND, 0);
            long key = dayStart(dayCal.getTimeInMillis());
            int count = tasksByDay.getOrDefault(key, java.util.Collections.emptyList()).size();

            TextView cell = new TextView(this);
            cell.setText(day + (count > 0 ? "\n" + count : ""));
            cell.setGravity(android.view.Gravity.CENTER);
            cell.setTextSize(15);
            cell.setLineSpacing(1f, 1f);
            cell.setPadding(2, 6, 2, 6);
            cell.setBackgroundResource(isSelected(key) ? R.drawable.bg_day_selected : R.drawable.bg_day_normal);
            if (isSelected(key)) {
                cell.setTextColor(android.graphics.Color.WHITE);
            } else {
                cell.setTextColor(getResources().getColor(R.color.colorTextPrimary));
            }
            cell.setOnClickListener(v -> {
                selectedDay = dayCal;
                buildGrid();
                loadDayTasks();
            });
            grid.addView(cell, new GridLayout.LayoutParams(GridLayout.spec((i - leading) / 7), GridLayout.spec((i - leading) % 7)));
        }
    }

    private boolean isSelected(long key) {
        return key == dayStart(selectedDay.getTimeInMillis());
    }

    private View emptyCell() {
        View v = new View(this);
        v.setMinimumHeight(40);
        return v;
    }

    private Calendar firstDayOfMonth(Calendar cal) {
        Calendar c = Calendar.getInstance();
        c.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 1, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private void loadDayTasks() {
        long key = dayStart(selectedDay.getTimeInMillis());
        tvDayTitle.setText(new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(selectedDay.getTime()));
        List<Task> tasks = tasksByDay.getOrDefault(key, java.util.Collections.emptyList());
        if (tasks.isEmpty()) {
            tvDayEmpty.setVisibility(View.VISIBLE);
            lvDayTasks.setVisibility(View.GONE);
        } else {
            tvDayEmpty.setVisibility(View.GONE);
            lvDayTasks.setVisibility(View.VISIBLE);
            java.util.List<Task> items = new java.util.ArrayList<>(tasks);
            lvDayTasks.setAdapter(new android.widget.ArrayAdapter<Task>(this, R.layout.item_day_task, R.id.tv_day_title, items) {
                @Override
                public View getView(int position, View convertView, android.view.ViewGroup parent) {
                    View view = convertView != null ? convertView : LayoutInflater.from(getContext()).inflate(R.layout.item_day_task, parent, false);
                    Task t = getItem(position);
                    TextView title = view.findViewById(R.id.tv_day_title);
                    TextView notes = view.findViewById(R.id.tv_day_notes);
                    View dot = view.findViewById(R.id.tv_day_dot);
                    title.setText(t.getTitle());
                    if (t.getNotes() != null && !t.getNotes().isEmpty()) {
                        notes.setVisibility(View.VISIBLE);
                        notes.setText(t.getNotes());
                    } else {
                        notes.setVisibility(View.GONE);
                    }
                    dot.setBackgroundColor(t.isCompleted()
                            ? ContextCompat.getColor(getContext(), R.color.colorCompleted)
                            : ContextCompat.getColor(getContext(), R.color.colorAccent));
                    if (t.isCompleted()) {
                        title.setPaintFlags(title.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                        title.setTextColor(ContextCompat.getColor(getContext(), R.color.colorCompleted));
                    } else {
                        title.setPaintFlags(title.getPaintFlags() & (~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG));
                        title.setTextColor(ContextCompat.getColor(getContext(), R.color.colorTextPrimary));
                    }
                    return view;
                }
            });
        }
    }

    private static long dayStart(long timeMillis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(timeMillis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
