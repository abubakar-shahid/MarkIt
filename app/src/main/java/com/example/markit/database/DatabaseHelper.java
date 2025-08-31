package com.example.markit.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "MarkItDB";
    private static final int DATABASE_VERSION = 6;

    private static final String TABLE_USER = "user_profile";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_FULL_NAME = "full_name";
    private static final String COLUMN_EMAIL = "email";
    private static final String COLUMN_DEPARTMENT = "department";
    private static final String COLUMN_DESIGNATION = "designation";
    private static final String COLUMN_SCHEDULE = "schedule";

    private static final String TABLE_ATTENDANCE = "attendance";
    private static final String COLUMN_ATTENDANCE_ID = "id";
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_DAY = "day";
    private static final String COLUMN_CHECK_IN = "check_in";
    private static final String COLUMN_CHECK_OUT = "check_out";
    private static final String COLUMN_TOTAL_TIME = "total_time"; // in minutes
    private static final String COLUMN_STATUS = "status";

    private static final String TABLE_HOLIDAYS = "holidays";
    private static final String COLUMN_HOLIDAY_ID = "id";
    private static final String COLUMN_HOLIDAY_DATE = "date";
    private static final String COLUMN_HOLIDAY_DESCRIPTION = "description";

    private static final String CREATE_USER_TABLE = "CREATE TABLE " + TABLE_USER + "("
            + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_FULL_NAME + " TEXT,"
            + COLUMN_EMAIL + " TEXT,"
            + COLUMN_DEPARTMENT + " TEXT,"
            + COLUMN_DESIGNATION + " TEXT,"
            + COLUMN_SCHEDULE + " TEXT"
            + ")";

    private static final String CREATE_ATTENDANCE_TABLE = "CREATE TABLE " + TABLE_ATTENDANCE + "("
            + COLUMN_ATTENDANCE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_DATE + " TEXT,"
            + COLUMN_DAY + " TEXT,"
            + COLUMN_CHECK_IN + " TEXT,"
            + COLUMN_CHECK_OUT + " TEXT,"
            + COLUMN_TOTAL_TIME + " INTEGER,"
            + COLUMN_STATUS + " TEXT DEFAULT '" + AttendanceRecord.STATUS_PRESENT + "'"
            + ")";

    private static final String CREATE_HOLIDAYS_TABLE = "CREATE TABLE " + TABLE_HOLIDAYS + "("
            + COLUMN_HOLIDAY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_HOLIDAY_DATE + " TEXT UNIQUE,"
            + COLUMN_HOLIDAY_DESCRIPTION + " TEXT"
            + ")";

    private final Context context;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.context = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        try {
            Log.d(TAG, "Creating database tables...");
            db.execSQL(CREATE_USER_TABLE);
            db.execSQL(CREATE_ATTENDANCE_TABLE);
            db.execSQL(CREATE_HOLIDAYS_TABLE);
            Log.d(TAG, "Database tables created successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error creating database tables", e);
            throw new RuntimeException("Failed to create database tables: " + e.getMessage());
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.d(TAG, "Upgrading database from " + oldVersion + " to " + newVersion);
        try {
            if (oldVersion < 6) {
                // Drop all tables and recreate them
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_ATTENDANCE);
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_USER);
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_HOLIDAYS);
                
                // Recreate all tables
                onCreate(db);
                Log.d(TAG, "Database upgrade completed successfully");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error upgrading database", e);
            throw new RuntimeException("Failed to upgrade database: " + e.getMessage());
        }
    }

    // User Profile methods
    public long createUserProfile(String fullName, String email, String department, 
                                String designation, String schedule) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FULL_NAME, fullName);
        values.put(COLUMN_EMAIL, email);
        values.put(COLUMN_DEPARTMENT, department);
        values.put(COLUMN_DESIGNATION, designation);
        values.put(COLUMN_SCHEDULE, schedule);
        return db.insert(TABLE_USER, null, values);
    }

    public void updateUserProfile(long id, String fullName, String email, String department, 
                                String designation, String schedule) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FULL_NAME, fullName);
        values.put(COLUMN_EMAIL, email);
        values.put(COLUMN_DEPARTMENT, department);
        values.put(COLUMN_DESIGNATION, designation);
        values.put(COLUMN_SCHEDULE, schedule);
        db.update(TABLE_USER, values, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public boolean isUserExists() {
        Log.d(TAG, "Checking if user exists...");
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_USER, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        Log.d(TAG, "User exists: " + exists);
        return exists;
    }

    public UserProfile getUserProfile() {
        Log.d(TAG, "Getting user profile...");
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USER, null, null, null, null, null, null);
        
        if (cursor != null && cursor.moveToFirst()) {
            UserProfile profile = new UserProfile(
                cursor.getLong(cursor.getColumnIndex(COLUMN_ID)),
                cursor.getString(cursor.getColumnIndex(COLUMN_FULL_NAME)),
                cursor.getString(cursor.getColumnIndex(COLUMN_EMAIL)),
                cursor.getString(cursor.getColumnIndex(COLUMN_DEPARTMENT)),
                cursor.getString(cursor.getColumnIndex(COLUMN_DESIGNATION)),
                cursor.getString(cursor.getColumnIndex(COLUMN_SCHEDULE))
            );
            cursor.close();
            return profile;
        }
        
        if (cursor != null) {
            cursor.close();
        }
        return null;
    }

    private String getDefaultSchedule() {
        try {
            JSONObject schedule = new JSONObject();
            schedule.put("schedule", new JSONArray());
            return schedule.toString();
        } catch (JSONException e) {
            Log.e(TAG, "Error creating empty schedule", e);
            return "{}";
        }
    }

    public long saveUserProfile(String fullName, String email, String department, String designation, String schedule) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FULL_NAME, fullName);
        values.put(COLUMN_EMAIL, email);
        values.put(COLUMN_DEPARTMENT, department);
        values.put(COLUMN_DESIGNATION, designation);
        values.put(COLUMN_SCHEDULE, schedule);

        long id = -1;
        if (isUserExists()) {
            // Update existing user
            db.update(TABLE_USER, values, null, null);
            id = getUserProfile().getId();
        } else {
            // Insert new user
            id = db.insert(TABLE_USER, null, values);
        }
        return id;
    }

    // Attendance methods
    public long checkIn() {
        Log.d(TAG, "Checking in...");
        SQLiteDatabase db = this.getWritableDatabase();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.getDefault());
        
        Calendar now = Calendar.getInstance();
        
        ContentValues values = new ContentValues();
        values.put(COLUMN_DATE, dateFormat.format(now.getTime()));
        values.put(COLUMN_DAY, dayFormat.format(now.getTime()));
        values.put(COLUMN_CHECK_IN, timeFormat.format(now.getTime()));
        values.put(COLUMN_STATUS, AttendanceRecord.STATUS_PRESENT);
        
        long attendanceId = db.insert(TABLE_ATTENDANCE, null, values);
        Log.d(TAG, "Checked in with ID: " + attendanceId);
        return attendanceId;
    }

    public void checkOut(long attendanceId) {
        Log.d(TAG, "Checking out...");
        SQLiteDatabase db = this.getWritableDatabase();
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        
        // Get check-in time
        Cursor cursor = db.query(TABLE_ATTENDANCE, 
                new String[]{COLUMN_CHECK_IN}, 
                COLUMN_ATTENDANCE_ID + "=?",
                new String[]{String.valueOf(attendanceId)}, 
                null, null, null);

        if (cursor != null && cursor.moveToFirst()) {
            try {
                String checkInTime = cursor.getString(cursor.getColumnIndex(COLUMN_CHECK_IN));
                Calendar now = Calendar.getInstance();
                String checkOutTime = timeFormat.format(now.getTime());

                // Calculate minutes between check-in and check-out
                Calendar checkInCal = Calendar.getInstance();
                Calendar checkOutCal = Calendar.getInstance();
                
                checkInCal.setTime(timeFormat.parse(checkInTime));
                checkOutCal.setTime(timeFormat.parse(checkOutTime));

                // Calculate difference in minutes
                long diffMinutes = (checkOutCal.getTimeInMillis() - checkInCal.getTimeInMillis()) / (60 * 1000);

                ContentValues values = new ContentValues();
                values.put(COLUMN_CHECK_OUT, checkOutTime);
                values.put(COLUMN_TOTAL_TIME, diffMinutes);

                db.update(TABLE_ATTENDANCE, 
                        values, 
                        COLUMN_ATTENDANCE_ID + "=?",
                        new String[]{String.valueOf(attendanceId)});
                Log.d(TAG, "Checked out with ID: " + attendanceId);
            } catch (ParseException e) {
                Log.e(TAG, "Error parsing time", e);
            }
            cursor.close();
        }
        db.close();
    }

    public List<AttendanceRecord> getCurrentWeekAttendance() {
        Log.d(TAG, "Getting current week attendance...");
        List<AttendanceRecord> records = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_WEEK, calendar.getFirstDayOfWeek());
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String startDate = dateFormat.format(calendar.getTime());

        calendar.add(Calendar.DAY_OF_WEEK, 6);
        String endDate = dateFormat.format(calendar.getTime());

        Cursor cursor = db.query(TABLE_ATTENDANCE,
                null,
                COLUMN_DATE + " BETWEEN ? AND ?",
                new String[]{startDate, endDate},
                null, null,
                COLUMN_DATE + " DESC");

        if (cursor != null && cursor.moveToFirst()) {
            do {
                AttendanceRecord record = new AttendanceRecord(
                    cursor.getLong(cursor.getColumnIndex(COLUMN_ATTENDANCE_ID)),
                    cursor.getString(cursor.getColumnIndex(COLUMN_DATE)),
                    cursor.getString(cursor.getColumnIndex(COLUMN_DAY)),
                    cursor.getString(cursor.getColumnIndex(COLUMN_CHECK_IN)),
                    cursor.getString(cursor.getColumnIndex(COLUMN_CHECK_OUT)),
                    cursor.getLong(cursor.getColumnIndex(COLUMN_TOTAL_TIME)),
                    cursor.getString(cursor.getColumnIndex(COLUMN_STATUS))
                );
                records.add(record);
                Log.d(TAG, "Added attendance record: " + record);
            } while (cursor.moveToNext());
            cursor.close();
        }

        db.close();
        Log.d(TAG, "Current week attendance retrieved: " + records);
        return records;
    }

    public long getTotalWeeklyMinutes() {
        Log.d(TAG, "Getting total weekly minutes...");
        SQLiteDatabase db = this.getReadableDatabase();
        long totalMinutes = 0;

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_WEEK, calendar.getFirstDayOfWeek());
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String startDate = dateFormat.format(calendar.getTime());

        calendar.add(Calendar.DAY_OF_WEEK, 6);
        String endDate = dateFormat.format(calendar.getTime());

        Cursor cursor = db.rawQuery(
                "SELECT SUM(" + COLUMN_TOTAL_TIME + ") FROM " + TABLE_ATTENDANCE +
                " WHERE " + COLUMN_DATE + " BETWEEN ? AND ? AND " + COLUMN_STATUS + " != '" + AttendanceRecord.STATUS_ABSENT + "'",
                new String[]{startDate, endDate});

        if (cursor != null && cursor.moveToFirst()) {
            totalMinutes = cursor.getLong(0);
            Log.d(TAG, "Total weekly minutes: " + totalMinutes);
        }

        cursor.close();
        return totalMinutes;
    }

    public boolean hasCheckedInToday() {
        Log.d(TAG, "Checking if checked in today...");
        SQLiteDatabase db = this.getReadableDatabase();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = dateFormat.format(Calendar.getInstance().getTime());

        Cursor cursor = db.query(TABLE_ATTENDANCE,
                new String[]{COLUMN_ATTENDANCE_ID},
                COLUMN_DATE + "=? AND " + COLUMN_CHECK_OUT + " IS NULL AND " + COLUMN_STATUS + " != '" + AttendanceRecord.STATUS_ABSENT + "'",
                new String[]{today},
                null, null, null);

        boolean hasCheckedIn = cursor != null && cursor.getCount() > 0;
        Log.d(TAG, "Checked in today: " + hasCheckedIn);
        if (cursor != null) {
            cursor.close();
        }
        db.close();
        return hasCheckedIn;
    }

    public Long getTodayAttendanceId() {
        Log.d(TAG, "Getting today's attendance ID...");
        SQLiteDatabase db = this.getReadableDatabase();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = dateFormat.format(Calendar.getInstance().getTime());

        Cursor cursor = db.query(TABLE_ATTENDANCE,
                new String[]{COLUMN_ATTENDANCE_ID},
                COLUMN_DATE + "=? AND " + COLUMN_CHECK_OUT + " IS NULL AND " + COLUMN_STATUS + " != '" + AttendanceRecord.STATUS_ABSENT + "'",
                new String[]{today},
                null, null, null);

        Long attendanceId = null;
        if (cursor != null && cursor.moveToFirst()) {
            attendanceId = cursor.getLong(cursor.getColumnIndex(COLUMN_ATTENDANCE_ID));
            Log.d(TAG, "Today's attendance ID: " + attendanceId);
        }
        cursor.close();
        db.close();
        return attendanceId;
    }

    public boolean updateAttendanceTime(long attendanceId, String checkIn, String checkOut) {
        Log.d(TAG, "Updating attendance time...");
        SQLiteDatabase db = this.getWritableDatabase();
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        
        try {
            // Parse times to ensure they're valid
            Calendar checkInCal = Calendar.getInstance();
            Calendar checkOutCal = Calendar.getInstance();
            
            checkInCal.setTime(timeFormat.parse(checkIn));
            checkOutCal.setTime(timeFormat.parse(checkOut));

            // Calculate new total time in minutes
            long diffMinutes = (checkOutCal.getTimeInMillis() - checkInCal.getTimeInMillis()) / (60 * 1000);

            if (diffMinutes < 0) {
                Log.e(TAG, "Invalid time range");
                return false; // Invalid time range
            }

            ContentValues values = new ContentValues();
            values.put(COLUMN_CHECK_IN, checkIn);
            values.put(COLUMN_CHECK_OUT, checkOut);
            values.put(COLUMN_TOTAL_TIME, diffMinutes);

            int rowsAffected = db.update(TABLE_ATTENDANCE,
                    values,
                    COLUMN_ATTENDANCE_ID + "=?",
                    new String[]{String.valueOf(attendanceId)});
            Log.d(TAG, "Updated attendance time: " + rowsAffected);
            db.close();
            return rowsAffected > 0;

        } catch (ParseException e) {
            Log.e(TAG, "Error parsing time", e);
            db.close();
            return false;
        }
    }

    public boolean updateAttendanceRecord(long attendanceId, String checkIn, String checkOut, String status) {
        Log.d(TAG, "Updating attendance record...");
        SQLiteDatabase db = this.getWritableDatabase();
        
        // If both times are provided, calculate total time
        long totalTime = 0;
        if (checkIn != null && checkOut != null) {
            try {
                SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                Calendar checkInCal = Calendar.getInstance();
                Calendar checkOutCal = Calendar.getInstance();
                
                checkInCal.setTime(timeFormat.parse(checkIn));
                checkOutCal.setTime(timeFormat.parse(checkOut));

                // Check if check-out is after check-in
                if (checkOutCal.before(checkInCal)) {
                    Log.e(TAG, "Check-out is before check-in");
                    return false;
                }
                
                // Calculate difference in minutes
                long diffMillis = checkOutCal.getTimeInMillis() - checkInCal.getTimeInMillis();
                totalTime = diffMillis / (60 * 1000); // Convert to minutes
            } catch (ParseException e) {
                Log.e(TAG, "Error parsing time", e);
                return false;
            }
        }
        
        ContentValues values = new ContentValues();
        values.put(COLUMN_CHECK_IN, checkIn);
        values.put(COLUMN_CHECK_OUT, checkOut);
        values.put(COLUMN_TOTAL_TIME, totalTime);
        values.put(COLUMN_STATUS, status);
        
        int rowsAffected = db.update(TABLE_ATTENDANCE, values,
                COLUMN_ATTENDANCE_ID + "=?",
                new String[]{String.valueOf(attendanceId)});
        Log.d(TAG, "Updated attendance record: " + rowsAffected);
        return rowsAffected > 0;
    }

    public boolean deleteAttendance(long attendanceId) {
        Log.d(TAG, "Deleting attendance record...");
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_ATTENDANCE, COLUMN_ATTENDANCE_ID + "=?",
                new String[]{String.valueOf(attendanceId)}) > 0;
    }

    public double getDailyRequiredHours() {
        UserProfile profile = getUserProfile();
        if (profile == null || profile.getSchedule() == null) {
            return 0.0;
        }

        try {
            JSONObject scheduleJson = new JSONObject(profile.getSchedule());
            JSONArray scheduleArray = scheduleJson.getJSONArray("schedule");
            int workingDays = 0;
            for (int i = 0; i < scheduleArray.length(); i++) {
                JSONObject daySchedule = scheduleArray.getJSONObject(i);
                if (daySchedule.getBoolean("isWorkingDay")) {
                    workingDays++;
                }
            }
            return workingDays > 0 ? 8.0 : 0.0;
        } catch (JSONException e) {
            Log.e(TAG, "Error calculating daily required hours", e);
            return 0.0;
        }
    }

    public double getWeeklyRequiredHours() {
        UserProfile profile = getUserProfile();
        if (profile == null || profile.getSchedule() == null) {
            return 0.0;
        }

        try {
            JSONObject scheduleJson = new JSONObject(profile.getSchedule());
            JSONArray scheduleArray = scheduleJson.getJSONArray("schedule");
            int workingDays = 0;
            for (int i = 0; i < scheduleArray.length(); i++) {
                JSONObject daySchedule = scheduleArray.getJSONObject(i);
                if (daySchedule.getBoolean("isWorkingDay")) {
                    workingDays++;
                }
            }
            return workingDays * 8.0;
        } catch (JSONException e) {
            Log.e(TAG, "Error getting weekly required hours", e);
            return 0.0;
        }
    }

    public double getMonthlyRequiredHours() {
        double weeklyHours = getWeeklyRequiredHours();
        return weeklyHours * 4; // Approximate 4 weeks per month
    }

    public double getYearlyRequiredHours() {
        double weeklyHours = getWeeklyRequiredHours();
        return weeklyHours * 52; // 52 weeks per year
    }

    public double getThisWeekRequiredHours() {
        return getWeeklyRequiredHours(); // Return the complete weekly hours
    }

    public double getThisWeekRequiredHours(Calendar startDate, Calendar endDate) {
        return getWeeklyRequiredHours(); // Return the complete weekly hours
    }

    private int getDayOfWeek(String day) {
        // Calendar constants: SUNDAY=1, MONDAY=2, ..., SATURDAY=7
        switch (day.toUpperCase()) {
            case "SUNDAY": return Calendar.SUNDAY;     // 1
            case "MONDAY": return Calendar.MONDAY;     // 2
            case "TUESDAY": return Calendar.TUESDAY;   // 3
            case "WEDNESDAY": return Calendar.WEDNESDAY; // 4
            case "THURSDAY": return Calendar.THURSDAY;  // 5
            case "FRIDAY": return Calendar.FRIDAY;     // 6
            case "SATURDAY": return Calendar.SATURDAY;  // 7
            default: return -1;
        }
    }

    public double getDailyCompletedHours() {
        String query = "SELECT SUM(total_time) FROM attendance WHERE date = date('now', 'localtime') AND status != '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCompletedHours(query);
    }

    public double getWeeklyCompletedHours() {
        String query = "SELECT SUM(total_time) FROM attendance WHERE date >= date('now', '-6 days') AND date <= date('now', 'localtime') AND status != '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCompletedHours(query);
    }

    public double getMonthlyCompletedHours() {
        String query = "SELECT SUM(total_time) FROM attendance WHERE date >= date('now', 'start of month') AND date <= date('now', 'localtime') AND status != '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCompletedHours(query);
    }

    public double getYearlyCompletedHours() {
        String query = "SELECT SUM(total_time) FROM attendance WHERE date >= date('now', 'start of year') AND date <= date('now', 'localtime') AND status != '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCompletedHours(query);
    }

    private double getCompletedHours(String query) {
        Log.d(TAG, "Getting completed hours...");
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(query, null);
        double hours = 0;
        if (cursor.moveToFirst()) {
            hours = cursor.getDouble(0) / 60.0; // Convert minutes to hours
        }
        cursor.close();
        Log.d(TAG, "Completed hours: " + hours);
        return hours;
    }

    public List<AttendanceRecord> getDailyAttendanceRecords() {
        String query = "SELECT * FROM attendance WHERE date = date('now', 'localtime') ORDER BY date DESC, check_in DESC";
        return getAttendanceRecords(query);
    }

    public List<AttendanceRecord> getWeeklyAttendanceRecords() {
        String query = "SELECT * FROM attendance WHERE date >= date('now', '-6 days') AND date <= date('now', 'localtime') ORDER BY date DESC, check_in DESC";
        return getAttendanceRecords(query);
    }

    public List<AttendanceRecord> getMonthlyAttendanceRecords() {
        String query = "SELECT * FROM attendance WHERE date >= date('now', 'start of month') AND date <= date('now', 'localtime') ORDER BY date DESC, check_in DESC";
        return getAttendanceRecords(query);
    }

    public List<AttendanceRecord> getYearlyAttendanceRecords() {
        String query = "SELECT * FROM attendance WHERE date >= date('now', 'start of year') AND date <= date('now', 'localtime') ORDER BY date DESC, check_in DESC";
        return getAttendanceRecords(query);
    }

    private List<AttendanceRecord> getAttendanceRecords(String query) {
        Log.d(TAG, "Getting attendance records...");
        List<AttendanceRecord> records = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(query, null);
        
        if (cursor.moveToFirst()) {
            do {
                AttendanceRecord record = new AttendanceRecord(
                    cursor.getLong(cursor.getColumnIndex("id")),
                    cursor.getString(cursor.getColumnIndex("date")),
                    cursor.getString(cursor.getColumnIndex("day")),
                    cursor.getString(cursor.getColumnIndex("check_in")),
                    cursor.getString(cursor.getColumnIndex("check_out")),
                    cursor.getLong(cursor.getColumnIndex("total_time")),
                    cursor.getString(cursor.getColumnIndex("status"))
                );
                records.add(record);
                Log.d(TAG, "Added attendance record: " + record);
            } while (cursor.moveToNext());
        }
        cursor.close();
        Log.d(TAG, "Attendance records retrieved: " + records);
        return records;
    }

    public void markAbsencesAndHolidays() {
        Log.d(TAG, "Starting markAbsencesAndHolidays...");
        SQLiteDatabase db = this.getWritableDatabase();
        UserProfile profile = getUserProfile();
        
        if (profile == null) {
            Log.d(TAG, "No user profile found");
            // Toast.makeText(context, "No user profile found", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Debug the schedule
            String scheduleStr = profile.getSchedule();
            // Toast.makeText(context, "Schedule: " + scheduleStr, Toast.LENGTH_LONG).show();
            
            if (scheduleStr == null || scheduleStr.isEmpty()) {
                // Toast.makeText(context, "No schedule set", Toast.LENGTH_SHORT).show();
                return;
            }

            JSONObject scheduleJson = new JSONObject(scheduleStr);
            
            // Check if schedule array exists
            if (!scheduleJson.has("schedule")) {
                // Toast.makeText(context, "No schedule array defined", Toast.LENGTH_SHORT).show();
                return;
            }

            JSONArray scheduleArray = scheduleJson.getJSONArray("schedule");
            if (scheduleArray.length() == 0) {
                // Toast.makeText(context, "Schedule array is empty", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Convert schedule to working days list
            List<String> workingDaysList = new ArrayList<>();
            for (int i = 0; i < scheduleArray.length(); i++) {
                JSONObject daySchedule = scheduleArray.getJSONObject(i);
                if (daySchedule.getBoolean("isWorkingDay")) {
                    workingDaysList.add(daySchedule.getString("day"));
                }
            }

            if (workingDaysList.isEmpty()) {
                // Toast.makeText(context, "No working days defined in schedule", Toast.LENGTH_SHORT).show();
                return;
            }

            // Toast.makeText(context, "Working days: " + workingDaysList.toString(), Toast.LENGTH_LONG).show();

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.getDefault());
            String currentDateStr = getCurrentDate();
            String lastMarkedDateStr = getLastMarkedDate();
            
            Log.d(TAG, "Current date: " + currentDateStr);
            Log.d(TAG, "Last marked date: " + lastMarkedDateStr);
            
            // Toast.makeText(context, 
            //     String.format("%s to %s", lastMarkedDateStr, currentDateStr), 
            //     Toast.LENGTH_LONG).show();
            
            Date currentDate = dateFormat.parse(currentDateStr);
            Date lastMarkedDate = dateFormat.parse(lastMarkedDateStr);
            
            // Debug date comparison
            long daysBetween = (currentDate.getTime() - lastMarkedDate.getTime()) / (24 * 60 * 60 * 1000);
            // Toast.makeText(context, "Days to process: " + daysBetween, Toast.LENGTH_SHORT).show();
            
            if (daysBetween <= 0) {
                // Toast.makeText(context, "No days to process - dates are equal or invalid", Toast.LENGTH_SHORT).show();
                return;
            }
            
            Calendar cal = Calendar.getInstance();
            cal.setTime(lastMarkedDate);
            cal.add(Calendar.DATE, 1); // Start from the day after last marked date
            
            int processedDays = 0;
            int markedAbsent = 0;
            
            // Process all days between last marked date and current date
            while (cal.getTime().before(currentDate)) {
                String dateStr = dateFormat.format(cal.getTime());
                String dayName = dayFormat.format(cal.getTime());
                
                processedDays++;
                // Toast.makeText(context, 
                //     String.format("Processing %s (%s)", dateStr, dayName), 
                //     Toast.LENGTH_SHORT).show();
                
                // Check if it's a working day based on the schedule
                if (workingDaysList.contains(dayName)) {
                    if (!isHoliday(dateStr)) {
                        // Check if attendance exists
                        Cursor cursor = db.query(TABLE_ATTENDANCE, null,
                                COLUMN_DATE + "=?", new String[]{dateStr},
                                null, null, null);
                                
                        if (cursor.getCount() == 0) {
                            // Mark as absent
                            insertAttendanceRecord(db, dateStr, dayName, null, null, 0, 
                                AttendanceRecord.STATUS_ABSENT);
                            markedAbsent++;
                            // Toast.makeText(context, 
                            //     String.format("Marked absent for %s (%s)", dateStr, dayName), 
                            //     Toast.LENGTH_SHORT).show();
                        }
                        cursor.close();
                    }
                }
                cal.add(Calendar.DATE, 1);
            }
            
            // Update last marked date to current date
            // setLastMarkedDate(currentDateStr);
            
            // Show summary
            String summary = String.format("Processed %d days, marked %d absences", 
                processedDays, markedAbsent);
            // Toast.makeText(context, summary, Toast.LENGTH_LONG).show();
            
        } catch (Exception e) {
            Log.e(TAG, "Error in markAbsencesAndHolidays", e);
            // Toast.makeText(context, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private long insertAttendanceRecord(SQLiteDatabase db, String date, String day, String checkIn, 
            String checkOut, long totalTime, String status) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_DATE, date);
        values.put(COLUMN_DAY, day);
        values.put(COLUMN_CHECK_IN, checkIn);
        values.put(COLUMN_CHECK_OUT, checkOut);
        values.put(COLUMN_TOTAL_TIME, totalTime);
        values.put(COLUMN_STATUS, status);
        
        return db.insert(TABLE_ATTENDANCE, null, values);
    }

    public String getCurrentDate() {
        Log.d(TAG, "Getting current date...");
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return dateFormat.format(new Date());
    }

    private void setLastMarkedDate(String date) {
        try {
            UserProfile profile = getUserProfile();
            if (profile != null) {
                JSONObject scheduleJson = new JSONObject(profile.getSchedule());
                scheduleJson.put("lastMarkedDate", date);
                
                ContentValues values = new ContentValues();
                values.put(COLUMN_SCHEDULE, scheduleJson.toString());
                
                SQLiteDatabase db = this.getWritableDatabase();
                db.update(TABLE_USER, values, COLUMN_ID + "=?", 
                    new String[]{String.valueOf(profile.getId())});
                
                Log.d(TAG, "Last marked date updated to: " + date);
                Toast.makeText(context, "Last marked date set to: " + date, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting last marked date", e);
            Toast.makeText(context, "Error setting last marked date: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public String getLastMarkedDate() {
        try {
            UserProfile profile = getUserProfile();
            if (profile != null && profile.getSchedule() != null) {
                JSONObject schedule = new JSONObject(profile.getSchedule());
                if (schedule.has("lastMarkedDate")) {
                    String lastDate = schedule.getString("lastMarkedDate");
                    Toast.makeText(context, "Last marked date from DB: " + lastDate, Toast.LENGTH_SHORT).show();
                    return lastDate;
                }
            }
            // If no last marked date, return a date far in the past
            return "2024-01-01";
        } catch (Exception e) {
            Log.e(TAG, "Error getting last marked date", e);
            Toast.makeText(context, "Error getting last marked date: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return "2024-01-01"; // Return a default date if there's an error
        }
    }

    // Stats methods for Daily counts
    public int getDailyTotalPresents() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date = date('now', 'localtime')" +
                " AND status = '" + AttendanceRecord.STATUS_PRESENT + "'";
        return getCount(query);
    }

    public int getDailyTotalAbsents() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date = date('now', 'localtime')" +
                " AND status = '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCount(query);
    }

    public int getDailyTotalHolidays() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date = date('now', 'localtime')" +
                " AND status = '" + AttendanceRecord.STATUS_HOLIDAY + "'";
        return getCount(query);
    }

    // Stats methods for Weekly counts
    public int getWeeklyTotalPresents() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date >= date('now', '-6 days')" +
                " AND date <= date('now')" +
                " AND status = '" + AttendanceRecord.STATUS_PRESENT + "'";
        return getCount(query);
    }

    public int getWeeklyTotalAbsents() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date >= date('now', '-6 days')" +
                " AND date <= date('now')" +
                " AND status = '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCount(query);
    }

    public int getWeeklyTotalHolidays() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date >= date('now', '-6 days')" +
                " AND date <= date('now')" +
                " AND status = '" + AttendanceRecord.STATUS_HOLIDAY + "'";
        return getCount(query);
    }

    // Stats methods for Monthly counts
    public int getMonthlyTotalPresents() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE strftime('%Y-%m', date) = strftime('%Y-%m', 'now')" +
                " AND status = '" + AttendanceRecord.STATUS_PRESENT + "'";
        return getCount(query);
    }

    public int getMonthlyTotalAbsents() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE strftime('%Y-%m', date) = strftime('%Y-%m', 'now')" +
                " AND status = '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCount(query);
    }

    public int getMonthlyTotalHolidays() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE strftime('%Y-%m', date) = strftime('%Y-%m', 'now')" +
                " AND status = '" + AttendanceRecord.STATUS_HOLIDAY + "'";
        return getCount(query);
    }

    // Stats methods for Yearly counts
    public int getYearlyTotalPresents() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE strftime('%Y', date) = strftime('%Y', 'now')" +
                " AND status = '" + AttendanceRecord.STATUS_PRESENT + "'";
        return getCount(query);
    }

    public int getYearlyTotalAbsents() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE strftime('%Y', date) = strftime('%Y', 'now')" +
                " AND status = '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCount(query);
    }

    public int getYearlyTotalHolidays() {
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE strftime('%Y', date) = strftime('%Y', 'now')" +
                " AND status = '" + AttendanceRecord.STATUS_HOLIDAY + "'";
        return getCount(query);
    }

    private int getCount(String query) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(query, null);
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    // Holiday management methods
    public boolean addHoliday(String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        // Check if there's any attendance record for this date
        Cursor cursor = db.query(TABLE_ATTENDANCE, null,
                COLUMN_DATE + "=?", new String[]{date},
                null, null, null);
                
        boolean hasAttendance = cursor.moveToFirst();
        cursor.close();
        
        if (hasAttendance) {
            return false; // Don't add holiday if there's any attendance record
        }
        
        // If no attendance record, add the holiday
        db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_HOLIDAY_DATE, date);
        
        try {
            long result = db.insert(TABLE_HOLIDAYS, null, values);
            return result != -1;
        } catch (Exception e) {
            Log.e(TAG, "Error adding holiday: " + e.getMessage());
            return false;
        }
    }

    public boolean removeHoliday(String date) {
        Log.d(TAG, "Removing holiday...");
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            // Remove from holidays table
            db.delete(TABLE_HOLIDAYS, COLUMN_HOLIDAY_DATE + "=?", new String[]{date});
            
            // Update any holiday records back to absent
            ContentValues values = new ContentValues();
            values.put(COLUMN_STATUS, AttendanceRecord.STATUS_ABSENT);
            db.update(TABLE_ATTENDANCE, values,
                    COLUMN_DATE + "=? AND " + COLUMN_STATUS + "=?",
                    new String[]{date, AttendanceRecord.STATUS_HOLIDAY});
            Log.d(TAG, "Holiday removed successfully");
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error removing holiday", e);
            return false;
        }
    }

    public boolean deleteHoliday(String date) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            int result = db.delete(TABLE_HOLIDAYS, COLUMN_HOLIDAY_DATE + "=?", new String[]{date});
            return result > 0;
        } catch (Exception e) {
            Log.e(TAG, "Error deleting holiday: " + e.getMessage());
            return false;
        }
    }

    public List<Holiday> getAllHolidays() {
        Log.d(TAG, "Getting all holidays...");
        List<Holiday> holidays = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        Cursor cursor = db.query(TABLE_HOLIDAYS, null, null, null, null, null,
                COLUMN_HOLIDAY_DATE + " ASC");

        if (cursor.moveToFirst()) {
            do {
                Holiday holiday = new Holiday(
                    cursor.getLong(cursor.getColumnIndex(COLUMN_HOLIDAY_ID)),
                    cursor.getString(cursor.getColumnIndex(COLUMN_HOLIDAY_DATE)),
                    cursor.getString(cursor.getColumnIndex(COLUMN_HOLIDAY_DESCRIPTION))
                );
                holidays.add(holiday);
                Log.d(TAG, "Added holiday: " + holiday);
            } while (cursor.moveToNext());
        }
        cursor.close();
        Log.d(TAG, "Holidays retrieved: " + holidays);
        return holidays;
    }

    public AttendanceRecord getTodayAttendanceRecord() {
        SQLiteDatabase db = this.getReadableDatabase();
        String currentDate = getCurrentDate();
        
        Cursor cursor = db.query(TABLE_ATTENDANCE, null,
                COLUMN_DATE + "=?", new String[]{currentDate},
                null, null, null);
                
        AttendanceRecord record = null;
        if (cursor.moveToFirst()) {
            record = new AttendanceRecord(
                cursor.getLong(cursor.getColumnIndex("id")),
                cursor.getString(cursor.getColumnIndex("date")),
                cursor.getString(cursor.getColumnIndex("day")),
                cursor.getString(cursor.getColumnIndex("check_in")),
                cursor.getString(cursor.getColumnIndex("check_out")),
                cursor.getLong(cursor.getColumnIndex("total_time")),
                cursor.getString(cursor.getColumnIndex("status"))
            );
        }
        cursor.close();
        return record;
    }

    // This Week methods
    public List<AttendanceRecord> getThisWeekAttendanceRecords(Calendar startDate, Calendar endDate) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String query = "SELECT * FROM " + TABLE_ATTENDANCE +
                " WHERE date >= '" + dateFormat.format(startDate.getTime()) + "'" +
                " AND date <= '" + dateFormat.format(endDate.getTime()) + "'" +
                " ORDER BY date DESC";
        return getAttendanceRecords(query);
    }

    public double getThisWeekCompletedHours(Calendar startDate, Calendar endDate) {
        try {
            if (startDate == null || endDate == null) {
                return 0;
            }

            String startDateStr = formatDate(startDate.getTime());
            String endDateStr = formatDate(endDate.getTime());

            String query = "SELECT SUM(" + COLUMN_TOTAL_TIME + ") FROM " + TABLE_ATTENDANCE +
                    " WHERE " + COLUMN_DATE + " BETWEEN ? AND ? " +
                    " AND " + COLUMN_STATUS + " = ?";

            SQLiteDatabase db = this.getReadableDatabase();
            Cursor cursor = db.rawQuery(query, 
                new String[]{startDateStr, endDateStr, AttendanceRecord.STATUS_PRESENT});

            double totalMinutes = 0;
            if (cursor.moveToFirst()) {
                totalMinutes = cursor.getDouble(0);
            }
            cursor.close();

            return totalMinutes / 60.0; // Convert minutes to hours
        } catch (Exception e) {
            Log.e(TAG, "Error calculating completed hours", e);
            return 0;
        }
    }

    public int getThisWeekTotalPresents(Calendar startDate, Calendar endDate) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date >= '" + dateFormat.format(startDate.getTime()) + "'" +
                " AND date <= '" + dateFormat.format(endDate.getTime()) + "'" +
                " AND status = '" + AttendanceRecord.STATUS_PRESENT + "'";
        return getCount(query);
    }

    public int getThisWeekTotalAbsents(Calendar startDate, Calendar endDate) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date >= '" + dateFormat.format(startDate.getTime()) + "'" +
                " AND date <= '" + dateFormat.format(endDate.getTime()) + "'" +
                " AND status = '" + AttendanceRecord.STATUS_ABSENT + "'";
        return getCount(query);
    }

    public int getThisWeekTotalHolidays(Calendar startDate, Calendar endDate) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String query = "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE +
                " WHERE date >= '" + dateFormat.format(startDate.getTime()) + "'" +
                " AND date <= '" + dateFormat.format(endDate.getTime()) + "'" +
                " AND status = '" + AttendanceRecord.STATUS_HOLIDAY + "'";
        return getCount(query);
    }

    // Custom Range methods
    public List<AttendanceRecord> getCustomRangeAttendanceRecords(Calendar startDate, Calendar endDate) {
        return getThisWeekAttendanceRecords(startDate, endDate); // Same implementation
    }

    public double getCustomRangeRequiredHours(Calendar startDate, Calendar endDate) {
        int workingDays = getWorkingDaysCount(startDate, endDate);
        UserProfile profile = getUserProfile();
        if (profile == null) return 0.0;
        
        double weeklyHours = profile.getWeeklyHours();
        double dailyHours = profile.getWorkingDaysPerWeek() > 0 ? 
            weeklyHours / profile.getWorkingDaysPerWeek() : 0.0;
        return workingDays * dailyHours;
    }

    public double getCustomRangeCompletedHours(Calendar startDate, Calendar endDate) {
        List<AttendanceRecord> records = getCustomRangeAttendanceRecords(startDate, endDate);
        long totalMinutes = 0;
        
        for (AttendanceRecord record : records) {
            if (AttendanceRecord.STATUS_PRESENT.equals(record.getStatus())) {
                totalMinutes += record.getTotalTime();
            }
        }
        
        return totalMinutes / 60.0;
    }

    public double getCustomRangeAverageHours(Calendar startDate, Calendar endDate) {
        List<AttendanceRecord> records = getCustomRangeAttendanceRecords(startDate, endDate);
        long totalMinutes = 0;
        int presentDays = 0;
        
        for (AttendanceRecord record : records) {
            if (AttendanceRecord.STATUS_PRESENT.equals(record.getStatus())) {
                totalMinutes += record.getTotalTime();
                presentDays++;
            }
        }
        
        return presentDays > 0 ? (totalMinutes / 60.0) / presentDays : 0.0;
    }

    public int getCustomRangeTotalPresents(Calendar startDate, Calendar endDate) {
        List<AttendanceRecord> records = getCustomRangeAttendanceRecords(startDate, endDate);
        int count = 0;
        for (AttendanceRecord record : records) {
            if (AttendanceRecord.STATUS_PRESENT.equals(record.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int getCustomRangeTotalAbsents(Calendar startDate, Calendar endDate) {
        List<AttendanceRecord> records = getCustomRangeAttendanceRecords(startDate, endDate);
        int count = 0;
        for (AttendanceRecord record : records) {
            if (AttendanceRecord.STATUS_ABSENT.equals(record.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int getCustomRangeTotalHolidays(Calendar startDate, Calendar endDate) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar temp = Calendar.getInstance();
        temp.setTime(startDate.getTime());
        int count = 0;
        
        while (!temp.after(endDate)) {
            String dateStr = dateFormat.format(temp.getTime());
            if (isHoliday(dateStr)) {
                count++;
            }
            temp.add(Calendar.DATE, 1);
        }
        
        return count;
    }

    private String formatDate(Date date) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return dateFormat.format(date);
    }

    public boolean isHoliday(String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_HOLIDAYS,
                new String[]{COLUMN_HOLIDAY_DATE},
                COLUMN_HOLIDAY_DATE + " = ?",
                new String[]{date},
                null, null, null);
        boolean isHoliday = cursor.moveToFirst();
        cursor.close();
        return isHoliday;
    }

    public boolean isWorkingDay(Calendar date) {
        // First check if it's a holiday
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String dateStr = dateFormat.format(date.getTime());
        if (isHoliday(dateStr)) {
            return false;
        }

        // Get user's schedule
        UserProfile profile = getUserProfile();
        if (profile == null) {
            return false; // Not a working day if no profile exists
        }

        String schedule = profile.getSchedule();
        if (TextUtils.isEmpty(schedule)) {
            return false; // Not a working day if no schedule
        }

        try {
            JSONObject scheduleJson = new JSONObject(schedule);
            JSONArray scheduleArray = scheduleJson.getJSONArray("schedule");

            // Get day of week (1 = Sunday, 2 = Monday, ..., 7 = Saturday)
            int dayOfWeek = date.get(Calendar.DAY_OF_WEEK);
            String[] days = {"SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"};
            String currentDay = days[dayOfWeek - 1];

            // Check if this day is marked as a working day in the schedule
            for (int i = 0; i < scheduleArray.length(); i++) {
                JSONObject daySchedule = scheduleArray.getJSONObject(i);
                if (daySchedule.getString("day").equals(currentDay)) {
                    return daySchedule.getBoolean("isWorkingDay");
                }
            }
            return false; // If day not found in schedule, assume it's not a working day
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing schedule JSON", e);
            return false; // Not a working day on error
        }
    }

    public int getWorkingDaysCount(Calendar startDate, Calendar endDate) {
        if (startDate == null || endDate == null) {
            Log.e(TAG, "getWorkingDaysCount: startDate or endDate is null");
            return 0;
        }

        UserProfile profile = getUserProfile();
        if (profile == null || profile.getSchedule() == null) {
            Log.e(TAG, "getWorkingDaysCount: profile or schedule is null");
            return 0;
        }

        try {
            JSONObject scheduleJson = new JSONObject(profile.getSchedule());
            Log.d(TAG, "Full schedule JSON: " + scheduleJson.toString(2));
            
            JSONArray scheduleArray = scheduleJson.getJSONArray("schedule");
            int workingDays = 0;
            Calendar currentDate = (Calendar) startDate.clone();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            
            Log.d(TAG, "Calculating working days from " + sdf.format(startDate.getTime()) + 
                      " to " + sdf.format(endDate.getTime()));
            
            // First, log all working days in schedule
            for (int i = 0; i < scheduleArray.length(); i++) {
                JSONObject daySchedule = scheduleArray.getJSONObject(i);
                Log.d(TAG, String.format("Schedule: %s is working day: %b", 
                    daySchedule.getString("day"), daySchedule.getBoolean("isWorkingDay")));
            }
            
            while (!currentDate.after(endDate)) {
                int currentDayOfWeek = currentDate.get(Calendar.DAY_OF_WEEK);
                boolean isWorkingDayInSchedule = false;
                
                Log.d(TAG, String.format("Checking %s (day of week: %d)", 
                    sdf.format(currentDate.getTime()), currentDayOfWeek));
                
                for (int i = 0; i < scheduleArray.length(); i++) {
                    JSONObject daySchedule = scheduleArray.getJSONObject(i);
                    String day = daySchedule.getString("day");
                    int scheduleDayOfWeek = getDayOfWeek(day);
                    boolean isWorkingDay = daySchedule.getBoolean("isWorkingDay");
                    
                    Log.d(TAG, String.format("  Comparing with %s (day %d, working: %b)", 
                        day, scheduleDayOfWeek, isWorkingDay));
                    
                    if (scheduleDayOfWeek == currentDayOfWeek && isWorkingDay) {
                        isWorkingDayInSchedule = true;
                        break;
                    }
                }
                
                String dateStr = sdf.format(currentDate.getTime());
                boolean isHoliday = isHoliday(dateStr);
                
                Log.d(TAG, String.format("  Result: Working Day: %b, Holiday: %b", 
                    isWorkingDayInSchedule, isHoliday));
                
                if (isWorkingDayInSchedule && !isHoliday) {
                    workingDays++;
                }
                
                currentDate.add(Calendar.DATE, 1);
            }
            
            Log.d(TAG, "Total working days: " + workingDays);
            return workingDays;
        } catch (JSONException e) {
            Log.e(TAG, "Error calculating working days", e);
            return 0;
        }
    }

    public int getDailyWorkingDays() {
        Calendar today = Calendar.getInstance();
        return getWorkingDaysCount(today, today);
    }

    public int getWeeklyWorkingDays() {
        Calendar startDate = Calendar.getInstance();
        startDate.add(Calendar.DATE, -6); // Last 7 days
        Calendar endDate = Calendar.getInstance();
        return getWorkingDaysCount(startDate, endDate);
    }

    public int getThisWeekWorkingDays(Calendar startDate, Calendar endDate) {
        return getWorkingDaysCount(startDate, endDate);
    }

    public int getCustomRangeWorkingDays(Calendar startDate, Calendar endDate) {
        return getWorkingDaysCount(startDate, endDate);
    }

    public int getWeekWorkingDays() {
        UserProfile profile = getUserProfile();
        if (profile == null || profile.getSchedule() == null) {
            return 0;
        }

        try {
            JSONObject scheduleJson = new JSONObject(profile.getSchedule());
            JSONArray scheduleArray = scheduleJson.getJSONArray("schedule");
            
            // Count working days from schedule
            int workingDays = 0;
            for (int i = 0; i < scheduleArray.length(); i++) {
                JSONObject daySchedule = scheduleArray.getJSONObject(i);
                if (daySchedule.getBoolean("isWorkingDay")) {
                    workingDays++;
                }
            }

            // Subtract holidays in current week
            Calendar startOfWeek = Calendar.getInstance();
            startOfWeek.set(Calendar.DAY_OF_WEEK, startOfWeek.getFirstDayOfWeek());
            Calendar endOfWeek = (Calendar) startOfWeek.clone();
            endOfWeek.add(Calendar.DATE, 6);

            String startDate = formatDate(startOfWeek.getTime());
            String endDate = formatDate(endOfWeek.getTime());

            SQLiteDatabase db = this.getReadableDatabase();
            String query = "SELECT COUNT(*) FROM " + TABLE_HOLIDAYS + 
                          " WHERE date >= ? AND date <= ?";
            Cursor cursor = db.rawQuery(query, new String[]{startDate, endDate});
            
            if (cursor.moveToFirst()) {
                int holidays = cursor.getInt(0);
                workingDays = Math.max(0, workingDays - holidays);
            }
            cursor.close();
            
            return workingDays;
        } catch (JSONException e) {
            Log.e(TAG, "Error getting working days from schedule", e);
            return 0;
        }
    }

    public List<String> getAllHolidayDates() {
        List<String> holidays = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        try {
            Cursor cursor = db.query(TABLE_HOLIDAYS,
                    new String[]{COLUMN_HOLIDAY_DATE},
                    null, null, null, null,
                    COLUMN_HOLIDAY_DATE + " DESC");
            
            while (cursor.moveToNext()) {
                holidays.add(cursor.getString(cursor.getColumnIndex(COLUMN_HOLIDAY_DATE)));
            }
            cursor.close();
        } catch (Exception e) {
            Log.e(TAG, "Error getting holidays: " + e.getMessage());
        }
        
        return holidays;
    }

    public int getHolidayCount(Calendar startDate, Calendar endDate) {
        SQLiteDatabase db = this.getReadableDatabase();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String startDateStr = dateFormat.format(startDate.getTime());
        String endDateStr = dateFormat.format(endDate.getTime());
        
        int count = 0;
        try {
            String query = "SELECT COUNT(*) FROM " + TABLE_HOLIDAYS + 
                          " WHERE date(" + COLUMN_HOLIDAY_DATE + ") >= date(?) " +
                          " AND date(" + COLUMN_HOLIDAY_DATE + ") <= date(?)";
            
            Cursor cursor = db.rawQuery(query, new String[]{startDateStr, endDateStr});
            
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
            cursor.close();
            Log.d(TAG, "Holiday count for " + startDateStr + " to " + endDateStr + ": " + count);
        } catch (Exception e) {
            Log.e(TAG, "Error getting holiday count: " + e.getMessage());
        }
        
        return count;
    }
}
