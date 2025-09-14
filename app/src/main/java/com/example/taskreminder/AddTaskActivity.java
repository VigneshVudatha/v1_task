package com.example.taskreminder;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler; // Added for delay
import android.text.TextUtils;
import android.util.Log;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat; // Added for getColor
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.taskreminder.model.Task;
import com.example.taskreminder.util.AlarmScheduler;
import com.example.taskreminder.util.NotificationHelper;
import com.example.taskreminder.viewmodel.TaskViewModel;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AddTaskActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "com.example.taskreminder.EXTRA_TASK_ID";
    public static final int DEFAULT_TASK_ID = -1;
    private int mTaskId = DEFAULT_TASK_ID;

    private EditText mEditTextTitle;
    private EditText mEditTextDescription;
    private Button mButtonStartDate, mButtonStartTime, mButtonEndTime, mButtonSaveTask;
    private TextView mTextViewSelectedStartDate, mTextViewSelectedStartTime, mTextViewSelectedEndTime;
    private Spinner mSpinnerPriority, mSpinnerCategory;

    private TaskViewModel mTaskViewModel;
    private NotificationHelper mNotificationHelper;
    private AlarmScheduler mAlarmScheduler;

    private Calendar mStartCalendar, mEndCalendar;
    private SimpleDateFormat mDateFormatter, mTimeFormatter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_task);

        mStartCalendar = Calendar.getInstance();
        mEndCalendar = Calendar.getInstance();
        mDateFormatter = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        mTimeFormatter = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        initViews();
        setupSpinners();

        mAlarmScheduler = new AlarmScheduler(this);
        mNotificationHelper = new NotificationHelper(this);
        mTaskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);

        mTaskViewModel.getNewTaskEvent().observe(this, new Observer<Task>() {
            @Override
            public void onChanged(Task insertedTask) {
                if (insertedTask != null) {
                    Log.d("AddTaskActivity", "New task event received with ID: " + insertedTask.getId() + ". Scheduling alarms.");
                    mAlarmScheduler.scheduleTaskAlarms(insertedTask);
                } else {
                    Log.e("AddTaskActivity", "New task event received but task is null.");
                }
            }
        });

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        Intent intent = getIntent();
        if (intent != null && intent.hasExtra(EXTRA_TASK_ID)) {
            mTaskId = intent.getIntExtra(EXTRA_TASK_ID, DEFAULT_TASK_ID);
            if (mTaskId != DEFAULT_TASK_ID) {
                if (actionBar != null) actionBar.setTitle(getString(R.string.action_edit) + " Task");
                mTaskViewModel.getTaskById(mTaskId).observe(this, task -> {
                    if (task != null) {
                        populateUIForEdit(task);
                    }
                });
            } else {
                if (actionBar != null) actionBar.setTitle(getString(R.string.add_task));
                updateDateTimeDisplaysWithCurrentDefaults();
            }
        } else {
            if (actionBar != null) actionBar.setTitle(getString(R.string.add_task));
            updateDateTimeDisplaysWithCurrentDefaults();
        }

        setupDateTimePickers();
        setupSaveButton();
    }

    private void initViews() {
        mEditTextTitle = findViewById(R.id.edittext_task_title);
        mEditTextDescription = findViewById(R.id.edittext_task_description);
        mButtonStartDate = findViewById(R.id.button_start_date);
        mButtonStartTime = findViewById(R.id.button_start_time);
        mButtonEndTime = findViewById(R.id.button_end_time);
        mButtonSaveTask = findViewById(R.id.button_save_task);
        mTextViewSelectedStartDate = findViewById(R.id.textview_selected_start_date);
        mTextViewSelectedStartTime = findViewById(R.id.textview_selected_start_time);
        mTextViewSelectedEndTime = findViewById(R.id.textview_selected_end_time);
        mSpinnerPriority = findViewById(R.id.spinner_priority);
        mSpinnerCategory = findViewById(R.id.spinner_category);
    }

    private void updateDateTimeDisplaysWithCurrentDefaults() {
        updateStartDateDisplay();
        updateStartTimeDisplay();
        mEndCalendar.setTimeInMillis(mStartCalendar.getTimeInMillis());
        mEndCalendar.add(Calendar.HOUR_OF_DAY, 1);
        updateEndTimeDisplay();
    }

    private void setupSpinners() {
        ArrayAdapter<CharSequence> priorityAdapter = ArrayAdapter.createFromResource(this,
                R.array.priority_array, android.R.layout.simple_spinner_item);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mSpinnerPriority.setAdapter(priorityAdapter);

        ArrayAdapter<CharSequence> categoryAdapter = ArrayAdapter.createFromResource(this,
                R.array.category_array, android.R.layout.simple_spinner_item);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mSpinnerCategory.setAdapter(categoryAdapter);
    }

    private void populateUIForEdit(Task task) {
        mEditTextTitle.setText(task.getTitle());
        mEditTextDescription.setText(task.getDescription());
        mStartCalendar.setTimeInMillis(task.getStartDateTimeMillis());
        mEndCalendar.setTimeInMillis(task.getEndDateTimeMillis());
        updateStartDateDisplay();
        updateStartTimeDisplay();
        updateEndTimeDisplay();
        setSpinnerSelection(mSpinnerPriority, task.getPriority());
        setSpinnerSelection(mSpinnerCategory, task.getCategory());
    }

    private void setSpinnerSelection(Spinner spinner, String value) {
        ArrayAdapter adapter = (ArrayAdapter) spinner.getAdapter();
        for (int position = 0; position < adapter.getCount(); position++) {
            if (adapter.getItem(position).equals(value)) {
                spinner.setSelection(position);
                return;
            }
        }
    }

    private void setupDateTimePickers() {
        mButtonStartDate.setOnClickListener(v -> showDatePickerDialog(mStartCalendar, mTextViewSelectedStartDate));
        mButtonStartTime.setOnClickListener(v -> showTimePickerDialog(mStartCalendar, mTextViewSelectedStartTime));
        mButtonEndTime.setOnClickListener(v -> showTimePickerDialog(mEndCalendar, mTextViewSelectedEndTime));
    }

    private void showDatePickerDialog(Calendar calendarToSet, TextView dateDisplayTextView) {
        DatePickerDialog.OnDateSetListener dateSetListener = (view, year, month, dayOfMonth) -> {
            calendarToSet.set(Calendar.YEAR, year);
            calendarToSet.set(Calendar.MONTH, month);
            calendarToSet.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            dateDisplayTextView.setText(mDateFormatter.format(calendarToSet.getTime()));

            mEndCalendar.set(Calendar.YEAR, year);
            mEndCalendar.set(Calendar.MONTH, month);
            mEndCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
        };

        DatePickerDialog datePickerDialog = new DatePickerDialog(AddTaskActivity.this,
                dateSetListener,
                calendarToSet.get(Calendar.YEAR),
                calendarToSet.get(Calendar.MONTH),
                calendarToSet.get(Calendar.DAY_OF_MONTH));
        
        datePickerDialog.show();

        // Programmatically set button colors
        // Adding a slight delay to ensure buttons are available
        new Handler().postDelayed(() -> {
            Button positiveButton = datePickerDialog.getButton(DialogInterface.BUTTON_POSITIVE);
            if (positiveButton != null) {
                positiveButton.setTextColor(ContextCompat.getColor(AddTaskActivity.this, R.color.dialog_button_text_snow));
            }
            Button negativeButton = datePickerDialog.getButton(DialogInterface.BUTTON_NEGATIVE);
            if (negativeButton != null) {
                negativeButton.setTextColor(ContextCompat.getColor(AddTaskActivity.this, R.color.dialog_button_text_snow));
            }
        }, 100); // 100ms delay
    }

    private void showTimePickerDialog(Calendar calendarToSet, TextView timeDisplayTextView) {
        TimePickerDialog.OnTimeSetListener timeSetListener = (view, hourOfDay, minute) -> {
            calendarToSet.set(Calendar.HOUR_OF_DAY, hourOfDay);
            calendarToSet.set(Calendar.MINUTE, minute);
            calendarToSet.set(Calendar.SECOND, 0);
            calendarToSet.set(Calendar.MILLISECOND, 0);
            timeDisplayTextView.setText(mTimeFormatter.format(calendarToSet.getTime()));
        };

        TimePickerDialog timePickerDialog = new TimePickerDialog(AddTaskActivity.this,
                timeSetListener,
                calendarToSet.get(Calendar.HOUR_OF_DAY),
                calendarToSet.get(Calendar.MINUTE),
                false);

        timePickerDialog.show();

        // Programmatically set button colors
        // Adding a slight delay to ensure buttons are available
        new Handler().postDelayed(() -> {
            Button positiveButton = timePickerDialog.getButton(DialogInterface.BUTTON_POSITIVE);
            if (positiveButton != null) {
                positiveButton.setTextColor(ContextCompat.getColor(AddTaskActivity.this, R.color.dialog_button_text_snow));
            }
            Button negativeButton = timePickerDialog.getButton(DialogInterface.BUTTON_NEGATIVE);
            if (negativeButton != null) {
                negativeButton.setTextColor(ContextCompat.getColor(AddTaskActivity.this, R.color.dialog_button_text_snow));
            }
        }, 100); // 100ms delay
    }

    private void updateStartDateDisplay() { mTextViewSelectedStartDate.setText(mDateFormatter.format(mStartCalendar.getTime())); }
    private void updateStartTimeDisplay() { mTextViewSelectedStartTime.setText(mTimeFormatter.format(mStartCalendar.getTime())); }
    private void updateEndTimeDisplay() { mTextViewSelectedEndTime.setText(mTimeFormatter.format(mEndCalendar.getTime())); }

    private void setupSaveButton() {
        mButtonSaveTask.setOnClickListener(v -> saveTask());
    }

    private void saveTask() {
        String title = mEditTextTitle.getText().toString().trim();
        String description = mEditTextDescription.getText().toString().trim();
        String priority = mSpinnerPriority.getSelectedItem().toString();
        String category = mSpinnerCategory.getSelectedItem().toString();

        if (TextUtils.isEmpty(title)) {
            mEditTextTitle.setError("Title is required");
            mEditTextTitle.requestFocus();
            Toast.makeText(this, getString(R.string.fill_all_fields_error) + " (Title)", Toast.LENGTH_SHORT).show();
            return;
        }

        if (mEndCalendar.getTimeInMillis() <= mStartCalendar.getTimeInMillis()) {
            Toast.makeText(this, getString(R.string.invalid_dates_error), Toast.LENGTH_LONG).show();
            return;
        }

        Task taskToSave = new Task(title, description,
                mStartCalendar.getTimeInMillis(),
                mEndCalendar.getTimeInMillis(),
                priority, category);

        if (mTaskId == DEFAULT_TASK_ID) { 
            mTaskViewModel.insert(taskToSave);
            Toast.makeText(this, getString(R.string.task_saved_successfully), Toast.LENGTH_SHORT).show();
            mNotificationHelper.showTaskAddedNotification(title);
        } else { 
            taskToSave.setId(mTaskId);
            Task currentTaskState = mTaskViewModel.getTaskByIdNonLiveData(mTaskId);
            if (currentTaskState != null) {
                taskToSave.setCompleted(currentTaskState.isCompleted());
            } else {
                Log.w("AddTaskActivity", "Could not fetch current state for task ID: " + mTaskId + " before update.");
            }
            mTaskViewModel.update(taskToSave);
            Toast.makeText(this, getString(R.string.task_updated_successfully), Toast.LENGTH_SHORT).show();
            mAlarmScheduler.scheduleTaskAlarms(taskToSave);
        }

        setResult(RESULT_OK);
        finish();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}