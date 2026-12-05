package com.meditrack.dao;

import com.meditrack.model.MedicalDocument;
import com.meditrack.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * MedicalDocumentDAO handles database operations for uploaded medical documents.
 * All queries strictly enforce multi-tenant isolation by filtering on user_id.
 */
public class MedicalDocumentDAO {

    /**
     * Persists medical document metadata in the database.
     */
    public boolean addDocument(MedicalDocument doc) {
        String sql = "INSERT INTO medical_documents (user_id, record_id, original_filename, " +
                "stored_filename, document_type, content_type, file_size, description) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, doc.getUserId());

            if (doc.getRecordId() != null && doc.getRecordId() > 0) {
                ps.setInt(2, doc.getRecordId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }

            ps.setString(3, doc.getOriginalFilename().trim());
            ps.setString(4, doc.getStoredFilename().trim());
            ps.setString(5, doc.getDocumentType().trim());
            ps.setString(6, doc.getContentType().trim());
            ps.setLong(7, doc.getFileSize());

            if (doc.getDescription() != null && !doc.getDescription().trim().isEmpty()) {
                ps.setString(8, doc.getDescription().trim());
            } else {
                ps.setNull(8, Types.VARCHAR);
            }

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        doc.setDocumentId(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[MedicalDocumentDAO] Error inserting document: " + e.getMessage());
        }
        return false;
    }

    /**
     * Retrieves a single document by ID and user ID for access control.
     */
    public MedicalDocument getDocumentByIdAndUserId(int documentId, int userId) {
        String sql = "SELECT d.document_id, d.user_id, d.record_id, d.original_filename, " +
                "d.stored_filename, d.document_type, d.content_type, d.file_size, d.description, d.uploaded_at, " +
                "m.condition_name " +
                "FROM medical_documents d " +
                "LEFT JOIN medical_records m ON d.record_id = m.record_id AND m.user_id = d.user_id " +
                "WHERE d.document_id = ? AND d.user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, documentId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToDocument(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicalDocumentDAO] Error fetching document by ID: " + e.getMessage());
        }
        return null;
    }

    /**
     * Retrieves all documents belonging to a user, newest first.
     */
    public List<MedicalDocument> getDocumentsByUserId(int userId) {
        List<MedicalDocument> list = new ArrayList<>();
        String sql = "SELECT d.document_id, d.user_id, d.record_id, d.original_filename, " +
                "d.stored_filename, d.document_type, d.content_type, d.file_size, d.description, d.uploaded_at, " +
                "m.condition_name " +
                "FROM medical_documents d " +
                "LEFT JOIN medical_records m ON d.record_id = m.record_id AND m.user_id = d.user_id " +
                "WHERE d.user_id = ? " +
                "ORDER BY d.uploaded_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToDocument(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicalDocumentDAO] Error fetching user documents: " + e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves documents associated with a specific medical record, strictly verifying user ownership.
     */
    public List<MedicalDocument> getDocumentsByRecordIdAndUserId(int recordId, int userId) {
        List<MedicalDocument> list = new ArrayList<>();
        String sql = "SELECT d.document_id, d.user_id, d.record_id, d.original_filename, " +
                "d.stored_filename, d.document_type, d.content_type, d.file_size, d.description, d.uploaded_at, " +
                "m.condition_name " +
                "FROM medical_documents d " +
                "JOIN medical_records m ON d.record_id = m.record_id " +
                "WHERE d.record_id = ? AND d.user_id = ? AND m.user_id = ? " +
                "ORDER BY d.uploaded_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, recordId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToDocument(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicalDocumentDAO] Error fetching record documents: " + e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves standalone documents (not associated with any medical record).
     */
    public List<MedicalDocument> getStandaloneDocumentsByUserId(int userId) {
        List<MedicalDocument> list = new ArrayList<>();
        String sql = "SELECT d.document_id, d.user_id, d.record_id, d.original_filename, " +
                "d.stored_filename, d.document_type, d.content_type, d.file_size, d.description, d.uploaded_at, " +
                "NULL AS condition_name " +
                "FROM medical_documents d " +
                "WHERE d.user_id = ? AND d.record_id IS NULL " +
                "ORDER BY d.uploaded_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToDocument(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicalDocumentDAO] Error fetching standalone documents: " + e.getMessage());
        }
        return list;
    }

    /**
     * Deletes a document metadata row from database.
     */
    public boolean deleteDocument(int documentId, int userId) {
        String sql = "DELETE FROM medical_documents WHERE document_id = ? AND user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, documentId);
            ps.setInt(2, userId);

            int affected = ps.executeUpdate();
            return affected > 0;

        } catch (SQLException e) {
            System.err.println("[MedicalDocumentDAO] Error deleting document: " + e.getMessage());
            return false;
        }
    }

    /**
     * Returns total document count for an authenticated user.
     */
    public int getDocumentCountByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM medical_documents WHERE user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicalDocumentDAO] Error counting documents: " + e.getMessage());
        }
        return 0;
    }

    private MedicalDocument mapRowToDocument(ResultSet rs) throws SQLException {
        MedicalDocument doc = new MedicalDocument();
        doc.setDocumentId(rs.getInt("document_id"));
        doc.setUserId(rs.getInt("user_id"));

        int rId = rs.getInt("record_id");
        if (!rs.wasNull()) {
            doc.setRecordId(rId);
        } else {
            doc.setRecordId(null);
        }

        doc.setOriginalFilename(rs.getString("original_filename"));
        doc.setStoredFilename(rs.getString("stored_filename"));
        doc.setDocumentType(rs.getString("document_type"));
        doc.setContentType(rs.getString("content_type"));
        doc.setFileSize(rs.getLong("file_size"));
        doc.setDescription(rs.getString("description"));
        doc.setUploadedAt(rs.getTimestamp("uploaded_at"));

        try {
            doc.setConditionName(rs.getString("condition_name"));
        } catch (SQLException ignored) {
        }

        return doc;
    }
}
