package com.meditrack.model;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * MedicalRecord represents a single health consultation or illness history entry.
 * Belongs strictly to an authenticated User.
 */
public class MedicalRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private int recordId;
    private int userId;
    private String conditionName;
    private String diagnosis;
    private String treatment;
    private String doctorName;
    private String hospitalName;
    private Date visitDate;
    private String notes;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Attached documents linked to this medical record (Stage 7)
    private List<MedicalDocument> attachedDocuments = new ArrayList<>();

    public MedicalRecord() {
    }

    public MedicalRecord(int userId, String conditionName, String diagnosis, String treatment,
                         String doctorName, String hospitalName, Date visitDate, String notes) {
        this.userId = userId;
        this.conditionName = conditionName;
        this.diagnosis = diagnosis;
        this.treatment = treatment;
        this.doctorName = doctorName;
        this.hospitalName = hospitalName;
        this.visitDate = visitDate;
        this.notes = notes;
    }

    public MedicalRecord(int recordId, int userId, String conditionName, String diagnosis,
                         String treatment, String doctorName, String hospitalName,
                         Date visitDate, String notes, Timestamp createdAt, Timestamp updatedAt) {
        this.recordId = recordId;
        this.userId = userId;
        this.conditionName = conditionName;
        this.diagnosis = diagnosis;
        this.treatment = treatment;
        this.doctorName = doctorName;
        this.hospitalName = hospitalName;
        this.visitDate = visitDate;
        this.notes = notes;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getRecordId() {
        return recordId;
    }

    public void setRecordId(int recordId) {
        this.recordId = recordId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getConditionName() {
        return conditionName;
    }

    public void setConditionName(String conditionName) {
        this.conditionName = conditionName;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getTreatment() {
        return treatment;
    }

    public void setTreatment(String treatment) {
        this.treatment = treatment;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName;
    }

    public Date getVisitDate() {
        return visitDate;
    }

    public void setVisitDate(Date visitDate) {
        this.visitDate = visitDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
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

    public List<MedicalDocument> getAttachedDocuments() {
        return attachedDocuments;
    }

    public void setAttachedDocuments(List<MedicalDocument> attachedDocuments) {
        this.attachedDocuments = (attachedDocuments != null) ? attachedDocuments : new ArrayList<>();
    }

    @Override
    public String toString() {
        return "MedicalRecord{" +
                "recordId=" + recordId +
                ", userId=" + userId +
                ", conditionName='" + conditionName + '\'' +
                ", visitDate=" + visitDate +
                ", doctorName='" + doctorName + '\'' +
                '}';
    }
}
