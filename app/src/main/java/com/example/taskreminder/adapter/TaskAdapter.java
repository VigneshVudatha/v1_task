package com.example.taskreminder.adapter;

import android.content.Context; // Added for getString
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskreminder.R;
import com.example.taskreminder.model.Task;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TaskAdapter extends ListAdapter<Task, TaskAdapter.TaskViewHolder> {

    private OnItemClickListener listener;
    private OnTaskCheckedChangeListener checkedChangeListener;
    private OnItemContextClickListener itemContextClickListener;

    private SimpleDateFormat dateTimeFormatter;
    private SimpleDateFormat timeFormatter;

    public TaskAdapter() {
        super(DIFF_CALLBACK);
        dateTimeFormatter = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        timeFormatter = new SimpleDateFormat("hh:mm a", Locale.getDefault());
    }

    private static final DiffUtil.ItemCallback<Task> DIFF_CALLBACK = new DiffUtil.ItemCallback<Task>() {
        @Override
        public boolean areItemsTheSame(@NonNull Task oldItem, @NonNull Task newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Task oldItem, @NonNull Task newItem) {
            return oldItem.getTitle().equals(newItem.getTitle()) &&
                    (oldItem.getDescription() == null ? newItem.getDescription() == null : oldItem.getDescription().equals(newItem.getDescription())) &&
                    oldItem.getStartDateTimeMillis() == newItem.getStartDateTimeMillis() &&
                    oldItem.getEndDateTimeMillis() == newItem.getEndDateTimeMillis() &&
                    (oldItem.getPriority() == null ? newItem.getPriority() == null : oldItem.getPriority().equals(newItem.getPriority())) &&
                    (oldItem.getCategory() == null ? newItem.getCategory() == null : oldItem.getCategory().equals(newItem.getCategory())) &&
                    oldItem.isCompleted() == newItem.isCompleted();
        }
    };

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_task, parent, false);
        return new TaskViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task currentTask = getItem(position);
        Context context = holder.itemView.getContext(); // Get context for string resources

        holder.textViewTitle.setText(currentTask.getTitle());

        String startDateStr = dateTimeFormatter.format(new Date(currentTask.getStartDateTimeMillis()));
        String startTimeStr = timeFormatter.format(new Date(currentTask.getStartDateTimeMillis()));
        String endTimeStr = timeFormatter.format(new Date(currentTask.getEndDateTimeMillis()));

        String dateTimeDetails = String.format(Locale.getDefault(), "Due: %s Start: %s End: %s",
                startDateStr, startTimeStr, endTimeStr);
        holder.textViewDateTimes.setText(dateTimeDetails);

        // Set text for new priority and category labels and values
        holder.textViewPriorityLabel.setText(context.getString(R.string.priority_label));
        holder.textViewPriorityValue.setText(currentTask.getPriority());
        holder.textViewCategoryLabel.setText(context.getString(R.string.category_label));
        holder.textViewCategoryValue.setText(currentTask.getCategory());

        holder.checkboxCompleted.setOnCheckedChangeListener(null);
        holder.checkboxCompleted.setChecked(currentTask.isCompleted());

        holder.checkboxCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int currentPosition = holder.getAdapterPosition();
            if (checkedChangeListener != null && currentPosition != RecyclerView.NO_POSITION) {
                Task taskToUpdate = getItem(currentPosition);
                taskToUpdate.setCompleted(isChecked);
                checkedChangeListener.onTaskCheckedChanged(taskToUpdate, isChecked);
            }
        });
    }

    public Task getTaskAt(int position) {
        return getItem(position);
    }

    class TaskViewHolder extends RecyclerView.ViewHolder {
        private TextView textViewTitle;
        private TextView textViewDateTimes;
        // Removed old priority and category TextViews
        private TextView textViewPriorityLabel;
        private TextView textViewPriorityValue;
        private TextView textViewCategoryLabel;
        private TextView textViewCategoryValue;
        private CheckBox checkboxCompleted;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewTitle = itemView.findViewById(R.id.textview_task_title);
            textViewDateTimes = itemView.findViewById(R.id.textview_task_datetimes);
            checkboxCompleted = itemView.findViewById(R.id.checkbox_task_completed);

            // Initialize new TextViews
            textViewPriorityLabel = itemView.findViewById(R.id.textview_task_priority_label);
            textViewPriorityValue = itemView.findViewById(R.id.textview_task_priority_value);
            textViewCategoryLabel = itemView.findViewById(R.id.textview_task_category_label);
            textViewCategoryValue = itemView.findViewById(R.id.textview_task_category_value);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onItemClick(getItem(position));
                }
            });

            itemView.setOnLongClickListener(v -> {
                int position = getAdapterPosition();
                if (itemContextClickListener != null && position != RecyclerView.NO_POSITION) {
                    Task task = getItem(position);
                    showPopupMenu(v, task);
                    return true;
                }
                return false;
            });
        }

        private void showPopupMenu(View view, Task task) {
            PopupMenu popup = new PopupMenu(view.getContext(), view);
            popup.inflate(R.menu.task_item_context_menu);
            popup.setOnMenuItemClickListener(item -> {
                int itemId = item.getItemId();
                if (itemId == R.id.action_edit_task) {
                    if (itemContextClickListener != null) {
                        itemContextClickListener.onEditContextClick(task);
                    }
                    return true;
                } else if (itemId == R.id.action_delete_task) {
                    if (itemContextClickListener != null) {
                        itemContextClickListener.onDeleteContextClick(task);
                    }
                    return true;
                }
                return false;
            });
            popup.show();
        }
    }

    public interface OnItemClickListener {
        void onItemClick(Task task);
    }

    public interface OnTaskCheckedChangeListener {
        void onTaskCheckedChanged(Task task, boolean isChecked);
    }

    public interface OnItemContextClickListener {
        void onEditContextClick(Task task);
        void onDeleteContextClick(Task task);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setOnTaskCheckedChangeListener(OnTaskCheckedChangeListener listener) {
        this.checkedChangeListener = listener;
    }

    public void setOnItemContextClickListener(OnItemContextClickListener listener) {
        this.itemContextClickListener = listener;
    }
}
