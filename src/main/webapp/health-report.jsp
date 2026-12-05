<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.User" %>
<%@ page import="com.meditrack.model.HealthProfile" %>
<%@ page import="com.meditrack.model.MedicalRecord" %>
<%@ page import="com.meditrack.model.Medicine" %>
<%@ page import="com.meditrack.model.Appointment" %>
<%@ page import="com.meditrack.model.MedicalDocument" %>
<%@ page import="com.meditrack.dao.HealthAnalyticsDAO.AdherenceStats" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Locale" %>
<%
    User currentUser = (User) request.getAttribute("currentUser");
    if (currentUser == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    HealthProfile profile = (HealthProfile) request.getAttribute("healthProfile");
    List<MedicalRecord> records = (List<MedicalRecord>) request.getAttribute("records");
    List<Medicine> medicines = (List<Medicine>) request.getAttribute("medicines");
    List<Appointment> appointments = (List<Appointment>) request.getAttribute("appointments");
    List<MedicalDocument> documents = (List<MedicalDocument>) request.getAttribute("documents");
    AdherenceStats adherence = (AdherenceStats) request.getAttribute("adherence");
    String generatedAt = (String) request.getAttribute("generatedAt");

    String adherenceRateStr = (adherence != null) ? adherence.getFormattedRate() : "Not enough data yet";
    int takenCount = (adherence != null) ? adherence.getTaken() : 0;
    int missedCount = (adherence != null) ? adherence.getMissed() : 0;
    int pendingCount = (adherence != null) ? adherence.getPending() : 0;

    String heightDisplay = (profile != null && profile.getHeightCm() != null)
            ? String.format(Locale.US, "%.1f cm", profile.getHeightCm())
            : "Not provided";
    String weightDisplay = (profile != null && profile.getWeightKg() != null)
            ? String.format(Locale.US, "%.1f kg", profile.getWeightKg())
            : "Not provided";
    String bmiDisplay = (profile != null && profile.hasBmiData())
            ? profile.getFormattedBmi() + " kg/m\u00B2"
            : "Not available";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Health Summary Report – <%= HtmlUtil.escape(currentUser.getFullName()) %> – MediTrack</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body style="background: var(--bg-main);">

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="report" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Consolidated Health Report" />
            <jsp:param name="pageSubtitle" value="Printable personal healthcare summary for physician reviews." />
        </jsp:include>

        <main class="app-content">

            <!-- Action Controls (Non-Printable) -->
            <div class="no-print" style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.5rem;">
                <a href="dashboard" class="btn btn-outline btn-sm">&larr; Back to Dashboard</a>
                <button type="button" class="btn btn-primary btn-sm" onclick="window.print();">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="6 9 6 2 18 2 18 9"/><path d="M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2"/><rect width="12" height="8" x="6" y="14"/></svg>
                    <span>Print Health Report (PDF)</span>
                </button>
            </div>

            <!-- Report Document -->
            <div class="report-paper">

                <!-- Report Header -->
                <div class="report-header">
                    <div>
                        <div class="brand-link" style="margin-bottom: 0.5rem;">
                            <span class="brand-icon">
                                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/><path d="M12 5v14"/><path d="M5 12h14"/></svg>
                            </span>
                            <span class="brand-text" style="font-size: 1.5rem;">Medi<span class="brand-accent">Track</span></span>
                        </div>
                        <h2 style="font-size: 1.25rem; font-weight: 700; color: var(--text-main);">Personal Health Summary Report</h2>
                        <div class="text-secondary" style="font-size: 0.8125rem;">Confidential Patient Healthcare Summary</div>
                    </div>

                    <div style="text-align: right; font-size: 0.8125rem;">
                        <div><strong>Patient:</strong> <%= HtmlUtil.escape(currentUser.getFullName()) %></div>
                        <div><strong>Account ID:</strong> #<%= currentUser.getUserId() %></div>
                        <div class="text-secondary" style="margin-top: 4px;"><strong>Generated:</strong> <%= HtmlUtil.escape(generatedAt) %></div>
                    </div>
                </div>

                <!-- Section 1: Patient Profile -->
                <div class="report-section">
                    <div class="report-section-title">1. Patient Demographics &amp; Body Measurements</div>
                    <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 1rem; font-size: 0.8125rem;">
                        <div>
                            <span class="text-secondary" style="font-weight: 600;">Date of Birth:</span>
                            <div><%= (profile != null && profile.getDateOfBirth() != null) ? profile.getDateOfBirth().toString() : "Not provided" %></div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-weight: 600;">Gender:</span>
                            <div><%= (profile != null && profile.getGender() != null && !profile.getGender().isEmpty()) ? HtmlUtil.escape(profile.getGender()) : "Not provided" %></div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-weight: 600;">Blood Group:</span>
                            <div style="font-weight: 700;"><%= (profile != null && profile.getBloodGroup() != null && !profile.getBloodGroup().isEmpty()) ? HtmlUtil.escape(profile.getBloodGroup()) : "Not set" %></div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-weight: 600;">Phone:</span>
                            <div><%= (profile != null && profile.getPhone() != null && !profile.getPhone().isEmpty()) ? HtmlUtil.escape(profile.getPhone()) : "Not provided" %></div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-weight: 600;">Height:</span>
                            <div><%= HtmlUtil.escape(heightDisplay) %></div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-weight: 600;">Weight:</span>
                            <div><%= HtmlUtil.escape(weightDisplay) %></div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-weight: 600;">BMI (Informational):</span>
                            <div style="font-weight: 700;"><%= HtmlUtil.escape(bmiDisplay) %></div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-weight: 600;">Emergency Contact:</span>
                            <div>
                                <% if (profile != null && profile.getEmergencyContactName() != null && !profile.getEmergencyContactName().isEmpty()) { %>
                                    <%= HtmlUtil.escape(profile.getEmergencyContactName()) %><%= (profile.getEmergencyContactNumber() != null && !profile.getEmergencyContactNumber().isEmpty()) ? " (" + HtmlUtil.escape(profile.getEmergencyContactNumber()) + ")" : "" %>
                                <% } else { %>
                                    Not set
                                <% } %>
                            </div>
                        </div>
                    </div>

                    <div style="margin-top: 0.75rem; font-size: 0.8125rem;">
                        <div><strong>Known Allergies:</strong> <%= (profile != null && profile.getAllergies() != null && !profile.getAllergies().trim().isEmpty()) ? HtmlUtil.escape(profile.getAllergies()) : "None recorded" %></div>
                        <div style="margin-top: 4px;"><strong>Existing Medical Conditions:</strong> <%= (profile != null && profile.getExistingConditions() != null && !profile.getExistingConditions().trim().isEmpty()) ? HtmlUtil.escape(profile.getExistingConditions()) : "None recorded" %></div>
                    </div>
                </div>

                <!-- Section 2: Prescriptions & Adherence -->
                <div class="report-section">
                    <div class="report-section-title">2. Prescriptions &amp; Adherence Compliance</div>
                    <div style="display: flex; gap: 1rem; align-items: center; flex-wrap: wrap; margin-bottom: 0.75rem; font-size: 0.8125rem;">
                        <span class="badge badge-sage">Compliance: <%= HtmlUtil.escape(adherenceRateStr) %></span>
                        <span class="text-secondary"><%= takenCount %> Taken, <%= missedCount %> Missed, <%= pendingCount %> Pending (All Time)</span>
                    </div>

                    <% if (medicines == null || medicines.isEmpty()) { %>
                        <div class="text-muted" style="font-size: 0.8125rem;">No medications registered.</div>
                    <% } else { %>
                        <div class="table-responsive">
                            <table class="table" style="font-size: 0.8125rem;">
                                <thead>
                                    <tr>
                                        <th>Medicine</th>
                                        <th>Dosage</th>
                                        <th>Duration</th>
                                        <th>Daily Timings</th>
                                        <th>Status</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% for (Medicine m : medicines) { %>
                                        <tr>
                                            <td><strong><%= HtmlUtil.escape(m.getMedicineName()) %></strong></td>
                                            <td><%= HtmlUtil.escape(m.getDosage()) %></td>
                                            <td><%= m.getStartDate() != null ? m.getStartDate().toString() : "-" %> to <%= m.getEndDate() != null ? m.getEndDate().toString() : "Ongoing" %></td>
                                            <td><%= HtmlUtil.escape(m.getFormattedSchedules()) %></td>
                                            <td><span class="badge badge-sage"><%= HtmlUtil.escape(m.getStatus()) %></span></td>
                                        </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                    <% } %>
                </div>

                <!-- Section 3: Clinical Consultation Records -->
                <div class="report-section">
                    <div class="report-section-title">3. Clinical Consultation Records</div>
                    <% if (records == null || records.isEmpty()) { %>
                        <div class="text-muted" style="font-size: 0.8125rem;">No clinical records recorded.</div>
                    <% } else { %>
                        <div class="table-responsive">
                            <table class="table" style="font-size: 0.8125rem;">
                                <thead>
                                    <tr>
                                        <th>Date</th>
                                        <th>Condition</th>
                                        <th>Physician &amp; Facility</th>
                                        <th>Diagnosis &amp; Treatment</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% for (MedicalRecord r : records) { %>
                                        <tr>
                                            <td><%= r.getVisitDate() != null ? r.getVisitDate().toString() : "-" %></td>
                                            <td><strong><%= HtmlUtil.escape(r.getConditionName()) %></strong></td>
                                            <td>
                                                Dr. <%= HtmlUtil.escape(r.getDoctorName() != null && !r.getDoctorName().isEmpty() ? r.getDoctorName() : "N/A") %><br>
                                                <span class="text-muted"><%= (r.getHospitalName() != null && !r.getHospitalName().isEmpty()) ? HtmlUtil.escape(r.getHospitalName()) : "" %></span>
                                            </td>
                                            <td>
                                                <div><strong>Diagnosis:</strong> <%= HtmlUtil.escape(r.getDiagnosis() != null && !r.getDiagnosis().isEmpty() ? r.getDiagnosis() : "N/A") %></div>
                                                <div style="margin-top: 2px;"><strong>Treatment:</strong> <%= HtmlUtil.escape(r.getTreatment() != null && !r.getTreatment().isEmpty() ? r.getTreatment() : "N/A") %></div>
                                            </td>
                                        </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                    <% } %>
                </div>

                <!-- Section 4: Doctor Appointments History -->
                <div class="report-section">
                    <div class="report-section-title">4. Doctor Consultations History</div>
                    <% if (appointments == null || appointments.isEmpty()) { %>
                        <div class="text-muted" style="font-size: 0.8125rem;">No doctor appointments on file.</div>
                    <% } else { %>
                        <div class="table-responsive">
                            <table class="table" style="font-size: 0.8125rem;">
                                <thead>
                                    <tr>
                                        <th>Date &amp; Time</th>
                                        <th>Doctor &amp; Specialization</th>
                                        <th>Status</th>
                                        <th>Advice / Doctor Notes</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% for (Appointment a : appointments) { %>
                                        <tr>
                                            <td><%= a.getAppointmentDate() != null ? a.getAppointmentDate().toString() : "-" %> <%= HtmlUtil.escape(a.getFormattedTime()) %></td>
                                            <td>
                                                Dr. <%= HtmlUtil.escape(a.getDoctorName()) %><br>
                                                <span class="text-muted"><%= HtmlUtil.escape(a.getSpecialization() != null && !a.getSpecialization().isEmpty() ? a.getSpecialization() : "General") %></span>
                                            </td>
                                            <td><span class="badge badge-sage"><%= HtmlUtil.escape(a.getStatus()) %></span></td>
                                            <td><%= (a.getNotes() != null && !a.getNotes().trim().isEmpty()) ? HtmlUtil.escape(a.getNotes()) : "-" %></td>
                                        </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                    <% } %>
                </div>

                <!-- Section 5: Uploaded Medical Documents Metadata -->
                <div class="report-section">
                    <div class="report-section-title">5. Medical Documents Metadata</div>
                    <% if (documents == null || documents.isEmpty()) { %>
                        <div class="text-muted" style="font-size: 0.8125rem;">No medical documents uploaded.</div>
                    <% } else { %>
                        <div class="table-responsive">
                            <table class="table" style="font-size: 0.8125rem;">
                                <thead>
                                    <tr>
                                        <th>File Name</th>
                                        <th>Type</th>
                                        <th>Linked Record</th>
                                        <th>Size</th>
                                        <th>Uploaded Date</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% for (MedicalDocument doc : documents) { %>
                                        <tr>
                                            <td>
                                                <strong><%= HtmlUtil.escape(doc.getOriginalFilename()) %></strong>
                                                <% if (doc.getDescription() != null && !doc.getDescription().trim().isEmpty()) { %>
                                                    <div class="text-muted"><%= HtmlUtil.escape(doc.getDescription()) %></div>
                                                <% } %>
                                            </td>
                                            <td><span class="badge badge-lavender"><%= HtmlUtil.escape(doc.getDocumentType()) %></span></td>
                                            <td>
                                                <% if (doc.getRecordId() != null && doc.getRecordId() > 0) { %>
                                                    <%= (doc.getConditionName() != null && !doc.getConditionName().isEmpty()) ? HtmlUtil.escape(doc.getConditionName()) : ("Record #" + doc.getRecordId()) %>
                                                <% } else { %>
                                                    Standalone
                                                <% } %>
                                            </td>
                                            <td><%= HtmlUtil.escape(doc.getFormattedFileSize()) %></td>
                                            <td><%= doc.getUploadedAt() != null ? doc.getUploadedAt().toString().substring(0, 10) : "-" %></td>
                                        </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                    <% } %>
                </div>

                <!-- Report Footer Disclaimer -->
                <div style="margin-top: 2.5rem; padding-top: 1rem; border-top: 1px solid var(--border-color); text-align: center; font-size: 0.75rem; color: var(--text-secondary);">
                    This report is a patient-managed health summary generated by MediTrack. Calculated BMI and adherence summaries are informational only and do not constitute medical diagnosis or clinical advice.
                </div>

            </div>

        </main>
    </div>
</div>

<script src="js/app.js"></script>
</body>
</html>
