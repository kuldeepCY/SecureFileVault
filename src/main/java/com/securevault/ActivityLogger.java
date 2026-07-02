package com.securevault;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Writes entries into the activity_log table. This becomes your
 * "audit trail" — every register, login attempt, upload, download
 * gets recorded with a timestamp. Useful to show in your demo:
 * "here's a record of every action taken on the system."
 */
public class ActivityLogger {

    /**
     * @param userId   the user's ID if known, or null (e.g. failed login with bad username)
     * @param username the username that was attempted/used (kept even if login failed)
     * @param action   short code like "LOGIN_SUCCESS", "LOGIN_FAILED", "REGISTER"
     * @param details  free-text details about what happened
     */
    public static void log(Integer userId, String username, String action, String details) {
        String sql = "INSERT INTO activity_log (user_id, username_attempted, action, details) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (userId == null) {
                stmt.setNull(1, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(1, userId);
            }
            stmt.setString(2, username);
            stmt.setString(3, action);
            stmt.setString(4, details);

            stmt.executeUpdate();

        } catch (SQLException e) {
            // If logging itself fails, we just print it — we don't want
            // a logging failure to crash the main login/register flow.
            System.out.println("Could not write activity log: " + e.getMessage());
        }
    }
}
