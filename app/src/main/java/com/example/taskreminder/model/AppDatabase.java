package com.example.taskreminder.model;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Task.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract TaskDao taskDao();

    private static volatile AppDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "task_reminder_database")
                            // We might add migrations later if the schema changes.
                            // For now, if you change the schema and an old DB exists,
                            // the app might crash. During development, uninstalling
                            // the app clears the old DB. For production, use migrations.
                            // .fallbackToDestructiveMigration() // Use this if you're okay with data loss on schema change during dev
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
