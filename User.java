package com.securevault;

/**
 * Simple model class representing a row from the `users` table.
 * This is just a container to pass user data around in the code —
 * it doesn't talk to the database itself.
 */
public class User {
    private int userId;
    private String username;
    private String passwordHash;

    public User(int userId, String username, String passwordHash) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public int getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
