package com.example.taskreminder.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.taskreminder.model.AppDatabase;
import com.example.taskreminder.model.Task;
import com.example.taskreminder.model.TaskDao;
import com.example.taskreminder.service.RingtonePlayingService; // Import RingtonePlayingService
import com.example.taskreminder.util.AlarmScheduler;
import com.example.taskreminder.util.NotificationHelper;

import java.util.concurrent.ExecutorService;

public class TaskAlarmReceiver extends BroadcastReceiver {

    private static final String TAG = "TaskAlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "Alarm received: " + (intent != null ? intent.getAction() : "null intent"));
        if (intent == null || intent.getAction() == null) {
            return;
        }

        NotificationHelper notificationHelper = new NotificationHelper(context);
        int taskId = intent.getIntExtra(AlarmScheduler.EXTRA_TASK_ID_ALARM, -1);

        if (taskId == -1) {
            Log.e(TAG, "Task ID not found in alarm intent.");
            return;
        }

        AppDatabase database = AppDatabase.getDatabase(context.getApplicationContext());
        TaskDao taskDao = database.taskDao();
        ExecutorService executor = AppDatabase.databaseWriteExecutor;

        executor.execute(() -> {
            Task task = taskDao.getTaskByIdSync(taskId);

            if (task == null) {
                Log.w(TAG, "Task not found in database for ID: " + taskId + ". Maybe it was deleted.");
                // If task is deleted, try to stop any potentially orphaned ringtone by sending a generic stop.
                // This is a best-effort, as we don't have task-specific ringtone instances here.
                Intent stopIntent = new Intent(context, RingtonePlayingService.class);
                stopIntent.setAction(RingtonePlayingService.ACTION_STOP_RINGTONE);
                context.startService(stopIntent);
                return;
            }

            // Check completion status *after* fetching the task
            if (task.isCompleted()) {
                Log.d(TAG, "Task '" + task.getTitle() + "' is already completed. No notification/ringtone.");
                // Ensure ringtone is stopped if alarm fired for an already completed task
                Intent stopIntent = new Intent(context, RingtonePlayingService.class);
                stopIntent.setAction(RingtonePlayingService.ACTION_STOP_RINGTONE);
                context.startService(stopIntent);
                return;
            }

            String action = intent.getAction();
            if (AlarmScheduler.ACTION_TASK_START_ALARM.equals(action)) {
                Log.d(TAG, "Processing START alarm for task: " + task.getTitle());
                notificationHelper.showTaskStartingNotification(task);

                Intent ringtoneIntent = new Intent(context, RingtonePlayingService.class);
                ringtoneIntent.setAction(RingtonePlayingService.ACTION_START_RINGTONE);
                // Optionally pass custom ringtone URI from task:
                // ringtoneIntent.putExtra(RingtonePlayingService.EXTRA_RINGTONE_URI_STRING, task.getRingtoneUri());
                context.startService(ringtoneIntent);
                Log.d(TAG, "Ringtone service for task '" + task.getTitle() + "' started.");

            } else if (AlarmScheduler.ACTION_TASK_END_ALARM.equals(action)) {
                Log.d(TAG, "Processing END alarm for task: " + task.getTitle());
                notificationHelper.showTaskEndingNotification(task);

                // Stop the ringtone when the task ends
                Intent stopIntent = new Intent(context, RingtonePlayingService.class);
                stopIntent.setAction(RingtonePlayingService.ACTION_STOP_RINGTONE);
                context.startService(stopIntent);
                Log.d(TAG, "Ringtone service for task '" + task.getTitle() + "' stopped (due to task end).");
            }
        });
    }
}
