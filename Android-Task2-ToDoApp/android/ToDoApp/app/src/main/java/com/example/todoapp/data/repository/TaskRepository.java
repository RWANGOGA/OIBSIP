package com.example.todoapp.data.repository;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.todoapp.data.database.AppDatabase;
import com.example.todoapp.domain.model.Task;

import java.util.ArrayList;
import java.util.List;

public class TaskRepository {
    private final AppDatabase db;

    public TaskRepository(AppDatabase db) {
        this.db = db;
    }

    public Long createTask(Long userId, String title, String notes, long dueDate) {
        SQLiteDatabase database = db.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(AppDatabase.COL_TASK_USER_ID, userId);
        values.put(AppDatabase.COL_TASK_TITLE, title);
        values.put(AppDatabase.COL_TASK_NOTES, notes);
        values.put(AppDatabase.COL_TASK_COMPLETED, 0);
        values.put(AppDatabase.COL_TASK_DUE_DATE, dueDate);
        values.put(AppDatabase.COL_TASK_COMPLETED_AT, 0);
        Long id = database.insert(AppDatabase.TABLE_TASKS, null, values);
        database.close();
        return id;
    }

    public List<Task> getTasksByUser(Long userId) {
        SQLiteDatabase database = db.getReadableDatabase();
        Cursor cursor = database.query(
                AppDatabase.TABLE_TASKS,
                null,
                AppDatabase.COL_TASK_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null,
                AppDatabase.COL_TASK_ID + " DESC");
        List<Task> tasks = new ArrayList<>();
        while (cursor.moveToNext()) {
            tasks.add(cursorToTask(cursor));
        }
        cursor.close();
        database.close();
        return tasks;
    }

    public int updateTask(Long taskId, String title, String notes, long dueDate) {
        SQLiteDatabase database = db.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(AppDatabase.COL_TASK_TITLE, title);
        values.put(AppDatabase.COL_TASK_NOTES, notes);
        values.put(AppDatabase.COL_TASK_DUE_DATE, dueDate);
        int rows = database.update(
                AppDatabase.TABLE_TASKS,
                values,
                AppDatabase.COL_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)});
        database.close();
        return rows;
    }

    public List<Task> getCompletedTasks(Long userId) {
        SQLiteDatabase database = db.getReadableDatabase();
        Cursor cursor = database.query(
                AppDatabase.TABLE_TASKS,
                null,
                AppDatabase.COL_TASK_USER_ID + " = ? AND " + AppDatabase.COL_TASK_COMPLETED_AT + " != 0",
                new String[]{String.valueOf(userId)},
                null, null,
                AppDatabase.COL_TASK_COMPLETED_AT + " DESC");
        List<Task> tasks = new ArrayList<>();
        while (cursor.moveToNext()) {
            tasks.add(cursorToTask(cursor));
        }
        cursor.close();
        database.close();
        return tasks;
    }

    public int updateTaskCompletion(Long taskId, boolean completed) {
        SQLiteDatabase database = db.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(AppDatabase.COL_TASK_COMPLETED, completed ? 1 : 0);
        values.put(AppDatabase.COL_TASK_COMPLETED_AT, completed ? System.currentTimeMillis() : 0);
        int rows = database.update(
                AppDatabase.TABLE_TASKS,
                values,
                AppDatabase.COL_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)});
        database.close();
        return rows;
    }

    public int deleteTask(Long taskId) {
        SQLiteDatabase database = db.getWritableDatabase();
        int rows = database.delete(
                AppDatabase.TABLE_TASKS,
                AppDatabase.COL_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)});
        database.close();
        return rows;
    }

    private Task cursorToTask(Cursor cursor) {
        Task task = new Task();
        task.setId(cursor.getLong(cursor.getColumnIndexOrThrow(AppDatabase.COL_TASK_ID)));
        task.setUserId(cursor.getLong(cursor.getColumnIndexOrThrow(AppDatabase.COL_TASK_USER_ID)));
        task.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_TASK_TITLE)));
        int notesIdx = cursor.getColumnIndex(AppDatabase.COL_TASK_NOTES);
        task.setNotes(notesIdx != -1 ? cursor.getString(notesIdx) : null);
        task.setCompleted(cursor.getInt(cursor.getColumnIndexOrThrow(AppDatabase.COL_TASK_COMPLETED)) == 1);
        task.setDueDate(cursor.getLong(cursor.getColumnIndexOrThrow(AppDatabase.COL_TASK_DUE_DATE)));
        task.setCompletedAt(cursor.getLong(cursor.getColumnIndexOrThrow(AppDatabase.COL_TASK_COMPLETED_AT)));
        return task;
    }
}
