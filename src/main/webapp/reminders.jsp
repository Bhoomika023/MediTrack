<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.MedicationLog" %>
<%@ page import="com.meditrack.util.DateTimeUtil" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.List" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    List<MedicationLog> todayLogs = (List<MedicationLog>) request.getAttribute("todayLogs");
    int[] counts = (int[]) request.getAttribute("counts");
    if (counts == null) {
        counts = new int[]{0, 0, 0, 0};
    }
    int totalCount = counts[0];
    int takenCount = counts[1];
    int pendingCount = counts[2];
    int missedCount = counts[3];

    String todayDate = (String) request.getAttribute("todayDate");
    if (todayDate == null) {
        todayDate = DateTimeUtil.today().toString();
    }
    String csrfToken = (String) session.getAttribute("csrfToken");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Daily Medicine Reminders – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="reminders" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Daily Medicine Reminders" />
            <jsp:param name="pageSubtitle" value="Scheduled doses for today. Mark each medication as Taken or Missed." />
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

            <!-- Summary Stat Cards -->
            <div class="stats-grid" style="grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); margin-bottom: 1.5rem;">
                <div class="stat-card">
                    <div class="stat-card-header">
                        <span class="stat-label">Total Scheduled</span>
                        <div class="stat-icon blue">&#x23F0;</div>
                    </div>
                    <div class="stat-value"><%= totalCount %></div>
                    <div class="stat-subtext"><%= todayDate %></div>
                </div>

                <div class="stat-card">
                    <div class="stat-card-header">
                        <span class="stat-label">Taken</span>
                        <div class="stat-icon" style="background: var(--success-bg); color: var(--success);">&#x2714;</div>
                    </div>
                    <div class="stat-value" style="color: var(--success);"><%= takenCount %></div>
                    <div class="stat-subtext">Completed doses</div>
                </div>

                <div class="stat-card">
                    <div class="stat-card-header">
                        <span class="stat-label">Pending</span>
                        <div class="stat-icon" style="background: var(--warning-bg); color: var(--warning);">&#x23F3;</div>
                    </div>
                    <div class="stat-value" style="color: var(--warning);"><%= pendingCount %></div>
                    <div class="stat-subtext">Awaiting intake</div>
                </div>

                <div class="stat-card">
                    <div class="stat-card-header">
                        <span class="stat-label">Missed</span>
                        <div class="stat-icon" style="background: var(--danger-bg); color: var(--danger);">&#x2716;</div>
                    </div>
                    <div class="stat-value" style="color: var(--danger);"><%= missedCount %></div>
                    <div class="stat-subtext">Doses skipped</div>
                </div>
            </div>

            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem;">
                <div class="section-title" style="margin-bottom: 0;">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
                    <span>Today's Dose Schedule</span>
                </div>
                <div style="display: flex; gap: 0.5rem;">
                    <a href="<%= request.getContextPath() %>/medicines/add" class="btn btn-outline btn-sm">+ Add Medicine</a>
                    <a href="<%= request.getContextPath() %>/medication-history" class="btn btn-secondary btn-sm">Adherence History</a>
                </div>
            </div>

            <% if (todayLogs == null || todayLogs.isEmpty()) { %>
                <div class="empty-state">
                    <div class="empty-state-icon">
                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
                    </div>
                    <div class="empty-state-title">No Scheduled Doses Today</div>
                    <p class="empty-state-description">You have no active medications due for <%= todayDate %>. Configure medicine timings to generate daily dose reminders.</p>
                    <a href="<%= request.getContextPath() %>/medicines/add" class="btn btn-sm btn-primary">+ Add a Prescribed Medicine</a>
                </div>
            <% } else { %>
                <div style="display: flex; flex-direction: column; gap: 0.75rem;">
                    <% for (MedicationLog log : todayLogs) { %>
                        <div class="card" style="margin-bottom: 0; padding: 1rem 1.25rem;">
                            <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem;">
                                <div style="display: flex; align-items: center; gap: 1rem;">
                                    <div style="background: var(--soft-sage); color: var(--deep-forest); font-weight: 700; font-size: 0.9375rem; padding: 0.45rem 0.875rem; border-radius: var(--radius-sm); min-width: 80px; text-align: center;">
                                        <%= HtmlUtil.escape(log.getFormattedTime()) %>
                                    </div>
                                    <div>
                                        <div style="font-weight: 700; font-size: 1rem; color: var(--text-main);">
                                            <%= HtmlUtil.escape(log.getMedicineName()) %>
                                        </div>
                                        <div class="text-secondary" style="font-size: 0.8125rem;">
                                            <strong>Dosage:</strong> <%= HtmlUtil.escape(log.getDosage()) %>
                                            <% if (log.getInstructions() != null && !log.getInstructions().trim().isEmpty()) { %>
                                                &bull; <%= HtmlUtil.escape(log.getInstructions()) %>
                                            <% } %>
                                        </div>
                                    </div>
                                </div>

                                <div style="display: flex; align-items: center; gap: 0.75rem;">
                                    <!-- Current Status Pill -->
                                    <% if (log.isTaken()) { %>
                                        <span class="badge badge-success">Taken</span>
                                    <% } else if (log.isMissed()) { %>
                                        <span class="badge badge-danger">Missed</span>
                                    <% } else { %>
                                        <span class="badge badge-warning">Pending</span>
                                    <% } %>

                                    <!-- Status Actions -->
                                    <div style="display: flex; gap: 0.375rem;">
                                        <% if (!log.isTaken()) { %>
                                            <form action="<%= request.getContextPath() %>/reminders/update-status" method="POST" style="display: inline;">
                                                <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                                <input type="hidden" name="logId" value="<%= log.getLogId() %>">
                                                <input type="hidden" name="status" value="<%= MedicationLog.STATUS_TAKEN %>">
                                                <button type="submit" class="btn btn-sm btn-success">Mark Taken</button>
                                            </form>
                                        <% } %>

                                        <% if (!log.isMissed()) { %>
                                            <form action="<%= request.getContextPath() %>/reminders/update-status" method="POST" style="display: inline;">
                                                <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                                <input type="hidden" name="logId" value="<%= log.getLogId() %>">
                                                <input type="hidden" name="status" value="<%= MedicationLog.STATUS_MISSED %>">
                                                <button type="submit" class="btn btn-sm btn-outline-danger">Missed</button>
                                            </form>
                                        <% } %>

                                        <% if (!log.isPending()) { %>
                                            <form action="<%= request.getContextPath() %>/reminders/update-status" method="POST" style="display: inline;">
                                                <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                                <input type="hidden" name="logId" value="<%= log.getLogId() %>">
                                                <input type="hidden" name="status" value="<%= MedicationLog.STATUS_PENDING %>">
                                                <button type="submit" class="btn btn-sm btn-outline">Reset</button>
                                            </form>
                                        <% } %>
                                    </div>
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
