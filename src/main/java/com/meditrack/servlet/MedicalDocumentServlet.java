package com.meditrack.servlet;

import com.meditrack.dao.MedicalDocumentDAO;
import com.meditrack.dao.MedicalRecordDAO;
import com.meditrack.model.MedicalDocument;
import com.meditrack.model.MedicalRecord;
import com.meditrack.util.FileStorageUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * MedicalDocumentServlet handles file uploads, secure streaming downloads,
 * and deletions of patient medical records/documents.
 *
 * Strict security constraints:
 * - Session authentication required.
 * - Multi-tenant isolation: Users cannot access or delete another user's documents.
 * - Uploads can be standalone or linked to an existing medical record owned by the user.
 * - 10 MB maximum file size limit.
 * - Whitelisted file formats: PDF, JPG, JPEG, PNG.
 * - Binary magic bytes verification.
 * - Stored outside webapps with UUID-based non-guessable filenames.
 * - Cleanup on DB failure.
 */
@WebServlet(name = "MedicalDocumentServlet", urlPatterns = {
        "/medical-documents/upload",
        "/medical-documents/download",
        "/medical-documents/delete"
})
@MultipartConfig(
        fileSizeThreshold = 1024 * 1024,      // 1 MB memory threshold before writing to temp
        maxFileSize = 10 * 1024 * 1024L,      // 10 MB max per file
        maxRequestSize = 20 * 1024 * 1024L    // 20 MB max per request
)
public class MedicalDocumentServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private MedicalDocumentDAO medicalDocumentDAO;
    private MedicalRecordDAO medicalRecordDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.medicalDocumentDAO = new MedicalDocumentDAO();
        this.medicalRecordDAO = new MedicalRecordDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        int userId = (Integer) session.getAttribute("userId");
        String path = request.getServletPath();

        if ("/medical-documents/download".equals(path)) {
            handleDownload(request, response, userId);
        } else {
            response.sendRedirect(request.getContextPath() + "/medical-records");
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

        // Validate CSRF token
        String sessionCsrf = (String) session.getAttribute("csrfToken");
        String paramCsrf = request.getParameter("csrfToken");
        if (sessionCsrf == null || !sessionCsrf.equals(paramCsrf)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Security validation failed (CSRF token mismatch).");
            return;
        }

        int userId = (Integer) session.getAttribute("userId");
        String path = request.getServletPath();

        switch (path) {
            case "/medical-documents/upload":
                handleUpload(request, response, userId);
                break;
            case "/medical-documents/delete":
                handleDelete(request, response, userId);
                break;
            default:
                response.sendRedirect(request.getContextPath() + "/medical-records");
                break;
        }
    }

    /**
     * Handles document upload with MIME check, magic bytes validation, and atomic storage.
     */
    private void handleUpload(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        Part filePart = null;
        try {
            filePart = request.getPart("file");
        } catch (IllegalStateException | ServletException e) {
            // File size limit exceeded by container or multipart parse error
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("File size exceeds the 10 MB maximum limit.", StandardCharsets.UTF_8));
            return;
        }

        if (filePart == null || filePart.getSize() <= 0) {
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("Please select a document file to upload.", StandardCharsets.UTF_8));
            return;
        }

        if (filePart.getSize() > FileStorageUtil.MAX_FILE_SIZE) {
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("File size exceeds the 10 MB maximum limit.", StandardCharsets.UTF_8));
            return;
        }

        String rawFileName = filePart.getSubmittedFileName();
        String originalFilename = FileStorageUtil.sanitizeOriginalFilename(rawFileName);

        if (originalFilename.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("Invalid document file name.", StandardCharsets.UTF_8));
            return;
        }

        // Read leading header bytes for magic bytes verification
        byte[] headerBytes = new byte[16];
        try (InputStream is = filePart.getInputStream()) {
            int read = is.read(headerBytes);
            if (read < 16) {
                headerBytes = Arrays.copyOf(headerBytes, Math.max(0, read));
            }
        }

        String contentType = filePart.getContentType();
        String validationError = FileStorageUtil.validateFile(originalFilename, contentType, headerBytes, filePart.getSize());
        if (validationError != null) {
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode(validationError, StandardCharsets.UTF_8));
            return;
        }

        String documentType = request.getParameter("documentType");
        if (documentType == null || documentType.trim().isEmpty()) {
            documentType = "Other";
        } else {
            documentType = documentType.trim();
        }

        String description = request.getParameter("description");
        if (description != null) {
            description = description.trim();
        }

        // Check optional record association
        String recordIdStr = request.getParameter("recordId");
        Integer recordId = null;
        if (recordIdStr != null && !recordIdStr.trim().isEmpty()) {
            try {
                int parsedId = Integer.parseInt(recordIdStr.trim());
                // Strictly verify that the associated record belongs to the authenticated user!
                MedicalRecord record = medicalRecordDAO.getMedicalRecordByIdAndUserId(parsedId, userId);
                if (record == null) {
                    response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                            URLEncoder.encode("Selected medical record does not exist or access is denied.", StandardCharsets.UTF_8));
                    return;
                }
                recordId = parsedId;
            } catch (NumberFormatException e) {
                // Invalid record ID parameter format
                response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                        URLEncoder.encode("Invalid medical record selection.", StandardCharsets.UTF_8));
                return;
            }
        }

        // Generate non-guessable stored filename and write to disk
        String storedFilename = FileStorageUtil.generateStoredFilename(originalFilename);
        try (InputStream is = filePart.getInputStream()) {
            FileStorageUtil.saveFile(is, storedFilename);
        } catch (IOException e) {
            System.err.println("[MedicalDocumentServlet] Failed to save file to disk: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("Failed to write document to storage. Please try again.", StandardCharsets.UTF_8));
            return;
        }

        // Persist metadata to database
        MedicalDocument doc = new MedicalDocument(
                userId,
                recordId,
                originalFilename,
                storedFilename,
                documentType,
                contentType != null ? contentType : "application/octet-stream",
                filePart.getSize(),
                description
        );

        boolean saved = medicalDocumentDAO.addDocument(doc);
        if (saved) {
            response.sendRedirect(request.getContextPath() + "/medical-records?docUploaded=true");
        } else {
            // Rollback/cleanup: delete stored file if database insertion failed
            FileStorageUtil.deleteFile(storedFilename);
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("Failed to save document metadata in database.", StandardCharsets.UTF_8));
        }
    }

    /**
     * Handles secure document download with multi-tenant access check and security headers.
     */
    private void handleDownload(HttpServletRequest request, HttpServletResponse response, int userId)
            throws IOException {

        String idStr = request.getParameter("id");
        int documentId = parseInteger(idStr);

        if (documentId <= 0) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid document ID.");
            return;
        }

        // Strict ownership check: WHERE document_id = ? AND user_id = ?
        MedicalDocument doc = medicalDocumentDAO.getDocumentByIdAndUserId(documentId, userId);
        if (doc == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Document not found or access denied.");
            return;
        }

        Path filePath = FileStorageUtil.getFilePath(doc.getStoredFilename());
        if (!Files.exists(filePath)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Document file not found on server.");
            return;
        }

        // Set response headers for secure attachment download
        String mimeType = doc.getContentType();
        if (mimeType == null || mimeType.trim().isEmpty()) {
            mimeType = "application/octet-stream";
        }
        response.setContentType(mimeType);
        response.setContentLengthLong(Files.size(filePath));

        // Sanitize original filename for Content-Disposition header
        String safeName = doc.getOriginalFilename().replace("\"", "").replace("\r", "").replace("\n", "");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + safeName + "\"");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        try (OutputStream out = response.getOutputStream()) {
            Files.copy(filePath, out);
            out.flush();
        }
    }

    /**
     * Handles document deletion from both database and physical disk.
     */
    private void handleDelete(HttpServletRequest request, HttpServletResponse response, int userId)
            throws IOException {

        String idStr = request.getParameter("documentId");
        int documentId = parseInteger(idStr);

        if (documentId <= 0) {
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("Invalid document identifier.", StandardCharsets.UTF_8));
            return;
        }

        // Ownership verification
        MedicalDocument doc = medicalDocumentDAO.getDocumentByIdAndUserId(documentId, userId);
        if (doc == null) {
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("Document not found or access denied.", StandardCharsets.UTF_8));
            return;
        }

        // Delete from DB first
        boolean deleted = medicalDocumentDAO.deleteDocument(documentId, userId);
        if (deleted) {
            // Delete physical file from disk
            FileStorageUtil.deleteFile(doc.getStoredFilename());
            response.sendRedirect(request.getContextPath() + "/medical-records?docDeleted=true");
        } else {
            response.sendRedirect(request.getContextPath() + "/medical-records?docError=" +
                    URLEncoder.encode("Failed to delete document from database.", StandardCharsets.UTF_8));
        }
    }

    private int parseInteger(String val) {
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
