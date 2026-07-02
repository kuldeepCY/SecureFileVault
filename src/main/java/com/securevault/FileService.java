package com.securevault;

import javax.crypto.SecretKey;
import java.io.File;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles uploading and downloading files, with encryption baked in.
 *
 * FLOW for upload:
 *   original file -> encrypt -> save encrypted file on disk -> save metadata in MySQL
 *
 * FLOW for download:
 *   read encrypted file from disk -> decrypt -> save decrypted copy for the user
 */
public class FileService {

    private static final String VAULT_DIR = "vault_storage"; // where encrypted files live on disk

    /**
     * Uploads (encrypts + stores) a file for the given user.
     */
    public boolean uploadFile(int userId, String filePath) {
        File originalFile = new File(filePath);

        if (!originalFile.exists()) {
            System.out.println("File not found at: " + filePath);
            return false;
        }

        try {
            // Step 1: Make sure our storage folder exists
            File vaultDir = new File(VAULT_DIR);
            if (!vaultDir.exists()) {
                vaultDir.mkdir();
            }

            // Step 2: Compute a SHA-256 hash of the ORIGINAL file before encrypting.
            // This is what we'll use later to verify the file wasn't tampered with.
            String originalHash = computeSHA256(originalFile);

            // Step 3: Encrypt the file into the vault folder.
            // We prefix with userId + timestamp so two users (or two uploads)
            // never overwrite each other's encrypted file.
            String storedFileName = userId + "_" + System.currentTimeMillis() + ".enc";
            File encryptedFile = new File(vaultDir, storedFileName);

            SecretKey key = EncryptionUtil.getOrCreateKey();
            EncryptionUtil.encryptFile(originalFile, encryptedFile, key);

            // Step 4: Save metadata in MySQL (NOT the file content itself —
            // just where to find it and its hash for integrity checking)
            String sql = "INSERT INTO files (user_id, original_name, stored_path, file_hash) VALUES (?, ?, ?, ?)";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, userId);
                stmt.setString(2, originalFile.getName());
                stmt.setString(3, encryptedFile.getPath());
                stmt.setString(4, originalHash);
                stmt.executeUpdate();
            }

            ActivityLogger.log(userId, null, "UPLOAD", "Uploaded and encrypted: " + originalFile.getName());
            return true;

        } catch (Exception e) {
            System.out.println("Upload failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Downloads (decrypts) a file by its file_id, writing the decrypted
     * copy to downloadFolder. Also verifies the file wasn't tampered with.
     */
    public boolean downloadFile(int fileId, int requestingUserId, String downloadFolder) {
        String sql = "SELECT original_name, stored_path, file_hash, user_id FROM files WHERE file_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, fileId);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                System.out.println("No file found with that ID.");
                return false;
            }

            // Security check: make sure this file actually belongs to the
            // user who's trying to download it.
            int ownerId = rs.getInt("user_id");
            if (ownerId != requestingUserId) {
                System.out.println("Access denied: this file doesn't belong to you.");
                ActivityLogger.log(requestingUserId, null, "DOWNLOAD_DENIED", "Tried to access file_id " + fileId);
                return false;
            }

            String originalName = rs.getString("original_name");
            String storedPath = rs.getString("stored_path");
            String expectedHash = rs.getString("file_hash");

            File encryptedFile = new File(storedPath);
            File outputFolder = new File(downloadFolder);
            if (!outputFolder.exists()) {
                outputFolder.mkdir();
            }
            File decryptedFile = new File(outputFolder, "decrypted_" + originalName);

            SecretKey key = EncryptionUtil.getOrCreateKey();
            EncryptionUtil.decryptFile(encryptedFile, decryptedFile, key);

            // Integrity check: re-hash the decrypted file and compare against
            // what we stored at upload time. If they don't match, something
            // tampered with the encrypted file on disk.
            String actualHash = computeSHA256(decryptedFile);
            if (!actualHash.equals(expectedHash)) {
                System.out.println("WARNING: File integrity check FAILED — file may have been tampered with!");
                ActivityLogger.log(requestingUserId, null, "INTEGRITY_FAILED", "File: " + originalName);
                return false;
            }

            System.out.println("File integrity verified — file is unmodified.");
            ActivityLogger.log(requestingUserId, null, "DOWNLOAD", "Downloaded: " + originalName);
            return true;

        } catch (Exception e) {
            System.out.println("Download failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Lists all files belonging to a user, so they can pick one to download.
     */
    public List<String> listFiles(int userId) {
        List<String> results = new ArrayList<>();
        String sql = "SELECT file_id, original_name, uploaded_at FROM files WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                results.add("File ID: " + rs.getInt("file_id")
                        + " | Name: " + rs.getString("original_name")
                        + " | Uploaded: " + rs.getTimestamp("uploaded_at"));
            }
        } catch (SQLException e) {
            System.out.println("Could not list files: " + e.getMessage());
        }

        return results;
    }

    /**
     * Deletes a file: removes the encrypted file from disk AND its
     * metadata row from the database. Only allows deletion if the
     * requesting user actually owns the file.
     */
    public boolean deleteFile(int fileId, int requestingUserId) {
        String selectSql = "SELECT original_name, stored_path, user_id FROM files WHERE file_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {

            selectStmt.setInt(1, fileId);
            ResultSet rs = selectStmt.executeQuery();

            if (!rs.next()) {
                System.out.println("No file found with that ID.");
                return false;
            }

            int ownerId = rs.getInt("user_id");
            if (ownerId != requestingUserId) {
                System.out.println("Access denied: this file doesn't belong to you.");
                ActivityLogger.log(requestingUserId, null, "DELETE_DENIED", "Tried to delete file_id " + fileId);
                return false;
            }

            String originalName = rs.getString("original_name");
            String storedPath = rs.getString("stored_path");

            // Step 1: Delete the encrypted file from disk
            File encryptedFile = new File(storedPath);
            if (encryptedFile.exists() && !encryptedFile.delete()) {
                System.out.println("Warning: could not delete the encrypted file from disk, but will still remove the database record.");
            }

            // Step 2: Delete the metadata row from MySQL
            String deleteSql = "DELETE FROM files WHERE file_id = ?";
            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                deleteStmt.setInt(1, fileId);
                deleteStmt.executeUpdate();
            }

            ActivityLogger.log(requestingUserId, null, "DELETE", "Deleted: " + originalName);
            return true;

        } catch (Exception e) {
            System.out.println("Delete failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Computes a SHA-256 hash of a file's contents. Used for integrity
     * checking — if even one byte of the file changes, the hash changes
     * completely, so we can detect tampering.
     */
    private String computeSHA256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }

        byte[] hashBytes = digest.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : hashBytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
