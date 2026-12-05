package com.meditrack.model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;

/**
 * HealthActivity represents a unified user action/event across different modules
 * (medical records, uploaded documents, appointments, medicines) for dashboard activity tracking.
 */
public class HealthActivity implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TYPE_RECORD = "RECORD";
    public static final String TYPE_DOCUMENT = "DOCUMENT";
    public static final String TYPE_APPOINTMENT = "APPOINTMENT";
    public static final String TYPE_MEDICINE = "MEDICINE";

    private String type;
    private String title;
    private String description;
    private Timestamp timestamp;

    public HealthActivity() {
    }

    public HealthActivity(String type, String title, String description, Timestamp timestamp) {
        this.type = type;
        this.title = title;
        this.description = description;
        this.timestamp = timestamp;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Timestamp getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }

    public String getFormattedDate() {
        if (timestamp == null) {
            return "-";
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a");
            return sdf.format(timestamp);
        } catch (Exception e) {
            return timestamp.toString();
        }
    }

    public String getIcon() {
        if (TYPE_RECORD.equalsIgnoreCase(type)) {
            return "&#x1F4CB;"; // Clipboard
        } else if (TYPE_DOCUMENT.equalsIgnoreCase(type)) {
            return "&#x1F4C1;"; // File folder
        } else if (TYPE_APPOINTMENT.equalsIgnoreCase(type)) {
            return "&#x1F4C5;"; // Calendar
        } else if (TYPE_MEDICINE.equalsIgnoreCase(type)) {
            return "&#x1F48A;"; // Pill
        }
        return "&#x2714;";
    }

    public String getBadgeClass() {
        if (TYPE_RECORD.equalsIgnoreCase(type)) {
            return "badge-primary";
        } else if (TYPE_DOCUMENT.equalsIgnoreCase(type)) {
            return "badge-success";
        } else if (TYPE_APPOINTMENT.equalsIgnoreCase(type)) {
            return "badge-warning";
        } else if (TYPE_MEDICINE.equalsIgnoreCase(type)) {
            return "badge-info";
        }
        return "badge-secondary";
    }

    public String getTypeDisplayName() {
        if (TYPE_RECORD.equalsIgnoreCase(type)) {
            return "Medical Record";
        } else if (TYPE_DOCUMENT.equalsIgnoreCase(type)) {
            return "Document Upload";
        } else if (TYPE_APPOINTMENT.equalsIgnoreCase(type)) {
            return "Doctor Appointment";
        } else if (TYPE_MEDICINE.equalsIgnoreCase(type)) {
            return "Medicine Added";
        }
        return type;
    }
}
