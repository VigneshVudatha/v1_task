package com.example.taskreminder.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.taskreminder.model.AppDatabase;
import com.example.taskreminder.model.Task;
import com.example.taskreminder.model.TaskDao;
import com.example.taskreminder.util.AlarmScheduler;

import java.util.List;
import java.util.concurrent.ExecutorService;

public class BootCompletedReceiver extends BroadcastReceiver {

    private static final String TAG = "BootCompletedReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.i(TAG, "Boot completed. Rescheduling alarms...");

            // It's important to use getApplicationContext() for long-running operations
            // initiated by a BroadcastReceiver to avoid Context leaks.
            Context appContext = context.getApplicationContext();

            AppDatabase database = AppDatabase.getDatabase(appContext);
            TaskDao taskDao = database.taskDao();
            ExecutorService executor = AppDatabase.databaseWriteExecutor;
            AlarmScheduler alarmScheduler = new AlarmScheduler(appContext);

            executor.execute(() -> {
                List<Task> tasksToReschedule = taskDao.getAllTasksSync(); // Uses the new synchronous method

                if (tasksToReschedule != null && !tasksToReschedule.isEmpty()) {
                    int rescheduledCount = 0;
                    for (Task task : tasksToReschedule) {
                        if (!task.isCompleted()) { // Only reschedule for non-completed tasks
                            Log.d(TAG, "Rescheduling alarms for task: " + task.getTitle() + " (ID: " + task.getId() + ")");
                            alarmScheduler.scheduleTaskAlarms(task);
                            rescheduledCount++;
                        } else {
                            Log.d(TAG, "Skipping rescheduling for completed task: " + task.getTitle());
                        }
                    }
                    Log.i(TAG, rescheduledCount + " tasks had their alarms rescheduled.");
                } else {
                    Log.i(TAG, "No tasks found to reschedule alarms for.");
                }
            });
        }
    }
}
