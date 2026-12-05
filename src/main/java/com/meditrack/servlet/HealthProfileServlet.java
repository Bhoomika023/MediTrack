package com.meditrack.servlet;

import com.meditrack.dao.HealthProfileDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.HealthProfile;
import com.meditrack.model.User;
import com.meditrack.util.DateTimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * HealthProfileServlet manages viewing, creating, and updating personal health profiles.
 * Strictly scopes every database operation to the authenticated user ID in session.
 */
@WebServlet(name = "HealthProfileServlet", urlPatterns = {
        "/health-profile",
        "/health-profile/edit",
        "/health-profile/save",
        "/health-profile/update"
})
public class HealthProfileServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // Indian mobile phone regex: accepts 10 digits starting with 6-9, optionally prefixed by +91
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+91[\\-\\s]?)?[6-9]\\d{9}$");

    private HealthProfileDAO healthProfileDAO;
    private UserDAO userDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.healthProfileDAO = new HealthProfileDAO();
        this.userDAO = new UserDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        // Apply no-cache headers to protect sensitive medical data
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        // Ensure CSRF token exists in session
        if (session.getAttribute("csrfToken") == null) {
            session.setAttribute("csrfToken", UUID.randomUUID().toString());
        }

        int userId = (Integer) session.getAttribute("userId");
        String path = request.getServletPath();

        if ("/health-profile/edit".equals(path)) {
            handleEditForm(request, response, userId);
        } else {
            handleProfileView(request, response, userId);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        // CSRF Token Validation
        String sessionCsrf = (String) session.getAttribute("csrfToken");
        String paramCsrf = request.getParameter("csrfToken");
        if (sessionCsrf == null || !sessionCsrf.equals(paramCsrf)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Security validation failed (CSRF token mismatch).");
            return;
        }

        int userId = (Integer) session.getAttribute("userId");
        String path = request.getServletPath();

        if ("/health-profile/save".equals(path)) {
            handleSaveOrUpdate(request, response, userId, true);
        } else if ("/health-profile/update".equals(path)) {
            handleSaveOrUpdate(request, response, userId, false);
        } else {
            response.sendRedirect(request.getContextPath() + "/health-profile");
        }
    }

    private void handleProfileView(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        HealthProfile profile = healthProfileDAO.getProfileByUserId(userId);

        if (profile == null) {
            // Profile does not exist yet; direct user to creation form
            handleEditForm(request, response, userId);
            return;
        }

        // Check for success feedback query params
        if ("true".equalsIgnoreCase(request.getParameter("created"))) {
            request.setAttribute("successMessage", "Your personal health profile has been created successfully!");
        } else if ("true".equalsIgnoreCase(request.getParameter("updated"))) {
            request.setAttribute("successMessage", "Your health profile has been updated successfully!");
        }

        request.setAttribute("profile", profile);
        request.getRequestDispatcher("/health-profile.jsp").forward(request, response);
    }

    private void handleEditForm(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        HealthProfile profile = healthProfileDAO.getProfileByUserId(userId);
        boolean isNew = (profile == null);

        if (isNew) {
            profile = new HealthProfile();
            profile.setUserId(userId);

            // Pre-fill full name from registered account name
            String registeredName = (String) request.getSession().getAttribute("userName");
            if (registeredName == null) {
                User user = userDAO.getUserById(userId);
                if (user != null) {
                    registeredName = user.getFullName();
                }
            }
            profile.setFullName(registeredName != null ? registeredName : "");
        }

        request.setAttribute("profile", profile);
        request.setAttribute("isNew", isNew);
        request.getRequestDispatcher("/health-profile-form.jsp").forward(request, response);
    }

    private void handleSaveOrUpdate(HttpServletRequest request, HttpServletResponse response, int userId, boolean isNewRequest)
            throws ServletException, IOException {

        String fullName = request.getParameter("fullName");
        String dobStr = request.getParameter("dateOfBirth");
        String gender = request.getParameter("gender");
        String bloodGroup = request.getParameter("bloodGroup");
        String phone = request.getParameter("phone");
        String emergencyContactName = request.getParameter("emergencyContactName");
        String emergencyContactNumber = request.getParameter("emergencyContactNumber");
        String allergies = request.getParameter("allergies");
        String existingConditions = request.getParameter("existingConditions");
        String heightStr = request.getParameter("heightCm");
        String weightStr = request.getParameter("weightKg");

        // Clean values
        fullName = (fullName != null) ? fullName.trim() : "";
        phone = (phone != null) ? phone.trim() : "";
        emergencyContactName = (emergencyContactName != null) ? emergencyContactName.trim() : "";
        emergencyContactNumber = (emergencyContactNumber != null) ? emergencyContactNumber.trim() : "";
        allergies = (allergies != null) ? allergies.trim() : "";
        existingConditions = (existingConditions != null) ? existingConditions.trim() : "";
        gender = (gender != null) ? gender.trim() : "";
        bloodGroup = (bloodGroup != null) ? bloodGroup.trim() : "";
        heightStr = (heightStr != null) ? heightStr.trim() : "";
        weightStr = (weightStr != null) ? weightStr.trim() : "";

        String errorMessage = null;
        Date sqlDateOfBirth = null;
        Double parsedHeight = null;
        Double parsedWeight = null;

        // 1. Full name validation
        if (fullName.isEmpty()) {
            errorMessage = "Full Name is required.";
        } else if (fullName.length() > 100) {
            errorMessage = "Full Name cannot exceed 100 characters.";
        }

        // 2. Date of birth validation
        if (errorMessage == null && dobStr != null && !dobStr.trim().isEmpty()) {
            try {
                LocalDate parsedDob = LocalDate.parse(dobStr.trim());
                if (parsedDob.isAfter(DateTimeUtil.today())) {
                    errorMessage = "Date of birth cannot be a future date.";
                } else {
                    sqlDateOfBirth = Date.valueOf(parsedDob);
                }
            } catch (DateTimeParseException e) {
                errorMessage = "Invalid date of birth format. Please use YYYY-MM-DD.";
            }
        }

        // 3. Phone validation
        if (errorMessage == null && !phone.isEmpty()) {
            if (!PHONE_PATTERN.matcher(phone).matches()) {
                errorMessage = "Phone number is invalid. Please enter a valid 10-digit mobile number.";
            }
        }

        // 4. Emergency contact number validation
        if (errorMessage == null && !emergencyContactNumber.isEmpty()) {
            if (!PHONE_PATTERN.matcher(emergencyContactNumber).matches()) {
                errorMessage = "Emergency contact number is invalid. Please enter a valid 10-digit number.";
            }
        }

        // 5. Emergency contact name validation
        if (errorMessage == null && emergencyContactName.length() > 100) {
            errorMessage = "Emergency contact name cannot exceed 100 characters.";
        }

        // 6. Height (cm) validation: optional, accepted range 30.0 to 300.0 cm
        if (errorMessage == null && !heightStr.isEmpty()) {
            try {
                double val = Double.parseDouble(heightStr);
                if (!Double.isFinite(val) || val <= 0) {
                    errorMessage = "Height must be a positive number in centimetres.";
                } else if (val < HealthProfile.MIN_HEIGHT_CM || val > HealthProfile.MAX_HEIGHT_CM) {
                    errorMessage = "Height must be between 30 and 300 cm.";
                } else {
                    parsedHeight = Math.round(val * 100.0) / 100.0;
                }
            } catch (NumberFormatException e) {
                errorMessage = "Invalid height format. Please enter a numeric value in cm.";
            }
        }

        // 7. Weight (kg) validation: optional, accepted range 1.0 to 500.0 kg
        if (errorMessage == null && !weightStr.isEmpty()) {
            try {
                double val = Double.parseDouble(weightStr);
                if (!Double.isFinite(val) || val <= 0) {
                    errorMessage = "Weight must be a positive number in kilograms.";
                } else if (val < HealthProfile.MIN_WEIGHT_KG || val > HealthProfile.MAX_WEIGHT_KG) {
                    errorMessage = "Weight must be between 1 and 500 kg.";
                } else {
                    parsedWeight = Math.round(val * 100.0) / 100.0;
                }
            } catch (NumberFormatException e) {
                errorMessage = "Invalid weight format. Please enter a numeric value in kg.";
            }
        }

        // Assemble profile object
        HealthProfile profile = new HealthProfile(
                userId, fullName, sqlDateOfBirth, gender, bloodGroup, phone,
                emergencyContactName, emergencyContactNumber, allergies, existingConditions
        );
        profile.setHeightCm(parsedHeight);
        profile.setWeightKg(parsedWeight);

        boolean profileAlreadyExists = healthProfileDAO.profileExists(userId);

        if (errorMessage != null) {
            request.setAttribute("errorMessage", errorMessage);
            request.setAttribute("profile", profile);
            request.setAttribute("isNew", !profileAlreadyExists);
            request.getRequestDispatcher("/health-profile-form.jsp").forward(request, response);
            return;
        }

        if (profileAlreadyExists) {
            // Update existing record
            boolean updated = healthProfileDAO.updateProfile(profile);
            if (updated) {
                response.sendRedirect(request.getContextPath() + "/health-profile?updated=true");
            } else {
                request.setAttribute("errorMessage", "Failed to update profile. Please try again.");
                request.setAttribute("profile", profile);
                request.setAttribute("isNew", false);
                request.getRequestDispatcher("/health-profile-form.jsp").forward(request, response);
            }
        } else {
            // Create new record
            boolean created = healthProfileDAO.createProfile(profile);
            if (created) {
                response.sendRedirect(request.getContextPath() + "/health-profile?created=true");
            } else {
                request.setAttribute("errorMessage", "Failed to save profile. Please try again.");
                request.setAttribute("profile", profile);
                request.setAttribute("isNew", true);
                request.getRequestDispatcher("/health-profile-form.jsp").forward(request, response);
            }
        }
    }
}
