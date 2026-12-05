package com.meditrack.servlet;

import com.meditrack.dao.HealthAnalyticsDAO;
import com.meditrack.dao.HealthAnalyticsDAO.AdherenceStats;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.User;
import com.meditrack.util.DateTimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.UUID;

/**
 * HealthAnalyticsServlet computes and presents personal healthcare analytics,
 * medicine adherence metrics, appointment status breakdowns, and historical trends.
 * URL pattern: /health-analytics
 */
@WebServlet(name = "HealthAnalyticsServlet", urlPatterns = {"/health-analytics"})
public class HealthAnalyticsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private HealthAnalyticsDAO healthAnalyticsDAO;
    private UserDAO userDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.healthAnalyticsDAO = new HealthAnalyticsDAO();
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

        // Apply no-cache headers for sensitive health statistics
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        if (session.getAttribute("csrfToken") == null) {
            session.setAttribute("csrfToken", UUID.randomUUID().toString());
        }

        int userId = (Integer) session.getAttribute("userId");
        User user = userDAO.getUserById(userId);
        if (user == null) {
            session.invalidate();
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        LocalDate today = DateTimeUtil.today();

        // Parse date filter
        String rangeParam = request.getParameter("range");
        if (rangeParam == null || rangeParam.trim().isEmpty()) {
            rangeParam = "30days"; // Default to 30 days
        } else {
            rangeParam = rangeParam.trim().toLowerCase();
        }

        LocalDate startDate = null;
        LocalDate endDate = today;
        String rangeLabel = "Last 30 Days";

        if ("7days".equals(rangeParam)) {
            startDate = today.minusDays(7);
            rangeLabel = "Last 7 Days";
        } else if ("30days".equals(rangeParam)) {
            startDate = today.minusDays(30);
            rangeLabel = "Last 30 Days";
        } else if ("90days".equals(rangeParam)) {
            startDate = today.minusDays(90);
            rangeLabel = "Last 90 Days";
        } else if ("all".equals(rangeParam)) {
            startDate = null;
            endDate = null;
            rangeLabel = "All Time";
        } else if ("custom".equals(rangeParam)) {
            String customStartStr = request.getParameter("startDate");
            String customEndStr = request.getParameter("endDate");
            try {
                if (customStartStr != null && !customStartStr.trim().isEmpty()) {
                    startDate = LocalDate.parse(customStartStr.trim());
                }
                if (customEndStr != null && !customEndStr.trim().isEmpty()) {
                    endDate = LocalDate.parse(customEndStr.trim());
                }

                if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
                    request.setAttribute("filterError", "Start date cannot be after end date. Defaulting to Last 30 Days.");
                    startDate = today.minusDays(30);
                    endDate = today;
                    rangeParam = "30days";
                    rangeLabel = "Last 30 Days";
                } else {
                    rangeLabel = "Custom (" + (startDate != null ? startDate : "Beginning") + " to " + (endDate != null ? endDate : "Today") + ")";
                }
            } catch (DateTimeParseException e) {
                request.setAttribute("filterError", "Invalid custom date format. Defaulting to Last 30 Days.");
                startDate = today.minusDays(30);
                endDate = today;
                rangeParam = "30days";
                rangeLabel = "Last 30 Days";
            }
        } else {
            startDate = today.minusDays(30);
            rangeLabel = "Last 30 Days";
        }

        // 1. Compute Adherence Stats
        AdherenceStats adherenceStats = healthAnalyticsDAO.getMedicationAdherenceStats(userId, startDate, endDate);

        // 2. Medicine Usage Breakdown
        Map<String, Integer> medicineStats = healthAnalyticsDAO.getMedicineUsageBreakdown(userId);

        // 3. Appointment Breakdown
        Map<String, Integer> appointmentStats = healthAnalyticsDAO.getAppointmentStats(userId);

        // 4. Medical Records & Documents Overview
        Map<String, Object> recordOverview = healthAnalyticsDAO.getMedicalRecordsAndDocumentsOverview(userId);

        request.setAttribute("currentUser", user);
        request.setAttribute("range", rangeParam);
        request.setAttribute("rangeLabel", rangeLabel);
        request.setAttribute("startDate", (startDate != null) ? startDate.toString() : "");
        request.setAttribute("endDate", (endDate != null) ? endDate.toString() : "");
        request.setAttribute("adherenceStats", adherenceStats);
        request.setAttribute("medicineStats", medicineStats);
        request.setAttribute("appointmentStats", appointmentStats);
        request.setAttribute("recordOverview", recordOverview);

        request.getRequestDispatcher("/health-analytics.jsp").forward(request, response);
    }
}
