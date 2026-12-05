package com.meditrack.servlet;

import com.meditrack.dao.MedicalDocumentDAO;
import com.meditrack.dao.MedicalRecordDAO;
import com.meditrack.model.MedicalDocument;
import com.meditrack.model.MedicalRecord;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * MedicalRecordServlet handles all medical history and consultation records:
 * listing, creating, editing, and deleting records.
 * All operations are strictly authenticated and scoped to the user ID in session.
 */
@WebServlet(name = "MedicalRecordServlet", urlPatterns = {
        "/medical-records",
        "/medical-records/add",
        "/medical-records/save",
        "/medical-records/edit",
        "/medical-records/update",
        "/medical-records/delete"
})
public class MedicalRecordServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private MedicalRecordDAO medicalRecordDAO;
    private MedicalDocumentDAO medicalDocumentDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.medicalRecordDAO = new MedicalRecordDAO();
        this.medicalDocumentDAO = new MedicalDocumentDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        // Apply no-cache headers to protect sensitive medical consultation records
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        // Ensure CSRF token is present in session
        if (session.getAttribute("csrfToken") == null) {
            session.setAttribute("csrfToken", UUID.randomUUID().toString());
        }

        int userId = (Integer) session.getAttribute("userId");
        String path = request.getServletPath();

        switch (path) {
            case "/medical-records/add":
                handleAddForm(request, response);
                break;
            case "/medical-records/edit":
                handleEditForm(request, response, userId);
                break;
            case "/medical-records":
            default:
                handleListRecords(request, response, userId);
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
            case "/medical-records/save":
                handleSaveRecord(request, response, userId);
                break;
            case "/medical-records/update":
                handleUpdateRecord(request, response, userId);
                break;
            case "/medical-records/delete":
                handleDeleteRecord(request, response, userId);
                break;
            default:
                response.sendRedirect(request.getContextPath() + "/medical-records");
                break;
        }
    }

    private void handleListRecords(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        List<MedicalRecord> records = medicalRecordDAO.getMedicalRecordsByUserId(userId);
        List<MedicalDocument> documents = medicalDocumentDAO.getDocumentsByUserId(userId);

        // Associate documents with corresponding medical records
        if (records != null && documents != null) {
            for (MedicalRecord rec : records) {
                List<MedicalDocument> attached = new ArrayList<>();
                for (MedicalDocument doc : documents) {
                    if (doc.getRecordId() != null && doc.getRecordId().equals(rec.getRecordId())) {
                        attached.add(doc);
                    }
                }
                rec.setAttachedDocuments(attached);
            }
        }

        request.setAttribute("records", records);
        request.setAttribute("recordCount", records != null ? records.size() : 0);
        request.setAttribute("documents", documents);
        request.setAttribute("docCount", documents != null ? documents.size() : 0);

        // Check for notification feedback query parameters
        if ("true".equalsIgnoreCase(request.getParameter("added"))) {
            request.setAttribute("successMessage", "Medical record saved successfully!");
        } else if ("true".equalsIgnoreCase(request.getParameter("updated"))) {
            request.setAttribute("successMessage", "Medical record updated successfully!");
        } else if ("true".equalsIgnoreCase(request.getParameter("deleted"))) {
            request.setAttribute("successMessage", "Medical record removed successfully. Any attached documents have been preserved as standalone documents.");
        } else if ("true".equalsIgnoreCase(request.getParameter("docUploaded"))) {
            request.setAttribute("successMessage", "Medical document uploaded successfully!");
        } else if ("true".equalsIgnoreCase(request.getParameter("docDeleted"))) {
            request.setAttribute("successMessage", "Medical document deleted successfully.");
        } else if (request.getParameter("docError") != null && !request.getParameter("docError").trim().isEmpty()) {
            request.setAttribute("errorMessage", request.getParameter("docError").trim());
        } else if ("unauthorized_record".equalsIgnoreCase(request.getParameter("error"))) {
            request.setAttribute("errorMessage", "Record not found or access denied.");
        }

        request.getRequestDispatcher("/medical-records.jsp").forward(request, response);
    }

    private void handleAddForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        MedicalRecord record = new MedicalRecord();
        request.setAttribute("record", record);
        request.setAttribute("isNew", true);
        request.getRequestDispatcher("/medical-record-form.jsp").forward(request, response);
    }

    private void handleEditForm(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String idStr = request.getParameter("id");
        int recordId = parseRecordId(idStr);

        if (recordId <= 0) {
            response.sendRedirect(request.getContextPath() + "/medical-records");
            return;
        }

        // Strict ownership check: WHERE record_id = ? AND user_id = ?
        MedicalRecord record = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordId, userId);
        if (record == null) {
            // Do not reveal whether another user's record exists; return safe generic error
            response.sendRedirect(request.getContextPath() + "/medical-records?error=unauthorized_record");
            return;
        }

        request.setAttribute("record", record);
        request.setAttribute("isNew", false);
        request.getRequestDispatcher("/medical-record-form.jsp").forward(request, response);
    }

    private void handleSaveRecord(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String conditionName = request.getParameter("conditionName");
        String visitDateStr = request.getParameter("visitDate");
        String diagnosis = request.getParameter("diagnosis");
        String treatment = request.getParameter("treatment");
        String doctorName = request.getParameter("doctorName");
        String hospitalName = request.getParameter("hospitalName");
        String notes = request.getParameter("notes");

        conditionName = (conditionName != null) ? conditionName.trim() : "";
        diagnosis = (diagnosis != null) ? diagnosis.trim() : "";
        treatment = (treatment != null) ? treatment.trim() : "";
        doctorName = (doctorName != null) ? doctorName.trim() : "";
        hospitalName = (hospitalName != null) ? hospitalName.trim() : "";
        notes = (notes != null) ? notes.trim() : "";

        String errorMessage = null;
        Date sqlVisitDate = null;

        // Validation
        if (conditionName.isEmpty()) {
            errorMessage = "Condition / Illness Name is required.";
        } else if (conditionName.length() > 150) {
            errorMessage = "Condition name cannot exceed 150 characters.";
        }

        if (errorMessage == null) {
            if (visitDateStr == null || visitDateStr.trim().isEmpty()) {
                errorMessage = "Visit Date is required.";
            } else {
                try {
                    LocalDate parsedDate = LocalDate.parse(visitDateStr.trim());
                    if (parsedDate.isAfter(DateTimeUtil.today())) {
                        errorMessage = "Visit Date cannot be a future date.";
                    } else {
                        sqlVisitDate = Date.valueOf(parsedDate);
                    }
                } catch (DateTimeParseException e) {
                    errorMessage = "Invalid Visit Date format. Please use YYYY-MM-DD.";
                }
            }
        }

        if (errorMessage == null && doctorName.length() > 100) {
            errorMessage = "Doctor name cannot exceed 100 characters.";
        }
        if (errorMessage == null && hospitalName.length() > 150) {
            errorMessage = "Hospital / Clinic name cannot exceed 150 characters.";
        }

        MedicalRecord record = new MedicalRecord(
                userId, conditionName, diagnosis, treatment, doctorName, hospitalName, sqlVisitDate, notes
        );

        if (errorMessage != null) {
            request.setAttribute("errorMessage", errorMessage);
            request.setAttribute("record", record);
            request.setAttribute("isNew", true);
            request.getRequestDispatcher("/medical-record-form.jsp").forward(request, response);
            return;
        }

        boolean saved = medicalRecordDAO.addMedicalRecord(record);
        if (saved) {
            response.sendRedirect(request.getContextPath() + "/medical-records?added=true");
        } else {
            request.setAttribute("errorMessage", "Failed to save medical record. Please try again.");
            request.setAttribute("record", record);
            request.setAttribute("isNew", true);
            request.getRequestDispatcher("/medical-record-form.jsp").forward(request, response);
        }
    }

    private void handleUpdateRecord(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        int recordId = parseRecordId(request.getParameter("recordId"));
        if (recordId <= 0) {
            response.sendRedirect(request.getContextPath() + "/medical-records?error=unauthorized_record");
            return;
        }

        // Verify existing ownership
        MedicalRecord existing = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordId, userId);
        if (existing == null) {
            response.sendRedirect(request.getContextPath() + "/medical-records?error=unauthorized_record");
            return;
        }

        String conditionName = request.getParameter("conditionName");
        String visitDateStr = request.getParameter("visitDate");
        String diagnosis = request.getParameter("diagnosis");
        String treatment = request.getParameter("treatment");
        String doctorName = request.getParameter("doctorName");
        String hospitalName = request.getParameter("hospitalName");
        String notes = request.getParameter("notes");

        conditionName = (conditionName != null) ? conditionName.trim() : "";
        diagnosis = (diagnosis != null) ? diagnosis.trim() : "";
        treatment = (treatment != null) ? treatment.trim() : "";
        doctorName = (doctorName != null) ? doctorName.trim() : "";
        hospitalName = (hospitalName != null) ? hospitalName.trim() : "";
        notes = (notes != null) ? notes.trim() : "";

        String errorMessage = null;
        Date sqlVisitDate = null;

        if (conditionName.isEmpty()) {
            errorMessage = "Condition / Illness Name is required.";
        } else if (conditionName.length() > 150) {
            errorMessage = "Condition name cannot exceed 150 characters.";
        }

        if (errorMessage == null) {
            if (visitDateStr == null || visitDateStr.trim().isEmpty()) {
                errorMessage = "Visit Date is required.";
            } else {
                try {
                    LocalDate parsedDate = LocalDate.parse(visitDateStr.trim());
                    if (parsedDate.isAfter(DateTimeUtil.today())) {
                        errorMessage = "Visit Date cannot be a future date.";
                    } else {
                        sqlVisitDate = Date.valueOf(parsedDate);
                    }
                } catch (DateTimeParseException e) {
                    errorMessage = "Invalid Visit Date format. Please use YYYY-MM-DD.";
                }
            }
        }

        if (errorMessage == null && doctorName.length() > 100) {
            errorMessage = "Doctor name cannot exceed 100 characters.";
        }
        if (errorMessage == null && hospitalName.length() > 150) {
            errorMessage = "Hospital / Clinic name cannot exceed 150 characters.";
        }

        MedicalRecord record = new MedicalRecord(
                recordId, userId, conditionName, diagnosis, treatment, doctorName, hospitalName, sqlVisitDate, notes,
                existing.getCreatedAt(), null
        );

        if (errorMessage != null) {
            request.setAttribute("errorMessage", errorMessage);
            request.setAttribute("record", record);
            request.setAttribute("isNew", false);
            request.getRequestDispatcher("/medical-record-form.jsp").forward(request, response);
            return;
        }

        boolean updated = medicalRecordDAO.updateMedicalRecord(record);
        if (updated) {
            response.sendRedirect(request.getContextPath() + "/medical-records?updated=true");
        } else {
            request.setAttribute("errorMessage", "Failed to update medical record. Please try again.");
            request.setAttribute("record", record);
            request.setAttribute("isNew", false);
            request.getRequestDispatcher("/medical-record-form.jsp").forward(request, response);
        }
    }

    private void handleDeleteRecord(HttpServletRequest request, HttpServletResponse response, int userId)
            throws IOException {

        int recordId = parseRecordId(request.getParameter("recordId"));
        if (recordId <= 0) {
            response.sendRedirect(request.getContextPath() + "/medical-records?error=unauthorized_record");
            return;
        }

        // Strict ownership check: WHERE record_id = ? AND user_id = ?
        boolean deleted = medicalRecordDAO.deleteMedicalRecord(recordId, userId);
        if (deleted) {
            response.sendRedirect(request.getContextPath() + "/medical-records?deleted=true");
        } else {
            response.sendRedirect(request.getContextPath() + "/medical-records?error=unauthorized_record");
        }
    }

    private int parseRecordId(String idStr) {
        if (idStr == null || idStr.trim().isEmpty()) {
            return -1;
        }
        try {
            return Integer.parseInt(idStr.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
