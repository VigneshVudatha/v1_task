package com.example.taskreminder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface; // Added
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskreminder.adapter.TaskAdapter;
import com.example.taskreminder.model.Task;
import com.example.taskreminder.util.AlarmScheduler;
import com.example.taskreminder.viewmodel.TaskViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity implements TaskAdapter.OnItemContextClickListener {

    private static final String TAG = "MainActivity";
    private static final String PREFS_NAME = "TaskReminderPrefs";
    private static final String PREF_INTRO_SHOWN = "introShown";

    private TaskViewModel mTaskViewModel;
    private TaskAdapter mAdapter;
    private FloatingActionButton mFabAddTask;
    private AlarmScheduler mAlarmScheduler;
    private TextView mTextViewGreeting;
    private Animation mSlideInAnim;
    private Animation mFadeOutAnim;

    public static final int ADD_TASK_REQUEST_CODE = 1;
    public static final int EDIT_TASK_REQUEST_CODE = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean introShown = prefs.getBoolean(PREF_INTRO_SHOWN, false);

        if (!introShown) {
            Intent intent = new Intent(this, IntroActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_activity_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mTextViewGreeting = findViewById(R.id.textview_greeting);
        setupGreetingText();

        mSlideInAnim = AnimationUtils.loadAnimation(this, R.anim.slide_in_from_bottom);
        mFadeOutAnim = AnimationUtils.loadAnimation(this, R.anim.fade_out);

        mFadeOutAnim.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {}

            @Override
            public void onAnimationEnd(Animation animation) {
                mTextViewGreeting.setVisibility(View.GONE);
            }

            @Override
            public void onAnimationRepeat(Animation animation) {}
        });

        RecyclerView recyclerView = findViewById(R.id.recyclerview_tasks);
        mAdapter = new TaskAdapter();
        recyclerView.setAdapter(mAdapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        mAdapter.setOnItemClickListener(task -> {
            Intent intent = new Intent(MainActivity.this, AddTaskActivity.class);
            intent.putExtra(AddTaskActivity.EXTRA_TASK_ID, task.getId());
            startActivityForResult(intent, EDIT_TASK_REQUEST_CODE);
        });

        mAdapter.setOnTaskCheckedChangeListener((task, isChecked) -> {
            mTaskViewModel.update(task);
            String status = isChecked ? "completed" : "incomplete";
            Toast.makeText(MainActivity.this, "Task '" + task.getTitle() + "' marked as " + status, Toast.LENGTH_SHORT).show();

            if (isChecked) {
                Log.d(TAG, "Task '" + task.getTitle() + "' completed. Cancelling alarms.");
                mAlarmScheduler.cancelTaskAlarms(task);
            } else {
                Log.d(TAG, "Task '" + task.getTitle() + "' marked incomplete. Rescheduling alarms.");
                mAlarmScheduler.scheduleTaskAlarms(task);
            }
        });

        mAdapter.setOnItemContextClickListener(this);
        mAlarmScheduler = new AlarmScheduler(this);

        mFabAddTask = findViewById(R.id.fab_add_task);
        mFabAddTask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mTextViewGreeting.getVisibility() == View.VISIBLE) {
                    mTextViewGreeting.startAnimation(mFadeOutAnim);
                }
                Intent intent = new Intent(MainActivity.this, AddTaskActivity.class);
                startActivityForResult(intent, ADD_TASK_REQUEST_CODE);
            }
        });

        mTaskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        mTaskViewModel.getAllTasks().observe(this, tasks -> {
            mAdapter.submitList(tasks);
            updateGreetingVisibility(tasks);
        });

        ItemTouchHelper.SimpleCallback itemTouchHelperCallback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Task taskToDelete = mAdapter.getTaskAt(position);
                    if (taskToDelete != null) {
                        mTaskViewModel.delete(taskToDelete);
                        Toast.makeText(MainActivity.this, "Task '" + taskToDelete.getTitle() + "' deleted", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MainActivity.this, "Error deleting task", Toast.LENGTH_SHORT).show();
                }
            }
        };
        new ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(recyclerView);
    }

    private void setupGreetingText() {
        String fullGreeting = "Welcome!\nReady to organize your day? Add your first task!";
        mTextViewGreeting.setText(fullGreeting);
        mTextViewGreeting.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        applyGreetingShader(); // Initial attempt
    }

    private void applyGreetingShader() {
        if (mTextViewGreeting == null || mTextViewGreeting.getVisibility() != View.VISIBLE) {
            Log.d(TAG, "applyGreetingShader: TextView is null or not visible when initially called.");
            // Don't try to apply if not visible yet, updateGreetingVisibility will call it.
            return;
        }

        mTextViewGreeting.post(() -> {
            if (mTextViewGreeting == null) {
                Log.e(TAG, "applyGreetingShader: mTextViewGreeting is null in post().");
                return;
            }

            int viewWidth = mTextViewGreeting.getMeasuredWidth();
            if (viewWidth <= 0) {
                Log.e(TAG, "applyGreetingShader: mTextViewGreeting width is " + viewWidth + " in post(). Cannot create gradient.");
                return;
            }
            Log.d(TAG, "applyGreetingShader: mTextViewGreeting width is " + viewWidth + ". Applying shader.");

            int[] colors = new int[]{
                    ContextCompat.getColor(MainActivity.this, R.color.greeting_gradient_c1),
                    ContextCompat.getColor(MainActivity.this, R.color.greeting_gradient_c2),
                    ContextCompat.getColor(MainActivity.this, R.color.greeting_gradient_c3),
                    ContextCompat.getColor(MainActivity.this, R.color.greeting_gradient_c4),
                    ContextCompat.getColor(MainActivity.this, R.color.greeting_gradient_c5)
            };
            float[] positions = new float[]{0f, 0.25f, 0.5f, 0.75f, 1f};

            Shader textShader = new LinearGradient(
                    0f,          // x0 - start X: left edge
                    0f,          // y0 - start Y
                    viewWidth,   // x1 - end X: right edge
                    0f,          // y1 - end Y (same as y0 for a purely horizontal gradient)
                    colors,
                    positions,
                    Shader.TileMode.CLAMP
            );

            mTextViewGreeting.getPaint().setShader(textShader);
            mTextViewGreeting.invalidate();
            Log.d(TAG, "applyGreetingShader: Shader applied successfully in post().");
        });
    }

    private void updateGreetingVisibility(List<Task> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            if (mTextViewGreeting.getVisibility() != View.VISIBLE) {
                mTextViewGreeting.setVisibility(View.VISIBLE);
                mTextViewGreeting.startAnimation(mSlideInAnim);
                applyGreetingShader(); // Crucial call after view is made visible
            }
        } else {
            if (mTextViewGreeting.getVisibility() == View.VISIBLE) {
                mTextViewGreeting.setVisibility(View.GONE); // Or start fade out animation
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            // ... (existing logic)
        }
    }

    @Override
    public void onEditContextClick(Task task) {
        if (task != null) {
            Intent intent = new Intent(MainActivity.this, AddTaskActivity.class);
            intent.putExtra(AddTaskActivity.EXTRA_TASK_ID, task.getId());
            startActivityForResult(intent, EDIT_TASK_REQUEST_CODE);
            Log.d(TAG, "Editing task: " + task.getTitle());
        }
    }

    @Override
    public void onDeleteContextClick(Task task) {
        if (task != null) {
            mTaskViewModel.delete(task);
            Toast.makeText(this, "Task '" + task.getTitle() + "' deleted via menu", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Deleting task via menu: " + task.getTitle());
        }
    }
}