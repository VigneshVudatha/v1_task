package com.example.taskreminder.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

import java.io.Serializable; // For passing Task objects via Intents

@Entity(tableName = "task_table") // <--- CORRECTED HERE
public class Task implements Serializable { // Implement Serializable

    @PrimaryKey(autoGenerate = true)
    private int id;

    @ColumnInfo(name = "title")
    private String title;

    @ColumnInfo(name = "description")
    private String description;

    @ColumnInfo(name = "start_date_time_millis")
    private long startDateTimeMillis; // Combined start date and time

    @ColumnInfo(name = "end_date_time_millis")
    private long endDateTimeMillis;   // Combined end date and time

    @ColumnInfo(name = "priority")
    private String priority; // e.g., "HIGH", "MEDIUM", "LOW"

    @ColumnInfo(name = "category")
    private String category;

    @ColumnInfo(name = "is_completed")
    private boolean isCompleted;

    // Constructors
    public Task(String title, String description, long startDateTimeMillis, long endDateTimeMillis, String priority, String category) {
        this.title = title;
        this.description = description;
        this.startDateTimeMillis = startDateTimeMillis;
        this.endDateTimeMillis = endDateTimeMillis;
        this.priority = priority;
        this.category = category;
        this.isCompleted = false; // Default to not completed
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public long getStartDateTimeMillis() {
        return startDateTimeMillis;
    }

    public long getEndDateTimeMillis() {
        return endDateTimeMillis;
    }

    public String getPriority() {
        return priority;
    }

    public String getCategory() {
        return category;
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    // Setters
    public void setId(int id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setStartDateTimeMillis(long startDateTimeMillis) {
        this.startDateTimeMillis = startDateTimeMillis;
    }

    public void setEndDateTimeMillis(long endDateTimeMillis) {
        this.endDateTimeMillis = endDateTimeMillis;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }
}
