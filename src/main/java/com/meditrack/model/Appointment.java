package com.meditrack.model;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Appointment represents a scheduled, completed, or cancelled doctor consultation.
 */
public class Appointment implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME_12H = DateTimeFormatter.ofPattern("hh:mm a");

    public static final String STATUS_SCHEDULED = "SCHEDULED";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    private int appointmentId;
    private int userId;
    private String doctorName;
    private String specialization;
    private String hospitalName;
    private Date appointmentDate;
    private Time appointmentTime;
    private String reason;
    private String notes;
    private String status = STATUS_SCHEDULED;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public Appointment() {
    }

    public Appointment(int userId, String doctorName, String specialization, String hospitalName,
                       Date appointmentDate, Time appointmentTime, String reason, String notes, String status) {
        this.userId = userId;
        this.doctorName = doctorName;
        this.specialization = specialization;
        this.hospitalName = hospitalName;
        this.appointmentDate = appointmentDate;
        this.appointmentTime = appointmentTime;
        this.reason = reason;
        this.notes = notes;
        this.status = (status != null) ? status : STATUS_SCHEDULED;
    }

    public Appointment(int appointmentId, int userId, String doctorName, String specialization,
                       String hospitalName, Date appointmentDate, Time appointmentTime,
                       String reason, String notes, String status, Timestamp createdAt, Timestamp updatedAt) {
        this.appointmentId = appointmentId;
        this.userId = userId;
        this.doctorName = doctorName;
        this.specialization = specialization;
        this.hospitalName = hospitalName;
        this.appointmentDate = appointmentDate;
        this.appointmentTime = appointmentTime;
        this.reason = reason;
        this.notes = notes;
        this.status = (status != null) ? status : STATUS_SCHEDULED;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(int appointmentId) {
        this.appointmentId = appointmentId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName;
    }

    public Date getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(Date appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public Time getAppointmentTime() {
        return appointmentTime;
    }

    public void setAppointmentTime(Time appointmentTime) {
        this.appointmentTime = appointmentTime;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isScheduled() {
        return STATUS_SCHEDULED.equalsIgnoreCase(status);
    }

    public boolean isCompleted() {
        return STATUS_COMPLETED.equalsIgnoreCase(status);
    }

    public boolean isCancelled() {
        return STATUS_CANCELLED.equalsIgnoreCase(status);
    }

    /**
     * Formats the appointment time into 12-hour AM/PM format (e.g. "10:30 AM").
     */
    public String getFormattedTime() {
        if (appointmentTime == null) {
            return "";
        }
        try {
            LocalTime lt = appointmentTime.toLocalTime();
            return lt.format(TIME_12H).toUpperCase(Locale.ENGLISH);
        } catch (Exception e) {
            return appointmentTime.toString().substring(0, 5);
        }
    }

    /**
     * Returns 24-hour HH:mm string for HTML &lt;input type="time"&gt;.
     */
    public String getRawTimeString() {
        if (appointmentTime == null) {
            return "";
        }
        String s = appointmentTime.toString();
        return (s.length() >= 5) ? s.substring(0, 5) : s;
    }

    /**
     * Evaluates whether this appointment is upcoming relative to provided current date and time.
     */
    public boolean isUpcoming(LocalDate today, LocalTime now) {
        if (!isScheduled() || appointmentDate == null || appointmentTime == null) {
            return false;
        }
        LocalDate apptDate = appointmentDate.toLocalDate();
        if (apptDate.isAfter(today)) {
            return true;
        }
        if (apptDate.isEqual(today)) {
            LocalTime apptTime = appointmentTime.toLocalTime();
            return !apptTime.isBefore(now);
        }
        return false;
    }

    @Override
    public String toString() {
        return "Appointment{" +
                "appointmentId=" + appointmentId +
                ", userId=" + userId +
                ", doctorName='" + doctorName + '\'' +
                ", appointmentDate=" + appointmentDate +
                ", appointmentTime=" + appointmentTime +
                ", status='" + status + '\'' +
                '}';
    }
}
