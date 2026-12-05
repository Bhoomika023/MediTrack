package com.meditrack.model;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * MedicalDocument represents an uploaded medical file (Prescription, Lab Report, Scan, etc.).
 * May exist independently or be linked to an existing MedicalRecord.
 */
public class MedicalDocument implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TYPE_PRESCRIPTION = "Prescription";
    public static final String TYPE_BLOOD_TEST = "Blood Test Report";
    public static final String TYPE_LAB_REPORT = "Laboratory Report";
    public static final String TYPE_XRAY = "X-Ray Report";
    public static final String TYPE_SCAN = "MRI / CT Scan";
    public static final String TYPE_DISCHARGE = "Discharge Summary";
    public static final String TYPE_CERTIFICATE = "Medical Certificate";
    public static final String TYPE_OTHER = "Other Medical Document";

    private int documentId;
    private int userId;
    private Integer recordId; // Nullable if standalone
    private String originalFilename;
    private String storedFilename;
    private String documentType;
    private String contentType;
    private long fileSize;
    private String description;
    private Timestamp uploadedAt;

    // Joined attribute from medical_records for display
    private String conditionName;

    public MedicalDocument() {
    }

    public MedicalDocument(int userId, Integer recordId, String originalFilename,
                           String storedFilename, String documentType, String contentType,
                           long fileSize, String description) {
        this.userId = userId;
        this.recordId = recordId;
        this.originalFilename = originalFilename;
        this.storedFilename = storedFilename;
        this.documentType = documentType;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.description = description;
    }

    public MedicalDocument(int documentId, int userId, Integer recordId, String originalFilename,
                           String storedFilename, String documentType, String contentType,
                           long fileSize, String description, Timestamp uploadedAt) {
        this.documentId = documentId;
        this.userId = userId;
        this.recordId = recordId;
        this.originalFilename = originalFilename;
        this.storedFilename = storedFilename;
        this.documentType = documentType;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.description = description;
        this.uploadedAt = uploadedAt;
    }

    public int getDocumentId() {
        return documentId;
    }

    public void setDocumentId(int documentId) {
        this.documentId = documentId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public Integer getRecordId() {
        return recordId;
    }

    public void setRecordId(Integer recordId) {
        this.recordId = recordId;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public String getStoredFilename() {
        return storedFilename;
    }

    public void setStoredFilename(String storedFilename) {
        this.storedFilename = storedFilename;
    }

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Timestamp getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(Timestamp uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public String getConditionName() {
        return conditionName;
    }

    public void setConditionName(String conditionName) {
        this.conditionName = conditionName;
    }

    public boolean isAttachedToRecord() {
        return recordId != null && recordId > 0;
    }

    public boolean isPdf() {
        return "application/pdf".equalsIgnoreCase(contentType) ||
                (originalFilename != null && originalFilename.toLowerCase().endsWith(".pdf"));
    }

    public boolean isImage() {
        return (contentType != null && contentType.startsWith("image/")) ||
                (originalFilename != null && (
                        originalFilename.toLowerCase().endsWith(".jpg") ||
                        originalFilename.toLowerCase().endsWith(".jpeg") ||
                        originalFilename.toLowerCase().endsWith(".png")));
    }

    /**
     * Formats the file size in user-friendly units (B, KB, MB).
     */
    public String getFormattedFileSize() {
        if (fileSize < 1024) {
            return fileSize + " B";
        } else if (fileSize < 1024 * 1024) {
            return String.format(java.util.Locale.US, "%.1f KB", fileSize / 1024.0);
        } else {
            return String.format(java.util.Locale.US, "%.2f MB", fileSize / (1024.0 * 1024.0));
        }
    }

    @Override
    public String toString() {
        return "MedicalDocument{" +
                "documentId=" + documentId +
                ", userId=" + userId +
                ", recordId=" + recordId +
                ", originalFilename='" + originalFilename + '\'' +
                ", documentType='" + documentType + '\'' +
                ", fileSize=" + fileSize +
                '}';
    }
}
