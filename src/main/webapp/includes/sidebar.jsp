<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.UUID" %>
<%
    String activePage = request.getParameter("active") != null ? request.getParameter("active") : "";
    String contextPath = request.getContextPath();
    String csrfToken = (session != null) ? (String) session.getAttribute("csrfToken") : null;
    if (session != null && session.getAttribute("userId") != null && csrfToken == null) {
        csrfToken = UUID.randomUUID().toString();
        session.setAttribute("csrfToken", csrfToken);
    }
    if (csrfToken == null) {
        csrfToken = "";
    }
%>
<aside class="app-sidebar" id="appSidebar">
    <div class="sidebar-brand">
        <a href="<%= contextPath %>/dashboard" class="brand-link">
            <span class="brand-icon">
                <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>
                    <path d="M12 5v14"/>
                    <path d="M5 12h14"/>
                </svg>
            </span>
            <span class="brand-text">Medi<span class="brand-accent">Track</span></span>
        </a>
    </div>

    <div class="sidebar-section-label">MAIN NAVIGATION</div>
    <nav class="sidebar-nav">
        <a href="<%= contextPath %>/dashboard" class="nav-item <%= "dashboard".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <rect width="7" height="9" x="3" y="3" rx="1"/>
                <rect width="7" height="5" x="14" y="3" rx="1"/>
                <rect width="7" height="9" x="14" y="12" rx="1"/>
                <rect width="7" height="5" x="3" y="16" rx="1"/>
            </svg>
            <span class="nav-label">Dashboard</span>
        </a>

        <a href="<%= contextPath %>/health-profile" class="nav-item <%= "profile".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/>
                <circle cx="12" cy="7" r="4"/>
            </svg>
            <span class="nav-label">Health Profile</span>
        </a>

        <a href="<%= contextPath %>/medical-records" class="nav-item <%= "records".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/>
                <polyline points="14 2 14 8 20 8"/>
                <line x1="16" x2="8" y1="13" y2="13"/>
                <line x1="16" x2="8" y1="17" y2="17"/>
            </svg>
            <span class="nav-label">Medical Records</span>
        </a>

        <a href="<%= contextPath %>/medicines" class="nav-item <%= "medicines".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="m10.5 20.5 10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7Z"/>
                <path d="m8.5 8.5 7 7"/>
            </svg>
            <span class="nav-label">Medicines</span>
        </a>

        <a href="<%= contextPath %>/reminders" class="nav-item <%= "reminders".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="12" r="10"/>
                <polyline points="12 6 12 12 16 14"/>
            </svg>
            <span class="nav-label">Daily Reminders</span>
        </a>

        <a href="<%= contextPath %>/medication-history" class="nav-item <%= "history".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/>
                <path d="M3 3v5h5"/>
                <path d="M12 7v5l4 2"/>
            </svg>
            <span class="nav-label">Medication History</span>
        </a>

        <a href="<%= contextPath %>/appointments" class="nav-item <%= "appointments".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <rect width="18" height="18" x="3" y="4" rx="2" ry="2"/>
                <line x1="16" x2="16" y1="2" y2="6"/>
                <line x1="8" x2="8" y1="2" y2="6"/>
                <line x1="3" x2="21" y1="10" y2="10"/>
            </svg>
            <span class="nav-label">Doctor Appointments</span>
        </a>

        <div class="sidebar-section-label" style="margin-top: 1rem;">ANALYTICS &amp; REPORTS</div>

        <a href="<%= contextPath %>/health-analytics" class="nav-item <%= "analytics".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M3 3v18h18"/>
                <path d="m19 9-5 5-4-4-3 3"/>
            </svg>
            <span class="nav-label">Health Analytics</span>
        </a>

        <a href="<%= contextPath %>/health-report" class="nav-item <%= "report".equals(activePage) ? "active" : "" %>">
            <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1-2.5-2.5Z"/>
                <path d="M6 6h10"/>
                <path d="M6 10h10"/>
                <path d="M6 14h6"/>
            </svg>
            <span class="nav-label">Health Summary Report</span>
        </a>
    </nav>

    <div class="sidebar-footer">
        <form action="<%= contextPath %>/logout" method="post" class="sidebar-logout-form">
            <input type="hidden" name="csrfToken" value="<%= HtmlUtil.escape(csrfToken) %>">
            <button type="submit" class="nav-item logout-link sidebar-logout-btn">
                <svg class="nav-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
                    <polyline points="16 17 21 12 16 7"/>
                    <line x1="21" x2="9" y1="12" y2="12"/>
                </svg>
                <span class="nav-label">Sign Out</span>
            </button>
        </form>
    </div>
</aside>
<div class="sidebar-overlay" id="sidebarOverlay"></div>
