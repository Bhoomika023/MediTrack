<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.User" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.UUID" %>
<%
    String pageTitle = request.getParameter("pageTitle") != null ? request.getParameter("pageTitle") : "Dashboard";
    String pageSubtitle = request.getParameter("pageSubtitle") != null ? request.getParameter("pageSubtitle") : "";
    User currentUser = (User) session.getAttribute("loggedUser");
    if (currentUser == null) {
        currentUser = (User) session.getAttribute("user");
    }
    String userName = (currentUser != null && currentUser.getFullName() != null && !currentUser.getFullName().trim().isEmpty())
            ? currentUser.getFullName().trim() : "Patient";
    String initial = userName.substring(0, 1).toUpperCase();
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
<header class="app-topbar">
    <div class="topbar-left">
        <button type="button" class="mobile-menu-btn" id="mobileMenuToggle" aria-label="Toggle navigation menu">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                <line x1="3" x2="21" y1="6" y2="6"/>
                <line x1="3" x2="21" y1="12" y2="12"/>
                <line x1="3" x2="21" y1="18" y2="18"/>
            </svg>
        </button>
        <div class="topbar-titles">
            <h1 class="page-title"><%= HtmlUtil.escape(pageTitle) %></h1>
            <% if (!pageSubtitle.isEmpty()) { %>
                <p class="page-subtitle"><%= HtmlUtil.escape(pageSubtitle) %></p>
            <% } %>
        </div>
    </div>
    
    <div class="topbar-right">
        <div class="user-pill-dropdown">
            <a href="<%= contextPath %>/health-profile" class="user-pill" title="View health profile">
                <div class="user-avatar"><%= HtmlUtil.escape(initial) %></div>
                <div class="user-info">
                    <span class="user-name"><%= HtmlUtil.escape(userName) %></span>
                    <span class="user-role">Patient Member</span>
                </div>
            </a>
            <form action="<%= contextPath %>/logout" method="post" style="margin: 0; display: inline-flex;">
                <input type="hidden" name="csrfToken" value="<%= HtmlUtil.escape(csrfToken) %>">
                <button type="submit" class="btn btn-sm btn-outline-danger topbar-logout-btn" title="Sign Out">
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                        <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
                        <polyline points="16 17 21 12 16 7"/>
                        <line x1="21" x2="9" y1="12" y2="12"/>
                    </svg>
                    <span>Logout</span>
                </button>
            </form>
        </div>
    </div>
</header>
