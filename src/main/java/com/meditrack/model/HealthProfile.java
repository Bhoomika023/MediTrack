package com.meditrack.model;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.Locale;

/**
 * HealthProfile represents a user's personal medical and contact profile.
 * Every profile is uniquely associated with a single User (1:1 relationship).
 *
 * Accepted measurement ranges for informational BMI calculation:
 * - Height: 30.0 to 300.0 cm
 * - Weight: 1.0 to 500.0 kg
 */
public class HealthProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final double MIN_HEIGHT_CM = 30.0;
    public static final double MAX_HEIGHT_CM = 300.0;
    public static final double MIN_WEIGHT_KG = 1.0;
    public static final double MAX_WEIGHT_KG = 500.0;

    private int profileId;
    private int userId;
    private String fullName;
    private Date dateOfBirth;
    private String gender;
    private String bloodGroup;
    private String phone;
    private String emergencyContactName;
    private String emergencyContactNumber;
    private String allergies;
    private String existingConditions;
    private Double heightCm;
    private Double weightKg;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public HealthProfile() {
    }

    public HealthProfile(int userId, String fullName, Date dateOfBirth, String gender,
                         String bloodGroup, String phone, String emergencyContactName,
                         String emergencyContactNumber, String allergies, String existingConditions) {
        this.userId = userId;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.bloodGroup = bloodGroup;
        this.phone = phone;
        this.emergencyContactName = emergencyContactName;
        this.emergencyContactNumber = emergencyContactNumber;
        this.allergies = allergies;
        this.existingConditions = existingConditions;
    }

    public HealthProfile(int profileId, int userId, String fullName, Date dateOfBirth,
                         String gender, String bloodGroup, String phone,
                         String emergencyContactName, String emergencyContactNumber,
                         String allergies, String existingConditions,
                         Timestamp createdAt, Timestamp updatedAt) {
        this.profileId = profileId;
        this.userId = userId;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.bloodGroup = bloodGroup;
        this.phone = phone;
        this.emergencyContactName = emergencyContactName;
        this.emergencyContactNumber = emergencyContactNumber;
        this.allergies = allergies;
        this.existingConditions = existingConditions;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getProfileId() {
        return profileId;
    }

    public void setProfileId(int profileId) {
        this.profileId = profileId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Date getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(Date dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getBloodGroup() {
        return bloodGroup;
    }

    public void setBloodGroup(String bloodGroup) {
        this.bloodGroup = bloodGroup;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmergencyContactName() {
        return emergencyContactName;
    }

    public void setEmergencyContactName(String emergencyContactName) {
        this.emergencyContactName = emergencyContactName;
    }

    public String getEmergencyContactNumber() {
        return emergencyContactNumber;
    }

    public void setEmergencyContactNumber(String emergencyContactNumber) {
        this.emergencyContactNumber = emergencyContactNumber;
    }

    public String getAllergies() {
        return allergies;
    }

    public void setAllergies(String allergies) {
        this.allergies = allergies;
    }

    public String getExistingConditions() {
        return existingConditions;
    }

    public void setExistingConditions(String existingConditions) {
        this.existingConditions = existingConditions;
    }

    public Double getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(Double heightCm) {
        this.heightCm = heightCm;
    }

    public Double getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(Double weightKg) {
        this.weightKg = weightKg;
    }

    /**
     * Dynamically calculates BMI from height (cm) and weight (kg).
     * Formula: weight (kg) / (height (m) * height (m)).
     *
     * @return calculated BMI, or null if height or weight is missing or non-positive
     */
    public Double getBmi() {
        if (heightCm == null || weightKg == null || heightCm <= 0 || weightKg <= 0) {
            return null;
        }
        double heightMeters = heightCm / 100.0;
        if (heightMeters <= 0) {
            return null;
        }
        return weightKg / (heightMeters * heightMeters);
    }

    /**
     * Returns true when both positive height and weight are available for BMI calculation.
     */
    public boolean hasBmiData() {
        return getBmi() != null;
    }

    /**
     * Formats calculated BMI to one decimal place, or returns "Not available".
     */
    public String getFormattedBmi() {
        Double bmi = getBmi();
        if (bmi == null) {
            return "Not available";
        }
        return String.format(Locale.US, "%.1f", bmi);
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

    @Override
    public String toString() {
        return "HealthProfile{" +
                "profileId=" + profileId +
                ", userId=" + userId +
                ", fullName='" + fullName + '\'' +
                ", bloodGroup='" + bloodGroup + '\'' +
                ", phone='" + phone + '\'' +
                '}';
    }
}
