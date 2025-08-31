package com.example.markit;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.example.markit.database.DatabaseHelper;
import com.example.markit.database.UserProfile;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class ProfileActivity extends AppCompatActivity {
    private DatabaseHelper dbHelper;
    private TextView tvFullName, tvEmail, tvDepartment, tvDesignation, tvWeeklyHours;
    private LinearLayout workingDaysContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        dbHelper = new DatabaseHelper(this);
        
        // Initialize views
        tvFullName = findViewById(R.id.tvFullName);
        tvEmail = findViewById(R.id.tvEmail);
        tvDepartment = findViewById(R.id.tvDepartment);
        tvDesignation = findViewById(R.id.tvDesignation);
        tvWeeklyHours = findViewById(R.id.tvWeeklyHours);
        workingDaysContainer = findViewById(R.id.workingDaysContainer);

        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileEditActivity.class);
            startActivity(intent);
        });

        // Load user profile
        UserProfile profile = dbHelper.getUserProfile();
        if (profile != null) {
            tvFullName.setText(profile.getFullName());
            tvEmail.setText(profile.getEmail());
            tvDepartment.setText(profile.getDepartment());
            tvDesignation.setText(profile.getDesignation());
        }

        refreshProfile();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProfile();
    }

    private void refreshProfile() {
        UserProfile profile = dbHelper.getUserProfile();
        if (profile != null) {
            tvFullName.setText(profile.getFullName());
            tvEmail.setText(profile.getEmail());
            tvDepartment.setText(profile.getDepartment());
            tvDesignation.setText(profile.getDesignation());

            try {
                JSONObject profileData = new JSONObject(profile.getSchedule());
                tvWeeklyHours.setText(profileData.getInt("weeklyHours") + " hours");

                // Clear and reload working days
                workingDaysContainer.removeAllViews();
                JSONArray schedule = profileData.getJSONArray("schedule");
                for (int i = 0; i < schedule.length(); i++) {
                    JSONObject daySchedule = schedule.getJSONObject(i);
                    if (daySchedule.getBoolean("isWorkingDay")) {
                        TextView tvDay = new TextView(this);
                        tvDay.setText("• " + daySchedule.getString("day"));
                        tvDay.setTextColor(getResources().getColor(R.color.text_color));
                        tvDay.setTextSize(16);
                        tvDay.setPadding(0, 8, 0, 8);
                        workingDaysContainer.addView(tvDay);
                    }
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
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
