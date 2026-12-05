<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.HealthProfile" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.Locale" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    HealthProfile profile = (HealthProfile) request.getAttribute("profile");
    if (profile == null) {
        response.sendRedirect(request.getContextPath() + "/health-profile/edit");
        return;
    }

    String heightDisplay = (profile.getHeightCm() != null)
            ? String.format(Locale.US, "%.1f cm", profile.getHeightCm())
            : null;
    String weightDisplay = (profile.getWeightKg() != null)
            ? String.format(Locale.US, "%.1f kg", profile.getWeightKg())
            : null;
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Personal Health Profile – MediTrack</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="profile" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Personal Health Profile" />
            <jsp:param name="pageSubtitle" value="Verified healthcare records, vital details, and emergency contacts." />
        </jsp:include>

        <main class="app-content">

            <%
                String successMessage = (String) request.getAttribute("successMessage");
                if (successMessage != null && !successMessage.isEmpty()) {
            %>
                <div class="alert alert-success" role="alert">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="flex-shrink: 0; margin-top: 1px;"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
                    <span><%= HtmlUtil.escape(successMessage) %></span>
                </div>
            <% } %>

            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.5rem;">
                <div class="section-title" style="margin-bottom: 0;">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
                    <span>Patient Profile Summary</span>
                </div>
                <a href="health-profile/edit" class="btn btn-primary btn-sm">
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"/><path d="m15 5 4 4"/></svg>
                    <span>Edit Profile</span>
                </a>
            </div>

            <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: 1.5rem;">

                <!-- Personal Demographics (Sage Tinted Border) -->
                <div class="card" style="border-top: 4px solid var(--mod-profile-accent); margin-bottom: 0;">
                    <div class="card-header">
                        <span class="card-title">Demographics &amp; Contact</span>
                        <% if (profile.getBloodGroup() != null && !profile.getBloodGroup().isEmpty()) { %>
                            <span class="badge badge-sage"><%= HtmlUtil.escape(profile.getBloodGroup()) %></span>
                        <% } %>
                    </div>
                    <div style="display: flex; flex-direction: column; gap: 0.875rem;">
                        <div>
                            <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Full Legal Name</span>
                            <div style="font-size: 1.0625rem; font-weight: 700; color: var(--deep-forest);"><%= HtmlUtil.escape(profile.getFullName()) %></div>
                        </div>
                        <div class="form-row">
                            <div>
                                <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Date of Birth</span>
                                <div style="font-size: 0.875rem; font-weight: 600;"><%= (profile.getDateOfBirth() != null) ? profile.getDateOfBirth().toString() : "<span class='text-muted'>Not provided</span>" %></div>
                            </div>
                            <div>
                                <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Gender</span>
                                <div style="font-size: 0.875rem; font-weight: 600;"><%= (profile.getGender() != null && !profile.getGender().isEmpty()) ? HtmlUtil.escape(profile.getGender()) : "<span class='text-muted'>Not provided</span>" %></div>
                            </div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Phone Number</span>
                            <div style="font-size: 0.875rem; font-weight: 600;"><%= (profile.getPhone() != null && !profile.getPhone().isEmpty()) ? HtmlUtil.escape(profile.getPhone()) : "<span class='text-muted'>Not provided</span>" %></div>
                        </div>
                    </div>
                </div>

                <!-- Body Measurements & BMI (Forest Accent) -->
                <div class="card" style="border-top: 4px solid var(--mod-adh-accent); margin-bottom: 0;">
                    <div class="card-header">
                        <span class="card-title">Body Measurements &amp; BMI</span>
                        <span class="badge <%= profile.hasBmiData() ? "badge-sage" : "badge-secondary" %>">
                            <%= profile.hasBmiData() ? "BMI: " + HtmlUtil.escape(profile.getFormattedBmi()) : "Incomplete" %>
                        </span>
                    </div>
                    <div style="display: flex; flex-direction: column; gap: 0.875rem;">
                        <div class="form-row">
                            <div>
                                <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Height</span>
                                <div style="font-size: 1.0625rem; font-weight: 700; color: var(--deep-forest);">
                                    <%= heightDisplay != null ? HtmlUtil.escape(heightDisplay) : "<span class='text-muted' style='font-size: 0.875rem; font-weight: 600;'>Not provided</span>" %>
                                </div>
                            </div>
                            <div>
                                <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Weight</span>
                                <div style="font-size: 1.0625rem; font-weight: 700; color: var(--deep-forest);">
                                    <%= weightDisplay != null ? HtmlUtil.escape(weightDisplay) : "<span class='text-muted' style='font-size: 0.875rem; font-weight: 600;'>Not provided</span>" %>
                                </div>
                            </div>
                        </div>
                        <div style="background: var(--bg-main); padding: 0.875rem; border-radius: var(--radius-sm); border: 1px solid var(--border-color);">
                            <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Calculated BMI</span>
                            <div style="font-size: 1.25rem; font-weight: 800; color: var(--deep-forest); margin-top: 0.25rem;">
                                <%= profile.hasBmiData() ? HtmlUtil.escape(profile.getFormattedBmi()) + " kg/m&sup2;" : "<span class='text-muted' style='font-size: 0.875rem; font-weight: 600;'>Not available (enter both height and weight)</span>" %>
                            </div>
                            <div class="text-muted" style="font-size: 0.75rem; margin-top: 0.25rem;">
                                Informational calculation from height and weight; not a medical diagnosis.
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Emergency Contact (Peach Tinted Accent) -->
                <div class="card" style="border-top: 4px solid var(--mod-meds-accent); margin-bottom: 0;">
                    <div class="card-header">
                        <span class="card-title">Emergency Contact</span>
                        <span class="badge badge-peach">Priority Contact</span>
                    </div>
                    <div style="display: flex; flex-direction: column; gap: 0.875rem;">
                        <div>
                            <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Contact Person</span>
                            <div style="font-size: 1.0625rem; font-weight: 700; color: var(--deep-forest);">
                                <%= (profile.getEmergencyContactName() != null && !profile.getEmergencyContactName().isEmpty()) ? HtmlUtil.escape(profile.getEmergencyContactName()) : "<span class='text-muted'>Not configured</span>" %>
                            </div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Emergency Phone</span>
                            <div style="font-size: 0.875rem; font-weight: 600;">
                                <%= (profile.getEmergencyContactNumber() != null && !profile.getEmergencyContactNumber().isEmpty()) ? HtmlUtil.escape(profile.getEmergencyContactNumber()) : "<span class='text-muted'>Not set</span>" %>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Medical Background & Allergies (Powder Blue Tinted Accent) -->
                <div class="card" style="border-top: 4px solid var(--mod-records-accent); margin-bottom: 0;">
                    <div class="card-header">
                        <span class="card-title">Medical Background &amp; Allergies</span>
                        <span class="badge badge-blue">Clinical History</span>
                    </div>
                    <div style="display: flex; flex-direction: column; gap: 1rem;">
                        <div>
                            <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Known Allergies</span>
                            <div style="margin-top: 0.35rem; font-size: 0.875rem; background: var(--bg-main); padding: 0.875rem; border-radius: var(--radius-sm); border: 1px solid var(--border-color);">
                                <%= HtmlUtil.escapeWithLineBreaks(profile.getAllergies()) %>
                            </div>
                        </div>
                        <div>
                            <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Existing Medical Conditions</span>
                            <div style="margin-top: 0.35rem; font-size: 0.875rem; background: var(--bg-main); padding: 0.875rem; border-radius: var(--radius-sm); border: 1px solid var(--border-color);">
                                <%= HtmlUtil.escapeWithLineBreaks(profile.getExistingConditions()) %>
                            </div>
                        </div>
                    </div>
                </div>

            </div>

        </main>
    </div>
</div>

<script src="js/app.js"></script>
</body>
</html>
