package com.example.markit.database;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONArray;

public class UserProfile {
    private long id;
    private String fullName;
    private String email;
    private String department;
    private String designation;
    private String schedule;

    public UserProfile(long id, String fullName, String email, String department, 
                      String designation, String schedule) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.designation = designation;
        this.schedule = schedule;
    }

    public UserProfile(long id, String fullName, String email, String department, 
                      String designation, String schedule, int workingDaysPerWeek) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.designation = designation;
        this.schedule = schedule;
    }

    public long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public String getDesignation() { return designation; }
    public String getSchedule() { return schedule; }
    
    public int getWorkingDaysPerWeek() {
        try {
            JSONObject profileData = new JSONObject(schedule);
            JSONArray scheduleArray = profileData.getJSONArray("schedule");
            int workingDays = 0;
            for (int i = 0; i < scheduleArray.length(); i++) {
                JSONObject daySchedule = scheduleArray.getJSONObject(i);
                if (daySchedule.getBoolean("isWorkingDay")) {
                    workingDays++;
                }
            }
            return workingDays;
        } catch (JSONException e) {
            return 5; // Default to 5 if schedule is invalid
        }
    }
    
    public int getWeeklyHours() {
        try {
            JSONObject profileData = new JSONObject(schedule);
            return profileData.getInt("weeklyHours");
        } catch (JSONException e) {
            return 40; // Default to 40 hours if not found
        }
    }
}
