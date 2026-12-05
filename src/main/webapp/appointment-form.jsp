<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.Appointment" %>
<%@ page import="com.meditrack.util.DateTimeUtil" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    Appointment appt = (Appointment) request.getAttribute("appointment");
    if (appt == null) {
        appt = new Appointment();
    }

    Boolean isNewObj = (Boolean) request.getAttribute("isNew");
    boolean isNew = (isNewObj != null) ? isNewObj : true;

    String todayDate = DateTimeUtil.today().toString();
    String apptDateVal = (appt.getAppointmentDate() != null) ? appt.getAppointmentDate().toString() : todayDate;
    String apptTimeVal = appt.getRawTimeString();
    if (apptTimeVal == null || apptTimeVal.isEmpty()) {
        apptTimeVal = "10:00";
    }

    boolean isCompleted = appt.isCompleted();
    String pageTitleAttr = isNew ? "Schedule Appointment" : (isCompleted ? "Consultation Notes" : "Edit Appointment");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= isNew ? "Schedule" : (isCompleted ? "Update Consultation Notes" : "Edit") %> Appointment – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="appointments" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="<%= pageTitleAttr %>" />
            <jsp:param name="pageSubtitle" value="Doctor visits, physical checkups, and physician guidance." />
        </jsp:include>

        <main class="app-content" style="max-width: 800px;">

            <%
                String errorMessage = (String) request.getAttribute("errorMessage");
                if (errorMessage != null && !errorMessage.isEmpty()) {
            %>
                <div class="alert alert-danger" role="alert">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="flex-shrink: 0; margin-top: 1px;"><circle cx="12" cy="12" r="10"/><line x1="12" x2="12" y1="8" y2="12"/><line x1="12" x2="12.01" y1="16" y2="16"/></svg>
                    <span><%= HtmlUtil.escape(errorMessage) %></span>
                </div>
            <% } %>

            <div class="card">
                <div class="card-header">
                    <span class="card-title">
                        <%= isNew ? "Book Consultation Visit" : (isCompleted ? "Update Physician Advice" : "Edit Consultation Schedule") %>
                    </span>
                    <a href="<%= request.getContextPath() %>/appointments" class="btn btn-outline btn-sm">Cancel</a>
                </div>

                <form action="<%= request.getContextPath() %>/appointments/<%= isNew ? "save" : "update" %>"
                      method="POST"
                      id="appointmentForm"
                      novalidate>

                    <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">

                    <% if (!isNew) { %>
                        <input type="hidden" name="appointmentId" value="<%= appt.getAppointmentId() %>">
                    <% } %>

                    <!-- Section 1: Doctor Information -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin-bottom: 1rem; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        1. Attending Physician &amp; Facility
                    </div>

                    <div class="form-row">
                        <div class="form-group" style="flex: 2;">
                            <label class="form-label" for="doctorName">Doctor Name <span class="required">*</span></label>
                            <input type="text"
                                   id="doctorName"
                                   name="doctorName"
                                   class="form-control"
                                   placeholder="e.g. Dr. Ramesh Sharma, Dr. Sunita Patel"
                                   maxlength="100"
                                   value="<%= HtmlUtil.formValue(appt.getDoctorName()) %>"
                                   <%= isCompleted ? "readonly" : "required" %>>
                        </div>

                        <div class="form-group" style="flex: 1;">
                            <label class="form-label" for="specialization">Specialization</label>
                            <input type="text"
                                   id="specialization"
                                   name="specialization"
                                   class="form-control"
                                   placeholder="e.g. Cardiologist, Dermatologist"
                                   maxlength="100"
                                   value="<%= HtmlUtil.formValue(appt.getSpecialization()) %>"
                                   <%= isCompleted ? "readonly" : "" %>>
                        </div>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="hospitalName">Hospital / Clinic Facility</label>
                        <input type="text"
                               id="hospitalName"
                               name="hospitalName"
                               class="form-control"
                               placeholder="e.g. City Care Hospital, Room 302"
                               maxlength="150"
                               value="<%= HtmlUtil.formValue(appt.getHospitalName()) %>"
                               <%= isCompleted ? "readonly" : "" %>>
                    </div>

                    <!-- Section 2: Date & Time -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        2. Schedule &amp; Reason
                    </div>

                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label" for="appointmentDate">Appointment Date <span class="required">*</span></label>
                            <input type="date"
                                   id="appointmentDate"
                                   name="appointmentDate"
                                   class="form-control"
                                   value="<%= apptDateVal %>"
                                   <%= isCompleted ? "readonly" : "required" %>>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="appointmentTime">Appointment Time <span class="required">*</span></label>
                            <input type="time"
                                   id="appointmentTime"
                                   name="appointmentTime"
                                   class="form-control"
                                   value="<%= apptTimeVal %>"
                                   <%= isCompleted ? "readonly" : "required" %>>
                        </div>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="reason">Reason for Consultation</label>
                        <input type="text"
                               id="reason"
                               name="reason"
                               class="form-control"
                               placeholder="e.g. Routine blood pressure checkup, skin rash consultation"
                               maxlength="255"
                               value="<%= HtmlUtil.formValue(appt.getReason()) %>"
                               <%= isCompleted ? "readonly" : "" %>>
                    </div>

                    <!-- Section 3: Consultation Notes -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        3. <%= isCompleted ? "Physician Advice &amp; Diagnosis Notes" : "Pre-Visit / Consultation Notes" %>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="notes"><%= isCompleted ? "Doctor Consultation Notes" : "Notes (Optional)" %></label>
                        <textarea id="notes"
                                  name="notes"
                                  class="form-textarea"
                                  rows="4"
                                  placeholder="<%= isCompleted ? "Summary of findings, medical advice, prescribed lifestyle changes..." : "Questions for the doctor, symptoms to mention..." %>"><%= HtmlUtil.formValue(appt.getNotes()) %></textarea>
                    </div>

                    <div class="form-actions">
                        <button type="submit" id="btnSubmitAppointment" class="btn btn-primary">
                            <%= isNew ? "Schedule Appointment" : "Save Changes" %>
                        </button>
                        <a href="<%= request.getContextPath() %>/appointments" class="btn btn-outline">
                            Cancel
                        </a>
                    </div>
                </form>
            </div>

        </main>
    </div>
</div>

<script src="<%= request.getContextPath() %>/js/app.js"></script>
</body>
</html>
