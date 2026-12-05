package com.meditrack.model;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * MedicationLog records a single daily dose instance for a medicine schedule.
 * Status values: PENDING, TAKEN, MISSED.
 */
public class MedicationLog implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME_12H = DateTimeFormatter.ofPattern("hh:mm a");

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_TAKEN = "TAKEN";
    public static final String STATUS_MISSED = "MISSED";

    private int logId;
    private int scheduleId;
    private Date logDate;
    private String status = STATUS_PENDING;
    private Timestamp markedAt;
    private Timestamp createdAt;

    // Joined fields from medicine & schedule for easy JSP display
    private int medicineId;
    private String medicineName;
    private String dosage;
    private String instructions;
    private Time scheduledTime;

    public MedicationLog() {
    }

    public MedicationLog(int scheduleId, Date logDate, String status) {
        this.scheduleId = scheduleId;
        this.logDate = logDate;
        this.status = (status != null) ? status : STATUS_PENDING;
    }

    public MedicationLog(int logId, int scheduleId, Date logDate, String status,
                         Timestamp markedAt, Timestamp createdAt) {
        this.logId = logId;
        this.scheduleId = scheduleId;
        this.logDate = logDate;
        this.status = (status != null) ? status : STATUS_PENDING;
        this.markedAt = markedAt;
        this.createdAt = createdAt;
    }

    public int getLogId() {
        return logId;
    }

    public void setLogId(int logId) {
        this.logId = logId;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(int scheduleId) {
        this.scheduleId = scheduleId;
    }

    public Date getLogDate() {
        return logDate;
    }

    public void setLogDate(Date logDate) {
        this.logDate = logDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getMarkedAt() {
        return markedAt;
    }

    public void setMarkedAt(Timestamp markedAt) {
        this.markedAt = markedAt;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(int medicineId) {
        this.medicineId = medicineId;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public void setMedicineName(String medicineName) {
        this.medicineName = medicineName;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public Time getScheduledTime() {
        return scheduledTime;
    }

    public void setScheduledTime(Time scheduledTime) {
        this.scheduledTime = scheduledTime;
    }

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

    public boolean isPending() {
        return STATUS_PENDING.equalsIgnoreCase(status);
    }

    public boolean isTaken() {
        return STATUS_TAKEN.equalsIgnoreCase(status);
    }

    public boolean isMissed() {
        return STATUS_MISSED.equalsIgnoreCase(status);
    }

    @Override
    public String toString() {
        return "MedicationLog{" +
                "logId=" + logId +
                ", scheduleId=" + scheduleId +
                ", logDate=" + logDate +
                ", status='" + status + '\'' +
                ", medicineName='" + medicineName + '\'' +
                '}';
    }
}
