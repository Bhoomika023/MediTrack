package com.meditrack.servlet;

import com.meditrack.dao.AppointmentDAO;
import com.meditrack.dao.HealthAnalyticsDAO;
import com.meditrack.dao.HealthAnalyticsDAO.AdherenceStats;
import com.meditrack.dao.HealthProfileDAO;
import com.meditrack.dao.MedicalDocumentDAO;
import com.meditrack.dao.MedicalRecordDAO;
import com.meditrack.dao.MedicineDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.Appointment;
import com.meditrack.model.HealthProfile;
import com.meditrack.model.MedicalDocument;
import com.meditrack.model.MedicalRecord;
import com.meditrack.model.Medicine;
import com.meditrack.model.User;
import com.meditrack.util.DateTimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * HealthReportServlet compiles and delivers the consolidated Personal Health Summary Report.
 * Aggregates user profile, medical history, active & historical medicines, appointment records,
 * uploaded medical documents, and adherence metrics for viewing and printing.
 * URL pattern: /health-report
 */
@WebServlet(name = "HealthReportServlet", urlPatterns = {"/health-report"})
public class HealthReportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter REPORT_DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMMM yyyy, hh:mm a z");

    private UserDAO userDAO;
    private HealthProfileDAO healthProfileDAO;
    private MedicalRecordDAO medicalRecordDAO;
    private MedicineDAO medicineDAO;
    private AppointmentDAO appointmentDAO;
    private MedicalDocumentDAO medicalDocumentDAO;
    private HealthAnalyticsDAO healthAnalyticsDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.userDAO = new UserDAO();
        this.healthProfileDAO = new HealthProfileDAO();
        this.medicalRecordDAO = new MedicalRecordDAO();
        this.medicineDAO = new MedicineDAO();
        this.appointmentDAO = new AppointmentDAO();
        this.medicalDocumentDAO = new MedicalDocumentDAO();
        this.healthAnalyticsDAO = new HealthAnalyticsDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        // Apply strict no-cache headers for sensitive consolidated health report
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

        // 1. Personal Health Profile
        HealthProfile profile = healthProfileDAO.getProfileByUserId(userId);

        // 2. Medical History Records (sorted newest visit first)
        List<MedicalRecord> records = medicalRecordDAO.getMedicalRecordsByUserId(userId);

        // 3. Medicines & Scheduled Times
        List<Medicine> medicines = medicineDAO.getMedicinesByUserId(userId);

        // 4. Appointments & Consultations (sorted newest first)
        List<Appointment> appointments = appointmentDAO.getAllAppointmentsByUserId(userId);

        // 5. Uploaded Medical Documents
        List<MedicalDocument> documents = medicalDocumentDAO.getDocumentsByUserId(userId);

        // 6. Medication Adherence Summary (All time)
        AdherenceStats adherence = healthAnalyticsDAO.getMedicationAdherenceStats(userId, null, null);

        // 7. Generation Timestamp
        String generatedAt = DateTimeUtil.nowZoned().format(REPORT_DATE_FORMAT);

        request.setAttribute("currentUser", user);
        request.setAttribute("healthProfile", profile);
        request.setAttribute("records", records);
        request.setAttribute("medicines", medicines);
        request.setAttribute("appointments", appointments);
        request.setAttribute("documents", documents);
        request.setAttribute("adherence", adherence);
        request.setAttribute("generatedAt", generatedAt);

        request.getRequestDispatcher("/health-report.jsp").forward(request, response);
    }
}
