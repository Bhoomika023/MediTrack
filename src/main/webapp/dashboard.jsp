<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.User" %>
<%@ page import="com.meditrack.model.HealthProfile" %>
<%@ page import="com.meditrack.model.Appointment" %>
<%@ page import="com.meditrack.model.HealthActivity" %>
<%@ page import="com.meditrack.util.DateTimeUtil" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.List" %>
<%@ page import="java.time.LocalDate" %>
<%@ page import="java.time.LocalTime" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%
    User currentUser = (User) request.getAttribute("currentUser");
    if (currentUser == null) {
        currentUser = (User) session.getAttribute("user");
    }
    if (currentUser == null || session.getAttribute("userId") == null) {
        response.sendRedirect("login?error=unauthorized");
        return;
    }

    Boolean hasProfileObj = (Boolean) request.getAttribute("hasProfile");
    boolean hasProfile = (hasProfileObj != null) ? hasProfileObj : false;
    HealthProfile healthProfile = (HealthProfile) request.getAttribute("healthProfile");

    int medicalRecordCount = (request.getAttribute("medicalRecordCount") != null) ? (Integer) request.getAttribute("medicalRecordCount") : 0;
    int documentCount = (request.getAttribute("documentCount") != null) ? (Integer) request.getAttribute("documentCount") : 0;
    int activeMedicineCount = (request.getAttribute("activeMedicineCount") != null) ? (Integer) request.getAttribute("activeMedicineCount") : 0;
    
    int[] todayReminderCounts = (int[]) request.getAttribute("todayReminderCounts");
    if (todayReminderCounts == null) {
        todayReminderCounts = new int[]{0, 0, 0, 0};
    }
    int todayTotal = todayReminderCounts[0];
    int todayTaken = todayReminderCounts[1];
    int todayPending = todayReminderCounts[2];
    int todayMissed = todayReminderCounts[3];
    int todayTakenPct = (request.getAttribute("todayTakenPct") != null) ? (Integer) request.getAttribute("todayTakenPct") : 0;

    int upcomingAppointmentCount = (request.getAttribute("upcomingAppointmentCount") != null) ? (Integer) request.getAttribute("upcomingAppointmentCount") : 0;
    Appointment nearestAppointment = (Appointment) request.getAttribute("nearestAppointment");
    List<Appointment> topUpcoming = (List<Appointment>) request.getAttribute("topUpcoming");
    List<HealthActivity> recentActivities = (List<HealthActivity>) request.getAttribute("recentActivities");

    // Dynamic Time-of-Day Greeting (pinned to Asia/Kolkata)
    LocalTime nowTime = DateTimeUtil.nowTime();
    int hour = nowTime.getHour();
    String greeting = "Good morning";
    if (hour >= 12 && hour < 17) {
        greeting = "Good afternoon";
    } else if (hour >= 17) {
        greeting = "Good evening";
    }

    String formattedDate = DateTimeUtil.today().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"));

    // Circular gauge calculations (circumference = 2 * PI * 42 ≈ 264)
    double circumference = 2 * Math.PI * 42;
    double dashOffset = circumference - (circumference * todayTakenPct / 100.0);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Unified Wellness Dashboard – MediTrack</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body>

