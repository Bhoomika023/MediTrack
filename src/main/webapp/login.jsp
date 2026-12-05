<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Sign In – MediTrack</title>
    <link rel="stylesheet" href="css/style.css">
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
            <a href="register.jsp" class="btn btn-outline btn-sm">Create Account</a>
            <a href="index.jsp" class="btn btn-secondary btn-sm">Home</a>
        </div>
    </header>

    <div class="auth-wrapper">
        <div class="auth-card">
            <div class="auth-header">
                <div class="brand-icon">
                    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                        <path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>
                        <path d="M12 5v14"/>
                        <path d="M5 12h14"/>
                    </svg>
                </div>
                <h2>Welcome Back</h2>
                <p>Sign in to access your personal health records.</p>
            </div>

            <!-- Success Alert -->
            <%
                String successMessage = (String) request.getAttribute("successMessage");
                if (successMessage == null) {
                    if ("true".equalsIgnoreCase(request.getParameter("registered"))) {
                        successMessage = "Account created successfully! You can now log in.";
                    } else if ("true".equalsIgnoreCase(request.getParameter("logout"))) {
                        successMessage = "You have been logged out securely.";
                    }
                }
                if (successMessage != null && !successMessage.isEmpty()) {
            %>
                <div class="alert alert-success" role="alert">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="flex-shrink: 0; margin-top: 1px;">
                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/>
                        <polyline points="22 4 12 14.01 9 11.01"/>
                    </svg>
                    <span><%= HtmlUtil.escape(successMessage) %></span>
                </div>
            <% } %>

            <!-- Error Alert -->
            <%
                String errorMessage = (String) request.getAttribute("errorMessage");
                if (errorMessage == null && "unauthorized".equalsIgnoreCase(request.getParameter("error"))) {
                    errorMessage = "Please log in first to access your MediTrack dashboard.";
                }
                if (errorMessage != null && !errorMessage.isEmpty()) {
            %>
                <div class="alert alert-danger" role="alert">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="flex-shrink: 0; margin-top: 1px;">
                        <circle cx="12" cy="12" r="10"/>
                        <line x1="12" x2="12" y1="8" y2="12"/>
                        <line x1="12" x2="12.01" y1="16" y2="16"/>
                    </svg>
                    <span><%= HtmlUtil.escape(errorMessage) %></span>
                </div>
            <% } %>

            <!-- Login Form -->
            <form action="login" method="POST" id="loginForm" novalidate>
                <%
                    String emailVal = (String) request.getAttribute("emailValue");
                %>

                <div class="form-group">
                    <label class="form-label" for="email">Email Address <span class="required">*</span></label>
                    <input type="email" 
                           id="email" 
                           name="email" 
                           class="form-control" 
                           placeholder="name@example.com"
                           value="<%= HtmlUtil.formValue(emailVal) %>"
                           required 
                           maxlength="150"
                           autocomplete="email">
                </div>

                <div class="form-group">
                    <label class="form-label" for="password">Password <span class="required">*</span></label>
                    <input type="password" 
                           id="password" 
                           name="password" 
                           class="form-control" 
                           placeholder="Enter your password"
                           required 
                           autocomplete="current-password">
                </div>

                <button type="submit" id="btnSubmit" class="btn btn-primary btn-block btn-lg" style="margin-top: 1.5rem;">
                    Sign In
                </button>
            </form>

            <div class="auth-footer">
                Don't have an account yet? <a href="register.jsp" style="font-weight: 600;">Create one now</a>
            </div>
        </div>
    </div>

    <script src="js/app.js"></script>
</body>
</html>
