package com.meditrack;

import com.meditrack.dao.MedicalDocumentDAO;
import com.meditrack.dao.MedicalRecordDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.MedicalDocument;
import com.meditrack.model.MedicalRecord;
import com.meditrack.model.User;
import com.meditrack.util.DBConnection;
import com.meditrack.util.FileStorageUtil;
import com.meditrack.util.PasswordUtil;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Automated test suite for Stage 7: Medical Document Upload & Management.
 * Tests:
 * 1. File validation: PDF, JPG, PNG magic bytes, size limits, format checks.
 * 2. Disk storage operations: save, resolve, delete outside webapps.
 * 3. Database operations: Standalone documents vs. Record-associated documents.
 * 4. Cross-user multi-tenant isolation: No user can access or delete another user's documents.
 * 5. Foreign Key cascade integrity: Deleting a medical record preserves its attached
 *    documents by automatically setting record_id to NULL (ON DELETE SET NULL).
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Stage7MedicalDocumentTest {

    private static UserDAO userDAO;
    private static MedicalRecordDAO medicalRecordDAO;
    private static MedicalDocumentDAO medicalDocumentDAO;

    private static User userA;
    private static User userB;

    private static int recordA_id;
    private static int docStandaloneA_id;
    private static int docLinkedA_id;
    private static String docStoredFilenameA;

    @BeforeAll
    public static void setup() throws SQLException {
        userDAO = new UserDAO();
        medicalRecordDAO = new MedicalRecordDAO();
        medicalDocumentDAO = new MedicalDocumentDAO();

        // Ensure database table exists
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS medical_documents (" +
                             "document_id INT AUTO_INCREMENT PRIMARY KEY, " +
                             "user_id INT NOT NULL, " +
                             "record_id INT NULL, " +
                             "original_filename VARCHAR(255) NOT NULL, " +
                             "stored_filename VARCHAR(255) NOT NULL UNIQUE, " +
                             "document_type VARCHAR(50) NOT NULL, " +
                             "content_type VARCHAR(100) NOT NULL, " +
                             "file_size BIGINT NOT NULL, " +
                             "description VARCHAR(255) NULL, " +
                             "uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "INDEX idx_doc_user (user_id), " +
                             "INDEX idx_doc_record (record_id), " +
                             "CONSTRAINT fk_doc_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE, " +
                             "CONSTRAINT fk_doc_record FOREIGN KEY (record_id) REFERENCES medical_records(record_id) ON DELETE SET NULL" +
                             ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
             )) {
            ps.executeUpdate();
        }

        // Create 2 test users
        String emailA = "test_doc_a_" + UUID.randomUUID().toString().substring(0, 8) + "@meditrack.com";
        String emailB = "test_doc_b_" + UUID.randomUUID().toString().substring(0, 8) + "@meditrack.com";

        userA = new User("Doc Patient Alpha", emailA, PasswordUtil.hashPassword("Password@123"));
        userDAO.registerUser(userA);
        userA = userDAO.getUserByEmail(emailA);

        userB = new User("Doc Patient Beta", emailB, PasswordUtil.hashPassword("Password@123"));
        userDAO.registerUser(userB);
        userB = userDAO.getUserByEmail(emailB);

        assertNotNull(userA);
        assertNotNull(userB);

        // Create a medical record for User A
        MedicalRecord rec = new MedicalRecord(
                userA.getUserId(),
                "Seasonal Bronchitis",
                "Acute airway inflammation",
                "Azithromycin 500mg, Levocetirizine",
                "Dr. Jennifer Adams",
                "Metro General Hospital",
                Date.valueOf(LocalDate.now().minusDays(5)),
                "Patient responded well to antibiotics."
        );
        boolean recSaved = medicalRecordDAO.addMedicalRecord(rec);
        assertTrue(recSaved);

        List<MedicalRecord> recs = medicalRecordDAO.getMedicalRecordsByUserId(userA.getUserId());
        assertFalse(recs.isEmpty());
        recordA_id = recs.get(0).getRecordId();
    }

    @AfterAll
    public static void teardown() {
        if (docStoredFilenameA != null) {
            FileStorageUtil.deleteFile(docStoredFilenameA);
        }

        try (Connection conn = DBConnection.getConnection()) {
            if (userA != null) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                    ps.setInt(1, userA.getUserId());
                    ps.executeUpdate();
                }
            }
            if (userB != null) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                    ps.setInt(1, userB.getUserId());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            System.err.println("Teardown error: " + e.getMessage());
        }
    }

    @Test
    @Order(1)
    @DisplayName("Test 1: File Format & Magic Byte Validation for PDF, JPG, PNG")
    public void testFileValidation_ValidFormats() {
        // 1. Valid PDF with %PDF- header
        byte[] validPdfHeader = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x35};
        String pdfResult = FileStorageUtil.validateFile("prescription.pdf", "application/pdf", validPdfHeader, 1024L);
        assertNull(pdfResult, "Genuine PDF should pass validation");

        // 2. Valid JPEG with FF D8 FF header
        byte[] validJpgHeader = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        String jpgResult = FileStorageUtil.validateFile("xray_chest.jpg", "image/jpeg", validJpgHeader, 2048L);
        assertNull(jpgResult, "Genuine JPG should pass validation");

        // 3. Valid PNG with 89 50 4E 47 header
        byte[] validPngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        String pngResult = FileStorageUtil.validateFile("blood_test.png", "image/png", validPngHeader, 4096L);
        assertNull(pngResult, "Genuine PNG should pass validation");
    }

    @Test
    @Order(2)
    @DisplayName("Test 2: Validation Rejects Empty Files and Files Exceeding 10 MB Limit")
    public void testFileValidation_SizeLimits() {
        byte[] dummyHeader = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D};

        // Empty file (0 bytes)
        String emptyResult = FileStorageUtil.validateFile("test.pdf", "application/pdf", dummyHeader, 0L);
        assertNotNull(emptyResult);
        assertTrue(emptyResult.contains("empty"));

        // File exceeding 10 MB limit (10MB + 1 byte)
        long overLimit = 10 * 1024 * 1024L + 1L;
        String oversizedResult = FileStorageUtil.validateFile("large.pdf", "application/pdf", dummyHeader, overLimit);
        assertNotNull(oversizedResult);
        assertTrue(oversizedResult.contains("10 MB"));
    }

    @Test
    @Order(3)
    @DisplayName("Test 3: Validation Rejects Unsupported Extensions and Spoofed Files")
    public void testFileValidation_InvalidExtensionsAndSpoofed() {
        byte[] dummyHeader = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D};

        // Unsupported extension (.exe, .sh, .jsp)
        String exeResult = FileStorageUtil.validateFile("malicious.exe", "application/octet-stream", dummyHeader, 1024L);
        assertNotNull(exeResult);
        assertTrue(exeResult.contains("Only PDF, JPG, and PNG"));

        String jspResult = FileStorageUtil.validateFile("shell.jsp", "text/plain", dummyHeader, 1024L);
        assertNotNull(jspResult);
        assertTrue(jspResult.contains("Only PDF, JPG, and PNG"));

        // Spoofed file: .pdf extension but binary content is plain text / non-PDF
        byte[] fakePdfHeader = "<html><body>Not a PDF</body></html>".getBytes();
        String spoofedResult = FileStorageUtil.validateFile("fake.pdf", "application/pdf", fakePdfHeader, 1024L);
        assertNotNull(spoofedResult);
        assertTrue(spoofedResult.contains("does not match its file extension"));
    }

    @Test
    @Order(4)
    @DisplayName("Test 4: Physical File Disk Storage (Save, Resolve Path, Delete)")
    public void testDiskStorageOperations() throws IOException {
        String testFilename = FileStorageUtil.generateStoredFilename("lab_report.pdf");
        byte[] fileBytes = "%PDF-1.5 test document content for unit test".getBytes();

        // 1. Save file
        Path savedPath = FileStorageUtil.saveFile(new ByteArrayInputStream(fileBytes), testFilename);
        assertNotNull(savedPath);
        assertTrue(Files.exists(savedPath));
        assertEquals(fileBytes.length, Files.size(savedPath));

        // 2. Resolve path
        Path resolvedPath = FileStorageUtil.getFilePath(testFilename);
        assertEquals(savedPath.toAbsolutePath().normalize(), resolvedPath.toAbsolutePath().normalize());

        // 3. Delete file
        boolean deleted = FileStorageUtil.deleteFile(testFilename);
        assertTrue(deleted);
        assertFalse(Files.exists(savedPath));
    }

    @Test
    @Order(5)
    @DisplayName("Test 5: Add and Retrieve Standalone Medical Document (record_id = NULL)")
    public void testAddStandaloneDocument() {
        docStoredFilenameA = FileStorageUtil.generateStoredFilename("blood_work.pdf");

        MedicalDocument doc = new MedicalDocument(
                userA.getUserId(),
                null, // Standalone
                "blood_work.pdf",
                docStoredFilenameA,
                "Blood Test",
                "application/pdf",
                154200L,
                "Routine CBC and lipid profile test"
        );

        boolean added = medicalDocumentDAO.addDocument(doc);
        assertTrue(added, "Document metadata should be inserted successfully");
        assertTrue(doc.getDocumentId() > 0, "Generated document ID should be positive");
        docStandaloneA_id = doc.getDocumentId();

        // Retrieve and verify
        MedicalDocument retrieved = medicalDocumentDAO.getDocumentByIdAndUserId(docStandaloneA_id, userA.getUserId());
        assertNotNull(retrieved);
        assertEquals(userA.getUserId(), retrieved.getUserId());
        assertNull(retrieved.getRecordId());
        assertEquals("blood_work.pdf", retrieved.getOriginalFilename());
        assertEquals("Blood Test", retrieved.getDocumentType());
        assertEquals("application/pdf", retrieved.getContentType());
        assertEquals(154200L, retrieved.getFileSize());
        assertEquals("Routine CBC and lipid profile test", retrieved.getDescription());
        assertTrue(retrieved.isPdf());
        assertFalse(retrieved.isImage());
        assertEquals("150.6 KB", retrieved.getFormattedFileSize());
    }

    @Test
    @Order(6)
    @DisplayName("Test 6: Add Document Linked to Medical Record")
    public void testAddDocumentLinkedToRecord() {
        String storedFilename = FileStorageUtil.generateStoredFilename("chest_xray.png");

        MedicalDocument doc = new MedicalDocument(
                userA.getUserId(),
                recordA_id, // Linked to User A's medical record
                "chest_xray.png",
                storedFilename,
                "X-Ray",
                "image/png",
                2097152L, // ~2 MB
                "Chest PA view showing bronchial thickening"
        );

        boolean added = medicalDocumentDAO.addDocument(doc);
        assertTrue(added);
        assertTrue(doc.getDocumentId() > 0);
        docLinkedA_id = doc.getDocumentId();

        // Fetch documents linked to record
        List<MedicalDocument> linkedDocs = medicalDocumentDAO.getDocumentsByRecordIdAndUserId(recordA_id, userA.getUserId());
        assertFalse(linkedDocs.isEmpty());
        assertEquals(1, linkedDocs.size());
        assertEquals("chest_xray.png", linkedDocs.get(0).getOriginalFilename());
        assertEquals("Seasonal Bronchitis", linkedDocs.get(0).getConditionName());
        assertTrue(linkedDocs.get(0).isImage());
        assertFalse(linkedDocs.get(0).isPdf());
        assertEquals("2.00 MB", linkedDocs.get(0).getFormattedFileSize());
    }

    @Test
    @Order(7)
    @DisplayName("Test 7: Cross-User Multi-Tenant Isolation (User B cannot access or delete User A's document)")
    public void testUserIsolation_DocumentAccess() {
        // User B cannot access User A's standalone document
        MedicalDocument docBView = medicalDocumentDAO.getDocumentByIdAndUserId(docStandaloneA_id, userB.getUserId());
        assertNull(docBView, "User B must not be able to retrieve User A's document");

        // User B cannot access User A's linked document
        MedicalDocument docBViewLinked = medicalDocumentDAO.getDocumentByIdAndUserId(docLinkedA_id, userB.getUserId());
        assertNull(docBViewLinked, "User B must not be able to retrieve User A's linked document");

        // User B cannot query User A's record documents
        List<MedicalDocument> recordDocsB = medicalDocumentDAO.getDocumentsByRecordIdAndUserId(recordA_id, userB.getUserId());
        assertTrue(recordDocsB.isEmpty(), "User B must receive empty list when querying User A's record documents");

        // User B cannot delete User A's document
        boolean deleteAttempt = medicalDocumentDAO.deleteDocument(docStandaloneA_id, userB.getUserId());
        assertFalse(deleteAttempt, "User B must not be able to delete User A's document");

        // Verify document is still intact for User A
        MedicalDocument docStillExists = medicalDocumentDAO.getDocumentByIdAndUserId(docStandaloneA_id, userA.getUserId());
        assertNotNull(docStillExists, "User A's document must remain unaffected after User B's unauthorized delete attempt");
    }

    @Test
    @Order(8)
    @DisplayName("Test 8: Deleting a Medical Record Preserves Documents (Sets record_id = NULL)")
    public void testMedicalRecordDeletion_PreservesDocuments() {
        // Verify document is currently linked to recordA_id
        MedicalDocument linkedDoc = medicalDocumentDAO.getDocumentByIdAndUserId(docLinkedA_id, userA.getUserId());
        assertNotNull(linkedDoc);
        assertEquals(recordA_id, linkedDoc.getRecordId().intValue());

        // Delete parent medical record
        boolean recordDeleted = medicalRecordDAO.deleteMedicalRecord(recordA_id, userA.getUserId());
        assertTrue(recordDeleted, "Parent medical record should be successfully deleted");

        // Verify the medical record no longer exists
        MedicalRecord deletedRec = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordA_id, userA.getUserId());
        assertNull(deletedRec, "Medical record should be deleted");

        // VERIFY DOCUMENT WAS PRESERVED: foreign key ON DELETE SET NULL updated record_id to NULL
        MedicalDocument preservedDoc = medicalDocumentDAO.getDocumentByIdAndUserId(docLinkedA_id, userA.getUserId());
        assertNotNull(preservedDoc, "Attached document must NOT be deleted when its parent medical record is deleted");
        assertNull(preservedDoc.getRecordId(), "Document's record_id must be updated to NULL (preserved as standalone)");
    }

    @Test
    @Order(9)
    @DisplayName("Test 9: Delete Document Permanently by Owner")
    public void testDeleteDocumentByOwner() {
        // User A deletes their own standalone document
        boolean deleted = medicalDocumentDAO.deleteDocument(docStandaloneA_id, userA.getUserId());
        assertTrue(deleted, "Owner should be able to delete their document");

        // Verify document is gone
        MedicalDocument lookup = medicalDocumentDAO.getDocumentByIdAndUserId(docStandaloneA_id, userA.getUserId());
        assertNull(lookup, "Deleted document should no longer exist in database");
    }
}
