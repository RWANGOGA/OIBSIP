package com.example.todoapp.presentation;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.todoapp.R;
import com.example.todoapp.data.database.AppDatabase;
import com.example.todoapp.data.repository.TaskRepository;
import com.example.todoapp.domain.model.Task;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskListActivity extends AppCompatActivity {
    private ListView lvTasks;
    private Button btnAddTask, btnLogout;
    private TextView tvEmpty, tvTaskCount, tvWelcome, tvTopAvatar;
    private Spinner filterSpinner, sortSpinner;
    private TaskRepository taskRepository;
    private SessionManager sessionManager;
    private TaskAdapter adapter;
    private final List<Task> taskList = new ArrayList<>();
    private final List<Task> allTasks = new ArrayList<>();
    private String currentFilter = "all";
    private String currentSort = "newest";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_list);

        lvTasks = findViewById(R.id.lv_tasks);
        btnAddTask = findViewById(R.id.btn_add_task);
        btnLogout = findViewById(R.id.btn_logout);
        tvEmpty = findViewById(R.id.tv_empty);
        tvTaskCount = findViewById(R.id.tv_task_count);
        tvWelcome = findViewById(R.id.tv_welcome);
        tvTopAvatar = findViewById(R.id.tv_top_avatar);
        filterSpinner = findViewById(R.id.filterSpinner);
        sortSpinner = findViewById(R.id.sortSpinner);

        taskRepository = new TaskRepository(AppDatabase.getInstance(this));
        sessionManager = new SessionManager(this);

        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        TextView drawerUserName = findViewById(R.id.drawer_user_name);
        TextView drawerUserMail = findViewById(R.id.drawer_user_mail);
        String name = sessionManager.getUserName();
        String mail = sessionManager.getUserEmail();
        if (name == null || name.trim().isEmpty()) name = getString(R.string.app_title);
        drawerUserName.setText(name);
        drawerUserMail.setText(mail != null ? mail : "");
        tvWelcome.setText(getString(R.string.welcome, name));
        tvTopAvatar.setText(name.trim().substring(0, 1).toUpperCase(Locale.getDefault()));

        adapter = new TaskAdapter(this, taskList);
        lvTasks.setAdapter(adapter);

        btnAddTask.setOnClickListener(v -> showTaskDialog(null));
        btnLogout.setOnClickListener(v -> logout());
        tvTopAvatar.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));

        TextView navList = findViewById(R.id.drawer_list);
        TextView navCalendar = findViewById(R.id.drawer_calendar);
        TextView navHistory = findViewById(R.id.drawer_history);
        TextView navMap = findViewById(R.id.drawer_map);
        TextView navProfile = findViewById(R.id.drawer_profile);
        setActiveNav(navList);
        navList.setOnClickListener(v -> setActiveNav(navList));
        navCalendar.setOnClickListener(v -> startActivity(new Intent(this, CalendarActivity.class)));
        navHistory.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        navMap.setOnClickListener(v -> startActivity(new Intent(this, MapActivity.class)));
        navProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));

        setupListControls();
        loadTasks();
    }

    private void setupListControls() {
        String[] filters = {"All tasks", "Active", "Completed"};
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, filters);
        filterAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        filterSpinner.setAdapter(filterAdapter);
        filterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFilter = position == 1 ? "active" : (position == 2 ? "completed" : "all");
                applyFilterSort();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        String[] sorts = {"Newest first", "Oldest first", "Due date"};
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, sorts);
        sortAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        sortSpinner.setAdapter(sortAdapter);
        sortSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentSort = position == 1 ? "oldest" : (position == 2 ? "due" : "newest");
                applyFilterSort();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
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

    private void logout() {
        sessionManager.clearSession();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTasks();
    }

    private void loadTasks() {
        Long userId = sessionManager.getUserId();
        allTasks.clear();
        allTasks.addAll(taskRepository.getTasksByUser(userId));
        applyFilterSort();
    }

    private void applyFilterSort() {
        taskList.clear();
        for (Task task : allTasks) {
            if ("active".equals(currentFilter) && task.isCompleted()) continue;
            if ("completed".equals(currentFilter) && !task.isCompleted()) continue;
            taskList.add(task);
        }
        if ("oldest".equals(currentSort)) {
            // Repository returns newest first (id DESC); reverse for oldest first.
            java.util.Collections.reverse(taskList);
        } else if ("due".equals(currentSort)) {
            java.util.Collections.sort(taskList, (a, b) -> {
                long da = a.getDueDate() == 0 ? Long.MAX_VALUE : a.getDueDate();
                long db = b.getDueDate() == 0 ? Long.MAX_VALUE : b.getDueDate();
                return Long.compare(da, db);
            });
        }
        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(taskList.isEmpty() ? View.VISIBLE : View.GONE);
        lvTasks.setVisibility(taskList.isEmpty() ? View.GONE : View.VISIBLE);
        int count = taskList.size();
        tvTaskCount.setText(count + (count == 1 ? " task" : " tasks"));
    }

    void toggleTask(Task task) {
        taskRepository.updateTaskCompletion(task.getId(), !task.isCompleted());
        loadTasks();
    }

    private void showTaskDialog(Task existing) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_task, null);
        com.google.android.material.textfield.TextInputLayout tilTitle = dialogView.findViewById(R.id.til_title);
        com.google.android.material.textfield.TextInputLayout tilNotes = dialogView.findViewById(R.id.til_notes);
        EditText etTitle = dialogView.findViewById(R.id.et_task_title);
        EditText etNotes = dialogView.findViewById(R.id.et_task_notes);
        Button btnDue = dialogView.findViewById(R.id.btn_due);
        boolean isEdit = existing != null;
        long[] due = {existing != null ? existing.getDueDate() : 0L};
        if (isEdit) {
            etTitle.setText(existing.getTitle());
            etNotes.setText(existing.getNotes() != null ? existing.getNotes() : "");
        }
        updateDueButton(btnDue, due[0]);

        btnDue.setOnClickListener(v -> {
            Calendar initial = Calendar.getInstance();
            if (due[0] != 0) initial.setTimeInMillis(due[0]);
            android.app.DatePickerDialog datePicker = new android.app.DatePickerDialog(this, (view, year, month, day) -> {
                Calendar picked = Calendar.getInstance();
                picked.set(year, month, day, 0, 0, 0);
                picked.set(Calendar.MILLISECOND, 0);
                android.app.TimePickerDialog timePicker = new android.app.TimePickerDialog(this, (view2, hour, minute) -> {
                    picked.set(Calendar.HOUR_OF_DAY, hour);
                    picked.set(Calendar.MINUTE, minute);
                    due[0] = picked.getTimeInMillis();
                    updateDueButton(btnDue, due[0]);
                }, initial.get(Calendar.HOUR_OF_DAY), initial.get(Calendar.MINUTE), false);
                timePicker.show();
            }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));
            datePicker.show();
        });

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(isEdit ? R.string.edit_task : R.string.add_task)
                .setView(dialogView)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String notes = etNotes.getText().toString().trim();
                    if (title.isEmpty()) {
                        tilTitle.setError(getString(R.string.field_required));
                        etTitle.requestFocus();
                        return;
                    }
                    tilTitle.setError(null);
                    tilNotes.setError(null);
                    if (isEdit) {
                        taskRepository.updateTask(existing.getId(), title, notes, due[0]);
                        Toast.makeText(this, getString(R.string.task_updated), Toast.LENGTH_SHORT).show();
                    } else {
                        Long id = taskRepository.createTask(sessionManager.getUserId(), title, notes, due[0]);
                        if (id != null) {
                            Toast.makeText(this, getString(R.string.task_added), Toast.LENGTH_SHORT).show();
                        }
                    }
                    loadTasks();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void updateDueButton(Button btnDue, long dueDate) {
        btnDue.setText(dueDate == 0 ? getString(R.string.no_due) : formatDue(dueDate));
    }

    private static String formatDue(long millis) {
        return new SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    void showTaskOptions(Task task) {
        int toggle = task.isCompleted() ? R.string.mark_incomplete : R.string.mark_complete;
        String[] options = new String[]{getString(toggle), getString(R.string.edit), getString(R.string.delete)};
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(task.getTitle())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            toggleTask(task);
                            break;
                        case 1:
                            showTaskDialog(task);
                            break;
                        case 2:
                            confirmDelete(task);
                            break;
                    }
                })
                .show();
    }

    private void confirmDelete(Task task) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.confirm_delete_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    taskRepository.deleteTask(task.getId());
                    Toast.makeText(this, getString(R.string.task_deleted), Toast.LENGTH_SHORT).show();
                    loadTasks();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static class TaskAdapter extends ArrayAdapter<Task> {
        TaskAdapter(TaskListActivity context, List<Task> tasks) {
            super(context, 0, tasks);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_task, parent, false);
            }
            Task task = getItem(position);
            TextView tvTitle = convertView.findViewById(R.id.tv_task_title);
            TextView tvNotes = convertView.findViewById(R.id.tv_task_notes);
            TextView tvDue = convertView.findViewById(R.id.tv_task_due);
            CheckBox cbDone = convertView.findViewById(R.id.cb_task_done);
            View btnMenu = convertView.findViewById(R.id.btn_task_menu);

            tvTitle.setText(task.getTitle());
            tvNotes.setText(task.getNotes() != null ? task.getNotes() : "");
            tvNotes.setVisibility(tvNotes.getText().toString().isEmpty() ? View.GONE : View.VISIBLE);

            long now = System.currentTimeMillis();
            if (task.getDueDate() != 0) {
                tvDue.setText("Due " + formatDue(task.getDueDate()));
                tvDue.setVisibility(View.VISIBLE);
                boolean overdue = !task.isCompleted() && task.getDueDate() < now;
                tvDue.setTextColor(ContextCompat.getColor(getContext(), overdue ? R.color.colorOverdue : R.color.colorPrimaryDark));
            } else {
                tvDue.setVisibility(View.GONE);
            }

            if (task.isCompleted()) {
                tvTitle.setPaintFlags(tvTitle.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                tvTitle.setTextColor(ContextCompat.getColor(getContext(), R.color.colorCompleted));
            } else {
                tvTitle.setPaintFlags(tvTitle.getPaintFlags() & (~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG));
                tvTitle.setTextColor(ContextCompat.getColor(getContext(), R.color.colorTextPrimary));
            }

            cbDone.setOnCheckedChangeListener(null);
            cbDone.setChecked(task.isCompleted());
            cbDone.setOnCheckedChangeListener((buttonView, isChecked) -> {
                TaskListActivity activity = (TaskListActivity) getContext();
                if (task.isCompleted() != isChecked) {
                    activity.toggleTask(task);
                }
            });

            View.OnClickListener openOptions = v -> ((TaskListActivity) getContext()).showTaskOptions(task);
            convertView.setOnClickListener(openOptions);
            btnMenu.setOnClickListener(openOptions);
            return convertView;
        }
    }
}
