package com.example.todoapp.domain.model;

public class Task {
    private Long id;
    private Long userId;
    private String title;
    private String notes;
    private boolean completed;
    private long dueDate;
    private long completedAt;

    public Task() {}

    public Task(Long id, Long userId, String title, String notes, boolean completed, long dueDate, long completedAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.notes = notes;
        this.completed = completed;
        this.dueDate = dueDate;
        this.completedAt = completedAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
    public long getDueDate() { return dueDate; }
    public void setDueDate(long dueDate) { this.dueDate = dueDate; }
    public long getCompletedAt() { return completedAt; }
    public void setCompletedAt(long completedAt) { this.completedAt = completedAt; }
}
