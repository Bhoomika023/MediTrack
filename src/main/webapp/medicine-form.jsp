<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.Medicine" %>
<%@ page import="com.meditrack.util.DateTimeUtil" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.List" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    Medicine medicine = (Medicine) request.getAttribute("medicine");
    if (medicine == null) {
        medicine = new Medicine();
    }

    Boolean isNewObj = (Boolean) request.getAttribute("isNew");
    boolean isNew = (isNewObj != null) ? isNewObj : true;
    String pageTitleAttr = isNew ? "Add Prescribed Medicine" : "Edit Medicine";

    List<String> timesList = (List<String>) request.getAttribute("timesList");
    if (timesList == null || timesList.isEmpty()) {
        timesList = java.util.Collections.singletonList("09:00");
    }

    String todayDate = DateTimeUtil.today().toString();
    String startDateVal = (medicine.getStartDate() != null) ? medicine.getStartDate().toString() : todayDate;
    String endDateVal = (medicine.getEndDate() != null) ? medicine.getEndDate().toString() : "";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= isNew ? "Add" : "Edit" %> Medicine – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="medicines" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="<%= pageTitleAttr %>" />
            <jsp:param name="pageSubtitle" value="Configure medicine dosage, daily timings, and duration." />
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
                    <span class="card-title"><%= isNew ? "Medication Prescription Details" : "Update Medication Details" %></span>
                    <a href="<%= request.getContextPath() %>/medicines" class="btn btn-outline btn-sm">Cancel</a>
                </div>

                <form action="<%= request.getContextPath() %>/medicines/<%= isNew ? "save" : "update" %>"
                      method="POST"
                      id="medicineForm"
                      novalidate>

                    <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">

                    <% if (!isNew) { %>
                        <input type="hidden" name="medicineId" value="<%= medicine.getMedicineId() %>">
                    <% } %>

                    <!-- Section 1: Medication Name & Dosage -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin-bottom: 1rem; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        1. Medicine &amp; Dosage
                    </div>

                    <div class="form-row">
                        <div class="form-group" style="flex: 2;">
                            <label class="form-label" for="medicineName">Medicine Name <span class="required">*</span></label>
                            <input type="text"
                                   id="medicineName"
                                   name="medicineName"
                                   class="form-control"
                                   placeholder="e.g. Paracetamol, Metformin, Amoxicillin"
                                   maxlength="150"
                                   value="<%= HtmlUtil.formValue(medicine.getMedicineName()) %>"
                                   required>
                        </div>

                        <div class="form-group" style="flex: 1;">
                            <label class="form-label" for="dosage">Dosage <span class="required">*</span></label>
                            <input type="text"
                                   id="dosage"
                                   name="dosage"
                                   class="form-control"
                                   placeholder="e.g. 500 mg, 1 tablet"
                                   maxlength="100"
                                   value="<%= HtmlUtil.formValue(medicine.getDosage()) %>"
                                   required>
                        </div>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="instructions">Instructions / Directions</label>
                        <input type="text"
                               id="instructions"
                               name="instructions"
                               class="form-control"
                               placeholder="e.g. Take after meals with a glass of water"
                               maxlength="255"
                               value="<%= HtmlUtil.formValue(medicine.getInstructions()) %>">
                    </div>

                    <!-- Section 2: Duration & Status -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        2. Treatment Schedule &amp; Duration
                    </div>

                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label" for="startDate">Start Date <span class="required">*</span></label>
                            <input type="date"
                                   id="startDate"
                                   name="startDate"
                                   class="form-control"
                                   value="<%= startDateVal %>"
                                   required>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="endDate">End Date (Optional)</label>
                            <input type="date"
                                   id="endDate"
                                   name="endDate"
                                   class="form-control"
                                   value="<%= endDateVal %>">
                            <div class="form-text">Leave blank if this is an ongoing medication.</div>
                        </div>

                        <% if (!isNew) { %>
                            <div class="form-group">
                                <label class="form-label" for="status">Current Status</label>
                                <select id="status" name="status" class="form-select">
                                    <option value="<%= Medicine.STATUS_ACTIVE %>" <%= medicine.isActive() ? "selected" : "" %>>Active</option>
                                    <option value="<%= Medicine.STATUS_COMPLETED %>" <%= medicine.isCompleted() ? "selected" : "" %>>Completed</option>
                                    <option value="<%= Medicine.STATUS_DISCONTINUED %>" <%= medicine.isDiscontinued() ? "selected" : "" %>>Discontinued</option>
                                </select>
                            </div>
                        <% } %>
                    </div>

                    <!-- Section 3: Daily Scheduled Dose Times -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        3. Daily Intake Timings
                    </div>

                    <div id="scheduledTimesContainer" style="margin-bottom: 1rem;">
                        <% for (String timeStr : timesList) { %>
                            <div class="time-entry-row">
                                <span class="time-icon">&#x23F0;</span>
                                <input type="time"
                                       name="scheduledTimes"
                                       class="form-control time-input"
                                       required
                                       value="<%= HtmlUtil.formValue(timeStr) %>">
                                <button type="button"
                                        class="btn btn-outline-danger btn-remove-time"
                                        title="Remove timing">&times;</button>
                            </div>
                        <% } %>
                    </div>

                    <button type="button"
                            class="btn btn-secondary btn-sm"
                            id="btnAddTime"
                            style="margin-bottom: 1.5rem;">
                        + Add Another Time
                    </button>

                    <div class="form-actions">
                        <button type="submit" id="btnSubmitMedicine" class="btn btn-primary">
                            <%= isNew ? "Save Medicine" : "Save Changes" %>
                        </button>
                        <a href="<%= request.getContextPath() %>/medicines" class="btn btn-outline">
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
