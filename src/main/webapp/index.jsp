<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.User" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.UUID" %>
<%
    Integer loggedInUserId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    String loggedInUserName = (session != null) ? (String) session.getAttribute("userName") : null;
    String contextPath = request.getContextPath();
    String csrfToken = (session != null) ? (String) session.getAttribute("csrfToken") : null;
    if (session != null && loggedInUserId != null && csrfToken == null) {
        csrfToken = UUID.randomUUID().toString();
        session.setAttribute("csrfToken", csrfToken);
    }
    if (csrfToken == null) {
        csrfToken = "";
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>MediTrack – Personal Health Record &amp; Medicine Management</title>
    <link rel="stylesheet" href="<%= contextPath %>/css/style.css">
</head>
<body>

    <!-- Public Navigation Bar -->
    <header class="public-navbar">
        <a href="index.jsp" class="brand-link">
            <span class="brand-icon">
                <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>
                    <path d="M12 5v14"/>
                    <path d="M5 12h14"/>
                </svg>
            </span>
            <span class="brand-text">Medi<span class="brand-accent">Track</span></span>
        </a>
        <div style="display: flex; align-items: center; gap: 0.75rem;">
            <% if (loggedInUserId != null) { %>
                <a href="dashboard" class="btn btn-primary btn-sm">My Dashboard</a>
                <form action="<%= contextPath %>/logout" method="post" style="margin: 0; display: inline-flex;">
                    <input type="hidden" name="csrfToken" value="<%= HtmlUtil.escape(csrfToken) %>">
                    <button type="submit" class="btn btn-outline-danger btn-sm">Sign Out</button>
                </form>
            <% } else { %>
                <a href="login.jsp" class="btn btn-outline btn-sm">Sign In</a>
                <a href="register.jsp" class="btn btn-primary btn-sm">Create Account</a>
            <% } %>
        </div>
    </header>

    <!-- Main Container -->
    <main class="public-container">
        
        <!-- Hero Section -->
        <section class="hero-section">
            <div class="hero-pill">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/>
                    <polyline points="22 4 12 14.01 9 11.01"/>
                </svg>
                <span>Unified Personal Healthcare Platform</span>
            </div>
            <h1 class="hero-title">Your Health Records, Medicines and Care — <span>All in One Place.</span></h1>
            <p class="hero-subtitle">
                A calm, organized, and secure space to maintain your medical history, manage daily prescription schedules, log adherence, and coordinate doctor consultations effortlessly.
            </p>
            <div class="hero-actions">
                <% if (loggedInUserId != null) { %>
                    <a href="dashboard" class="btn btn-primary btn-lg">Open Your Dashboard &rarr;</a>
                    <a href="db-test" class="btn btn-secondary btn-lg">System Status</a>
                <% } else { %>
                    <a href="register.jsp" class="btn btn-primary btn-lg">Create Free Account</a>
                    <a href="login.jsp" class="btn btn-outline btn-lg">Sign In to MediTrack</a>
                <% } %>
            </div>
        </section>

        <!-- Feature Grid -->
        <section id="modules" style="margin-top: 3.5rem;">
            <div style="text-align: center; margin-bottom: 2rem;">
                <h2 style="font-size: 1.5rem; font-weight: 700; margin-bottom: 0.35rem;">Comprehensive Health Management</h2>
                <p class="text-secondary" style="max-width: 540px; margin: 0 auto;">Designed with wellness in mind — minimalist, intuitive, and focused on patient clarity.</p>
            </div>

            <div class="feature-grid">
                <!-- Feature 1 -->
                <div class="feature-card">
                    <div class="feature-icon-box">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/>
                            <circle cx="12" cy="7" r="4"/>
                        </svg>
                    </div>
                    <h3 class="feature-title">Personal Health Profile</h3>
                    <p class="feature-desc">Store vital information including blood group, emergency contacts, known allergies, chronic conditions, and general health notes.</p>
                </div>

                <!-- Feature 2 -->
                <div class="feature-card">
                    <div class="feature-icon-box">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/>
                            <polyline points="14 2 14 8 20 8"/>
                            <line x1="16" x2="8" y1="13" y2="13"/>
                            <line x1="16" x2="8" y1="17" y2="17"/>
                        </svg>
                    </div>
                    <h3 class="feature-title">Medical Records &amp; Documents</h3>
                    <p class="feature-desc">Safely record clinical histories, diagnoses, and lab test results, complete with secure digital PDF and image attachment storage.</p>
                </div>

                <!-- Feature 3 -->
                <div class="feature-card">
                    <div class="feature-icon-box">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <path d="m10.5 20.5 10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7Z"/>
                            <path d="m8.5 8.5 7 7"/>
                        </svg>
                    </div>
                    <h3 class="feature-title">Daily Medicine Timings</h3>
                    <p class="feature-desc">Configure multiple dose schedules per medication with ease, track active treatments, and view adherence streaks.</p>
                </div>

                <!-- Feature 4 -->
                <div class="feature-card">
                    <div class="feature-icon-box">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <circle cx="12" cy="12" r="10"/>
                            <polyline points="12 6 12 12 16 14"/>
                        </svg>
                    </div>
                    <h3 class="feature-title">Daily Dose Reminders</h3>
                    <p class="feature-desc">Intuitive daily timeline with one-click status logging: mark scheduled medicines as Taken, Missed, or Pending in real time.</p>
                </div>

                <!-- Feature 5 -->
                <div class="feature-card">
                    <div class="feature-icon-box">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <rect width="18" height="18" x="3" y="4" rx="2" ry="2"/>
                            <line x1="16" x2="16" y1="2" y2="6"/>
                            <line x1="8" x2="8" y1="2" y2="6"/>
                            <line x1="3" x2="21" y1="10" y2="10"/>
                        </svg>
                    </div>
                    <h3 class="feature-title">Doctor Appointments</h3>
                    <p class="feature-desc">Schedule and track doctor visits, hospital venues, and maintain complete consultation notes and follow-up guidance.</p>
                </div>

                <!-- Feature 6 -->
                <div class="feature-card">
                    <div class="feature-icon-box">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1-2.5-2.5Z"/>
                            <path d="M6 6h10"/>
                            <path d="M6 10h10"/>
                        </svg>
                    </div>
                    <h3 class="feature-title">Analytics &amp; Printable Reports</h3>
                    <p class="feature-desc">Gain insights through medication adherence gauges and print a comprehensive health summary report for physician consultations.</p>
                </div>
            </div>
        </section>

    </main>

    <footer style="margin-top: 4rem; padding: 2rem 0; border-top: 1px solid var(--border-color); text-align: center; color: var(--text-secondary); font-size: 0.8125rem;">
        <div class="public-container" style="padding-top: 0; padding-bottom: 0;">
            <p>&copy; 2026 MediTrack Personal Health System. Designed for wellness and peace of mind.</p>
        </div>
    </footer>

    <script src="<%= contextPath %>/js/app.js"></script>
</body>
</html>
