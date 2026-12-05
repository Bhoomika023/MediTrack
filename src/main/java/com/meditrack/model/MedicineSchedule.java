package com.meditrack.model;

import java.io.Serializable;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * MedicineSchedule represents a scheduled daily time for a medicine.
 */
public class MedicineSchedule implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME_12H = DateTimeFormatter.ofPattern("hh:mm a");

    private int scheduleId;
    private int medicineId;
    private Time scheduledTime;
    private boolean active = true;
    private Timestamp createdAt;

    public MedicineSchedule() {
    }

    public MedicineSchedule(int medicineId, Time scheduledTime, boolean active) {
        this.medicineId = medicineId;
        this.scheduledTime = scheduledTime;
        this.active = active;
    }

    public MedicineSchedule(int scheduleId, int medicineId, Time scheduledTime, boolean active, Timestamp createdAt) {
        this.scheduleId = scheduleId;
        this.medicineId = medicineId;
        this.scheduledTime = scheduledTime;
        this.active = active;
        this.createdAt = createdAt;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(int scheduleId) {
        this.scheduleId = scheduleId;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(int medicineId) {
        this.medicineId = medicineId;
    }

    public Time getScheduledTime() {
        return scheduledTime;
    }

    public void setScheduledTime(Time scheduledTime) {
        this.scheduledTime = scheduledTime;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Formats the scheduled time into user-friendly 12-hour AM/PM format (e.g. "09:00 AM").
     */
    public String getFormattedTime() {
        if (scheduledTime == null) {
            return "";
        }
        try {
            LocalTime lt = scheduledTime.toLocalTime();
            return lt.format(TIME_12H).toUpperCase(Locale.ENGLISH);
        } catch (Exception e) {
            return scheduledTime.toString().substring(0, 5);
        }
    }

    /**
     * Returns 24-hour HH:mm string for HTML &lt;input type="time"&gt;.
     */
    public String getRawTimeString() {
        if (scheduledTime == null) {
            return "";
        }
        String s = scheduledTime.toString();
        return (s.length() >= 5) ? s.substring(0, 5) : s;
    }

    @Override
    public String toString() {
        return "MedicineSchedule{" +
                "scheduleId=" + scheduleId +
                ", medicineId=" + medicineId +
                ", scheduledTime=" + scheduledTime +
                ", active=" + active +
                '}';
    }
}
