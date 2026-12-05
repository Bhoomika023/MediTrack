<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.MedicationLog" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.List" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    List<MedicationLog> historyLogs = (List<MedicationLog>) request.getAttribute("historyLogs");
    int historyCount = (request.getAttribute("historyCount") != null)
            ? (Integer) request.getAttribute("historyCount")
            : (historyLogs != null ? historyLogs.size() : 0);
    String filterDate = (String) request.getAttribute("filterDate");
    if (filterDate == null) {
        filterDate = "";
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Medication Adherence History – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="history" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Medication Adherence History" />
            <jsp:param name="pageSubtitle" value="Review historical intake timestamps and medication adherence." />
        </jsp:include>

        <main class="app-content">

            <!-- Filter Controls -->
            <div class="card" style="padding: 1rem 1.25rem; margin-bottom: 1.5rem;">
                <form action="<%= request.getContextPath() %>/medication-history"
                      method="GET"
                      style="display: flex; gap: 0.75rem; align-items: center; flex-wrap: wrap;">
                    <label for="filterDate" class="form-label" style="margin-bottom: 0;">Filter by Date:</label>
                    <input type="date"
                           id="filterDate"
                           name="filterDate"
                           class="form-control"
                           style="max-width: 180px;"
                           value="<%= HtmlUtil.formValue(filterDate) %>">
                    <button type="submit" class="btn btn-primary btn-sm">Filter</button>
                    <% if (!filterDate.isEmpty()) { %>
                        <a href="<%= request.getContextPath() %>/medication-history" class="btn btn-outline btn-sm">Clear</a>
                    <% } %>
                    <div style="margin-left: auto;">
                        <span class="badge badge-sage"><%= historyCount %> Records</span>
                    </div>
                </form>
            </div>

            <% if (historyLogs == null || historyLogs.isEmpty()) { %>
                <div class="empty-state">
                    <div class="empty-state-icon">
                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l4 2"/></svg>
                    </div>
                    <div class="empty-state-title">No Medication Logs Recorded</div>
                    <p class="empty-state-description">
                        <% if (!filterDate.isEmpty()) { %>
                            No logs found for <strong><%= HtmlUtil.escape(filterDate) %></strong>.
                        <% } else { %>
                            Medication logs are recorded automatically as you mark daily reminders as Taken or Missed.
                        <% } %>
                    </p>
                    <a href="<%= request.getContextPath() %>/reminders" class="btn btn-sm btn-primary">Open Daily Reminders</a>
                </div>
            <% } else { %>
                <div class="card" style="padding: 0; overflow: hidden;">
                    <div class="table-responsive">
                        <table class="table">
                            <thead>
                                <tr>
                                    <th>Date</th>
                                    <th>Time</th>
                                    <th>Medicine Name</th>
                                    <th>Dosage</th>
                                    <th>Adherence Status</th>
                                    <th>Logged At</th>
                                </tr>
                            </thead>
                            <tbody>
                                <%
                                    for (MedicationLog log : historyLogs) {
                                        String status = log.getStatus();
                                        String badgeClass = "badge-warning";
                                        if (log.isTaken()) {
                                            badgeClass = "badge-success";
                                        } else if (log.isMissed()) {
                                            badgeClass = "badge-danger";
                                        }
                                %>
                                    <tr>
                                        <td><strong><%= log.getLogDate() != null ? log.getLogDate().toString() : "-" %></strong></td>
                                        <td><%= HtmlUtil.escape(log.getFormattedTime()) %></td>
                                        <td style="font-weight: 600; color: var(--text-main);"><%= HtmlUtil.escape(log.getMedicineName()) %></td>
                                        <td class="text-secondary"><%= HtmlUtil.escape(log.getDosage()) %></td>
                                        <td>
                                            <span class="badge <%= badgeClass %>"><%= HtmlUtil.escape(status) %></span>
                                        </td>
                                        <td style="font-size: 0.8125rem; color: var(--text-secondary);">
                                            <%= log.getMarkedAt() != null ? log.getMarkedAt().toString().substring(0, 16) : "-" %>
                                        </td>
                                    </tr>
                                <% } %>
                            </tbody>
                        </table>
                    </div>
                </div>
            <% } %>

        </main>
    </div>
</div>

<script src="<%= request.getContextPath() %>/js/app.js"></script>
</body>
</html>
