package com.example.taskreminder.viewmodel;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.taskreminder.model.AppDatabase;
import com.example.taskreminder.model.Task;
import com.example.taskreminder.repository.TaskRepository;
import com.example.taskreminder.util.AlarmScheduler; // Import AlarmScheduler

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

public class TaskViewModel extends AndroidViewModel {

    private static final String TAG = "TaskViewModel";

    private TaskRepository mRepository;
    private LiveData<List<Task>> mAllTasks;
    private ExecutorService mExecutorService;
    private AlarmScheduler mAlarmScheduler; // Declare AlarmScheduler

    private final MutableLiveData<Task> newTaskEvent = new MutableLiveData<>();

    public TaskViewModel(@NonNull Application application) {
        super(application);
        mRepository = new TaskRepository(application);
        mAllTasks = mRepository.getAllTasks();
        mExecutorService = AppDatabase.databaseWriteExecutor;
        mAlarmScheduler = new AlarmScheduler(application); // Initialize AlarmScheduler
    }

    public LiveData<List<Task>> getAllTasks() {
        return mAllTasks;
    }

    public LiveData<Task> getTaskById(int taskId) {
        return mRepository.getTaskById(taskId);
    }

    public LiveData<Task> getNewTaskEvent() {
        return newTaskEvent;
    }

    public void insert(Task task) {
        Future<Long> newIdFuture = mRepository.insert(task);
        mExecutorService.execute(() -> {
            try {
                long newId = newIdFuture.get();
                if (newId != -1) {
                    Task insertedTask = mRepository.getTaskByIdSync((int) newId);
                    if (insertedTask != null) {
                        newTaskEvent.postValue(insertedTask);
                    } else {
                        Log.e(TAG, "Failed to retrieve newly inserted task with id: " + newId);
                        newTaskEvent.postValue(null);
                    }
                } else {
                    Log.e(TAG, "Task insertion failed (returned -1).");
                    newTaskEvent.postValue(null);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error inserting task and retrieving ID", e);
                newTaskEvent.postValue(null);
            }
        });
    }

    public void update(Task task) {
        mRepository.update(task);
        // Alarms are updated/rescheduled by AddTaskActivity or MainActivity directly
    }

    public void delete(Task task) {
        mRepository.delete(task);
        if (task != null) {
            Log.d(TAG, "Task deleted: " + task.getTitle() + ". Cancelling its alarms.");
            mAlarmScheduler.cancelTaskAlarms(task); // Cancel alarms for the deleted task
        }
    }

    public void deleteAllTasks() {
        // This operation needs careful handling of alarms for ALL tasks.
        // For now, we'll delete from DB. Alarm cancellation for all needs to be added.
        // One way: Get all tasks, iterate and cancel alarms, then delete all from DB.
        Log.w(TAG, "deleteAllTasks() called. Alarms for all tasks should be cancelled here. TODO: Implement robust cancellation for all alarms.");
        mRepository.deleteAllTasks();
        // TODO: Implement a method in AlarmScheduler to cancel all alarms known to this app,
        // or iterate through tasks from mAllTasks.getValue() (if not null) BEFORE calling mRepository.deleteAllTasks()
        // and call mAlarmScheduler.cancelTaskAlarms(task) for each.
    }

    public Task getTaskByIdNonLiveData(int taskId) {
        try {
            return mRepository.getTaskByIdSync(taskId);
        } catch (Exception e) {
            Log.e(TAG, "Error getting task by ID synchronously", e);
            return null;
        }
    }
}
