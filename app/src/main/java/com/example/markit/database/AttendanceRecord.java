package com.example.markit.database;

public class AttendanceRecord {
    public static final String STATUS_PRESENT = "Present";
    public static final String STATUS_ABSENT = "Absent";
    public static final String STATUS_HOLIDAY = "Holiday";

    private long id;
    private String date;
    private String day;
    private String checkIn;
    private String checkOut;
    private long totalTime; // in minutes
    private String status;

    public AttendanceRecord(long id, String date, String day, String checkIn, String checkOut, long totalTime, String status) {
        this.id = id;
        this.date = date;
        this.day = day;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.totalTime = totalTime;
        this.status = status;
    }

    // Constructor for holiday records
    public AttendanceRecord() {
        this.id = -1;
        this.totalTime = 0;
        this.checkIn = null;
        this.checkOut = null;
        this.status = STATUS_HOLIDAY;
    }

    public void setDate(String date) { this.date = date; }
    public void setDay(String day) { this.day = day; }
    public void setStatus(String status) { this.status = status; }

    public long getId() { return id; }
    public String getDate() { return date; }
    public String getDay() { return day; }
    public String getCheckIn() { return checkIn; }
    public String getCheckOut() { return checkOut; }
    public long getTotalTime() { return totalTime; }
    public String getStatus() { return status; }

    public String getFormattedTotalTime() {
        long hours = totalTime / 60;
        long minutes = totalTime % 60;
        return String.format("%02d:%02d", hours, minutes);
    }
}
