package com.meditrack.model;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Medicine represents a prescribed or regular medication for a user.
 */
public class Medicine implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_DISCONTINUED = "DISCONTINUED";

    private int medicineId;
    private int userId;
    private String medicineName;
    private String dosage;
    private String instructions;
    private Date startDate;
    private Date endDate;
    private String status = STATUS_ACTIVE;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Attached daily schedules
    private List<MedicineSchedule> schedules = new ArrayList<>();

    public Medicine() {
    }

    public Medicine(int userId, String medicineName, String dosage, String instructions,
                    Date startDate, Date endDate, String status) {
        this.userId = userId;
        this.medicineName = medicineName;
        this.dosage = dosage;
        this.instructions = instructions;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = (status != null) ? status : STATUS_ACTIVE;
    }

    public Medicine(int medicineId, int userId, String medicineName, String dosage,
                    String instructions, Date startDate, Date endDate, String status,
                    Timestamp createdAt, Timestamp updatedAt) {
        this.medicineId = medicineId;
        this.userId = userId;
        this.medicineName = medicineName;
        this.dosage = dosage;
        this.instructions = instructions;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = (status != null) ? status : STATUS_ACTIVE;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(int medicineId) {
        this.medicineId = medicineId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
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

    public Date getStartDate() {
        return startDate;
    }

    public void setStartDate(Date startDate) {
        this.startDate = startDate;
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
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

    public List<MedicineSchedule> getSchedules() {
        return schedules;
    }

    public void setSchedules(List<MedicineSchedule> schedules) {
        this.schedules = (schedules != null) ? schedules : new ArrayList<>();
    }

    public String getFormattedSchedules() {
        if (schedules == null || schedules.isEmpty()) {
            return "None set";
        }
        StringBuilder sb = new StringBuilder();
        for (MedicineSchedule s : schedules) {
            if (s != null && s.isActive()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(s.getFormattedTime());
            }
        }
        return sb.length() > 0 ? sb.toString() : "None set";
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equalsIgnoreCase(status);
    }

    public boolean isCompleted() {
        return STATUS_COMPLETED.equalsIgnoreCase(status);
    }

    public boolean isDiscontinued() {
        return STATUS_DISCONTINUED.equalsIgnoreCase(status);
    }

    @Override
    public String toString() {
        return "Medicine{" +
                "medicineId=" + medicineId +
                ", userId=" + userId +
                ", medicineName='" + medicineName + '\'' +
                ", dosage='" + dosage + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}

