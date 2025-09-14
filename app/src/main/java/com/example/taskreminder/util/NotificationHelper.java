package com.example.taskreminder.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap; // Added for Large Icon
import android.graphics.BitmapFactory; // Added for Large Icon
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.taskreminder.MainActivity;
import com.example.taskreminder.R; // Added for R.drawable.newlogo
import com.example.taskreminder.model.Task;
import com.example.taskreminder.service.RingtonePlayingService;

public class NotificationHelper {

    private static final String TAG = "NotificationHelper";

    private static final String CHANNEL_ID_TASK_OPERATIONS = "task_operations_channel";
    private static final String CHANNEL_NAME_TASK_OPERATIONS = "Task Operations";
    private static final String CHANNEL_DESC_TASK_OPERATIONS = "Notifications for task creations and updates";

    private static final String CHANNEL_ID_TASK_REMINDERS = "task_reminders_channel";
    private static final String CHANNEL_NAME_TASK_REMINDERS = "Task Reminders";
    private static final String CHANNEL_DESC_TASK_REMINDERS = "Notifications for task start and end times";

    public static final int TASK_START_NOTIFICATION_ID_BASE = 1000;
    public static final int TASK_END_NOTIFICATION_ID_BASE = 2000;
    public static final int TASK_ADDED_NOTIFICATION_ID_BASE = 3000;

    private static final int REQUEST_CODE_OPEN_APP_START = 100;
    private static final int REQUEST_CODE_STOP_RINGTONE = 101;
    private static final int REQUEST_CODE_OPEN_APP_END = 102;

    private Context mContext;
    private Bitmap mLargeIconBitmap; // For caching the decoded bitmap

    public NotificationHelper(Context context) {
        this.mContext = context.getApplicationContext();
        createNotificationChannels();
        // Decode the large icon once and cache it
        this.mLargeIconBitmap = BitmapFactory.decodeResource(mContext.getResources(), R.drawable.newlogo);
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel operationsChannel = new NotificationChannel(
                    CHANNEL_ID_TASK_OPERATIONS, CHANNEL_NAME_TASK_OPERATIONS, NotificationManager.IMPORTANCE_DEFAULT);
            operationsChannel.setDescription(CHANNEL_DESC_TASK_OPERATIONS);

            NotificationChannel remindersChannel = new NotificationChannel(
                    CHANNEL_ID_TASK_REMINDERS, CHANNEL_NAME_TASK_REMINDERS, NotificationManager.IMPORTANCE_HIGH);
            remindersChannel.setDescription(CHANNEL_DESC_TASK_REMINDERS);

            NotificationManager manager = mContext.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(operationsChannel);
                manager.createNotificationChannel(remindersChannel);
            }
        }
    }

    public void showTaskAddedNotification(String taskTitle) {
        Intent mainActivityIntent = new Intent(mContext, MainActivity.class);
        mainActivityIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent contentPendingIntent = PendingIntent.getActivity(mContext,
                (int) System.currentTimeMillis(),
                mainActivityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(mContext, CHANNEL_ID_TASK_OPERATIONS)
                .setSmallIcon(android.R.drawable.ic_dialog_info) // Placeholder small icon
                .setLargeIcon(mLargeIconBitmap) // Set large icon
                .setContentTitle("Task Added")
                .setContentText("Task '" + taskTitle + "' was added successfully.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(contentPendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(mContext);
        try {
            notificationManager.notify(TASK_ADDED_NOTIFICATION_ID_BASE + (int) (System.currentTimeMillis() % 1000), builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException for showTaskAddedNotification: " + e.getMessage());
            // Consider logging more details or handling this case, e.g., missing POST_NOTIFICATIONS permission
        }
    }

    public void showTaskStartingNotification(Task task) {
        if (task == null) return;
        int notificationId = TASK_START_NOTIFICATION_ID_BASE + task.getId();

        Intent mainActivityIntent = new Intent(mContext, MainActivity.class);
        mainActivityIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent contentPendingIntent = PendingIntent.getActivity(mContext,
                REQUEST_CODE_OPEN_APP_START + task.getId(),
                mainActivityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopRingtoneIntent = new Intent(mContext, RingtonePlayingService.class);
        stopRingtoneIntent.setAction(RingtonePlayingService.ACTION_STOP_RINGTONE);
        PendingIntent stopRingtonePendingIntent = PendingIntent.getService(mContext,
                REQUEST_CODE_STOP_RINGTONE + task.getId(),
                stopRingtoneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(mContext, CHANNEL_ID_TASK_REMINDERS)
                .setSmallIcon(android.R.drawable.ic_dialog_info) // Placeholder small icon
                .setLargeIcon(mLargeIconBitmap) // Set large icon
                .setContentTitle("Task Starting: " + task.getTitle())
                .setContentText(task.getDescription() != null && !task.getDescription().isEmpty() ? task.getDescription() : "Your scheduled task is starting now.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(contentPendingIntent)
                .addAction(android.R.drawable.ic_media_pause, "Stop Ringtone", stopRingtonePendingIntent)
                .setAutoCancel(true)
                .setOngoing(false);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(mContext);
        try {
            notificationManager.notify(notificationId, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException for showTaskStartingNotification: " + e.getMessage());
        }
    }

    public void showTaskEndingNotification(Task task) {
        if (task == null) return;
        int notificationId = TASK_END_NOTIFICATION_ID_BASE + task.getId();

        Intent mainActivityIntent = new Intent(mContext, MainActivity.class);
        mainActivityIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent contentPendingIntent = PendingIntent.getActivity(mContext,
                REQUEST_CODE_OPEN_APP_END + task.getId(),
                mainActivityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(mContext, CHANNEL_ID_TASK_REMINDERS)
                .setSmallIcon(android.R.drawable.ic_dialog_info) // Placeholder small icon
                .setLargeIcon(mLargeIconBitmap) // Set large icon
                .setContentTitle("Task Ending: " + task.getTitle())
                .setContentText("Your scheduled task is ending.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setContentIntent(contentPendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(mContext);
        try {
            notificationManager.notify(notificationId, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException for showTaskEndingNotification: " + e.getMessage());
        }
    }
}
