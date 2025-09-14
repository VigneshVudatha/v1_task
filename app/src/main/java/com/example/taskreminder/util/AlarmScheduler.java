package com.example.taskreminder.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log; // For logging

import com.example.taskreminder.model.Task;
// We will create TaskAlarmReceiver.java next
// import com.example.taskreminder.receiver.TaskAlarmReceiver;

public class AlarmScheduler {

    private static final String TAG = "AlarmScheduler";

    // Action strings for the intent to distinguish between start and end alarms
    public static final String ACTION_TASK_START_ALARM = "com.example.taskreminder.ACTION_TASK_START_ALARM";
    public static final String ACTION_TASK_END_ALARM = "com.example.taskreminder.ACTION_TASK_END_ALARM";
    public static final String EXTRA_TASK_ID_ALARM = "task_id_alarm";


    private Context mContext;
    private AlarmManager mAlarmManager;

    public AlarmScheduler(Context context) {
        this.mContext = context.getApplicationContext();
        this.mAlarmManager = (AlarmManager) mContext.getSystemService(Context.ALARM_SERVICE);
    }

    public void scheduleTaskAlarms(Task task) {
        if (task == null || task.isCompleted()) { // Don't schedule for completed tasks
            Log.d(TAG, "Task is null or completed, not scheduling alarms for: " + (task != null ? task.getTitle() : "null task"));
            return;
        }

        long currentTime = System.currentTimeMillis();

        // Schedule Start Alarm
        if (task.getStartDateTimeMillis() > currentTime) {
            Log.d(TAG, "Scheduling START alarm for task: " + task.getTitle() + " at " + task.getStartDateTimeMillis());
            Intent startIntent = new Intent(mContext, com.example.taskreminder.receiver.TaskAlarmReceiver.class); // Placeholder
            startIntent.setAction(ACTION_TASK_START_ALARM);
            startIntent.putExtra(EXTRA_TASK_ID_ALARM, task.getId());
            // Using task.getId() as part of the requestCode to make each PendingIntent unique for start alarms
            PendingIntent startPendingIntent = PendingIntent.getBroadcast(
                    mContext,
                    task.getId(), // Unique request code for start alarm of this task
                    startIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            setExactAlarm(task.getStartDateTimeMillis(), startPendingIntent);
        } else {
            Log.d(TAG, "Start time for task '" + task.getTitle() + "' is in the past. Not scheduling start alarm.");
        }

        // Schedule End Alarm
        if (task.getEndDateTimeMillis() > currentTime) {
            Log.d(TAG, "Scheduling END alarm for task: " + task.getTitle() + " at " + task.getEndDateTimeMillis());
            Intent endIntent = new Intent(mContext, com.example.taskreminder.receiver.TaskAlarmReceiver.class); // Placeholder
            endIntent.setAction(ACTION_TASK_END_ALARM);
            endIntent.putExtra(EXTRA_TASK_ID_ALARM, task.getId());
            // Using -task.getId() or another scheme to make request code unique for end alarms
            // A simple way is to use a different base for request codes, e.g. task.getId() + 100000
            PendingIntent endPendingIntent = PendingIntent.getBroadcast(
                    mContext,
                    task.getId() + 100000, // Unique request code for end alarm of this task
                    endIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            setExactAlarm(task.getEndDateTimeMillis(), endPendingIntent);
        } else {
             Log.d(TAG, "End time for task '" + task.getTitle() + "' is in the past. Not scheduling end alarm.");
        }
    }

    public void cancelTaskAlarms(Task task) {
        if (task == null) return;
        Log.d(TAG, "Cancelling alarms for task: " + task.getTitle());

        // Cancel Start Alarm
        Intent startIntent = new Intent(mContext, com.example.taskreminder.receiver.TaskAlarmReceiver.class); // Placeholder
        startIntent.setAction(ACTION_TASK_START_ALARM);
        // Important: The PendingIntent must match the one used for scheduling to cancel it
        PendingIntent startPendingIntent = PendingIntent.getBroadcast(
                mContext,
                task.getId(),
                startIntent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE // FLAG_NO_CREATE to check if it exists
        );
        if (startPendingIntent != null && mAlarmManager != null) {
            mAlarmManager.cancel(startPendingIntent);
            startPendingIntent.cancel(); // Also cancel the PendingIntent itself
            Log.d(TAG, "Cancelled START alarm for task ID: " + task.getId());
        } else {
            Log.d(TAG, "START PendingIntent not found for task ID: " + task.getId() + " or AlarmManager is null.");
        }


        // Cancel End Alarm
        Intent endIntent = new Intent(mContext, com.example.taskreminder.receiver.TaskAlarmReceiver.class); // Placeholder
        endIntent.setAction(ACTION_TASK_END_ALARM);
        PendingIntent endPendingIntent = PendingIntent.getBroadcast(
                mContext,
                task.getId() + 100000, // Must match the request code used for scheduling
                endIntent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );

        if (endPendingIntent != null && mAlarmManager != null) {
            mAlarmManager.cancel(endPendingIntent);
            endPendingIntent.cancel();
            Log.d(TAG, "Cancelled END alarm for task ID: " + task.getId());
        } else {
            Log.d(TAG, "END PendingIntent not found for task ID: " + task.getId() + " or AlarmManager is null.");
        }
    }


    private void setExactAlarm(long triggerAtMillis, PendingIntent pendingIntent) {
        if (mAlarmManager == null) {
            Log.e(TAG, "AlarmManager is null. Cannot set alarm.");
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (mAlarmManager.canScheduleExactAlarms()) {
                    mAlarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
                } else {
                    // App cannot schedule exact alarms.
                    // Fallback or request permission (e.g., redirect to settings).
                    Log.w(TAG, "Cannot schedule exact alarms. Permission not granted or capability missing.");
                    // As a fallback, you might schedule an inexact alarm, though it won't meet requirements:
                    // mAlarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mAlarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                mAlarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } catch (SecurityException se) {
            Log.e(TAG, "SecurityException while setting exact alarm. Check SCHEDULE_EXACT_ALARM permission.", se);
            // This might happen if permission is revoked or not declared for older APIs.
        }
    }
}
