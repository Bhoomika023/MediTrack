package com.meditrack.util;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/**
 * FileStorageUtil handles secure storage, content validation, and retrieval
 * of medical document files outside the public webapp directory.
 */
public class FileStorageUtil {

    public static final long MAX_FILE_SIZE = 10 * 1024 * 1024L; // 10 MB

    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(
            Arrays.asList("pdf", "jpg", "jpeg", "png")
    );

    private static final Set<String> ALLOWED_MIME_TYPES = new HashSet<>(
            Arrays.asList("application/pdf", "image/jpeg", "image/png", "image/pjpeg", "image/x-png")
    );

    // Magic Bytes signatures
    private static final byte[] PDF_HEADER = {0x25, 0x50, 0x44, 0x46, 0x2D}; // %PDF-
    private static final byte[] JPEG_HEADER = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_HEADER = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private static String storageDirectoryPath;

    static {
        loadStorageDirectory();
    }

    private static void loadStorageDirectory() {
        // 1. Check System Property
        String dir = System.getProperty("meditrack.upload.dir");

        // 2. Check db.properties
        if (dir == null || dir.trim().isEmpty()) {
            try (InputStream in = FileStorageUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (in != null) {
                    Properties props = new Properties();
                    props.load(in);
                    dir = props.getProperty("upload.dir");
                }
            } catch (Exception e) {
                System.err.println("[FileStorageUtil] Notice loading properties: " + e.getMessage());
            }
        }

        // 3. Fallback default directory outside webapps
        if (dir == null || dir.trim().isEmpty()) {
            dir = System.getProperty("user.home") + File.separator + "meditrack_storage" + File.separator + "uploads";
        }

        storageDirectoryPath = dir.trim();
        ensureDirectoryExists(Paths.get(storageDirectoryPath));
    }

    public static Path getStorageDirectory() {
        Path path = Paths.get(storageDirectoryPath);
        ensureDirectoryExists(path);
        return path;
    }

    /**
     * For unit test override
     */
    public static void setStorageDirectoryForTesting(String dir) {
        if (dir != null && !dir.trim().isEmpty()) {
            storageDirectoryPath = dir.trim();
            ensureDirectoryExists(Paths.get(storageDirectoryPath));
        }
    }

    private static void ensureDirectoryExists(Path path) {
        try {
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }
        } catch (IOException e) {
            System.err.println("[FileStorageUtil] Error creating storage directory: " + e.getMessage());
        }
    }

    /**
     * Validates file size, extension, MIME type, and binary magic bytes.
     *
     * @param fileName    Original filename from client
     * @param contentType Declared content type
     * @param headerBytes Leading bytes read from file stream (at least 8 bytes)
     * @param fileSize    File length in bytes
     * @return null if file is valid, otherwise an error description message
     */
    public static String validateFile(String fileName, String contentType, byte[] headerBytes, long fileSize) {
        if (fileSize <= 0) {
            return "Uploaded file is empty. Please select a valid document.";
        }

        if (fileSize > MAX_FILE_SIZE) {
            return "File size exceeds the 10 MB maximum limit.";
        }

        if (fileName == null || fileName.trim().isEmpty()) {
            return "File name is required.";
        }

        String extension = getFileExtension(fileName).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            return "Unsupported file format. Only PDF, JPG, and PNG documents are allowed.";
        }

        if (contentType != null && !contentType.trim().isEmpty()) {
            String mime = contentType.trim().toLowerCase();
            if (!ALLOWED_MIME_TYPES.contains(mime)) {
                return "Invalid file content type (" + contentType + "). Only PDF and image documents are accepted.";
            }
        }

        // Magic byte verification
        if (headerBytes == null || headerBytes.length < 3) {
            return "File is corrupted or too small to verify format.";
        }

        boolean matchesMagic = false;
        if ("pdf".equals(extension)) {
            matchesMagic = matchBytes(headerBytes, PDF_HEADER);
        } else if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            matchesMagic = matchBytes(headerBytes, JPEG_HEADER);
        } else if ("png".equals(extension)) {
            matchesMagic = matchBytes(headerBytes, PNG_HEADER);
        }

        if (!matchesMagic) {
            return "File content does not match its file extension. Please upload a genuine " + extension.toUpperCase() + " file.";
        }

        return null; // Valid
    }

    private static boolean matchBytes(byte[] target, byte[] signature) {
        if (target.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (target[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }

    public static String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        if (dot >= 0 && dot < fileName.length() - 1) {
            return fileName.substring(dot + 1).trim();
        }
        return "";
    }

    /**
     * Sanitizes original filename, stripping directory path traversal.
     */
    public static String sanitizeOriginalFilename(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return "document";
        }
        // Extract plain filename without paths
        String plain = Paths.get(fileName).getFileName().toString();
        // Replace potential unsafe characters
        return plain.replaceAll("[^a-zA-Z0-9._\\-\\s]", "_").trim();
    }

    /**
     * Generates a unique, non-guessable storage filename using UUID.
     */
    public static String generateStoredFilename(String originalFilename) {
        String ext = getFileExtension(originalFilename).toLowerCase();
        if (!ext.isEmpty()) {
            ext = "." + ext;
        }
        return UUID.randomUUID().toString() + "_" + System.currentTimeMillis() + ext;
    }

    /**
     * Saves file input stream to disk.
     */
    public static Path saveFile(InputStream in, String storedFilename) throws IOException {
        Path targetPath = getStorageDirectory().resolve(storedFilename);
        Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
        return targetPath;
    }

    /**
     * Deletes stored file from disk safely.
     */
    public static boolean deleteFile(String storedFilename) {
        if (storedFilename == null || storedFilename.trim().isEmpty()) {
            return false;
        }
        try {
            Path targetPath = getStorageDirectory().resolve(storedFilename);
            return Files.deleteIfExists(targetPath);
        } catch (IOException e) {
            System.err.println("[FileStorageUtil] Error deleting file: " + e.getMessage());
            return false;
        }
    }

    /**
     * Resolves physical path for a stored filename.
     */
    public static Path getFilePath(String storedFilename) {
        return getStorageDirectory().resolve(storedFilename);
    }
}
