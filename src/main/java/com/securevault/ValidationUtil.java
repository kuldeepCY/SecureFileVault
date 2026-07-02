package com.securevault;

import java.io.File;

/**
 * Centralizes input validation rules used across the app.
 * Keeping validation logic in one place (instead of scattered checks
 * inside AuthService/FileService) makes it easier to update rules
 * later — e.g. if we want to change the minimum password length,
 * we only change it here.
 */
public class ValidationUtil {

    private static final int MIN_USERNAME_LENGTH = 3;
    private static final int MAX_USERNAME_LENGTH = 30;
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final long MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024; // 50 MB

    /**
     * Returns null if the username is valid, or an error message explaining
     * why it isn't. This pattern (return null = OK, return message = error)
     * keeps calling code simple: "if (errorMsg != null) { show it; return; }"
     */
    public static String validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return "Username cannot be empty.";
        }
        if (username.length() < MIN_USERNAME_LENGTH) {
            return "Username must be at least " + MIN_USERNAME_LENGTH + " characters long.";
        }
        if (username.length() > MAX_USERNAME_LENGTH) {
            return "Username cannot be longer than " + MAX_USERNAME_LENGTH + " characters.";
        }
        if (!username.matches("^[a-zA-Z0-9_]+$")) {
            return "Username can only contain letters, numbers, and underscores (no spaces or symbols).";
        }
        return null; // valid
    }

    public static String validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            return "Password cannot be empty.";
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return "Password must be at least " + MIN_PASSWORD_LENGTH + " characters long.";
        }
        return null; // valid
    }

    /**
     * Validates a file before we attempt to upload/encrypt it.
     * Checks existence, that it's a file (not a folder), and size limit.
     */
    public static String validateFileForUpload(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            return "File path cannot be empty.";
        }

        File file = new File(filePath);

        if (!file.exists()) {
            return "No file found at that path. Double-check the path and try again.";
        }
        if (file.isDirectory()) {
            return "That path points to a folder, not a file. Please provide a path to a specific file.";
        }
        if (file.length() == 0) {
            return "That file is empty (0 bytes) — nothing to upload.";
        }
        if (file.length() > MAX_FILE_SIZE_BYTES) {
            double sizeMB = file.length() / (1024.0 * 1024.0);
            return String.format("File is too large (%.1f MB). Maximum allowed size is 50 MB.", sizeMB);
        }

        return null; // valid
    }
}
