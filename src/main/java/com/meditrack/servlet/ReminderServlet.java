package com.meditrack.servlet;

import com.meditrack.dao.MedicationLogDAO;
import com.meditrack.model.MedicationLog;
import com.meditrack.util.DateTimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * ReminderServlet manages today's scheduled medicine reminders.
 * Idempotently generates dose entries for today and records Taken/Missed status.
 */
@WebServlet(name = "ReminderServlet", urlPatterns = {
        "/reminders",
        "/reminders/update-status"
})
public class ReminderServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private MedicationLogDAO medicationLogDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.medicationLogDAO = new MedicationLogDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        if (session.getAttribute("csrfToken") == null) {
            session.setAttribute("csrfToken", UUID.randomUUID().toString());
        }

        int userId = (Integer) session.getAttribute("userId");
        LocalDate today = DateTimeUtil.today();

        // 1. Idempotently generate dose entries for today if not yet created
        medicationLogDAO.generateTodayEntries(userId, today);

        // 2. Retrieve today's logs for this user
        List<MedicationLog> todayLogs = medicationLogDAO.getTodayLogsByUserId(userId, today);

        // 3. Retrieve daily count breakdown [total, taken, pending, missed]
        int[] counts = medicationLogDAO.getTodayStatusCounts(userId, today);

        request.setAttribute("todayLogs", todayLogs);
        request.setAttribute("counts", counts);
        request.setAttribute("todayDate", today.toString());

        if ("true".equalsIgnoreCase(request.getParameter("statusUpdated"))) {
            request.setAttribute("successMessage", "Dose status recorded successfully!");
        }

        request.getRequestDispatcher("/reminders.jsp").forward(request, response);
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
        int logId = parseId(request.getParameter("logId"));
        String newStatus = request.getParameter("status");

        if (logId <= 0 || newStatus == null || newStatus.trim().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/reminders");
            return;
        }

        newStatus = newStatus.trim().toUpperCase();
        if (!MedicationLog.STATUS_TAKEN.equals(newStatus) && !MedicationLog.STATUS_MISSED.equals(newStatus)
                && !MedicationLog.STATUS_PENDING.equals(newStatus)) {
            response.sendRedirect(request.getContextPath() + "/reminders?error=invalid_status");
            return;
        }

        LocalDateTime markedAt = DateTimeUtil.nowDateTime();
        boolean updated = medicationLogDAO.updateDoseStatus(logId, userId, newStatus, markedAt);

        if (updated) {
            response.sendRedirect(request.getContextPath() + "/reminders?statusUpdated=true");
        } else {
            response.sendRedirect(request.getContextPath() + "/reminders?error=unauthorized_record");
        }
    }

    private int parseId(String s) {
        if (s == null || s.trim().isEmpty()) return -1;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
