package com.meditrack.servlet;

import com.meditrack.dao.UserDAO;
import com.meditrack.model.User;
import com.meditrack.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.UUID;

/**
 * LoginServlet handles user authentication and session management.
 * URL pattern: /login
 */
@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private UserDAO userDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.userDAO = new UserDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // If user is already logged in, redirect straight to dashboard
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("userId") != null) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }

        // Check for notification parameters
        String registered = request.getParameter("registered");
        String logout = request.getParameter("logout");
        String error = request.getParameter("error");

        if ("true".equalsIgnoreCase(registered)) {
            request.setAttribute("successMessage", "Registration successful! You can now log in with your credentials.");
        } else if ("true".equalsIgnoreCase(logout)) {
            request.setAttribute("successMessage", "You have been logged out successfully.");
        } else if ("unauthorized".equalsIgnoreCase(error)) {
            request.setAttribute("errorMessage", "Please log in to access your MediTrack dashboard.");
        }

        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        email = (email != null) ? email.trim() : "";
        password = (password != null) ? password : "";

        if (email.isEmpty() || password.isEmpty()) {
            request.setAttribute("errorMessage", "Please enter both email and password.");
            request.setAttribute("emailValue", email);
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        // Query user by email
        User user = userDAO.getUserByEmail(email);

        // Verify password using BCrypt
        // Note: Generic error message to prevent account enumeration
        if (user == null || !PasswordUtil.checkPassword(password, user.getPasswordHash())) {
            request.setAttribute("errorMessage", "Invalid email or password. Please try again.");
            request.setAttribute("emailValue", email);
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        // Prevent Session Fixation:
        // Invalidate old session and create a fresh new authenticated session
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }

        HttpSession newSession = request.getSession(true);
        newSession.setAttribute("userId", user.getUserId());
        newSession.setAttribute("userName", user.getFullName());
        newSession.setAttribute("userEmail", user.getEmail());
        newSession.setAttribute("user", user);
        newSession.setAttribute("csrfToken", UUID.randomUUID().toString());

        // Redirect to protected dashboard
        response.sendRedirect(request.getContextPath() + "/dashboard");
    }
}
