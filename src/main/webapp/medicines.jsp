<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.Medicine" %>
<%@ page import="com.meditrack.model.MedicineSchedule" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.ArrayList" %>
<%@ page import="java.util.List" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    List<Medicine> medicines = (List<Medicine>) request.getAttribute("medicines");
    int medicineCount = (request.getAttribute("medicineCount") != null)
            ? (Integer) request.getAttribute("medicineCount")
            : (medicines != null ? medicines.size() : 0);

    String csrfToken = (String) session.getAttribute("csrfToken");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Medicines – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="medicines" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Medicine Management" />
            <jsp:param name="pageSubtitle" value="Prescribed medications, daily schedules, and intake routines." />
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

            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.5rem; flex-wrap: wrap; gap: 0.75rem;">
                <div class="section-title" style="margin-bottom: 0;">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="m10.5 20.5 10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7Z"/><path d="m8.5 8.5 7 7"/></svg>
                    <span>Medication Prescriptions (<%= medicineCount %>)</span>
                </div>
                <div style="display: flex; gap: 0.5rem;">
                    <a href="<%= request.getContextPath() %>/medicines/add" class="btn btn-primary btn-sm">+ Add Medicine</a>
                    <a href="<%= request.getContextPath() %>/reminders" class="btn btn-secondary btn-sm">Today's Reminders</a>
                </div>
            </div>

            <% if (medicines == null || medicines.isEmpty()) { %>
                <div class="empty-state">
                    <div class="empty-state-icon" style="background-color: var(--mod-meds-badge); color: var(--mod-meds-accent);">
                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="m10.5 20.5 10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7Z"/><path d="m8.5 8.5 7 7"/></svg>
                    </div>
                    <div class="empty-state-title">No Medications Added</div>
                    <p class="empty-state-description">Add your prescribed medicines with daily intake timings to automatically receive dose reminders.</p>
                    <a href="<%= request.getContextPath() %>/medicines/add" class="btn btn-sm btn-primary">+ Add First Medicine</a>
                </div>
            <% } else { %>
                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 1.25rem;">
                    <%
                        for (Medicine med : medicines) {
                            String status = med.getStatus();
                            String badgeClass = "badge-success";
                            if (med.isCompleted()) {
                                badgeClass = "badge-secondary";
                            } else if (med.isDiscontinued()) {
                                badgeClass = "badge-danger";
                            }

                            List<MedicineSchedule> activeSchedules = new ArrayList<>();
                            if (med.getSchedules() != null) {
                                for (MedicineSchedule ms : med.getSchedules()) {
                                    if (ms.isActive()) {
                                        activeSchedules.add(ms);
                                    }
                                }
                            }
                    %>
                        <!-- Peach Tinted Border for Medicine cards -->
                        <div class="card" style="border-left: 4px solid var(--mod-meds-accent); margin-bottom: 0;">
                            <div class="card-header">
                                <div>
                                    <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap;">
                                        <span class="card-title"><%= HtmlUtil.escape(med.getMedicineName()) %></span>
                                        <span class="badge <%= badgeClass %>"><%= HtmlUtil.escape(status) %></span>
                                    </div>
                                    <div class="text-secondary" style="font-size: 0.8125rem; font-weight: 700; color: var(--mod-meds-accent); margin-top: 2px;">
                                        <%= HtmlUtil.escape(med.getDosage()) %>
                                    </div>
                                </div>
                                <div style="display: flex; gap: 0.35rem; flex-wrap: wrap;">
                                    <a href="<%= request.getContextPath() %>/medicines/edit?id=<%= med.getMedicineId() %>" class="btn btn-sm btn-outline">Edit</a>
                                    <% if (med.isActive()) { %>
                                        <form action="<%= request.getContextPath() %>/medicines/status" method="POST" style="display: inline;">
                                            <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                            <input type="hidden" name="medicineId" value="<%= med.getMedicineId() %>">
                                            <input type="hidden" name="status" value="<%= Medicine.STATUS_COMPLETED %>">
                                            <button type="submit" class="btn btn-sm btn-secondary">Complete</button>
                                        </form>
                                        <form action="<%= request.getContextPath() %>/medicines/status" method="POST" style="display: inline;" onsubmit="return confirm('Mark this medicine as discontinued?');">
                                            <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                            <input type="hidden" name="medicineId" value="<%= med.getMedicineId() %>">
                                            <input type="hidden" name="status" value="<%= Medicine.STATUS_DISCONTINUED %>">
                                            <button type="submit" class="btn btn-sm btn-outline-danger">Discontinue</button>
                                        </form>
                                    <% } else { %>
                                        <form action="<%= request.getContextPath() %>/medicines/status" method="POST" style="display: inline;">
                                            <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                            <input type="hidden" name="medicineId" value="<%= med.getMedicineId() %>">
                                            <input type="hidden" name="status" value="<%= Medicine.STATUS_ACTIVE %>">
                                            <button type="submit" class="btn btn-sm btn-success">Reactivate</button>
                                        </form>
                                    <% } %>
                                </div>
                            </div>

                            <div style="font-size: 0.8125rem; color: var(--text-secondary); margin-bottom: 0.75rem;">
                                <div>
                                    <strong>Duration:</strong>
                                    <%= med.getStartDate() != null ? med.getStartDate().toString() : "N/A" %>
                                    to
                                    <%= med.getEndDate() != null ? med.getEndDate().toString() : "Ongoing" %>
                                </div>
                                <% if (med.getInstructions() != null && !med.getInstructions().trim().isEmpty()) { %>
                                    <div style="margin-top: 4px;">
                                        <strong>Instructions:</strong> <%= HtmlUtil.escape(med.getInstructions()) %>
                                    </div>
                                <% } %>
                            </div>

                            <!-- Active Daily Timings -->
                            <div style="background: var(--bg-main); padding: 0.625rem 0.75rem; border-radius: var(--radius-sm); border: 1px solid var(--border-color);">
                                <span class="text-secondary" style="font-size: 0.75rem; font-weight: 700; font-family: var(--font-heading); text-transform: uppercase;">Daily Timings:</span>
                                <div style="display: flex; flex-wrap: wrap; gap: 0.375rem; margin-top: 0.375rem;">
                                    <% if (!activeSchedules.isEmpty()) { %>
                                        <% for (MedicineSchedule ms : activeSchedules) { %>
                                            <span class="badge badge-peach" style="font-size: 0.75rem;">
                                                <%= HtmlUtil.escape(ms.getFormattedTime()) %>
                                            </span>
                                        <% } %>
                                    <% } else { %>
                                        <span class="text-muted" style="font-size: 0.75rem;">No active timings set</span>
                                    <% } %>
                                </div>
                            </div>
                        </div>
                    <% } %>
                </div>
            <% } %>

        </main>
    </div>
</div>

<script src="<%= request.getContextPath() %>/js/app.js"></script>
</body>
</html>
