package com.meditrack.servlet;

import com.meditrack.dao.AppointmentDAO;
import com.meditrack.model.Appointment;
import com.meditrack.util.DateTimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

/**
 * AppointmentServlet handles scheduling, viewing, editing, cancelling,
 * and completing doctor consultations.
 */
@WebServlet(name = "AppointmentServlet", urlPatterns = {
        "/appointments",
        "/appointments/add",
        "/appointments/save",
        "/appointments/edit",
        "/appointments/update",
        "/appointments/cancel",
        "/appointments/complete"
})
public class AppointmentServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private AppointmentDAO appointmentDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.appointmentDAO = new AppointmentDAO();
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
        String path = request.getServletPath();

        switch (path) {
            case "/appointments/add":
                handleAddForm(request, response);
                break;
            case "/appointments/edit":
                handleEditForm(request, response, userId);
                break;
            case "/appointments":
            default:
                handleListAppointments(request, response, userId);
                break;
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

        switch (path) {
            case "/appointments/save":
                handleSaveAppointment(request, response, userId);
                break;
            case "/appointments/update":
                handleUpdateAppointment(request, response, userId);
                break;
            case "/appointments/cancel":
                handleCancelAppointment(request, response, userId);
                break;
            case "/appointments/complete":
                handleCompleteAppointment(request, response, userId);
                break;
            default:
                response.sendRedirect(request.getContextPath() + "/appointments");
                break;
        }
    }

    private void handleListAppointments(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        LocalDate today = DateTimeUtil.today();
        LocalTime now = DateTimeUtil.nowTime();

        List<Appointment> upcoming = appointmentDAO.getUpcomingAppointments(userId, today, now);
        List<Appointment> history = appointmentDAO.getAppointmentHistory(userId, today, now);

        request.setAttribute("upcomingAppointments", upcoming);
        request.setAttribute("appointmentHistory", history);
        request.setAttribute("upcomingCount", upcoming.size());
        request.setAttribute("historyCount", history.size());

        if ("true".equalsIgnoreCase(request.getParameter("added"))) {
            request.setAttribute("successMessage", "Doctor appointment scheduled successfully!");
        } else if ("true".equalsIgnoreCase(request.getParameter("updated"))) {
            request.setAttribute("successMessage", "Appointment details updated successfully!");
        } else if ("true".equalsIgnoreCase(request.getParameter("cancelled"))) {
            request.setAttribute("successMessage", "Appointment has been cancelled.");
        } else if ("true".equalsIgnoreCase(request.getParameter("completed"))) {
            request.setAttribute("successMessage", "Appointment marked as completed. Consultation notes saved.");
        } else if ("unauthorized_record".equalsIgnoreCase(request.getParameter("error"))) {
            request.setAttribute("errorMessage", "Appointment record not found or access denied.");
        } else if ("cannot_edit_cancelled".equalsIgnoreCase(request.getParameter("error"))) {
            request.setAttribute("errorMessage", "Cancelled appointments cannot be edited.");
        }

        request.getRequestDispatcher("/appointments.jsp").forward(request, response);
    }

    private void handleAddForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Appointment appointment = new Appointment();
        appointment.setStatus(Appointment.STATUS_SCHEDULED);
        request.setAttribute("appointment", appointment);
        request.setAttribute("isNew", true);
        request.getRequestDispatcher("/appointment-form.jsp").forward(request, response);
    }

    private void handleEditForm(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        int appointmentId = parseId(request.getParameter("id"));
        if (appointmentId <= 0) {
            response.sendRedirect(request.getContextPath() + "/appointments");
            return;
        }

        Appointment appointment = appointmentDAO.getAppointmentByIdAndUserId(appointmentId, userId);
        if (appointment == null) {
            response.sendRedirect(request.getContextPath() + "/appointments?error=unauthorized_record");
            return;
        }

        if (appointment.isCancelled()) {
            response.sendRedirect(request.getContextPath() + "/appointments?error=cannot_edit_cancelled");
            return;
        }

        request.setAttribute("appointment", appointment);
        request.setAttribute("isNew", false);
        request.getRequestDispatcher("/appointment-form.jsp").forward(request, response);
    }

    private void handleSaveAppointment(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String doctorName = request.getParameter("doctorName");
        String specialization = request.getParameter("specialization");
        String hospitalName = request.getParameter("hospitalName");
        String dateStr = request.getParameter("appointmentDate");
        String timeStr = request.getParameter("appointmentTime");
        String reason = request.getParameter("reason");
        String notes = request.getParameter("notes");

        doctorName = (doctorName != null) ? doctorName.trim() : "";
        specialization = (specialization != null) ? specialization.trim() : "";
        hospitalName = (hospitalName != null) ? hospitalName.trim() : "";
        reason = (reason != null) ? reason.trim() : "";
        notes = (notes != null) ? notes.trim() : "";

        String errorMessage = null;
        Date sqlDate = null;
        Time sqlTime = null;

        // 1. Validate Doctor Name
        if (doctorName.isEmpty()) {
            errorMessage = "Doctor Name is required.";
        } else if (doctorName.length() > 100) {
            errorMessage = "Doctor Name cannot exceed 100 characters.";
        }

        // 2. Validate Date and Time
        LocalDate parsedDate = null;
        LocalTime parsedTime = null;

        if (errorMessage == null) {
            if (dateStr == null || dateStr.trim().isEmpty()) {
                errorMessage = "Appointment Date is required.";
            } else {
                try {
                    parsedDate = LocalDate.parse(dateStr.trim());
                    sqlDate = Date.valueOf(parsedDate);
                } catch (DateTimeParseException e) {
                    errorMessage = "Invalid date format. Please use YYYY-MM-DD.";
                }
            }
        }

        if (errorMessage == null) {
            if (timeStr == null || timeStr.trim().isEmpty()) {
                errorMessage = "Appointment Time is required.";
            } else {
                try {
                    String cleanTime = timeStr.trim();
                    if (cleanTime.length() == 5) {
                        cleanTime += ":00";
                    }
                    parsedTime = LocalTime.parse(cleanTime);
                    sqlTime = Time.valueOf(parsedTime);
                } catch (DateTimeParseException e) {
                    errorMessage = "Invalid time format. Please use HH:mm.";
                }
            }
        }

        // 3. Reject Past Date/Time for new Scheduled Appointments
        if (errorMessage == null && parsedDate != null && parsedTime != null) {
            LocalDate today = DateTimeUtil.today();
            LocalTime now = DateTimeUtil.nowTime();

            if (parsedDate.isBefore(today) || (parsedDate.isEqual(today) && parsedTime.isBefore(now))) {
                errorMessage = "Appointment date and time cannot be in the past.";
            }
        }

        Appointment appt = new Appointment(userId, doctorName, specialization, hospitalName,
                sqlDate, sqlTime, reason, notes, Appointment.STATUS_SCHEDULED);

        if (errorMessage != null) {
            request.setAttribute("errorMessage", errorMessage);
            request.setAttribute("appointment", appt);
            request.setAttribute("isNew", true);
            request.getRequestDispatcher("/appointment-form.jsp").forward(request, response);
            return;
        }

        boolean saved = appointmentDAO.addAppointment(appt);
        if (saved) {
            response.sendRedirect(request.getContextPath() + "/appointments?added=true");
        } else {
            request.setAttribute("errorMessage", "Failed to schedule appointment. Please try again.");
            request.setAttribute("appointment", appt);
            request.setAttribute("isNew", true);
            request.getRequestDispatcher("/appointment-form.jsp").forward(request, response);
        }
    }

    private void handleUpdateAppointment(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        int appointmentId = parseId(request.getParameter("appointmentId"));
        if (appointmentId <= 0) {
            response.sendRedirect(request.getContextPath() + "/appointments?error=unauthorized_record");
            return;
        }

        Appointment existing = appointmentDAO.getAppointmentByIdAndUserId(appointmentId, userId);
        if (existing == null) {
            response.sendRedirect(request.getContextPath() + "/appointments?error=unauthorized_record");
            return;
        }

        if (existing.isCancelled()) {
            response.sendRedirect(request.getContextPath() + "/appointments?error=cannot_edit_cancelled");
            return;
        }

        String doctorName = request.getParameter("doctorName");
        String specialization = request.getParameter("specialization");
        String hospitalName = request.getParameter("hospitalName");
        String dateStr = request.getParameter("appointmentDate");
        String timeStr = request.getParameter("appointmentTime");
        String reason = request.getParameter("reason");
        String notes = request.getParameter("notes");

        doctorName = (doctorName != null) ? doctorName.trim() : "";
        specialization = (specialization != null) ? specialization.trim() : "";
        hospitalName = (hospitalName != null) ? hospitalName.trim() : "";
        reason = (reason != null) ? reason.trim() : "";
        notes = (notes != null) ? notes.trim() : "";

        // If appointment was already COMPLETED, only notes can be edited (retain historical doctor & date)
        if (existing.isCompleted()) {
            boolean updated = appointmentDAO.updateConsultationNotes(appointmentId, userId, notes);
            if (updated) {
                response.sendRedirect(request.getContextPath() + "/appointments?updated=true");
            } else {
                response.sendRedirect(request.getContextPath() + "/appointments?error=unauthorized_record");
            }
            return;
        }

        // For SCHEDULED appointments: validate all fields and ensure not rescheduled to past
        String errorMessage = null;
        Date sqlDate = null;
        Time sqlTime = null;

        if (doctorName.isEmpty()) {
            errorMessage = "Doctor Name is required.";
        } else if (doctorName.length() > 100) {
            errorMessage = "Doctor Name cannot exceed 100 characters.";
        }

        LocalDate parsedDate = null;
        LocalTime parsedTime = null;

        if (errorMessage == null) {
            if (dateStr == null || dateStr.trim().isEmpty()) {
                errorMessage = "Appointment Date is required.";
            } else {
                try {
                    parsedDate = LocalDate.parse(dateStr.trim());
                    sqlDate = Date.valueOf(parsedDate);
                } catch (DateTimeParseException e) {
                    errorMessage = "Invalid date format. Please use YYYY-MM-DD.";
                }
            }
        }

        if (errorMessage == null) {
            if (timeStr == null || timeStr.trim().isEmpty()) {
                errorMessage = "Appointment Time is required.";
            } else {
                try {
                    String cleanTime = timeStr.trim();
                    if (cleanTime.length() == 5) {
                        cleanTime += ":00";
                    }
                    parsedTime = LocalTime.parse(cleanTime);
                    sqlTime = Time.valueOf(parsedTime);
                } catch (DateTimeParseException e) {
                    errorMessage = "Invalid time format. Please use HH:mm.";
                }
            }
        }

        // Validate not in past
        if (errorMessage == null && parsedDate != null && parsedTime != null) {
            LocalDate today = DateTimeUtil.today();
            LocalTime now = DateTimeUtil.nowTime();

            if (parsedDate.isBefore(today) || (parsedDate.isEqual(today) && parsedTime.isBefore(now))) {
                errorMessage = "Appointment date and time cannot be in the past.";
            }
        }

        existing.setDoctorName(doctorName);
        existing.setSpecialization(specialization);
        existing.setHospitalName(hospitalName);
        existing.setAppointmentDate(sqlDate);
        existing.setAppointmentTime(sqlTime);
        existing.setReason(reason);
        existing.setNotes(notes);

        if (errorMessage != null) {
            request.setAttribute("errorMessage", errorMessage);
            request.setAttribute("appointment", existing);
            request.setAttribute("isNew", false);
            request.getRequestDispatcher("/appointment-form.jsp").forward(request, response);
            return;
        }

        boolean updated = appointmentDAO.updateAppointment(existing);
        if (updated) {
            response.sendRedirect(request.getContextPath() + "/appointments?updated=true");
        } else {
            request.setAttribute("errorMessage", "Failed to update appointment. Please try again.");
            request.setAttribute("appointment", existing);
            request.setAttribute("isNew", false);
            request.getRequestDispatcher("/appointment-form.jsp").forward(request, response);
        }
    }

    private void handleCancelAppointment(HttpServletRequest request, HttpServletResponse response, int userId)
            throws IOException {

        int appointmentId = parseId(request.getParameter("appointmentId"));
        if (appointmentId <= 0) {
            response.sendRedirect(request.getContextPath() + "/appointments?error=unauthorized_record");
            return;
        }

        boolean cancelled = appointmentDAO.cancelAppointment(appointmentId, userId);
        if (cancelled) {
            response.sendRedirect(request.getContextPath() + "/appointments?cancelled=true");
        } else {
            response.sendRedirect(request.getContextPath() + "/appointments?error=unauthorized_record");
        }
    }

    private void handleCompleteAppointment(HttpServletRequest request, HttpServletResponse response, int userId)
            throws IOException {

        int appointmentId = parseId(request.getParameter("appointmentId"));
        String consultationNotes = request.getParameter("consultationNotes");

        if (appointmentId <= 0) {
            response.sendRedirect(request.getContextPath() + "/appointments?error=unauthorized_record");
            return;
        }

        boolean completed = appointmentDAO.completeAppointment(appointmentId, userId, consultationNotes);
        if (completed) {
            response.sendRedirect(request.getContextPath() + "/appointments?completed=true");
        } else {
            response.sendRedirect(request.getContextPath() + "/appointments?error=unauthorized_record");
        }
    }

    private int parseId(String val) {
        if (val == null || val.trim().isEmpty()) {
            return -1;
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
