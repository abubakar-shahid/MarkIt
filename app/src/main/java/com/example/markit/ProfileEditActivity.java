package com.example.markit;

import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.example.markit.database.DatabaseHelper;
import com.example.markit.database.UserProfile;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class ProfileEditActivity extends AppCompatActivity {
    private DatabaseHelper dbHelper;
    private LinearLayout scheduleContainer;
    private TextInputEditText etFullName, etEmail, etWeeklyHours;
    private AutoCompleteTextView spinnerDepartment, spinnerDesignation;
    private String[] designations = {"HOD", "Coordinator", "Professor", "Associate Professor", "Assistant Professor", "Adj. Professor", "Lecturer", "Junior Lecturer", "Instructor", "Adj. Faculty"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_edit);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Edit Profile");

        dbHelper = new DatabaseHelper(this);
        initializeViews();
        setupForm();
    }

    private void initializeViews() {
        scheduleContainer = findViewById(R.id.scheduleContainer);
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etWeeklyHours = findViewById(R.id.etWeeklyHours);
        spinnerDepartment = findViewById(R.id.spinnerDepartment);
        spinnerDesignation = findViewById(R.id.spinnerDesignation);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.departments, android.R.layout.simple_dropdown_item_1line);
        spinnerDepartment.setAdapter(adapter);

        ArrayAdapter<String> designationAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, designations);
        spinnerDesignation.setAdapter(designationAdapter);

        findViewById(R.id.btnSave).setOnClickListener(v -> saveProfile());
    }

    private void setupForm() {
        String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        UserProfile profile = dbHelper.getUserProfile();
        
        if (profile != null) {
            etFullName.setText(profile.getFullName());
            etEmail.setText(profile.getEmail());
            spinnerDepartment.setText(profile.getDepartment(), false);
            spinnerDesignation.setText(profile.getDesignation(), false);

            try {
                JSONObject profileData = new JSONObject(profile.getSchedule());
                etWeeklyHours.setText(String.valueOf(profileData.getInt("weeklyHours")));

                JSONArray schedule = profileData.getJSONArray("schedule");
                for (String day : days) {
                    View scheduleItem = LayoutInflater.from(this).inflate(R.layout.item_schedule, scheduleContainer, false);
                    CheckBox cbWorkingDay = scheduleItem.findViewById(R.id.cbWorkingDay);
                    cbWorkingDay.setText(day);

                    // Find the working day status from saved data
                    for (int i = 0; i < schedule.length(); i++) {
                        JSONObject daySchedule = schedule.getJSONObject(i);
                        if (day.equals(daySchedule.getString("day"))) {
                            cbWorkingDay.setChecked(daySchedule.getBoolean("isWorkingDay"));
                            break;
                        }
                    }

                    scheduleContainer.addView(scheduleItem);
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
    }

    private void saveProfile() {
        String fullName = etFullName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String department = spinnerDepartment.getText().toString().trim();
        String designation = spinnerDesignation.getText().toString().trim();
        String weeklyHours = etWeeklyHours.getText().toString().trim();

        // Validate all fields
        if (fullName.isEmpty() || email.isEmpty() || department.isEmpty() || designation.isEmpty() || weeklyHours.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate email
        if (!isValidEmail(email)) {
            Toast.makeText(this, "Please enter a valid university email address", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate weekly hours
        try {
            int hours = Integer.parseInt(weeklyHours);
            if (hours <= 0 || hours > 168) {
                Toast.makeText(this, "Please enter valid weekly hours (1-168)", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create JSON schedule
            JSONArray scheduleArray = new JSONArray();
            String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
            int workingDaysCount = 0;
            
            for (int i = 0; i < scheduleContainer.getChildCount(); i++) {
                View scheduleItem = scheduleContainer.getChildAt(i);
                JSONObject daySchedule = new JSONObject();
                daySchedule.put("day", days[i]);
                CheckBox cbWorkingDay = scheduleItem.findViewById(R.id.cbWorkingDay);
                boolean isWorkingDay = cbWorkingDay.isChecked();
                daySchedule.put("isWorkingDay", isWorkingDay);
                if (isWorkingDay) {
                    workingDaysCount++;
                }
                scheduleArray.put(daySchedule);
            }
            
            // Validate working days
            if (workingDaysCount == 0) {
                Toast.makeText(this, "Please select at least one working day", Toast.LENGTH_SHORT).show();
                return;
            }

            JSONObject profileData = new JSONObject();
            profileData.put("startTime", "09:00");
            profileData.put("endTime", "17:00");
            profileData.put("breakTime", "13:00");
            profileData.put("breakDuration", "60");
            profileData.put("schedule", scheduleArray);
            profileData.put("weeklyHours", hours);

            long userId = dbHelper.saveUserProfile(fullName, email, department, designation, profileData.toString());
            if (userId != -1) {
                Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Error saving profile", Toast.LENGTH_SHORT).show();
            }

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid weekly hours", Toast.LENGTH_SHORT).show();
        } catch (JSONException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error saving profile", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isValidEmail(String email) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return false;
        }
        return email.toLowerCase().endsWith(".edu") || 
               email.toLowerCase().endsWith(".ac.uk") || 
               email.toLowerCase().endsWith(".edu.pk");
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
