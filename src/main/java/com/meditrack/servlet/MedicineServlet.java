package com.meditrack.servlet;

import com.meditrack.dao.MedicineDAO;
import com.meditrack.model.Medicine;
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
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * MedicineServlet manages user medicine profiles, multi-time schedules,
 * and completion/discontinuation state changes.
 */
@WebServlet(name = "MedicineServlet", urlPatterns = {
        "/medicines",
        "/medicines/add",
        "/medicines/save",
        "/medicines/edit",
        "/medicines/update",
        "/medicines/status"
})
public class MedicineServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private MedicineDAO medicineDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.medicineDAO = new MedicineDAO();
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
            case "/medicines/add":
                handleAddForm(request, response);
                break;
            case "/medicines/edit":
                handleEditForm(request, response, userId);
                break;
            case "/medicines":
            default:
                handleListMedicines(request, response, userId);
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
            case "/medicines/save":
                handleSaveMedicine(request, response, userId);
                break;
            case "/medicines/update":
                handleUpdateMedicine(request, response, userId);
                break;
            case "/medicines/status":
                handleUpdateStatus(request, response, userId);
                break;
            default:
                response.sendRedirect(request.getContextPath() + "/medicines");
                break;
        }
    }

    private void handleListMedicines(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        List<Medicine> medicines = medicineDAO.getMedicinesByUserId(userId);
        request.setAttribute("medicines", medicines);
        request.setAttribute("medicineCount", medicines.size());

        if ("true".equalsIgnoreCase(request.getParameter("added"))) {
            request.setAttribute("successMessage", "Medicine and schedule timings added successfully!");
        } else if ("true".equalsIgnoreCase(request.getParameter("updated"))) {
            request.setAttribute("successMessage", "Medicine details updated successfully!");
        } else if ("true".equalsIgnoreCase(request.getParameter("statusUpdated"))) {
            request.setAttribute("successMessage", "Medicine status updated successfully.");
        } else if ("unauthorized_record".equalsIgnoreCase(request.getParameter("error"))) {
            request.setAttribute("errorMessage", "Medicine record not found or access denied.");
        }

        request.getRequestDispatcher("/medicines.jsp").forward(request, response);
    }

    private void handleAddForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Medicine medicine = new Medicine();
        medicine.setStatus(Medicine.STATUS_ACTIVE);
        request.setAttribute("medicine", medicine);
        request.setAttribute("isNew", true);
        request.setAttribute("timesList", Arrays.asList("09:00")); // Default one schedule time
        request.getRequestDispatcher("/medicine-form.jsp").forward(request, response);
    }

    private void handleEditForm(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        int medicineId = parseId(request.getParameter("id"));
        if (medicineId <= 0) {
            response.sendRedirect(request.getContextPath() + "/medicines");
            return;
        }

        Medicine medicine = medicineDAO.getMedicineByIdAndUserId(medicineId, userId);
        if (medicine == null) {
            response.sendRedirect(request.getContextPath() + "/medicines?error=unauthorized_record");
            return;
        }

        List<String> timesList = new ArrayList<>();
        if (medicine.getSchedules() != null) {
            for (var s : medicine.getSchedules()) {
                if (s.isActive()) {
                    timesList.add(s.getRawTimeString());
                }
            }
        }
        if (timesList.isEmpty()) {
            timesList.add("09:00");
        }

        request.setAttribute("medicine", medicine);
        request.setAttribute("isNew", false);
        request.setAttribute("timesList", timesList);
        request.getRequestDispatcher("/medicine-form.jsp").forward(request, response);
    }

    private void handleSaveMedicine(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String medicineName = request.getParameter("medicineName");
        String dosage = request.getParameter("dosage");
        String instructions = request.getParameter("instructions");
        String startDateStr = request.getParameter("startDate");
        String endDateStr = request.getParameter("endDate");
        String[] scheduleTimesArray = request.getParameterValues("scheduledTimes");
        if (scheduleTimesArray == null || scheduleTimesArray.length == 0) {
            scheduleTimesArray = request.getParameterValues("scheduleTimes");
        }

        medicineName = (medicineName != null) ? medicineName.trim() : "";
        dosage = (dosage != null) ? dosage.trim() : "";
        instructions = (instructions != null) ? instructions.trim() : "";

        String errorMessage = null;
        Date sqlStartDate = null;
        Date sqlEndDate = null;

        // 1. Medicine name & dosage validation
        if (medicineName.isEmpty()) {
            errorMessage = "Medicine Name is required.";
        } else if (medicineName.length() > 150) {
            errorMessage = "Medicine Name cannot exceed 150 characters.";
        } else if (dosage.isEmpty()) {
            errorMessage = "Dosage is required (e.g. 500 mg, 1 tablet, 5 ml).";
        } else if (dosage.length() > 100) {
            errorMessage = "Dosage cannot exceed 100 characters.";
        }

        // 2. Start Date & End Date validation
        LocalDate parsedStart = null;
        LocalDate parsedEnd = null;

        if (errorMessage == null) {
            if (startDateStr == null || startDateStr.trim().isEmpty()) {
                errorMessage = "Start Date is required.";
            } else {
                try {
                    parsedStart = LocalDate.parse(startDateStr.trim());
                    sqlStartDate = Date.valueOf(parsedStart);
                } catch (DateTimeParseException e) {
                    errorMessage = "Invalid Start Date format. Please use YYYY-MM-DD.";
                }
            }
        }

        if (errorMessage == null && endDateStr != null && !endDateStr.trim().isEmpty()) {
            try {
                parsedEnd = LocalDate.parse(endDateStr.trim());
                if (parsedStart != null && parsedEnd.isBefore(parsedStart)) {
                    errorMessage = "End Date cannot be earlier than Start Date.";
                } else {
                    sqlEndDate = Date.valueOf(parsedEnd);
                }
            } catch (DateTimeParseException e) {
                errorMessage = "Invalid End Date format. Please use YYYY-MM-DD.";
            }
        }

        // 3. Schedule times validation (at least one valid, distinct time)
        List<String> validTimes = new ArrayList<>();
        if (errorMessage == null) {
            if (scheduleTimesArray == null || scheduleTimesArray.length == 0) {
                errorMessage = "At least one daily schedule time is required.";
            } else {
                Set<String> set = new HashSet<>();
                for (String t : scheduleTimesArray) {
                    if (t != null && !t.trim().isEmpty()) {
                        String clean = t.trim();
                        if (clean.length() == 5 && clean.contains(":")) {
                            set.add(clean);
                        }
                    }
                }
                if (set.isEmpty()) {
                    errorMessage = "Please enter at least one valid schedule time (e.g. 09:00).";
                } else {
                    validTimes.addAll(set);
                }
            }
        }

        Medicine medicine = new Medicine(userId, medicineName, dosage, instructions, sqlStartDate, sqlEndDate, Medicine.STATUS_ACTIVE);

        if (errorMessage != null) {
            request.setAttribute("errorMessage", errorMessage);
            request.setAttribute("medicine", medicine);
            request.setAttribute("isNew", true);
            request.setAttribute("timesList", validTimes.isEmpty() ? Arrays.asList("09:00") : validTimes);
            request.getRequestDispatcher("/medicine-form.jsp").forward(request, response);
            return;
        }

        boolean saved = medicineDAO.addMedicineWithSchedules(medicine, validTimes);
        if (saved) {
            response.sendRedirect(request.getContextPath() + "/medicines?added=true");
        } else {
            request.setAttribute("errorMessage", "Failed to save medicine and schedule. Please try again.");
            request.setAttribute("medicine", medicine);
            request.setAttribute("isNew", true);
            request.setAttribute("timesList", validTimes);
            request.getRequestDispatcher("/medicine-form.jsp").forward(request, response);
        }
    }

    private void handleUpdateMedicine(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        int medicineId = parseId(request.getParameter("medicineId"));
        if (medicineId <= 0) {
            response.sendRedirect(request.getContextPath() + "/medicines?error=unauthorized_record");
            return;
        }

        // Verify existing ownership
        Medicine existing = medicineDAO.getMedicineByIdAndUserId(medicineId, userId);
        if (existing == null) {
            response.sendRedirect(request.getContextPath() + "/medicines?error=unauthorized_record");
            return;
        }

        String medicineName = request.getParameter("medicineName");
        String dosage = request.getParameter("dosage");
        String instructions = request.getParameter("instructions");
        String startDateStr = request.getParameter("startDate");
        String endDateStr = request.getParameter("endDate");
        String status = request.getParameter("status");
        String[] scheduleTimesArray = request.getParameterValues("scheduledTimes");
        if (scheduleTimesArray == null || scheduleTimesArray.length == 0) {
            scheduleTimesArray = request.getParameterValues("scheduleTimes");
        }

        medicineName = (medicineName != null) ? medicineName.trim() : "";
        dosage = (dosage != null) ? dosage.trim() : "";
        instructions = (instructions != null) ? instructions.trim() : "";
        status = (status != null && !status.trim().isEmpty()) ? status.trim().toUpperCase() : existing.getStatus();

        String errorMessage = null;
        Date sqlStartDate = null;
        Date sqlEndDate = null;

        if (medicineName.isEmpty()) {
            errorMessage = "Medicine Name is required.";
        } else if (medicineName.length() > 150) {
            errorMessage = "Medicine Name cannot exceed 150 characters.";
        } else if (dosage.isEmpty()) {
            errorMessage = "Dosage is required.";
        } else if (dosage.length() > 100) {
            errorMessage = "Dosage cannot exceed 100 characters.";
        } else if (!Medicine.STATUS_ACTIVE.equals(status)
                && !Medicine.STATUS_COMPLETED.equals(status)
                && !Medicine.STATUS_DISCONTINUED.equals(status)) {
            errorMessage = "Invalid medicine status.";
        }

        LocalDate parsedStart = null;
        LocalDate parsedEnd = null;

        if (errorMessage == null) {
            if (startDateStr == null || startDateStr.trim().isEmpty()) {
                errorMessage = "Start Date is required.";
            } else {
                try {
                    parsedStart = LocalDate.parse(startDateStr.trim());
                    sqlStartDate = Date.valueOf(parsedStart);
                } catch (DateTimeParseException e) {
                    errorMessage = "Invalid Start Date format.";
                }
            }
        }

        if (errorMessage == null && endDateStr != null && !endDateStr.trim().isEmpty()) {
            try {
                parsedEnd = LocalDate.parse(endDateStr.trim());
                if (parsedStart != null && parsedEnd.isBefore(parsedStart)) {
                    errorMessage = "End Date cannot be earlier than Start Date.";
                } else {
                    sqlEndDate = Date.valueOf(parsedEnd);
                }
            } catch (DateTimeParseException e) {
                errorMessage = "Invalid End Date format.";
            }
        }

        List<String> validTimes = new ArrayList<>();
        if (errorMessage == null) {
            if (scheduleTimesArray == null || scheduleTimesArray.length == 0) {
                errorMessage = "At least one daily schedule time is required.";
            } else {
                Set<String> set = new HashSet<>();
                for (String t : scheduleTimesArray) {
                    if (t != null && !t.trim().isEmpty()) {
                        String clean = t.trim();
                        if (clean.length() == 5 && clean.contains(":")) {
                            set.add(clean);
                        }
                    }
                }
                if (set.isEmpty()) {
                    errorMessage = "Please enter at least one valid schedule time.";
                } else {
                    validTimes.addAll(set);
                }
            }
        }

        Medicine updated = new Medicine(medicineId, userId, medicineName, dosage, instructions, sqlStartDate, sqlEndDate, status, existing.getCreatedAt(), null);

        if (errorMessage != null) {
            request.setAttribute("errorMessage", errorMessage);
            request.setAttribute("medicine", updated);
            request.setAttribute("isNew", false);
            request.setAttribute("timesList", validTimes.isEmpty() ? Arrays.asList("09:00") : validTimes);
            request.getRequestDispatcher("/medicine-form.jsp").forward(request, response);
            return;
        }

        boolean ok = medicineDAO.updateMedicineWithSchedules(updated, validTimes);
        if (ok) {
            response.sendRedirect(request.getContextPath() + "/medicines?updated=true");
        } else {
            request.setAttribute("errorMessage", "Failed to update medicine details. Please try again.");
            request.setAttribute("medicine", updated);
            request.setAttribute("isNew", false);
            request.setAttribute("timesList", validTimes);
            request.getRequestDispatcher("/medicine-form.jsp").forward(request, response);
        }
    }

    private void handleUpdateStatus(HttpServletRequest request, HttpServletResponse response, int userId)
            throws IOException {

        int medicineId = parseId(request.getParameter("medicineId"));
        String newStatus = request.getParameter("status");

        if (medicineId <= 0 || newStatus == null || newStatus.trim().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/medicines?error=unauthorized_record");
            return;
        }

        newStatus = newStatus.trim().toUpperCase();
        if (!Medicine.STATUS_ACTIVE.equals(newStatus) && !Medicine.STATUS_COMPLETED.equals(newStatus)
                && !Medicine.STATUS_DISCONTINUED.equals(newStatus)) {
            response.sendRedirect(request.getContextPath() + "/medicines?error=invalid_status");
            return;
        }

        boolean ok = medicineDAO.updateMedicineStatus(medicineId, userId, newStatus);
        if (ok) {
            response.sendRedirect(request.getContextPath() + "/medicines?statusUpdated=true");
        } else {
            response.sendRedirect(request.getContextPath() + "/medicines?error=unauthorized_record");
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
