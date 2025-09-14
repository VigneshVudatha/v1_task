package com.example.taskreminder.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;

import com.example.taskreminder.model.AppDatabase;
import com.example.taskreminder.model.Task;
import com.example.taskreminder.model.TaskDao;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

public class TaskRepository {

    private TaskDao mTaskDao;
    private LiveData<List<Task>> mAllTasks;
    private ExecutorService mExecutorService;

    public TaskRepository(Application application) {
        AppDatabase db = AppDatabase.getDatabase(application);
        mTaskDao = db.taskDao();
        mAllTasks = mTaskDao.getAllTasks();
        mExecutorService = AppDatabase.databaseWriteExecutor;
    }

    public LiveData<List<Task>> getAllTasks() {
        return mAllTasks;
    }

    public LiveData<Task> getTaskById(int taskId) {
        return mTaskDao.getTaskById(taskId);
    }
    
    public Future<Long> insert(final Task task) {
        return mExecutorService.submit(new Callable<Long>() {
            @Override
            public Long call() throws Exception {
                return mTaskDao.insert(task);
            }
        });
    }

    public void update(final Task task) {
        mExecutorService.execute(() -> {
            mTaskDao.update(task);
        });
    }

    public void delete(final Task task) {
        mExecutorService.execute(() -> {
            mTaskDao.delete(task);
        });
    }

    public void deleteAllTasks() {
        mExecutorService.execute(() -> {
            mTaskDao.deleteAllTasks();
        });
    }

    public Task getTaskByIdSync(int taskId) {
        return mTaskDao.getTaskByIdSync(taskId);
    }

    // This method MUST be called from a background thread.
    // Used by BootCompletedReceiver.
    public List<Task> getAllTasksSync() {
        return mTaskDao.getAllTasksSync();
    }
}
