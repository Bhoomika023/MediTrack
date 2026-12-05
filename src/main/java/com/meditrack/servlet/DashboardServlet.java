package com.meditrack.servlet;

import com.meditrack.dao.AppointmentDAO;
import com.meditrack.dao.HealthAnalyticsDAO;
import com.meditrack.dao.HealthProfileDAO;
import com.meditrack.dao.MedicalDocumentDAO;
import com.meditrack.dao.MedicalRecordDAO;
import com.meditrack.dao.MedicationLogDAO;
import com.meditrack.dao.MedicineDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.Appointment;
import com.meditrack.model.HealthActivity;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * DashboardServlet provides access to the unified user dashboard.
 * Requires an active, authenticated session.
 * URL pattern: /dashboard
 */
@WebServlet(name = "DashboardServlet", urlPatterns = {"/dashboard"})
public class DashboardServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private UserDAO userDAO;
    private HealthProfileDAO healthProfileDAO;
    private MedicalRecordDAO medicalRecordDAO;
    private MedicalDocumentDAO medicalDocumentDAO;
    private MedicineDAO medicineDAO;
    private MedicationLogDAO medicationLogDAO;
    private AppointmentDAO appointmentDAO;
    private HealthAnalyticsDAO healthAnalyticsDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.userDAO = new UserDAO();
        this.healthProfileDAO = new HealthProfileDAO();
        this.medicalRecordDAO = new MedicalRecordDAO();
        this.medicalDocumentDAO = new MedicalDocumentDAO();
        this.medicineDAO = new MedicineDAO();
        this.medicationLogDAO = new MedicationLogDAO();
        this.appointmentDAO = new AppointmentDAO();
        this.healthAnalyticsDAO = new HealthAnalyticsDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Check authentication
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        // Disable browser caching on protected dashboard pages
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        if (session.getAttribute("csrfToken") == null) {
            session.setAttribute("csrfToken", UUID.randomUUID().toString());
        }

        int userId = (Integer) session.getAttribute("userId");
        User user = userDAO.getUserById(userId);

        if (user == null) {
            // User was removed or session is invalid
            session.invalidate();
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        // 1. Check if health profile exists
        HealthProfile profile = healthProfileDAO.getProfileByUserId(userId);
        boolean hasProfile = (profile != null);

        // 2. Fetch medical record count
        int medicalRecordCount = medicalRecordDAO.getMedicalRecordCountByUserId(userId);

        // 2b. Fetch uploaded medical document count
        int documentCount = medicalDocumentDAO.getDocumentCountByUserId(userId);

        // 3. Fetch active medicine count
        int activeMedicineCount = medicineDAO.getActiveMedicineCountByUserId(userId);

        // 4. Generate & fetch today's reminder counts
        LocalDate today = DateTimeUtil.today();
        LocalTime now = DateTimeUtil.nowTime();
        medicationLogDAO.generateTodayEntries(userId, today);
        int[] todayReminderCounts = medicationLogDAO.getTodayStatusCounts(userId, today);
        int todayTotal = todayReminderCounts[0];
        int todayTaken = todayReminderCounts[1];
        int todayTakenPct = (todayTotal > 0) ? (int) Math.round(((double) todayTaken / todayTotal) * 100.0) : 0;

        // 5. Fetch upcoming appointment count and nearest appointments
        int upcomingAppointmentCount = appointmentDAO.getUpcomingAppointmentCount(userId, today, now);
        List<Appointment> allUpcoming = appointmentDAO.getUpcomingAppointments(userId, today, now);
        List<Appointment> topUpcoming = (allUpcoming.size() > 3) ? allUpcoming.subList(0, 3) : allUpcoming;
        Appointment nearestAppointment = (!topUpcoming.isEmpty()) ? topUpcoming.get(0) : null;

        // 6. Fetch recent chronological activities across all modules (limit 5)
        List<HealthActivity> recentActivities = healthAnalyticsDAO.getRecentActivities(userId, 5);

        request.setAttribute("currentUser", user);
        request.setAttribute("hasProfile", hasProfile);
        request.setAttribute("healthProfile", profile);
        request.setAttribute("medicalRecordCount", medicalRecordCount);
        request.setAttribute("documentCount", documentCount);
        request.setAttribute("activeMedicineCount", activeMedicineCount);
        request.setAttribute("todayReminderCounts", todayReminderCounts);
        request.setAttribute("todayTakenPct", todayTakenPct);
        request.setAttribute("upcomingAppointmentCount", upcomingAppointmentCount);
        request.setAttribute("nearestAppointment", nearestAppointment);
        request.setAttribute("topUpcoming", topUpcoming);
        request.setAttribute("recentActivities", recentActivities);

        request.getRequestDispatcher("/dashboard.jsp").forward(request, response);
    }
}
