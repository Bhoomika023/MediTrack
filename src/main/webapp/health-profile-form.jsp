<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.HealthProfile" %>
<%@ page import="com.meditrack.util.DateTimeUtil" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    String userName = (session != null) ? (String) session.getAttribute("userName") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    HealthProfile profile = (HealthProfile) request.getAttribute("profile");
    if (profile == null) {
        profile = new HealthProfile();
        profile.setFullName(userName != null ? userName : "");
    }

    Boolean isNewObj = (Boolean) request.getAttribute("isNew");
    boolean isNew = (isNewObj != null) ? isNewObj : true;
    String todayDate = DateTimeUtil.today().toString();
    String pageTitleAttr = isNew ? "Create Health Profile" : "Edit Health Profile";

    String currentGender = (profile.getGender() != null) ? profile.getGender() : "";
    String currentBloodGroup = (profile.getBloodGroup() != null) ? profile.getBloodGroup() : "";
    String dobValue = (profile.getDateOfBirth() != null) ? profile.getDateOfBirth().toString() : "";
    String heightVal = (profile.getHeightCm() != null) ? String.valueOf(profile.getHeightCm()) : "";
    String weightVal = (profile.getWeightKg() != null) ? String.valueOf(profile.getWeightKg()) : "";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= isNew ? "Create" : "Edit" %> Health Profile – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="profile" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="<%= pageTitleAttr %>" />
            <jsp:param name="pageSubtitle" value="Manage your medical details, emergency contacts and health vitals." />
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
                    <span class="card-title"><%= isNew ? "Create Your Health Profile" : "Update Profile Details" %></span>
                    <a href="<%= isNew ? request.getContextPath() + "/dashboard" : request.getContextPath() + "/health-profile" %>" class="btn btn-outline btn-sm">Cancel</a>
                </div>

                <form action="<%= request.getContextPath() %>/health-profile/<%= isNew ? "save" : "update" %>"
                      method="POST"
                      id="healthProfileForm"
                      novalidate>

                    <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">

                    <!-- Section 1: Personal Details -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin-bottom: 1rem; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        1. Personal Demographics
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="fullName">Full Name <span class="required">*</span></label>
                        <input type="text"
                               id="fullName"
                               name="fullName"
                               class="form-control"
                               value="<%= HtmlUtil.formValue(profile.getFullName()) %>"
                               placeholder="e.g. Eleanor Vance"
                               required
                               maxlength="100">
                    </div>

                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label" for="dateOfBirth">Date of Birth</label>
                            <input type="date"
                                   id="dateOfBirth"
                                   name="dateOfBirth"
                                   class="form-control"
                                   value="<%= dobValue %>"
                                   max="<%= todayDate %>">
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="gender">Gender</label>
                            <select id="gender" name="gender" class="form-select">
                                <option value="">-- Select Gender --</option>
                                <option value="Male" <%= "Male".equalsIgnoreCase(currentGender) ? "selected" : "" %>>Male</option>
                                <option value="Female" <%= "Female".equalsIgnoreCase(currentGender) ? "selected" : "" %>>Female</option>
                                <option value="Other" <%= "Other".equalsIgnoreCase(currentGender) ? "selected" : "" %>>Other</option>
                                <option value="Prefer not to say" <%= "Prefer not to say".equalsIgnoreCase(currentGender) ? "selected" : "" %>>Prefer not to say</option>
                            </select>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="bloodGroup">Blood Group</label>
                            <select id="bloodGroup" name="bloodGroup" class="form-select">
                                <option value="">-- Select Blood Group --</option>
                                <option value="A+" <%= "A+".equalsIgnoreCase(currentBloodGroup) ? "selected" : "" %>>A+</option>
                                <option value="A-" <%= "A-".equalsIgnoreCase(currentBloodGroup) ? "selected" : "" %>>A-</option>
                                <option value="B+" <%= "B+".equalsIgnoreCase(currentBloodGroup) ? "selected" : "" %>>B+</option>
                                <option value="B-" <%= "B-".equalsIgnoreCase(currentBloodGroup) ? "selected" : "" %>>B-</option>
                                <option value="AB+" <%= "AB+".equalsIgnoreCase(currentBloodGroup) ? "selected" : "" %>>AB+</option>
                                <option value="AB-" <%= "AB-".equalsIgnoreCase(currentBloodGroup) ? "selected" : "" %>>AB-</option>
                                <option value="O+" <%= "O+".equalsIgnoreCase(currentBloodGroup) ? "selected" : "" %>>O+</option>
                                <option value="O-" <%= "O-".equalsIgnoreCase(currentBloodGroup) ? "selected" : "" %>>O-</option>
                            </select>
                        </div>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="phone">Personal Phone Number</label>
                        <input type="tel"
                               id="phone"
                               name="phone"
                               class="form-control"
                               value="<%= HtmlUtil.formValue(profile.getPhone()) %>"
                               placeholder="e.g. 9876543210"
                               maxlength="15">
                    </div>

                    <!-- Section 2: Body Measurements for BMI -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        2. Body Measurements (Optional – Informational BMI)
                    </div>

                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label" for="heightCm">Height (cm)</label>
                            <input type="number"
                                   id="heightCm"
                                   name="heightCm"
                                   class="form-control"
                                   step="0.1"
                                   min="30"
                                   max="300"
                                   value="<%= HtmlUtil.formValue(heightVal) %>"
                                   placeholder="e.g. 170">
                            <div class="form-text">Accepted range: 30 to 300 cm.</div>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="weightKg">Weight (kg)</label>
                            <input type="number"
                                   id="weightKg"
                                   name="weightKg"
                                   class="form-control"
                                   step="0.1"
                                   min="1"
                                   max="500"
                                   value="<%= HtmlUtil.formValue(weightVal) %>"
                                   placeholder="e.g. 65">
                            <div class="form-text">Accepted range: 1 to 500 kg.</div>
                        </div>
                    </div>

                    <!-- Section 3: Emergency Contact -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        3. Emergency Contact
                    </div>

                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label" for="emergencyContactName">Contact Full Name</label>
                            <input type="text"
                                   id="emergencyContactName"
                                   name="emergencyContactName"
                                   class="form-control"
                                   value="<%= HtmlUtil.formValue(profile.getEmergencyContactName()) %>"
                                   placeholder="e.g. Sarah Vance"
                                   maxlength="100">
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="emergencyContactNumber">Emergency Phone Number</label>
                            <input type="tel"
                                   id="emergencyContactNumber"
                                   name="emergencyContactNumber"
                                   class="form-control"
                                   value="<%= HtmlUtil.formValue(profile.getEmergencyContactNumber()) %>"
                                   placeholder="e.g. 9876543211"
                                   maxlength="15">
                        </div>
                    </div>

                    <!-- Section 4: Medical Background -->
                    <div style="font-weight: 700; font-size: 0.9375rem; margin: 1.5rem 0 1rem 0; color: var(--text-main); border-bottom: 1px solid var(--border-color); padding-bottom: 0.5rem;">
                        4. Medical Background
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="allergies">Known Allergies</label>
                        <textarea id="allergies"
                                  name="allergies"
                                  class="form-textarea"
                                  rows="2"
                                  placeholder="e.g. Penicillin, Peanuts, Pollen (or leave blank if none)"
                                  maxlength="500"><%= HtmlUtil.formValue(profile.getAllergies()) %></textarea>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="existingConditions">Existing Medical Conditions</label>
                        <textarea id="existingConditions"
                                  name="existingConditions"
                                  class="form-textarea"
                                  rows="2"
                                  placeholder="e.g. Hypertension, Type 2 Diabetes, Asthma"
                                  maxlength="500"><%= HtmlUtil.formValue(profile.getExistingConditions()) %></textarea>
                    </div>

                    <div class="form-actions">
                        <button type="submit" id="btnSubmitProfile" class="btn btn-primary">
                            <%= isNew ? "Save Health Profile" : "Save Changes" %>
                        </button>
                        <a href="<%= isNew ? request.getContextPath() + "/dashboard" : request.getContextPath() + "/health-profile" %>" class="btn btn-outline">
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