<div class="app-layout">
    <!-- Compact Left Sidebar -->
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="dashboard" />
    </jsp:include>

    <div class="app-main">
        <!-- Topbar -->
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Unified Dashboard" />
            <jsp:param name="pageSubtitle" value="Personal health records, daily dose tracking, and appointments." />
        </jsp:include>

        <main class="app-content">

            <!-- 1. Warm & Welcoming Hero Section -->
            <section class="dashboard-hero-banner">
                <div>
                    <span class="hero-welcome-badge">
                        <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
                        <span>Personal Wellness Space</span>
                    </span>
                    <h1 class="hero-welcome-title">
                        <%= greeting %>, <span><%= HtmlUtil.escape(currentUser.getFullName()) %></span>
                    </h1>
                    <p class="hero-welcome-subtitle">
                        Here is your complete personal health record summary and daily medication schedule for today.
                    </p>
                </div>

                <div style="display: flex; flex-direction: column; align-items: flex-end; gap: 0.75rem;">
                    <span class="hero-date-pill">
                        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect width="18" height="18" x="3" y="4" rx="2" ry="2"/><line x1="16" x2="16" y1="2" y2="6"/><line x1="8" x2="8" y1="2" y2="6"/><line x1="3" x2="21" y1="10" y2="10"/></svg>
                        <span><%= formattedDate %></span>
                    </span>
                    <div style="display: flex; gap: 0.5rem;">
                        <a href="health-analytics" class="btn btn-sm btn-outline">
                            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 3v18h18"/><path d="m19 9-5 5-4-4-3 3"/></svg>
                            <span>Analytics</span>
                        </a>
                        <a href="health-report" class="btn btn-sm btn-secondary">
                            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1-2.5-2.5Z"/></svg>
                            <span>Health Report</span>
                        </a>
                    </div>
                </div>
            </section>

            <!-- 2. Balanced 3x2 Statistics Grid (No isolated card!) -->
            <section class="stats-grid-balanced">
                <!-- Card 1: Health Profile (Soft Sage) -->
                <div class="stat-card-wellness stat-card-sage">
                    <div class="stat-header">
                        <span class="stat-title">Health Profile</span>
                        <div class="stat-icon-wrapper">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
                        </div>
                    </div>
                    <div class="stat-number">
                        <%= hasProfile ? "<span class='badge badge-sage' style='font-size:0.875rem;'>Configured</span>" : "<span class='badge badge-warning' style='font-size:0.875rem;'>Pending</span>" %>
                    </div>
                    <div class="stat-subtitle">
                        <%= (healthProfile != null && healthProfile.getBloodGroup() != null && !healthProfile.getBloodGroup().isEmpty()) ? "Blood Group: " + HtmlUtil.escape(healthProfile.getBloodGroup()) : "Personal vitals" %>
                    </div>
                </div>

                <!-- Card 2: Medical Records (Powder Blue) -->
                <div class="stat-card-wellness stat-card-blue">
                    <div class="stat-header">
                        <span class="stat-title">Medical Records</span>
                        <div class="stat-icon-wrapper">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/><polyline points="14 2 14 8 20 8"/><line x1="16" x2="8" y1="13" y2="13"/><line x1="16" x2="8" y1="17" y2="17"/></svg>
                        </div>
                    </div>
                    <div class="stat-number"><%= medicalRecordCount %></div>
                    <div class="stat-subtitle">Clinical diagnoses on file</div>
                </div>

                <!-- Card 3: Medical Documents (Soft Lavender) -->
                <div class="stat-card-wellness stat-card-lavender">
                    <div class="stat-header">
                        <span class="stat-title">Medical Documents</span>
                        <div class="stat-icon-wrapper">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" x2="12" y1="3" y2="15"/></svg>
                        </div>
                    </div>
                    <div class="stat-number"><%= documentCount %></div>
                    <div class="stat-subtitle">PDF reports &amp; lab images</div>
                </div>

                <!-- Card 4: Active Medicines (Warm Peach) -->
                <div class="stat-card-wellness stat-card-peach">
                    <div class="stat-header">
                        <span class="stat-title">Active Medicines</span>
                        <div class="stat-icon-wrapper">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="m10.5 20.5 10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7Z"/><path d="m8.5 8.5 7 7"/></svg>
                        </div>
                    </div>
                    <div class="stat-number"><%= activeMedicineCount %></div>
                    <div class="stat-subtitle">Scheduled prescriptions</div>
                </div>

                <!-- Card 5: Upcoming Appointments (Soft Yellow) -->
                <div class="stat-card-wellness stat-card-yellow">
                    <div class="stat-header">
                        <span class="stat-title">Upcoming Visits</span>
                        <div class="stat-icon-wrapper">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect width="18" height="18" x="3" y="4" rx="2" ry="2"/><line x1="16" x2="16" y1="2" y2="6"/><line x1="8" x2="8" y1="2" y2="6"/><line x1="3" x2="21" y1="10" y2="10"/></svg>
                        </div>
                    </div>
                    <div class="stat-number"><%= upcomingAppointmentCount %></div>
                    <div class="stat-subtitle">Booked consultations</div>
                </div>

                <!-- Card 6: Daily Adherence Rate (Deep Forest Green) -->
                <div class="stat-card-wellness stat-card-forest">
                    <div class="stat-header">
                        <span class="stat-title">Today's Adherence</span>
                        <div class="stat-icon-wrapper">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
                        </div>
                    </div>
                    <div class="stat-number"><%= todayTotal > 0 ? todayTakenPct + "%" : "0%" %></div>
                    <div class="stat-subtitle"><%= todayTaken %> of <%= todayTotal %> doses taken</div>
                </div>
            </section>

            <!-- 3. Prominent Medicine Adherence Widget -->
            <section class="adherence-highlight-card">
                <div class="adherence-widget-body">
                    <!-- Circular Visual Gauge -->
                    <div class="adherence-gauge">
                        <svg class="gauge-svg" width="96" height="96" viewBox="0 0 96 96">
                            <circle class="gauge-circle-bg" cx="48" cy="48" r="42" />
                            <circle class="gauge-circle-fill" cx="48" cy="48" r="42" 
                                    stroke-dasharray="<%= circumference %>" 
                                    stroke-dashoffset="<%= dashOffset %>" />
                        </svg>
                        <div class="gauge-text">
                            <div class="gauge-pct"><%= todayTotal > 0 ? todayTakenPct : 0 %>%</div>
                            <div class="gauge-label">Adherence</div>
                        </div>
                    </div>

                    <!-- Breakdown Numbers & Explanations -->
                    <div class="adherence-breakdown">
                        <div>
                            <h3 class="adherence-meta-title">Today's Medicine Intake Progress</h3>
                            <p class="text-secondary" style="font-size: 0.8125rem;">
                                Keeping up with your prescription schedules maintains a healthy recovery streak.
                            </p>
                        </div>

                        <div class="adherence-pill-row">
                            <div class="adherence-pill taken">
                                <span class="status-dot success"></span>
                                <span><%= todayTaken %> Taken</span>
                            </div>
                            <div class="adherence-pill pending">
                                <span class="status-dot warning"></span>
                                <span><%= todayPending %> Pending</span>
                            </div>
                            <div class="adherence-pill missed">
                                <span class="status-dot danger"></span>
                                <span><%= todayMissed %> Missed</span>
                            </div>
                            <span class="text-muted" style="font-size: 0.8125rem; margin-left: 0.5rem;">
                                Total <%= todayTotal %> doses scheduled today
                            </span>
                        </div>
                    </div>

                    <!-- Direct Action CTA -->
                    <div>
                        <a href="reminders" class="btn btn-primary">
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
                            <span>Log Today's Doses</span>
                        </a>
                    </div>
                </div>
            </section>

            <!-- 4. Coordinated Healthcare Modules (6 Distinct Color-Coded Panels) -->
            <section style="margin-bottom: 2rem;">
                <div class="section-title" style="margin-bottom: 1.125rem;">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect width="7" height="9" x="3" y="3" rx="1"/><rect width="7" height="5" x="14" y="3" rx="1"/><rect width="7" height="9" x="14" y="12" rx="1"/><rect width="7" height="5" x="3" y="16" rx="1"/></svg>
                    <span>Healthcare Management Modules</span>
                </div>

                <div class="modules-grid">
                    <!-- Module 1: Personal Health Profile (Sage) -->
                    <div class="module-card module-profile">
                        <div class="module-header">
                            <div class="module-icon-box">
                                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
                            </div>
                            <%= hasProfile ? "<span class='badge badge-sage'>Active</span>" : "<span class='badge badge-warning'>Action Needed</span>" %>
                        </div>
                        <h3 class="module-title">Health Profile</h3>
                        <p class="module-desc">
                            <% if (hasProfile && healthProfile != null) { %>
                                Blood Group: <strong><%= (healthProfile.getBloodGroup() != null && !healthProfile.getBloodGroup().isEmpty()) ? HtmlUtil.escape(healthProfile.getBloodGroup()) : "N/A" %></strong><% if (healthProfile.hasBmiData()) { %> &bull; BMI: <strong><%= HtmlUtil.escape(healthProfile.getFormattedBmi()) %></strong><% } %> &bull; Emergency contact &amp; allergies configured.
                            <% } else { %>
                                Complete emergency contacts, blood type, known allergies and chronic vitals.
                            <% } %>
                        </p>
                        <div class="module-actions">
                            <a href="health-profile" class="btn btn-sm btn-primary">View Profile</a>
                            <a href="health-profile/edit" class="btn btn-sm btn-outline">Update</a>
                        </div>
                    </div>

                    <!-- Module 2: Medical History & Records (Powder Blue) -->
                    <div class="module-card module-records">
                        <div class="module-header">
                            <div class="module-icon-box">
                                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/><polyline points="14 2 14 8 20 8"/><line x1="16" x2="8" y1="13" y2="13"/><line x1="16" x2="8" y1="17" y2="17"/></svg>
                            </div>
                            <span class="badge badge-blue"><%= medicalRecordCount %> Records</span>
                        </div>
                        <h3 class="module-title">Medical Records</h3>
                        <p class="module-desc">
                            Record physician findings, diagnoses, prescription histories, and treatment recommendations.
                        </p>
                        <div class="module-actions">
                            <a href="medical-records" class="btn btn-sm btn-primary">Browse Records</a>
                            <a href="medical-records/add" class="btn btn-sm btn-outline">+ Add Entry</a>
                        </div>
                    </div>

                    <!-- Module 3: Medical Documents & Uploads (Lavender) -->
                    <div class="module-card module-docs">
                        <div class="module-header">
                            <div class="module-icon-box">
                                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" x2="12" y1="3" y2="15"/></svg>
                            </div>
                            <span class="badge badge-lavender"><%= documentCount %> Documents</span>
                        </div>
                        <h3 class="module-title">Document Repository</h3>
                        <p class="module-desc">
                            Safely store and stream lab test PDFs, blood reports, X-rays and physician certificates.
                        </p>
                        <div class="module-actions">
                            <a href="medical-records#upload-section" class="btn btn-sm btn-primary">Repository</a>
                            <a href="medical-records#upload-section" class="btn btn-sm btn-outline">Upload File</a>
                        </div>
                    </div>

                    <!-- Module 4: Medicine Schedules (Warm Peach) -->
                    <div class="module-card module-meds">
                        <div class="module-header">
                            <div class="module-icon-box">
                                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="m10.5 20.5 10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7Z"/><path d="m8.5 8.5 7 7"/></svg>
                            </div>
                            <span class="badge badge-peach"><%= activeMedicineCount %> Active</span>
                        </div>
                        <h3 class="module-title">Prescribed Medicines</h3>
                        <p class="module-desc">
                            Manage daily dosage intake routines, course durations, and multi-time schedules.
                        </p>
                        <div class="module-actions">
                            <a href="medicines" class="btn btn-sm btn-primary">View Medicines</a>
                            <a href="medicines/add" class="btn btn-sm btn-outline">+ Add Medicine</a>
                        </div>
                    </div>

                    <!-- Module 5: Doctor Appointments (Soft Yellow) -->
                    <div class="module-card module-appts">
                        <div class="module-header">
                            <div class="module-icon-box">
                                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect width="18" height="18" x="3" y="4" rx="2" ry="2"/><line x1="16" x2="16" y1="2" y2="6"/><line x1="8" x2="8" y1="2" y2="6"/><line x1="3" x2="21" y1="10" y2="10"/></svg>
                            </div>
                            <span class="badge badge-yellow"><%= upcomingAppointmentCount %> Scheduled</span>
                        </div>
                        <h3 class="module-title">Doctor Appointments</h3>
                        <p class="module-desc">
                            <% if (nearestAppointment != null) { %>
                                Next: <strong>Dr. <%= HtmlUtil.escape(nearestAppointment.getDoctorName()) %></strong> on <%= nearestAppointment.getAppointmentDate() %>.
                            <% } else { %>
                                Schedule specialist appointments, clinic visits, and manage doctor advice.
                            <% } %>
                        </p>
                        <div class="module-actions">
                            <a href="appointments" class="btn btn-sm btn-primary">Appointments</a>
                            <a href="appointments/add" class="btn btn-sm btn-outline">+ Book Visit</a>
                        </div>
                    </div>

                    <!-- Module 6: Analytics & Printable Reports (Forest Green) -->
                    <div class="module-card module-insights">
                        <div class="module-header">
                            <div class="module-icon-box">
                                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1-2.5-2.5Z"/><path d="M6 6h10"/><path d="M6 10h10"/></svg>
                            </div>
                            <span class="badge badge-sage">Unified</span>
                        </div>
                        <h3 class="module-title">Health Reports</h3>
                        <p class="module-desc">
                            Review medication compliance analytics and print a consolidated health summary for your physician.
                        </p>
                        <div class="module-actions">
                            <a href="health-analytics" class="btn btn-sm btn-primary">Analytics</a>
                            <a href="health-report" class="btn btn-sm btn-outline">Print Summary</a>
                        </div>
                    </div>
                </div>
            </section>

            <!-- 5. Dual Columns: Upcoming Appointments & Activity Timeline -->
            <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: 1.5rem;">
                
                <!-- Upcoming Appointments Preview -->
                <div class="card" style="margin-bottom: 0;">
                    <div class="card-header">
                        <span class="card-title" style="display: flex; align-items: center; gap: 0.5rem;">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect width="18" height="18" x="3" y="4" rx="2" ry="2"/><line x1="16" x2="16" y1="2" y2="6"/><line x1="8" x2="8" y1="2" y2="6"/><line x1="3" x2="21" y1="10" y2="10"/></svg>
                            <span>Upcoming Consultations</span>
                        </span>
                        <a href="appointments" style="font-size: 0.8125rem; font-weight: 700;">View All (<%= upcomingAppointmentCount %>) &rarr;</a>
                    </div>

                    <% if (topUpcoming == null || topUpcoming.isEmpty()) { %>
                        <div class="empty-state" style="padding: 2rem 1rem;">
                            <div class="empty-state-icon" style="background-color: var(--mod-appts-badge); color: var(--mod-appts-accent);">
                                <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect width="18" height="18" x="3" y="4" rx="2" ry="2"/><line x1="16" x2="16" y1="2" y2="6"/><line x1="8" x2="8" y1="2" y2="6"/><line x1="3" x2="21" y1="10" y2="10"/></svg>
                            </div>
                            <div class="empty-state-title">No Consultations Scheduled</div>
                            <p class="empty-state-description" style="font-size: 0.8125rem;">Keep clinical visits and checkups organized with reminders.</p>
                            <a href="appointments/add" class="btn btn-sm btn-primary">+ Schedule Appointment</a>
                        </div>
                    <% } else { %>
                        <div style="display: flex; flex-direction: column; gap: 0.75rem;">
                            <% for (Appointment appt : topUpcoming) { %>
                                <div class="appointment-item-card">
                                    <div>
                                        <div style="font-weight: 700; color: var(--deep-forest); font-size: 0.9375rem;">
                                            Dr. <%= HtmlUtil.escape(appt.getDoctorName()) %>
                                        </div>
                                        <div class="text-secondary" style="font-size: 0.8125rem; margin-top: 2px;">
                                            <%= (appt.getSpecialization() != null && !appt.getSpecialization().isEmpty()) ? HtmlUtil.escape(appt.getSpecialization()) : "General Physician" %>
                                            <% if (appt.getHospitalName() != null && !appt.getHospitalName().isEmpty()) { %>
                                                &bull; <%= HtmlUtil.escape(appt.getHospitalName()) %>
                                            <% } %>
                                        </div>
                                        <div style="margin-top: 0.5rem; font-size: 0.75rem; color: var(--deep-forest); font-weight: 600;">
                                            &#x1F4C5; <%= appt.getAppointmentDate() %> at <%= appt.getFormattedTime() %>
                                        </div>
                                    </div>
                                    <span class="badge badge-yellow">Scheduled</span>
                                </div>
                            <% } %>
                        </div>
                    <% } %>
                </div>

                <!-- Recent Health Activity Timeline -->
                <div class="card" style="margin-bottom: 0;">
                    <div class="card-header">
                        <span class="card-title" style="display: flex; align-items: center; gap: 0.5rem;">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/><polyline points="14 2 14 8 20 8"/></svg>
                            <span>Recent Medical Activity</span>
                        </span>
                        <span class="text-muted" style="font-size: 0.75rem;">Latest 5 actions</span>
                    </div>

                    <% if (recentActivities == null || recentActivities.isEmpty()) { %>
                        <div class="empty-state" style="padding: 2rem 1rem;">
                            <div class="empty-state-icon">
                                <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/></svg>
                            </div>
                            <div class="empty-state-title">No Recent Activity</div>
                            <p class="empty-state-description" style="font-size: 0.8125rem;">Medical entries, document uploads, and scheduled appointments will appear here.</p>
                        </div>
                    <% } else { %>
                        <div class="activity-timeline">
                            <% for (HealthActivity act : recentActivities) { %>
                                <div class="activity-timeline-item">
                                    <div class="activity-icon-bubble">
                                        <%= act.getIcon() %>
                                    </div>
                                    <div class="activity-content">
                                        <div style="display: flex; justify-content: space-between; align-items: baseline;">
                                            <span style="font-weight: 700; font-size: 0.84375rem; color: var(--deep-forest); white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
                                                <%= HtmlUtil.escape(act.getTitle()) %>
                                            </span>
                                            <span class="badge <%= act.getBadgeClass() %>" style="font-size: 0.6875rem; padding: 0.15rem 0.45rem;">
                                                <%= act.getTypeDisplayName() %>
                                            </span>
                                        </div>
                                        <div class="text-secondary" style="font-size: 0.78125rem; margin-top: 2px;">
                                            <%= HtmlUtil.escape(act.getDescription()) %>
                                        </div>
                                        <div class="text-muted" style="font-size: 0.6875rem; margin-top: 2px;">
                                            <%= act.getFormattedDate() %>
                                        </div>
                                    </div>
                                </div>
                            <% } %>
                        </div>
                    <% } %>
                </div>

            </div>

        </main>
    </div>
</div>

<script src="js/app.js"></script>
</body>
</html>
