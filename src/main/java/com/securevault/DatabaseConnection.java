package com.securevault;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Handles connecting to the MySQL database.
 * Every other class that needs to talk to the database will
 * call DatabaseConnection.getConnection() to get a connection object.
 *
 * IMPORTANT: Update DB_URL, DB_USER, DB_PASSWORD below to match
 * your own MySQL setup before running this project.
 */
public class DatabaseConnection {

    // Change these 3 values to match your MySQL installation
    private static final String DB_URL = "jdbc:mysql://localhost:3306/secure_file_vault";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "1234567890";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }
}
