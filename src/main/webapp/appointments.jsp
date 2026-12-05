<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.Appointment" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.List" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    String userName = (session != null) ? (String) session.getAttribute("userName") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    List<Appointment> upcoming = (List<Appointment>) request.getAttribute("upcomingAppointments");
    List<Appointment> history = (List<Appointment>) request.getAttribute("appointmentHistory");

    int upcomingCount = (request.getAttribute("upcomingCount") != null) ? 
            (Integer) request.getAttribute("upcomingCount") : (upcoming != null ? upcoming.size() : 0);
    int historyCount = (request.getAttribute("historyCount") != null) ? 
            (Integer) request.getAttribute("historyCount") : (history != null ? history.size() : 0);

    String csrfToken = (String) session.getAttribute("csrfToken");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Doctor Appointments – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="appointments" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Doctor Appointments" />
            <jsp:param name="pageSubtitle" value="Schedule consultations, clinic visits, and manage doctor advice." />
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

            <%
                String errorMessage = (String) request.getAttribute("errorMessage");
                if (errorMessage != null && !errorMessage.isEmpty()) {
            %>
                <div class="alert alert-danger" role="alert">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="flex-shrink: 0; margin-top: 1px;"><circle cx="12" cy="12" r="10"/><line x1="12" x2="12" y1="8" y2="12"/><line x1="12" x2="12.01" y1="16" y2="16"/></svg>
                    <span><%= HtmlUtil.escape(errorMessage) %></span>
                </div>
            <% } %>

            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.5rem;">
                <div class="section-title" style="margin-bottom: 0;">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect width="18" height="18" x="3" y="4" rx="2" ry="2"/><line x1="16" x2="16" y1="2" y2="6"/><line x1="8" x2="8" y1="2" y2="6"/><line x1="3" x2="21" y1="10" y2="10"/></svg>
                    <span>Upcoming Consultations (<%= upcomingCount %>)</span>
                </div>
                <a href="<%= request.getContextPath() %>/appointments/add" class="btn btn-primary btn-sm">+ Schedule Appointment</a>
            </div>

            <!-- Section 1: Upcoming Appointments -->
            <% if (upcoming == null || upcoming.isEmpty()) { %>
                <div class="empty-state" style="margin-bottom: 2.5rem;">
                    <div class="empty-state-icon">
                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect width="18" height="18" x="3" y="4" rx="2" ry="2"/><line x1="16" x2="16" y1="2" y2="6"/><line x1="8" x2="8" y1="2" y2="6"/><line x1="3" x2="21" y1="10" y2="10"/></svg>
                    </div>
                    <div class="empty-state-title">No Upcoming Appointments</div>
                    <p class="empty-state-description">Schedule upcoming clinic visits, physical checkups, or physician consultations.</p>
                    <a href="<%= request.getContextPath() %>/appointments/add" class="btn btn-sm btn-primary">+ Schedule First Appointment</a>
                </div>
            <% } else { %>
                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 1.25rem; margin-bottom: 2.5rem;">
                    <% for (Appointment appt : upcoming) { %>
                        <div class="card" style="margin-bottom: 0;">
                            <div class="card-header">
                                <div>
                                    <span class="card-title" style="font-size: 1.0625rem;">Dr. <%= HtmlUtil.escape(appt.getDoctorName()) %></span>
                                    <div class="text-secondary" style="font-size: 0.8125rem; margin-top: 2px;">
                                        <%= (appt.getSpecialization() != null && !appt.getSpecialization().isEmpty()) ? HtmlUtil.escape(appt.getSpecialization()) : "General Physician" %>
                                        <% if (appt.getHospitalName() != null && !appt.getHospitalName().isEmpty()) { %>
                                            &bull; <%= HtmlUtil.escape(appt.getHospitalName()) %>
                                        <% } %>
                                    </div>
                                </div>
                                <span class="badge badge-success">Scheduled</span>
                            </div>

                            <div style="font-size: 0.8125rem; margin-bottom: 1rem;">
                                <div style="display: flex; align-items: center; gap: 0.5rem; margin-bottom: 0.35rem;">
                                    <strong class="text-secondary">When:</strong>
                                    <span><%= appt.getAppointmentDate() %> at <%= appt.getFormattedTime() %></span>
                                </div>
                                <% if (appt.getReason() != null && !appt.getReason().isEmpty()) { %>
                                    <div>
                                        <strong class="text-secondary">Reason:</strong> <%= HtmlUtil.escape(appt.getReason()) %>
                                    </div>
                                <% } %>
                            </div>

                            <div style="display: flex; justify-content: space-between; align-items: center; pt-2; border-top: 1px solid var(--border-color); padding-top: 0.75rem;">
                                <div style="display: flex; gap: 0.35rem;">
                                    <a href="<%= request.getContextPath() %>/appointments/edit?id=<%= appt.getAppointmentId() %>" class="btn btn-sm btn-outline">Reschedule</a>
                                    
                                    <!-- Cancel Appointment Form -->
                                    <form action="<%= request.getContextPath() %>/appointments/cancel" method="POST" style="display: inline;" onsubmit="return confirm('Are you sure you want to cancel this appointment?');">
                                        <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                        <input type="hidden" name="appointmentId" value="<%= appt.getAppointmentId() %>">
                                        <button type="submit" class="btn btn-sm btn-outline-danger">Cancel</button>
                                    </form>
                                </div>

                                <!-- Mark as Completed trigger -->
                                <button type="button" class="btn btn-sm btn-primary" onclick="document.getElementById('complete-form-<%= appt.getAppointmentId() %>').style.display = (document.getElementById('complete-form-<%= appt.getAppointmentId() %>').style.display === 'none' ? 'block' : 'none');">
                                    Complete
                                </button>
                            </div>

                            <!-- Expandable Complete Consultation Form -->
                            <div id="complete-form-<%= appt.getAppointmentId() %>" style="display: none; margin-top: 1rem; padding-top: 0.75rem; border-top: 1px dashed var(--border-color);">
                                <form action="<%= request.getContextPath() %>/appointments/complete" method="POST">
                                    <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                    <input type="hidden" name="appointmentId" value="<%= appt.getAppointmentId() %>">
                                    <div class="form-group" style="margin-bottom: 0.75rem;">
                                        <label class="form-label" style="font-size: 0.75rem;">Consultation / Doctor Notes:</label>
                                        <textarea name="consultationNotes" class="form-textarea" rows="2" placeholder="Record diagnosis, doctor guidance or prescriptions..."></textarea>
                                    </div>
                                    <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
                                        <button type="button" class="btn btn-sm btn-outline" onclick="document.getElementById('complete-form-<%= appt.getAppointmentId() %>').style.display='none';">Dismiss</button>
                                        <button type="submit" class="btn btn-sm btn-success">Save Notes &amp; Complete</button>
                                    </div>
                                </form>
                            </div>
                        </div>
                    <% } %>
                </div>
            <% } %>

            <!-- Section 2: Past Consultation History -->
            <div>
                <div class="section-title">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l4 2"/></svg>
                    <span>Past Consultation History (<%= historyCount %>)</span>
                </div>

                <% if (history == null || history.isEmpty()) { %>
                    <div class="empty-state">
                        <div class="empty-state-icon">
                            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l4 2"/></svg>
                        </div>
                        <div class="empty-state-title">No Completed Consultations</div>
                        <p class="empty-state-description">Completed visits with recorded physician notes and prescriptions will be archived here.</p>
                    </div>
                <% } else { %>
                    <div class="card" style="padding: 0; overflow: hidden;">
                        <div class="table-responsive">
                            <table class="table">
                                <thead>
                                    <tr>
                                        <th>Date</th>
                                        <th>Doctor &amp; Hospital</th>
                                        <th>Specialization</th>
                                        <th>Status</th>
                                        <th>Doctor Advice &amp; Notes</th>
                                        <th style="text-align: right;">Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% for (Appointment past : history) { %>
                                        <tr>
                                            <td><strong><%= past.getAppointmentDate() %></strong></td>
                                            <td>
                                                <div style="font-weight: 600; color: var(--text-main);">Dr. <%= HtmlUtil.escape(past.getDoctorName()) %></div>
                                                <% if (past.getHospitalName() != null && !past.getHospitalName().isEmpty()) { %>
                                                    <div class="text-secondary" style="font-size: 0.75rem;"><%= HtmlUtil.escape(past.getHospitalName()) %></div>
                                                <% } %>
                                            </td>
                                            <td><%= (past.getSpecialization() != null && !past.getSpecialization().isEmpty()) ? HtmlUtil.escape(past.getSpecialization()) : "General Physician" %></td>
                                            <td>
                                                <span class="badge <%= past.isCompleted() ? "badge-success" : "badge-danger" %>">
                                                    <%= past.getStatus() %>
                                                </span>
                                            </td>
                                            <td style="max-width: 320px; font-size: 0.8125rem;">
                                                <%= (past.getNotes() != null && !past.getNotes().trim().isEmpty()) ? HtmlUtil.escapeWithLineBreaks(past.getNotes()) : "<span class='text-muted'>No notes recorded</span>" %>
                                            </td>
                                            <td style="text-align: right;">
                                                <a href="<%= request.getContextPath() %>/appointments/edit?id=<%= past.getAppointmentId() %>" class="btn btn-sm btn-outline">Notes</a>
                                            </td>
                                        </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                    </div>
                <% } %>
            </div>

        </main>
    </div>
</div>

<script src="<%= request.getContextPath() %>/js/app.js"></script>
</body>
</html>
