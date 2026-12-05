package com.meditrack.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * LogoutServlet invalidates the active user session and redirects to the login screen.
 * Only POST requests with a valid CSRF token are permitted to prevent CSRF logout attacks.
 * URL pattern: /logout
 */
@WebServlet(name = "LogoutServlet", urlPatterns = {"/logout"})
public class LogoutServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                "GET logout is not allowed. Please submit a POST request using the Sign Out form.");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        String sessionCsrf = (session != null) ? (String) session.getAttribute("csrfToken") : null;
        String paramCsrf = request.getParameter("csrfToken");

        if (sessionCsrf == null || paramCsrf == null || !sessionCsrf.equals(paramCsrf)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Security validation failed (CSRF token mismatch).");
            return;
        }

        session.invalidate();

        // Prevent browser caching after logout
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        response.sendRedirect(request.getContextPath() + "/login?logout=true");
    }
}
