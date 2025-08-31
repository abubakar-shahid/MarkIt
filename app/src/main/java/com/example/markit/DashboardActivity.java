package com.example.markit;

import android.Manifest;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.util.Pair;

import com.example.markit.database.AttendanceRecord;
import com.example.markit.database.DatabaseHelper;
import com.example.markit.database.UserProfile;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class DashboardActivity extends AppCompatActivity {
    private static final String TAG = "DashboardActivity";
    private static final int STORAGE_PERMISSION_CODE = 1001;
    private DatabaseHelper dbHelper;
    private Calendar startDate;
    private Calendar endDate;
    private String currentTimePeriod = "All Records";
    private TextView welcomeText;
    private TextView tvHoursRequired;
    private TextView tvHoursCompleted;
    private TextView tvHoursBalance;
    private TextView tvAverageHours;
    private TextView tvTotalAbsents;
    private TextView tvTotalPresents;
    private TextView tvTotalHolidays;
    private Button btnCheckIn;
    private Button btnAddHoliday;
    private Button btnDownloadReport;
    private TableLayout tableAttendance;
    private TextView spinnerTimePeriod;
    private Long currentAttendanceId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_dashboard);

            // Initialize database helper
            dbHelper = new DatabaseHelper(this);

            // Initialize views and UI elements
            Toolbar toolbar = findViewById(R.id.toolbar);
            setSupportActionBar(toolbar);

            // Set default values for date range
            Calendar now = Calendar.getInstance();
            startDate = Calendar.getInstance();
            endDate = Calendar.getInstance();
            setThisWeekDateRange();

            // Initialize UI components
            initializeViews();
            setupButtons();
            setupTimePeriodSelector();

            // Check if user exists and refresh dashboard
            if (!dbHelper.isUserExists()) {
                Log.d(TAG, "No user profile found, showing setup dialog");
                showProfileSetupDialog();
            } else {
                Log.d(TAG, "User profile found, refreshing dashboard");
                dbHelper.markAbsencesAndHolidays();
                refreshDashboard();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error initializing dashboard", e);
            Toast.makeText(this, "Error initializing dashboard: " + e.getMessage(), 
                Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void initializeViews() {
        welcomeText = findViewById(R.id.welcomeText);
        tvHoursRequired = findViewById(R.id.tvHoursRequired);
        tvHoursCompleted = findViewById(R.id.tvHoursCompleted);
        tvHoursBalance = findViewById(R.id.tvHoursBalance);
        tvAverageHours = findViewById(R.id.tvAverageHours);
        tvTotalAbsents = findViewById(R.id.tvTotalAbsents);
        tvTotalPresents = findViewById(R.id.tvTotalPresents);
        tvTotalHolidays = findViewById(R.id.tvTotalHolidays);
        btnCheckIn = findViewById(R.id.btnCheckIn);
        btnAddHoliday = findViewById(R.id.btnAddHoliday);
        btnDownloadReport = findViewById(R.id.btnDownloadReport);
        tableAttendance = findViewById(R.id.tableAttendance);
        spinnerTimePeriod = findViewById(R.id.spinnerTimePeriod);
    }

    private void setupButtons() {
        btnCheckIn.setOnClickListener(v -> handleAttendanceButtonClick());
        btnAddHoliday.setOnClickListener(v -> showAddHolidayDialog());
        btnDownloadReport.setOnClickListener(v -> showDownloadReportDialog());
        updateAttendanceButtonState();
    }

    private void setupTimePeriodSelector() {
        spinnerTimePeriod.setOnClickListener(v -> {
            String[] items = {"This Week", "Custom Range"};
            new MaterialAlertDialogBuilder(this)
                .setTitle("Select Time Period")
                .setItems(items, (dialog, which) -> {
                    String selected = items[which];
                    spinnerTimePeriod.setText(selected);
                    
                    if (selected.equals("Custom Range")) {
                        showDateRangePicker();
                    } else {
                        currentTimePeriod = selected;
                        if (selected.equals("This Week")) {
                            setThisWeekDateRange();
                        } else {
                            startDate = null;
                            endDate = null;
                        }
                        updateStats();
                        updateAttendanceTable();
                    }
                })
                .show();
        });
    }

    private void setThisWeekDateRange() {
        startDate = Calendar.getInstance();
        endDate = Calendar.getInstance();
        
        // Set to start of day
        startDate.set(Calendar.HOUR_OF_DAY, 0);
        startDate.set(Calendar.MINUTE, 0);
        startDate.set(Calendar.SECOND, 0);
        startDate.set(Calendar.MILLISECOND, 0);
        
        // Set to end of day
        endDate.set(Calendar.HOUR_OF_DAY, 23);
        endDate.set(Calendar.MINUTE, 59);
        endDate.set(Calendar.SECOND, 59);
        endDate.set(Calendar.MILLISECOND, 999);
        
        // Get to start of week (Sunday)
        while (startDate.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
            startDate.add(Calendar.DATE, -1);
        }
        
        // Set end date to Saturday
        endDate.setTime(startDate.getTime());
        endDate.add(Calendar.DATE, 6);
        
        // Keep end time at end of day
        endDate.set(Calendar.HOUR_OF_DAY, 23);
        endDate.set(Calendar.MINUTE, 59);
        endDate.set(Calendar.SECOND, 59);
        endDate.set(Calendar.MILLISECOND, 999);
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        Log.d(TAG, String.format("This Week: %s to %s", 
            sdf.format(startDate.getTime()), sdf.format(endDate.getTime())));
    }

    private void handleFilterSelection(String selectedFilter) {
        currentTimePeriod = selectedFilter;
        
        switch (selectedFilter) {
            case "This Week":
                startDate = Calendar.getInstance();
                startDate.set(Calendar.DAY_OF_WEEK, startDate.getFirstDayOfWeek());
                startDate.set(Calendar.HOUR_OF_DAY, 0);
                startDate.set(Calendar.MINUTE, 0);
                startDate.set(Calendar.SECOND, 0);
                
                endDate = Calendar.getInstance();
                endDate.setTime(startDate.getTime());
                endDate.add(Calendar.DAY_OF_WEEK, 6);
                endDate.set(Calendar.HOUR_OF_DAY, 23);
                endDate.set(Calendar.MINUTE, 59);
                endDate.set(Calendar.SECOND, 59);
                break;
            case "Custom Range":
                // Always show date picker for custom range
                showDateRangePicker();
                return; // Don't update stats yet, will be updated after date selection
        }
        
        updateStats();
        updateAttendanceTable();
    }

    private void showDateRangePicker() {
        MaterialDatePicker.Builder<Pair<Long, Long>> builder = MaterialDatePicker.Builder.dateRangePicker();
        builder.setTitleText("Select Date Range");
        
        MaterialDatePicker<Pair<Long, Long>> picker = builder.build();
        
        picker.addOnPositiveButtonClickListener(selection -> {
            startDate = Calendar.getInstance();
            startDate.setTimeInMillis(selection.first);
            startDate.set(Calendar.HOUR_OF_DAY, 0);
            startDate.set(Calendar.MINUTE, 0);
            startDate.set(Calendar.SECOND, 0);
            
            endDate = Calendar.getInstance();
            endDate.setTimeInMillis(selection.second);
            endDate.set(Calendar.HOUR_OF_DAY, 23);
            endDate.set(Calendar.MINUTE, 59);
            endDate.set(Calendar.SECOND, 59);
            
            currentTimePeriod = "Custom Range";
            updateStats();
            updateAttendanceTable();
        });
        
        picker.show(getSupportFragmentManager(), picker.toString());
    }

    private void handleAttendanceButtonClick() {
        String buttonState = btnCheckIn.getText().toString();
        
        switch (buttonState) {
            case "Check In":
                currentAttendanceId = dbHelper.checkIn();
                if (currentAttendanceId != -1) {
                    Toast.makeText(this, "Checked in successfully!", Toast.LENGTH_SHORT).show();
                    btnCheckIn.setText("Check Out");
                    refreshDashboard();
                }
                break;
                
            case "Check Out":
                if (currentAttendanceId != null) {
                    dbHelper.checkOut(currentAttendanceId);
                    currentAttendanceId = null;
                    Toast.makeText(this, "Checked out successfully!", Toast.LENGTH_SHORT).show();
                    btnCheckIn.setText("Marked");
                    btnCheckIn.setEnabled(false);
                    refreshDashboard();
                }
                break;
        }
    }

    private void updateAttendanceButtonState() {
        String currentDate = formatDate(Calendar.getInstance().getTime());
        String lastMarkedDate = dbHelper.getLastMarkedDate();
        
        // First check if today is a holiday
        if (dbHelper.isHoliday(currentDate)) {
            btnCheckIn.setText("Holiday");
            btnCheckIn.setEnabled(false);
            currentAttendanceId = null;
            return;
        }
        
        if (!currentDate.equals(lastMarkedDate)) {
            // New day, allow check in
            btnCheckIn.setText("Check In");
            btnCheckIn.setEnabled(true);
            currentAttendanceId = null;
        } else {
            // Same day as last marked
            AttendanceRecord todayRecord = dbHelper.getTodayAttendanceRecord();
            if (todayRecord == null) {
                // No record for today (maybe deleted)
                btnCheckIn.setText("Check In");
                btnCheckIn.setEnabled(true);
                currentAttendanceId = null;
            } else if (todayRecord.getCheckOut() == null) {
                // Checked in but not checked out
                btnCheckIn.setText("Check Out");
                btnCheckIn.setEnabled(true);
                currentAttendanceId = todayRecord.getId();
            } else {
                // Fully marked
                btnCheckIn.setText("Marked");
                btnCheckIn.setEnabled(false);
                currentAttendanceId = null;
            }
        }
    }

    private String formatTimeHHMM(long minutes) {
        long hours = minutes / 60;
        long mins = minutes % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", hours, mins);
    }

    private void refreshDashboard() {
        UserProfile profile = dbHelper.getUserProfile();
        if (profile != null) {
            welcomeText.setText("Welcome, " + profile.getFullName());
            updateStats();
            updateAttendanceTable();
        }
    }

    private void updateStats() {
        if (startDate == null || endDate == null) {
            return;
        }

        // Get user profile
        UserProfile profile = dbHelper.getUserProfile();
        if (profile == null) return;

        // Calculate required hours based on filter type
        long requiredMinutes;
        if (currentTimePeriod.equals("Custom Range")) {
            // For custom range, calculate based on working days
            int workingDays = dbHelper.getWorkingDaysCount(startDate, endDate);
            double weeklyHours = profile.getWeeklyHours();
            double requiredHours = (workingDays / (double)profile.getWorkingDaysPerWeek()) * weeklyHours;
            requiredMinutes = (long)(requiredHours * 60);
            tvHoursRequired.setText(String.format(Locale.getDefault(), "%d:%02d", 
                (int)requiredHours, (int)((requiredHours % 1) * 60)));
        } else {
            int workingDays = dbHelper.getWorkingDaysCount(startDate, endDate);
            double weeklyHours = profile.getWeeklyHours();
            // Calculate required hours based on proportion of working days in this period
            double dailyHours = weeklyHours / profile.getWorkingDaysPerWeek();
            double requiredHours = workingDays * dailyHours;
            requiredMinutes = (long)(requiredHours * 60);
            
            Log.d(TAG, String.format("Weekly Hours: %.2f, Working Days: %d, Daily Hours: %.2f, Required Hours: %.2f",
                weeklyHours, workingDays, dailyHours, requiredHours));
            
            tvHoursRequired.setText(String.format(Locale.getDefault(), "%d:%02d", 
                (int)requiredHours, (int)((requiredHours % 1) * 60)));
        }

        // Get attendance records for the period
        List<AttendanceRecord> records = dbHelper.getCustomRangeAttendanceRecords(startDate, endDate);
        
        // Calculate total completed hours
        long totalMinutes = 0;
        int presentDays = 0;
        int absentDays = 0;
        
        for (AttendanceRecord record : records) {
            if (AttendanceRecord.STATUS_PRESENT.equals(record.getStatus())) {
                totalMinutes += record.getTotalTime();
                presentDays++;
            } else if (AttendanceRecord.STATUS_ABSENT.equals(record.getStatus())) {
                absentDays++;
            }
        }

        // Get total holidays in the period
        int holidayCount = dbHelper.getHolidayCount(startDate, endDate);
        tvTotalHolidays.setText(String.valueOf(holidayCount));
        
        // Update hours completed
        String completedTime = String.format(Locale.getDefault(), "%d:%02d", 
            totalMinutes / 60, totalMinutes % 60);
        tvHoursCompleted.setText(completedTime);
        
        // Calculate and update hours balance
        long balanceMinutes = totalMinutes - requiredMinutes;
        String balanceTime = String.format(Locale.getDefault(), "%d:%02d", 
            Math.abs(balanceMinutes) / 60, Math.abs(balanceMinutes) % 60);
        tvHoursBalance.setText(balanceTime + (balanceMinutes >= 0 ? " (Surplus)" : " (Deficit)"));
        tvHoursBalance.setTextColor(balanceMinutes >= 0 ? 
            getResources().getColor(android.R.color.holo_green_dark) : 
            getResources().getColor(android.R.color.holo_red_dark));
        
        // Calculate and update average hours
        float avgHours = presentDays > 0 ? (float) totalMinutes / (60 * presentDays) : 0;
        tvAverageHours.setText(String.format(Locale.getDefault(), "%.1f", avgHours));
        
        // Update present/absent counts
        tvTotalPresents.setText(String.valueOf(presentDays));
        tvTotalAbsents.setText(String.valueOf(absentDays));
    }

    private void updateAttendanceTable() {
        tableAttendance.removeAllViews();
        addTableHeader();
        
        List<AttendanceRecord> records;
        switch (currentTimePeriod) {
            case "Custom Range":
                records = dbHelper.getCustomRangeAttendanceRecords(startDate, endDate);
                break;
            default:
                records = dbHelper.getThisWeekAttendanceRecords(startDate, endDate);
        }
        
        List<AttendanceRecord> allRecords = new ArrayList<>();
        
        // Add holidays within the date range
        if (startDate != null && endDate != null) {
            Calendar temp = Calendar.getInstance();
            temp.setTime(startDate.getTime());
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

            while (!temp.after(endDate)) {
                String dateStr = dateFormat.format(temp.getTime());
                if (dbHelper.isHoliday(dateStr)) {
                    AttendanceRecord holidayRecord = new AttendanceRecord();
                    holidayRecord.setDate(dateStr);
                    holidayRecord.setDay(getDayOfWeek(dateStr));
                    holidayRecord.setStatus(AttendanceRecord.STATUS_HOLIDAY);
                    allRecords.add(holidayRecord);
                }
                temp.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
        
        // Add attendance records
        allRecords.addAll(records);
        
        // Sort records by date in descending order (newest first)
        Collections.sort(allRecords, (a, b) -> b.getDate().compareTo(a.getDate()));
        
        // Add rows to table
        for (int i = 0; i < allRecords.size(); i++) {
            addTableRow(allRecords.get(i), i);
        }
    }

    private String getDayOfWeek(String date) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date d = sdf.parse(date);
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            return new SimpleDateFormat("EEEE", Locale.getDefault()).format(d);
        } catch (Exception e) {
            return "";
        }
    }

    private void addTableRow(AttendanceRecord record, int position) {
        TableRow row = new TableRow(this);
        
        // Set alternating row background
        if (position % 2 == 0) {
            row.setBackgroundColor(getResources().getColor(R.color.table_row_bg));
        }

        addCell(row, record.getDate());
        addCell(row, record.getDay());
        
        // Add status cell with appropriate color
        TextView statusCell = new TextView(this);
        statusCell.setText(record.getStatus());
        statusCell.setPadding(12, 12, 12, 12);
        statusCell.setGravity(Gravity.CENTER);
        
        // Set status color
        int statusColor;
        switch (record.getStatus()) {
            case AttendanceRecord.STATUS_PRESENT:
                statusColor = Color.GREEN;
                break;
            case AttendanceRecord.STATUS_ABSENT:
                statusColor = Color.RED;
                break;
            case AttendanceRecord.STATUS_HOLIDAY:
                statusColor = getResources().getColor(R.color.holiday_color);
                break;
            default:
                statusColor = getResources().getColor(R.color.text_color);
        }
        statusCell.setTextColor(statusColor);
        row.addView(statusCell);

        // Show check-in/out times based on status
        if (AttendanceRecord.STATUS_PRESENT.equals(record.getStatus())) {
            addCell(row, record.getCheckIn());
            addCell(row, record.getCheckOut() != null ? record.getCheckOut() : "-");
            addCell(row, record.getFormattedTotalTime());
        } else {
            addCell(row, "-");
            addCell(row, "-");
            addCell(row, "-");
        }

        // Add action buttons based on record type
        if (AttendanceRecord.STATUS_HOLIDAY.equals(record.getStatus())) {
            // Add delete button for holidays
            ImageButton deleteButton = new ImageButton(this);
            deleteButton.setImageResource(android.R.drawable.ic_menu_delete);
            deleteButton.setBackgroundColor(Color.TRANSPARENT);
            deleteButton.setColorFilter(Color.RED, android.graphics.PorterDuff.Mode.SRC_IN);
            deleteButton.setPadding(4, 4, 4, 4);
            deleteButton.setOnClickListener(v -> showDeleteHolidayConfirmation(record.getDate()));
            
            // Add empty cell for consistency (where edit button would be)
            addCell(row, "");
            row.addView(deleteButton);
        } else if (!AttendanceRecord.STATUS_HOLIDAY.equals(record.getStatus())) {
            // Add edit/delete buttons for regular records
            ImageButton editButton = new ImageButton(this);
            editButton.setImageResource(R.drawable.ic_edit_green);
            editButton.setBackgroundColor(Color.TRANSPARENT);
            editButton.setColorFilter(Color.GREEN, android.graphics.PorterDuff.Mode.SRC_IN);
            editButton.setPadding(4, 4, 4, 4);
            editButton.setOnClickListener(v -> showEditDialog(record));
            row.addView(editButton);

            ImageButton deleteButton = new ImageButton(this);
            deleteButton.setImageResource(android.R.drawable.ic_menu_delete);
            deleteButton.setBackgroundColor(Color.TRANSPARENT);
            deleteButton.setColorFilter(Color.RED, android.graphics.PorterDuff.Mode.SRC_IN);
            deleteButton.setPadding(4, 4, 4, 4);
            deleteButton.setOnClickListener(v -> showDeleteConfirmation(record));
            row.addView(deleteButton);
        }

        tableAttendance.addView(row);
    }

    private void addTableHeader() {
        TableRow row = new TableRow(this);
        row.setBackgroundColor(getResources().getColor(R.color.primary));

        addHeaderCell(row, "Date");
        addHeaderCell(row, "Day");
        addHeaderCell(row, "Status");
        addHeaderCell(row, "Check In");
        addHeaderCell(row, "Check Out");
        addHeaderCell(row, "Hours");

        tableAttendance.addView(row);
    }

    private void addCell(TableRow row, String text) {
        TextView textView = new TextView(this);
        textView.setText(text != null ? text : "-");
        textView.setTextColor(getResources().getColor(R.color.text_color));
        textView.setPadding(12, 12, 12, 12);
        textView.setGravity(Gravity.CENTER);
        row.addView(textView);
    }

    private void addHeaderCell(TableRow row, String text) {
        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setTextColor(getResources().getColor(R.color.white));
        textView.setPadding(12, 12, 12, 12);
        textView.setGravity(Gravity.CENTER);
        textView.setTypeface(null, Typeface.BOLD);
        row.addView(textView);
    }

    private void showEditDialog(AttendanceRecord record) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_edit_attendance);

        TextInputEditText etCheckIn = dialog.findViewById(R.id.etCheckIn);
        TextInputEditText etCheckOut = dialog.findViewById(R.id.etCheckOut);
        Button btnSave = dialog.findViewById(R.id.btnSave);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        AutoCompleteTextView spinnerStatus = dialog.findViewById(R.id.spinnerStatus);

        // Setup status dropdown
        String[] statusOptions = new String[]{"Present", "Absent"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this,
            android.R.layout.simple_dropdown_item_1line,
            statusOptions
        );
        spinnerStatus.setAdapter(adapter);

        // Set current values
        etCheckIn.setText(record.getCheckIn() != null ? record.getCheckIn() : "");
        etCheckOut.setText(record.getCheckOut() != null ? record.getCheckOut() : "");
        
        // Set current status
        boolean isPresent = AttendanceRecord.STATUS_PRESENT.equals(record.getStatus());
        spinnerStatus.setText(isPresent ? "Present" : "Absent", false);
        
        // Handle status changes
        spinnerStatus.setOnItemClickListener((parent, view, position, id) -> {
            boolean selectedPresent = position == 0; // "Present" is at index 0
            if (!selectedPresent) {
                etCheckIn.setText("");
                etCheckOut.setText("");
            }
        });

        btnSave.setOnClickListener(v -> {
            String checkIn = etCheckIn.getText().toString().trim();
            String checkOut = etCheckOut.getText().toString().trim();
            boolean isMarkedPresent = "Present".equals(spinnerStatus.getText().toString());

            // If marked as present, require check-in/out times
            if (isMarkedPresent && (checkIn.isEmpty() || checkOut.isEmpty())) {
                Toast.makeText(this, "Please enter both check-in and check-out times for present status", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!checkIn.isEmpty() && !isValidTime(checkIn)) {
                Toast.makeText(this, "Please enter valid check-in time in HH:mm format", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!checkOut.isEmpty() && !isValidTime(checkOut)) {
                Toast.makeText(this, "Please enter valid check-out time in HH:mm format", Toast.LENGTH_SHORT).show();
                return;
            }

            String newStatus = isMarkedPresent ? AttendanceRecord.STATUS_PRESENT : AttendanceRecord.STATUS_ABSENT;

            if (dbHelper.updateAttendanceRecord(record.getId(), 
                isMarkedPresent ? checkIn : null,
                isMarkedPresent ? checkOut : null, 
                newStatus)) {
                Toast.makeText(this, "Attendance updated successfully", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                refreshDashboard();
            } else {
                Toast.makeText(this, "Failed to update attendance. Check-out time must be after check-in time.", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private boolean isUserCheckedIn() {
        // Implement logic to check if user is currently checked in
        // This could be a simple boolean flag or a status check from a service
        return dbHelper.hasCheckedInToday();
    }

    private void showDeleteConfirmation(AttendanceRecord record) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Attendance")
                .setMessage("Are you sure you want to delete this attendance record?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (dbHelper.deleteAttendance(record.getId())) {
                        Toast.makeText(this, "Attendance deleted successfully", Toast.LENGTH_SHORT).show();
                        if (currentAttendanceId != null && record.getId() == currentAttendanceId) {
                            currentAttendanceId = null;
                        }
                        updateAttendanceButtonState();
                        refreshDashboard();
                    } else {
                        Toast.makeText(this, "Failed to delete attendance", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteHolidayConfirmation(String date) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Holiday")
                .setMessage("Are you sure you want to delete this holiday?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (dbHelper.deleteHoliday(date)) {
                        Toast.makeText(this, "Holiday deleted successfully", Toast.LENGTH_SHORT).show();
                        updateAttendanceButtonState();
                        refreshDashboard();
                    } else {
                        Toast.makeText(this, "Failed to delete holiday", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private boolean isValidTime(String time) {
        if (time == null || time.isEmpty()) {
            return false;
        }
        Pattern pattern = Pattern.compile("^([01]?[0-9]|2[0-3]):[0-5][0-9]$");
        return pattern.matcher(time).matches();
    }

    private void showAddHolidayDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_holiday);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        CalendarView calendarView = dialog.findViewById(R.id.calendarView);
        Button btnSave = dialog.findViewById(R.id.btnSave);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);

        final Calendar selectedDate = Calendar.getInstance();

        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            selectedDate.set(year, month, dayOfMonth);
        });

        btnSave.setOnClickListener(v -> {
            String date = formatDate(selectedDate.getTime());
            if (dbHelper.addHoliday(date)) {
                Toast.makeText(this, "Holiday added successfully", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                updateAttendanceButtonState();  // Update button state
                refreshDashboard();
            } else {
                Toast.makeText(this, "Cannot add holiday on a day with attendance", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showDownloadReportDialog() {
        if (checkStoragePermission()) {
            showDateRangePickerForReport();
        } else {
            requestStoragePermission();
        }
    }

    private boolean checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        } else {
            int write = ContextCompat.checkSelfPermission(this, 
                Manifest.permission.WRITE_EXTERNAL_STORAGE);
            int read = ContextCompat.checkSelfPermission(this, 
                Manifest.permission.READ_EXTERNAL_STORAGE);
            return write == PackageManager.PERMISSION_GRANTED && 
                   read == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                Uri uri = Uri.fromParts("package", getPackageName(), null);
                intent.setData(uri);
                startActivityForResult(intent, STORAGE_PERMISSION_CODE);
            } catch (Exception e) {
                // If the above doesn't work, try the generic intent
                Intent intent = new Intent();
                intent.setAction(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivityForResult(intent, STORAGE_PERMISSION_CODE);
            }
        } else {
            // For Android 10 and below
            ActivityCompat.requestPermissions(this,
                new String[]{
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                },
                STORAGE_PERMISSION_CODE);
        }
    }

    private void showDateRangePickerForReport() {
        MaterialDatePicker.Builder<Pair<Long, Long>> builder = MaterialDatePicker.Builder.dateRangePicker();
        builder.setTitleText("Select Date Range for Report");
        MaterialDatePicker<Pair<Long, Long>> picker = builder.build();

        picker.addOnPositiveButtonClickListener(selection -> {
            Calendar startDate = Calendar.getInstance();
            Calendar endDate = Calendar.getInstance();
            startDate.setTimeInMillis(selection.first);
            endDate.setTimeInMillis(selection.second);
            generateAndDownloadReport(startDate, endDate);
        });

        picker.show(getSupportFragmentManager(), picker.toString());
    }

    private void generateAndDownloadReport(Calendar startDate, Calendar endDate) {
        try {
            if (!checkStoragePermission()) {
                Toast.makeText(this, "Storage permission is required to download reports", 
                    Toast.LENGTH_LONG).show();
                requestStoragePermission();
                return;
            }

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            SimpleDateFormat fileFormat = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault());
            
            String currentDateTime = fileFormat.format(new Date());
            String fileName = "AttendanceRecord_" + currentDateTime + ".pdf";

            // Get required statistics
            double requiredHours = dbHelper.getCustomRangeRequiredHours(startDate, endDate);
            double completedHours = dbHelper.getCustomRangeCompletedHours(startDate, endDate);
            double balanceHours = completedHours - requiredHours;
            double avgHours = dbHelper.getCustomRangeAverageHours(startDate, endDate);
            int totalPresents = dbHelper.getCustomRangeTotalPresents(startDate, endDate);
            int totalAbsents = dbHelper.getCustomRangeTotalAbsents(startDate, endDate);
            int totalHolidays = dbHelper.getCustomRangeTotalHolidays(startDate, endDate);

            // Ensure downloads directory exists
            File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs();
            }
            
            File reportFile = new File(downloadsDir, fileName);
            
            // Create PDF document
            PdfWriter writer = new PdfWriter(reportFile);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            // Add title
            Paragraph title = new Paragraph("MarkIt Attendance Report")
                .setFontSize(20)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER);
            document.add(title);
            
            document.add(new Paragraph(dateFormat.format(startDate.getTime()) + 
                " to " + dateFormat.format(endDate.getTime()))
                .setFontSize(14)
                .setTextAlignment(TextAlignment.CENTER));
            document.add(new Paragraph("\nGenerated on: " + dateFormat.format(new Date()) + 
                " at " + timeFormat.format(new Date()))
                .setTextAlignment(TextAlignment.CENTER)
                .setItalic());

                // Get user profile
            UserProfile userProfile = dbHelper.getUserProfile();
            // Add user profile information
            Paragraph profileTitle = new Paragraph("User Profile")
                .setFontSize(16)
                .setBold();
            document.add(profileTitle);
            Table profileTable = new Table(UnitValue.createPercentArray(2)).useAllAvailableWidth();
            addTableRow(profileTable, "Full Name", userProfile.getFullName());
            addTableRow(profileTable, "Email", userProfile.getEmail());
            addTableRow(profileTable, "Department", userProfile.getDepartment());
            addTableRow(profileTable, "Designation", userProfile.getDesignation());
            document.add(profileTable);
            document.add(new Paragraph("\n"));

            // Add statistics section
            Paragraph statsTitle = new Paragraph("Attendance Stats")
                .setFontSize(16)
                .setBold();
            document.add(statsTitle);
            // Create statistics table
            Table statsTable = new Table(2).useAllAvailableWidth();
            // Add statistics rows
            addTableRow(statsTable, "Required Hours", formatTimeHHMM((long)(requiredHours * 60)));
            addTableRow(statsTable, "Completed Hours", formatTimeHHMM((long)(completedHours * 60)));
            addTableRow(statsTable, "Balance Hours", formatTimeHHMM((long) (balanceHours * 60)) +
                    (balanceHours >= 0 ? " (Surplus)" : " (Deficit)"));
            addTableRow(statsTable, "Average Hours", String.format("%.2f", avgHours));
            addTableRow(statsTable, "Total Present Days", String.valueOf(totalPresents));
            addTableRow(statsTable, "Total Absent Days", String.valueOf(totalAbsents));
            addTableRow(statsTable, "Total Holidays", String.valueOf(totalHolidays));
            document.add(statsTable);
            document.add(new Paragraph("\n"));

            // Add attendance log section
            List<AttendanceRecord> records = dbHelper.getCustomRangeAttendanceRecords(startDate, endDate);
            List<AttendanceRecord> allRecords = new ArrayList<>();
            
            // Add holidays
            Calendar temp = Calendar.getInstance();
            temp.setTime(startDate.getTime());
            while (!temp.after(endDate)) {
                String dateStr = dateFormat.format(temp.getTime());
                if (dbHelper.isHoliday(dateStr)) {
                    AttendanceRecord holidayRecord = new AttendanceRecord();
                    holidayRecord.setDate(dateStr);
                    holidayRecord.setDay(getDayOfWeek(dateStr));
                    holidayRecord.setStatus(AttendanceRecord.STATUS_HOLIDAY);
                    allRecords.add(holidayRecord);
                }
                temp.add(Calendar.DATE, 1);
            }
            
            // Add regular attendance records
            allRecords.addAll(records);
            
            // Sort all records by date
            Collections.sort(allRecords, (a, b) -> a.getDate().compareTo(b.getDate()));
            
            if (!allRecords.isEmpty()) {
                Paragraph logTitle = new Paragraph("Detailed Log")
                    .setFontSize(16)
                    .setBold();
                document.add(logTitle);

                // Create attendance log table
                Table logTable = new Table(6).useAllAvailableWidth();
                
                // Add header row
                addTableHeader(logTable, new String[]{"Date", "Day", "Status", "Check-in", "Check-out", "Duration"});

                // Add attendance records
                DeviceRgb lightGray = new DeviceRgb(245, 245, 245);
                boolean alternate = false;
                
                for (AttendanceRecord record : allRecords) {
                    Cell[] cells = new Cell[6];
                    cells[0] = new Cell().add(new Paragraph(record.getDate()));
                    cells[1] = new Cell().add(new Paragraph(record.getDay()));
                    cells[2] = new Cell().add(new Paragraph(record.getStatus()));
                    
                    if (record.getStatus().equals(AttendanceRecord.STATUS_PRESENT)) {
                        cells[3] = new Cell().add(new Paragraph(record.getCheckIn()));
                        cells[4] = new Cell().add(new Paragraph(record.getCheckOut()));
                        cells[5] = new Cell().add(new Paragraph(formatTimeHHMM(record.getTotalTime())));
                    } else if (record.getStatus().equals(AttendanceRecord.STATUS_HOLIDAY)) {
                        cells[3] = new Cell().add(new Paragraph("-"));
                        cells[4] = new Cell().add(new Paragraph("-"));
                        cells[5] = new Cell().add(new Paragraph("-"));
                    } else {
                        cells[3] = new Cell().add(new Paragraph("-"));
                        cells[4] = new Cell().add(new Paragraph("-"));
                        cells[5] = new Cell().add(new Paragraph("-"));
                    }

                    // Add alternating background color
                    if (alternate) {
                        for (Cell cell : cells) {
                            cell.setBackgroundColor(lightGray);
                        }
                    }
                    alternate = !alternate;

                    for (Cell cell : cells) {
                        logTable.addCell(cell);
                    }
                }
                
                document.add(logTable);
            }

            document.close();

            // Show success message with file path
            String message = "Report saved to Downloads/";
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Log.e(TAG, "Error generating report", e);
            Toast.makeText(this, "Error generating report: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void addTableRow(Table table, String label, String value) {
        table.addCell(new Cell().add(new Paragraph(label)).setBold());
        table.addCell(new Cell().add(new Paragraph(value)));
    }

    private void addTableHeader(Table table, String[] headers) {
        for (String header : headers) {
            table.addCell(new Cell()
                .add(new Paragraph(header))
                .setBold()
                .setBackgroundColor(new DeviceRgb(220, 220, 220)));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                         @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.length > 0 && 
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showDateRangePickerForReport();
            } else {
                Toast.makeText(this, "Storage permission is required to download reports", 
                    Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (checkStoragePermission()) {
                showDateRangePickerForReport();
            } else {
                Toast.makeText(this, "Storage permission is required to download reports", 
                    Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDashboard();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.dashboard_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_profile) {
            Intent intent = new Intent(this, ProfileActivity.class);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showProfileSetupDialog() {
        Dialog dialog = new Dialog(this, R.style.FullScreenDialog);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_profile_setup);
        dialog.setCancelable(false);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, 
                           ViewGroup.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        AutoCompleteTextView departmentSpinner = dialog.findViewById(R.id.spinnerDepartment);
        AutoCompleteTextView designationSpinner = dialog.findViewById(R.id.spinnerDesignation);

        // Setup department spinner
        ArrayAdapter<CharSequence> deptAdapter = ArrayAdapter.createFromResource(this,
                R.array.departments, android.R.layout.simple_dropdown_item_1line);
        departmentSpinner.setAdapter(deptAdapter);

        // Setup designation spinner
        String[] designations = {"HOD", "Coordinator", "Professor", "Associate Professor", 
                               "Assistant Professor", "Adj. Professor", "Lecturer", 
                               "Junior Lecturer", "Instructor", "Adj. Faculty"};
        ArrayAdapter<String> designationAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, designations);
        designationSpinner.setAdapter(designationAdapter);

        LinearLayout scheduleContainer = dialog.findViewById(R.id.scheduleContainer);
        String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};

        for (String day : days) {
            View scheduleItem = LayoutInflater.from(this).inflate(R.layout.item_schedule, scheduleContainer, false);
            
            CheckBox cbWorkingDay = scheduleItem.findViewById(R.id.cbWorkingDay);
            cbWorkingDay.setText(day);
            cbWorkingDay.setChecked(!"Saturday".equals(day) && !"Sunday".equals(day));

            scheduleContainer.addView(scheduleItem);
        }

        TextInputEditText etFullName = dialog.findViewById(R.id.etFullName);
        TextInputEditText etEmail = dialog.findViewById(R.id.etEmail);
        TextInputEditText etWeeklyHours = dialog.findViewById(R.id.etWeeklyHours);

        dialog.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String fullName = etFullName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String department = departmentSpinner.getText().toString();
            String designation = designationSpinner.getText().toString().trim();
            String weeklyHours = etWeeklyHours.getText().toString().trim();

            if (fullName.isEmpty() || email.isEmpty() || department.isEmpty() || 
                designation.isEmpty() || weeklyHours.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isValidEmail(email)) {
                Toast.makeText(this, "Please enter a valid university email address", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int hours = Integer.parseInt(weeklyHours);
                if (hours <= 0 || hours > 168) {
                    Toast.makeText(this, "Please enter valid weekly hours (1-168)", Toast.LENGTH_SHORT).show();
                    return;
                }

                JSONObject profileData = new JSONObject();
                profileData.put("startTime", "09:00");
                profileData.put("endTime", "17:00");
                profileData.put("breakTime", "13:00");
                profileData.put("breakDuration", "60");
                JSONArray scheduleArray = new JSONArray();
                for (int i = 0; i < scheduleContainer.getChildCount(); i++) {
                    View scheduleItem = scheduleContainer.getChildAt(i);
                    JSONObject daySchedule = new JSONObject();
                    daySchedule.put("day", days[i]);
                    CheckBox cbWorkingDay = scheduleItem.findViewById(R.id.cbWorkingDay);
                    daySchedule.put("isWorkingDay", cbWorkingDay.isChecked());
                    scheduleArray.put(daySchedule);
                }
                profileData.put("schedule", scheduleArray);
                profileData.put("weeklyHours", hours);

                dbHelper.saveUserProfile(fullName, email, department, designation, profileData.toString());
                dialog.dismiss();
                refreshDashboard();

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Please enter valid weekly hours", Toast.LENGTH_SHORT).show();
            } catch (JSONException e) {
                e.printStackTrace();
                Toast.makeText(this, "Error saving profile", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private boolean isValidEmail(String email) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return false;
        }
        return email.toLowerCase().endsWith(".edu") ||
               email.toLowerCase().endsWith(".edu.pk");
    }

    private String formatDate(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(date);
    }
}
