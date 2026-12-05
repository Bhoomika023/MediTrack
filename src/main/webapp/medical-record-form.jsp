<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.MedicalRecord" %>
<%@ page import="com.meditrack.util.DateTimeUtil" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    MedicalRecord record = (MedicalRecord) request.getAttribute("record");
    if (record == null) {
        record = new MedicalRecord();
    }

    Boolean isNewObj = (Boolean) request.getAttribute("isNew");
    boolean isNew = (isNewObj != null) ? isNewObj : true;
    String todayDate = DateTimeUtil.today().toString();
    String pageTitleAttr = isNew ? "Add Clinical Record" : "Edit Clinical Record";
    String visitDateVal = (record.getVisitDate() != null) ? record.getVisitDate().toString() : "";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= isNew ? "Add" : "Edit" %> Medical Record – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="records" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="<%= pageTitleAttr %>" />
            <jsp:param name="pageSubtitle" value="Record clinical diagnoses, doctor prescriptions, and hospital visits." />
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
                    <span class="card-title"><%= isNew ? "Record Clinical Consultation" : "Update Consultation Record" %></span>
                    <a href="<%= request.getContextPath() %>/medical-records" class="btn btn-outline btn-sm">Cancel</a>
                </div>

                <form action="<%= request.getContextPath() %>/medical-records/<%= isNew ? "save" : "update" %>" 
                      method="POST" 
                      id="medicalRecordForm" 
                      novalidate>

                    <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">

                    <% if (!isNew) { %>
                        <input type="hidden" name="recordId" value="<%= record.getRecordId() %>">
                    <% } %>

                    <!-- Section 1: Core Details -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin-bottom: 1rem; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        1. Condition &amp; Visit Details
                    </div>

                    <div class="form-row">
                        <div class="form-group" style="flex: 2;">
                            <label class="form-label" for="conditionName">Condition / Illness Name <span class="required">*</span></label>
                            <input type="text" 
                                   id="conditionName" 
                                   name="conditionName" 
                                   class="form-control" 
                                   value="<%= HtmlUtil.formValue(record.getConditionName()) %>" 
                                   placeholder="e.g. Migraine, Hypertension, Annual Health Checkup" 
                                   required 
                                   maxlength="150">
                        </div>

                        <div class="form-group" style="flex: 1;">
                            <label class="form-label" for="visitDate">Visit Date <span class="required">*</span></label>
                            <input type="date" 
                                   id="visitDate" 
                                   name="visitDate" 
                                   class="form-control" 
                                   value="<%= visitDateVal %>" 
                                   max="<%= todayDate %>" 
                                   required>
                        </div>
                    </div>

                    <!-- Section 2: Physician & Hospital -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        2. Attending Physician &amp; Facility
                    </div>

                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label" for="doctorName">Attending Doctor Name</label>
                            <input type="text" 
                                   id="doctorName" 
                                   name="doctorName" 
                                   class="form-control" 
                                   value="<%= HtmlUtil.formValue(record.getDoctorName()) %>" 
                                   placeholder="e.g. Dr. Robert Chen" 
                                   maxlength="100">
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="hospitalName">Hospital / Clinic Facility</label>
                            <input type="text" 
                                   id="hospitalName" 
                                   name="hospitalName" 
                                   class="form-control" 
                                   value="<%= HtmlUtil.formValue(record.getHospitalName()) %>" 
                                   placeholder="e.g. Apollo Health City" 
                                   maxlength="150">
                        </div>
                    </div>

                    <!-- Section 3: Clinical Findings -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        3. Findings, Treatment &amp; Advice
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="diagnosis">Diagnosis</label>
                        <textarea id="diagnosis" 
                                  name="diagnosis" 
                                  class="form-textarea" 
                                  rows="3" 
                                  placeholder="Clinical observations, diagnostic test summaries, or doctor findings..."><%= HtmlUtil.formValue(record.getDiagnosis()) %></textarea>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="treatment">Treatment &amp; Prescriptions</label>
                        <textarea id="treatment" 
                                  name="treatment" 
                                  class="form-textarea" 
                                  rows="3" 
                                  placeholder="Prescribed medicines, dietary instructions, procedures, physical therapy..."><%= HtmlUtil.formValue(record.getTreatment()) %></textarea>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="notes">Additional Physician Notes</label>
                        <textarea id="notes" 
                                  name="notes" 
                                  class="form-textarea" 
                                  rows="2" 
                                  placeholder="Follow-up instructions, lifestyle precautions, or test schedules..."><%= HtmlUtil.formValue(record.getNotes()) %></textarea>
                    </div>

                    <div class="form-actions">
                        <button type="submit" id="btnSubmitRecord" class="btn btn-primary">
                            <%= isNew ? "Save Medical Record" : "Save Changes" %>
                        </button>
                        <a href="<%= request.getContextPath() %>/medical-records" class="btn btn-outline">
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
