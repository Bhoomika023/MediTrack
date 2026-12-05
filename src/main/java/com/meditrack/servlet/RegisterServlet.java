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
import java.util.regex.Pattern;

/**
 * RegisterServlet handles new user registration requests.
 * URL pattern: /register
 */
@WebServlet(name = "RegisterServlet", urlPatterns = {"/register"})
public class RegisterServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private UserDAO userDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.userDAO = new UserDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // If user is already authenticated, redirect straight to their dashboard
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("userId") != null) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }

        request.getRequestDispatcher("/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");

        // Clean inputs
        fullName = (fullName != null) ? fullName.trim() : "";
        email = (email != null) ? email.trim() : "";
        password = (password != null) ? password : "";
        confirmPassword = (confirmPassword != null) ? confirmPassword : "";

        // Server-side validation
        String errorMessage = null;

        if (fullName.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            errorMessage = "All fields are required. Please fill in all fields.";
        } else if (fullName.length() < 2 || fullName.length() > 100) {
            errorMessage = "Full name must be between 2 and 100 characters.";
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            errorMessage = "Please enter a valid email address (e.g., user@example.com).";
        } else if (password.length() < 8) {
            errorMessage = "Password must be at least 8 characters long.";
        } else if (!password.equals(confirmPassword)) {
            errorMessage = "Passwords do not match. Please re-enter.";
        } else if (userDAO.isEmailRegistered(email)) {
            errorMessage = "An account with this email address already exists. Please login instead.";
        }

        if (errorMessage != null) {
            request.setAttribute("errorMessage", errorMessage);
            request.setAttribute("fullNameValue", fullName);
            request.setAttribute("emailValue", email);
            request.getRequestDispatcher("/register.jsp").forward(request, response);
            return;
        }

        // Hash password securely using BCrypt
        String passwordHash = PasswordUtil.hashPassword(password);
        User newUser = new User(fullName, email, passwordHash);

        boolean success = userDAO.registerUser(newUser);

        if (success) {
            // Redirect to login page with registered query parameter
            response.sendRedirect(request.getContextPath() + "/login?registered=true");
        } else {
            request.setAttribute("errorMessage", "An error occurred while creating your account. Please try again.");
            request.setAttribute("fullNameValue", fullName);
            request.setAttribute("emailValue", email);
            request.getRequestDispatcher("/register.jsp").forward(request, response);
        }
    }
}
