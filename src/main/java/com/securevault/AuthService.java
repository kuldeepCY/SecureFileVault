package com.securevault;

import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Handles user registration and login.
 *
 * KEY SECURITY IDEA:
 * We never store the actual password anywhere. When a user registers,
 * we run their password through BCrypt.hashpw() which produces a
 * one-way hash (you cannot reverse a hash back into the original
 * password). When they log in later, we hash the password they typed
 * and let BCrypt compare it against the stored hash — we never need
 * to "decrypt" anything because BCrypt isn't encryption, it's hashing.
 */
public class AuthService {

    /**
     * Registers a new user. Returns true if successful, false if the
     * username is already taken.
     */
    public boolean register(String username, String plainPassword) {
        // Step 1: Hash the password BEFORE it ever touches the database.
        // BCrypt.gensalt() generates a random "salt" each time, so even
        // two users with the same password get different hashes.
        String hashedPassword = BCrypt.hashpw(plainPassword, BCrypt.gensalt());

        String sql = "INSERT INTO users (username, password_hash) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.setString(2, hashedPassword);
            stmt.executeUpdate();

            ActivityLogger.log(null, username, "REGISTER", "New account created");
            return true;

        } catch (SQLException e) {
            // This usually fires if the username already exists (UNIQUE constraint)
            if (e.getMessage() != null && e.getMessage().contains("Duplicate entry")) {
                System.out.println("That username is already taken. Please choose a different one.");
            } else {
                System.out.println("Registration failed due to a database error. Please try again.");
            }
            ActivityLogger.log(null, username, "REGISTER_FAILED", e.getMessage());
            return false;
        }
    }

    /**
     * Attempts to log in a user. Returns the User object if successful,
     * or null if the username doesn't exist or the password is wrong.
     */
    public User login(String username, String plainPassword) {
        String sql = "SELECT user_id, username, password_hash FROM users WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                // No such username in the database
                ActivityLogger.log(null, username, "LOGIN_FAILED", "Username not found");
                return null;
            }

            String storedHash = rs.getString("password_hash");

            // Step 2: Check if the typed password matches the stored hash.
            // BCrypt.checkpw() re-hashes the typed password internally and
            // compares it — we never decrypt anything.
            boolean matches = BCrypt.checkpw(plainPassword, storedHash);

            if (matches) {
                User user = new User(rs.getInt("user_id"), rs.getString("username"), storedHash);
                ActivityLogger.log(user.getUserId(), username, "LOGIN_SUCCESS", "Login successful");
                return user;
            } else {
                ActivityLogger.log(null, username, "LOGIN_FAILED", "Incorrect password");
                return null;
            }

        } catch (SQLException e) {
            System.out.println("Login error: " + e.getMessage());
            return null;
        }
    }
}
