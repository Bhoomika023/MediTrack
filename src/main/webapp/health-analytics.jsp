<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.User" %>
<%@ page import="com.meditrack.dao.HealthAnalyticsDAO.AdherenceStats" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.Map" %>
<%
    User currentUser = (User) request.getAttribute("currentUser");
    if (currentUser == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    String range = (String) request.getAttribute("range");
    if (range == null) range = "30days";
    String rangeLabel = (String) request.getAttribute("rangeLabel");
    if (rangeLabel == null) rangeLabel = "Last 30 Days";
    String startDate = (String) request.getAttribute("startDate");
    String endDate = (String) request.getAttribute("endDate");
    String filterError = (String) request.getAttribute("filterError");

    AdherenceStats adherence = (AdherenceStats) request.getAttribute("adherenceStats");
    Map<String, Integer> medStats = (Map<String, Integer>) request.getAttribute("medicineStats");
    Map<String, Integer> apptStats = (Map<String, Integer>) request.getAttribute("appointmentStats");
    Map<String, Object> recOverview = (Map<String, Object>) request.getAttribute("recordOverview");

    int medActive = (medStats != null && medStats.containsKey("ACTIVE")) ? medStats.get("ACTIVE") : 0;
    int medCompleted = (medStats != null && medStats.containsKey("COMPLETED")) ? medStats.get("COMPLETED") : 0;
    int medDiscontinued = (medStats != null && medStats.containsKey("DISCONTINUED")) ? medStats.get("DISCONTINUED") : 0;
    int medTotal = (medStats != null && medStats.containsKey("TOTAL")) ? medStats.get("TOTAL") : 0;

    int apptScheduled = (apptStats != null && apptStats.containsKey("SCHEDULED")) ? apptStats.get("SCHEDULED") : 0;
    int apptCompleted = (apptStats != null && apptStats.containsKey("COMPLETED")) ? apptStats.get("COMPLETED") : 0;
    int apptCancelled = (apptStats != null && apptStats.containsKey("CANCELLED")) ? apptStats.get("CANCELLED") : 0;
    int apptTotal = (apptStats != null && apptStats.containsKey("TOTAL")) ? apptStats.get("TOTAL") : 0;

    int recordCount = (recOverview != null && recOverview.get("recordCount") != null) ? (Integer) recOverview.get("recordCount") : 0;
    int documentCount = (recOverview != null && recOverview.get("documentCount") != null) ? (Integer) recOverview.get("documentCount") : 0;
    String lastRecordDate = (recOverview != null && recOverview.get("mostRecentRecordDate") != null) ? String.valueOf(recOverview.get("mostRecentRecordDate")) : "-";
    String lastDocDate = (recOverview != null && recOverview.get("mostRecentDocDate") != null) ? String.valueOf(recOverview.get("mostRecentDocDate")) : "-";

    boolean hasAdherenceData = (adherence != null && adherence.hasData());
    double rate = hasAdherenceData ? adherence.getAdherenceRate() : -1.0;
    String formattedRate = (adherence != null) ? adherence.getFormattedRate() : "Not enough data yet";
    int taken = (adherence != null) ? adherence.getTaken() : 0;
    int missed = (adherence != null) ? adherence.getMissed() : 0;
    int pending = (adherence != null) ? adherence.getPending() : 0;
    int totalDoses = (adherence != null) ? adherence.getTotal() : 0;

    String rateBadgeClass = !hasAdherenceData ? "badge-secondary" : (rate >= 80.0 ? "badge-success" : (rate >= 50.0 ? "badge-warning" : "badge-danger"));
    String rateColor = !hasAdherenceData ? "var(--text-secondary)" : (rate >= 80.0 ? "var(--success)" : (rate >= 50.0 ? "var(--warning)" : "var(--danger)"));
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Health Analytics &amp; Statistics – MediTrack</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="analytics" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Health Analytics &amp; Statistics" />
            <jsp:param name="pageSubtitle" value="Adherence metrics, prescription distributions, and consultation summaries." />
        </jsp:include>

        <main class="app-content">

            <% if (filterError != null && !filterError.isEmpty()) { %>
                <div class="alert alert-danger" role="alert">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="flex-shrink: 0; margin-top: 1px;"><circle cx="12" cy="12" r="10"/><line x1="12" x2="12" y1="8" y2="12"/><line x1="12" x2="12.01" y1="16" y2="16"/></svg>
                    <span><%= HtmlUtil.escape(filterError) %></span>
                </div>
            <% } %>

            <!-- Filter Controls Bar -->
            <div class="card" style="padding: 1rem 1.25rem; margin-bottom: 1.5rem;">
                <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem;">
                    <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap;">
                        <span style="font-weight: 600; font-size: 0.8125rem;">Time Period:</span>
                        <a href="health-analytics?range=7days" class="btn btn-sm <%= "7days".equals(range) ? "btn-primary" : "btn-outline" %>">7 Days</a>
                        <a href="health-analytics?range=30days" class="btn btn-sm <%= "30days".equals(range) ? "btn-primary" : "btn-outline" %>">30 Days</a>
                        <a href="health-analytics?range=90days" class="btn btn-sm <%= "90days".equals(range) ? "btn-primary" : "btn-outline" %>">90 Days</a>
                        <a href="health-analytics?range=all" class="btn btn-sm <%= "all".equals(range) ? "btn-primary" : "btn-outline" %>">All Time</a>
                    </div>

                    <a href="health-report" class="btn btn-secondary btn-sm">
                        View Consolidated Report &rarr;
                    </a>
                </div>

                <!-- Custom Date Range -->
                <form action="health-analytics" method="GET" style="display: flex; gap: 0.75rem; align-items: center; flex-wrap: wrap; margin-top: 0.875rem; padding-top: 0.75rem; border-top: 1px solid var(--border-color);">
                    <input type="hidden" name="range" value="custom">
                    <label for="startDate" class="form-label" style="margin-bottom: 0;">From:</label>
                    <input type="date" id="startDate" name="startDate" value="<%= HtmlUtil.formValue(startDate) %>" class="form-control" style="max-width: 160px; padding: 0.35rem 0.65rem;">
                    <label for="endDate" class="form-label" style="margin-bottom: 0;">To:</label>
                    <input type="date" id="endDate" name="endDate" value="<%= HtmlUtil.formValue(endDate) %>" class="form-control" style="max-width: 160px; padding: 0.35rem 0.65rem;">
                    <button type="submit" class="btn btn-outline btn-sm">Apply Custom Range</button>
                    <span class="badge badge-sage"><%= HtmlUtil.escape(rangeLabel) %></span>
                </form>
            </div>

            <!-- Adherence Highlights Card -->
            <div class="card" style="margin-bottom: 1.5rem;">
                <div class="card-header">
                    <span class="card-title">Medication Adherence Overview</span>
                    <span class="badge <%= rateBadgeClass %>">
                        <%= hasAdherenceData ? HtmlUtil.escape(formattedRate) + " Adherence Rate" : HtmlUtil.escape(formattedRate) %>
                    </span>
                </div>

                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 1.25rem; align-items: center;">
                    <div style="text-align: center; padding: 1.25rem; background: var(--bg-main); border-radius: var(--radius-md);">
                        <% if (hasAdherenceData) { %>
                            <div style="font-size: 2.5rem; font-weight: 800; color: <%= rateColor %>; line-height: 1;">
                                <%= HtmlUtil.escape(formattedRate) %>
                            </div>
                        <% } else { %>
                            <div style="font-size: 1.125rem; font-weight: 700; color: var(--text-secondary); line-height: 1.3;">
                                <%= HtmlUtil.escape(formattedRate) %>
                            </div>
                        <% } %>
                        <div class="text-secondary" style="font-size: 0.8125rem; font-weight: 600; margin-top: 0.5rem;">
                            Overall Compliance
                        </div>
                        <div class="text-muted" style="font-size: 0.75rem; margin-top: 0.25rem;">
                            <%= taken %> taken / <%= (taken + missed) %> resolved (<%= totalDoses %> total logged)
                        </div>
                    </div>

                    <div style="display: flex; flex-direction: column; gap: 0.75rem; flex: 2;">
                        <div>
                            <div style="display: flex; justify-content: space-between; font-size: 0.8125rem; margin-bottom: 0.25rem;">
                                <span><strong>Taken Doses:</strong> <%= taken %></span>
                                <span style="color: var(--success);"><%= totalDoses > 0 ? Math.round((taken * 100.0) / totalDoses) : 0 %>%</span>
                            </div>
                            <div class="progress-container">
                                <div class="progress-fill" style="width: <%= totalDoses > 0 ? (taken * 100) / totalDoses : 0 %>%; background-color: var(--success);"></div>
                            </div>
                        </div>

                        <div>
                            <div style="display: flex; justify-content: space-between; font-size: 0.8125rem; margin-bottom: 0.25rem;">
                                <span><strong>Pending Doses:</strong> <%= pending %></span>
                                <span style="color: var(--warning);"><%= totalDoses > 0 ? Math.round((pending * 100.0) / totalDoses) : 0 %>%</span>
                            </div>
                            <div class="progress-container">
                                <div class="progress-fill" style="width: <%= totalDoses > 0 ? (pending * 100) / totalDoses : 0 %>%; background-color: var(--warning);"></div>
                            </div>
                        </div>

                        <div>
                            <div style="display: flex; justify-content: space-between; font-size: 0.8125rem; margin-bottom: 0.25rem;">
                                <span><strong>Missed Doses:</strong> <%= missed %></span>
                                <span style="color: var(--danger);"><%= totalDoses > 0 ? Math.round((missed * 100.0) / totalDoses) : 0 %>%</span>
                            </div>
                            <div class="progress-container">
                                <div class="progress-fill" style="width: <%= totalDoses > 0 ? (missed * 100) / totalDoses : 0 %>%; background-color: var(--danger);"></div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Distribution Cards Grid -->
            <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 1.5rem; margin-bottom: 1.5rem;">

                <!-- Medicine Status Distribution -->
                <div class="card" style="margin-bottom: 0;">
                    <div class="card-header">
                        <span class="card-title">Medication Distribution</span>
                        <span class="badge badge-peach"><%= medTotal %> Total</span>
                    </div>

                    <div style="display: flex; flex-direction: column; gap: 0.875rem;">
                        <div style="display: flex; justify-content: space-between; align-items: center; padding: 0.75rem; background: var(--bg-main); border-radius: var(--radius-sm);">
                            <div>
                                <div style="font-weight: 600; font-size: 0.875rem;">Active Prescriptions</div>
                                <div class="text-secondary" style="font-size: 0.75rem;">Currently generating dose reminders</div>
                            </div>
                            <span class="badge badge-success"><%= medActive %> Active</span>
                        </div>

                        <div style="display: flex; justify-content: space-between; align-items: center; padding: 0.75rem; background: var(--bg-main); border-radius: var(--radius-sm);">
                            <div>
                                <div style="font-weight: 600; font-size: 0.875rem;">Completed Courses</div>
                                <div class="text-secondary" style="font-size: 0.75rem;">Prescription cycles fulfilled</div>
                            </div>
                            <span class="badge badge-secondary"><%= medCompleted %> Completed</span>
                        </div>

                        <div style="display: flex; justify-content: space-between; align-items: center; padding: 0.75rem; background: var(--bg-main); border-radius: var(--radius-sm);">
                            <div>
                                <div style="font-weight: 600; font-size: 0.875rem;">Discontinued Treatments</div>
                                <div class="text-secondary" style="font-size: 0.75rem;">Stopped on doctor advice</div>
                            </div>
                            <span class="badge badge-danger"><%= medDiscontinued %> Discontinued</span>
                        </div>
                    </div>
                </div>

                <!-- Appointment Status Distribution -->
                <div class="card" style="margin-bottom: 0;">
                    <div class="card-header">
                        <span class="card-title">Doctor Consultation Patterns</span>
                        <span class="badge badge-yellow"><%= apptTotal %> Total</span>
                    </div>

                    <div style="display: flex; flex-direction: column; gap: 0.875rem;">
                        <div style="display: flex; justify-content: space-between; align-items: center; padding: 0.75rem; background: var(--bg-main); border-radius: var(--radius-sm);">
                            <div>
                                <div style="font-weight: 600; font-size: 0.875rem;">Scheduled Consultations</div>
                                <div class="text-secondary" style="font-size: 0.75rem;">Booked clinic / hospital visits</div>
                            </div>
                            <span class="badge badge-sage"><%= apptScheduled %> Scheduled</span>
                        </div>

                        <div style="display: flex; justify-content: space-between; align-items: center; padding: 0.75rem; background: var(--bg-main); border-radius: var(--radius-sm);">
                            <div>
                                <div style="font-weight: 600; font-size: 0.875rem;">Completed Visits</div>
                                <div class="text-secondary" style="font-size: 0.75rem;">With consultation advice recorded</div>
                            </div>
                            <span class="badge badge-success"><%= apptCompleted %> Completed</span>
                        </div>

                        <div style="display: flex; justify-content: space-between; align-items: center; padding: 0.75rem; background: var(--bg-main); border-radius: var(--radius-sm);">
                            <div>
                                <div style="font-weight: 600; font-size: 0.875rem;">Cancelled Bookings</div>
                                <div class="text-secondary" style="font-size: 0.75rem;">Appointments cancelled</div>
                            </div>
                            <span class="badge badge-danger"><%= apptCancelled %> Cancelled</span>
                        </div>
                    </div>
                </div>

            </div>

            <!-- Medical Records & Documents Overview Card -->
            <div class="card" style="margin-bottom: 0;">
                <div class="card-header">
                    <span class="card-title">Medical Records &amp; Documents Overview</span>
                    <span class="badge badge-blue"><%= recordCount %> Records &bull; <%= documentCount %> Documents</span>
                </div>

                <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 1rem;">
                    <div style="padding: 0.875rem; background: var(--mod-records-bg); border: 1px solid var(--mod-records-border); border-radius: var(--radius-sm);">
                        <div class="text-secondary" style="font-size: 0.75rem; font-weight: 700; text-transform: uppercase;">Clinical Records</div>
                        <div style="font-size: 1.5rem; font-weight: 800; color: var(--deep-forest); margin-top: 0.25rem;"><%= recordCount %></div>
                        <div class="text-secondary" style="font-size: 0.75rem; margin-top: 0.25rem;">
                            Most recent visit: <strong><%= HtmlUtil.escape(lastRecordDate) %></strong>
                        </div>
                    </div>

                    <div style="padding: 0.875rem; background: var(--mod-docs-bg); border: 1px solid var(--mod-docs-border); border-radius: var(--radius-sm);">
                        <div class="text-secondary" style="font-size: 0.75rem; font-weight: 700; text-transform: uppercase;">Uploaded Documents</div>
                        <div style="font-size: 1.5rem; font-weight: 800; color: var(--deep-forest); margin-top: 0.25rem;"><%= documentCount %></div>
                        <div class="text-secondary" style="font-size: 0.75rem; margin-top: 0.25rem;">
                            Latest upload: <strong><%= HtmlUtil.escape(lastDocDate) %></strong>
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
