package com.example.todoapp.data.repository;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.todoapp.data.database.AppDatabase;
import com.example.todoapp.domain.model.User;
import com.example.todoapp.domain.service.PasswordHasher;

public class UserRepository {
    private final AppDatabase db;

    public UserRepository(AppDatabase db) {
        this.db = db;
    }

    public Long createUser(String name, String email, String password) {
        if (getUserByEmail(email) != null) {
            return -1L;
        }
        String hash = PasswordHasher.hash(password);
        SQLiteDatabase database = db.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(AppDatabase.COL_USER_NAME, name);
        values.put(AppDatabase.COL_USER_EMAIL, email);
        values.put(AppDatabase.COL_USER_PASSWORD, hash);
        Long id = database.insert(AppDatabase.TABLE_USERS, null, values);
        database.close();
        return id;
    }

    public User getUserByEmail(String email) {
        SQLiteDatabase database = db.getReadableDatabase();
        Cursor cursor = database.query(
                AppDatabase.TABLE_USERS,
                null,
                AppDatabase.COL_USER_EMAIL + " = ?",
                new String[]{email},
                null, null, null);
        User user = null;
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor);
        }
        cursor.close();
        database.close();
        return user;
    }

    public User getUserById(Long id) {
        SQLiteDatabase database = db.getReadableDatabase();
        Cursor cursor = database.query(
                AppDatabase.TABLE_USERS,
                null,
                AppDatabase.COL_USER_ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null);
        User user = null;
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor);
        }
        cursor.close();
        database.close();
        return user;
    }

    public boolean validateCredentials(String email, String password) {
        User user = getUserByEmail(email);
        if (user == null) {
            return false;
        }
        return PasswordHasher.verify(password, user.getPasswordHash());
    }

    private User cursorToUser(Cursor cursor) {
        User user = new User();
        user.setId(cursor.getLong(cursor.getColumnIndexOrThrow(AppDatabase.COL_USER_ID)));
        user.setName(cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_USER_NAME)));
        user.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_USER_EMAIL)));
        user.setPasswordHash(cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_USER_PASSWORD)));
        return user;
    }
}
