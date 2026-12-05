package com.meditrack.servlet;

import com.meditrack.dao.MedicationLogDAO;
import com.meditrack.model.MedicationLog;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

/**
 * MedicationHistoryServlet renders previous medication logs and dose records.
 */
@WebServlet(name = "MedicationHistoryServlet", urlPatterns = {"/medication-history"})
public class MedicationHistoryServlet extends HttpServlet {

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
        String dateFilterStr = request.getParameter("filterDate");
        LocalDate filterDate = null;

        if (dateFilterStr != null && !dateFilterStr.trim().isEmpty()) {
            try {
                filterDate = LocalDate.parse(dateFilterStr.trim());
            } catch (DateTimeParseException e) {
                dateFilterStr = null;
            }
        }

        List<MedicationLog> history = medicationLogDAO.getMedicationHistoryByUserId(userId, filterDate);

        request.setAttribute("historyLogs", history);
        request.setAttribute("filterDate", dateFilterStr != null ? dateFilterStr : "");
        request.setAttribute("historyCount", history.size());

        request.getRequestDispatcher("/medication-history.jsp").forward(request, response);
    }
}
