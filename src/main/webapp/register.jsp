<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Create Account – MediTrack</title>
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
            <a href="login.jsp" class="btn btn-outline btn-sm">Sign In</a>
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
                <h2>Create Your Account</h2>
                <p>Start tracking health records and medicine schedules securely.</p>
            </div>

            <!-- Error Alert -->
            <%
                String errorMessage = (String) request.getAttribute("errorMessage");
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

            <!-- Registration Form -->
            <form action="register" method="POST" id="registerForm" novalidate>
                <%
                    String fullNameVal = (String) request.getAttribute("fullNameValue");
                    String emailVal = (String) request.getAttribute("emailValue");
                %>

                <div class="form-group">
                    <label class="form-label" for="fullName">Full Name <span class="required">*</span></label>
                    <input type="text" 
                           id="fullName" 
                           name="fullName" 
                           class="form-control" 
                           placeholder="e.g. Eleanor Vance"
                           value="<%= HtmlUtil.formValue(fullNameVal) %>"
                           required 
                           maxlength="100">
                </div>

                <div class="form-group">
                    <label class="form-label" for="email">Email Address <span class="required">*</span></label>
                    <input type="email" 
                           id="email" 
                           name="email" 
                           class="form-control" 
                           placeholder="eleanor@example.com"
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
                           placeholder="At least 8 characters"
                           required 
                           minlength="8"
                           autocomplete="new-password">
                    <div class="form-text">Must be at least 8 characters long.</div>
                </div>

                <div class="form-group">
                    <label class="form-label" for="confirmPassword">Confirm Password <span class="required">*</span></label>
                    <input type="password" 
                           id="confirmPassword" 
                           name="confirmPassword" 
                           class="form-control" 
                           placeholder="Repeat your password"
                           required 
                           autocomplete="new-password">
                </div>

                <button type="submit" id="btnSubmit" class="btn btn-primary btn-block btn-lg" style="margin-top: 1.5rem;">
                    Create Account
                </button>
            </form>

            <div class="auth-footer">
                Already have an account? <a href="login.jsp" style="font-weight: 600;">Sign In</a>
            </div>
        </div>
    </div>

    <script src="js/app.js"></script>
</body>
</html>
