package com.securevault;

import java.util.Scanner;

/**
 * Entry point of the application. For Week 1, this is a simple
 * console menu so you can test registration and login.
 * In later weeks, we'll add file upload/download options here.
 */
public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        AuthService authService = new AuthService();

        while (true) {
            System.out.println("\n===== Secure File Vault =====");
            System.out.println("1. Register");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1": {
                    System.out.print("Choose a username: ");
                    String username = scanner.nextLine().trim();

                    String usernameError = ValidationUtil.validateUsername(username);
                    if (usernameError != null) {
                        System.out.println(usernameError);
                        break;
                    }

                    System.out.print("Choose a password: ");
                    String password = scanner.nextLine().trim();

                    String passwordError = ValidationUtil.validatePassword(password);
                    if (passwordError != null) {
                        System.out.println(passwordError);
                        break;
                    }

                    boolean success = authService.register(username, password);
                    if (success) {
                        System.out.println("Registered successfully! You can now log in.");
                    } else {
                        System.out.println("Registration failed — that username might already exist.");
                    }
                    break;
                }
                case "2": {
                    System.out.print("Username: ");
                    String username = scanner.nextLine().trim();
                    System.out.print("Password: ");
                    String password = scanner.nextLine().trim();

                    User user = authService.login(username, password);
                    if (user != null) {
                        System.out.println("Login successful! Welcome, " + user.getUsername() + ".");
                        showFileMenu(scanner, user);
                    } else {
                        System.out.println("Login failed — wrong username or password.");
                    }
                    break;
                }
                case "3": {
                    System.out.println("Goodbye!");
                    scanner.close();
                    return;
                }
                default: {
                    System.out.println("Invalid option, try again.");
                }
            }
        }
    }

    /**
     * Shown right after a successful login. Lets the user upload files,
     * download files, list their files, or log out back to the main menu.
     */
    private static void showFileMenu(Scanner scanner, User user) {
        FileService fileService = new FileService();

        while (true) {
            System.out.println("\n----- File Vault Menu (" + user.getUsername() + ") -----");
            System.out.println("1. Upload a file");
            System.out.println("2. List my files");
            System.out.println("3. Download a file");
            System.out.println("4. Delete a file");
            System.out.println("5. Log out");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1": {
                    System.out.print("Enter the full path of the file to upload (e.g. C:\\Users\\you\\Desktop\\test.txt): ");
                    String path = scanner.nextLine().trim();

                    String fileError = ValidationUtil.validateFileForUpload(path);
                    if (fileError != null) {
                        System.out.println(fileError);
                        break;
                    }

                    boolean success = fileService.uploadFile(user.getUserId(), path);
                    if (success) {
                        System.out.println("File uploaded and encrypted successfully!");
                    } else {
                        System.out.println("Upload failed. Check the file path and try again.");
                    }
                    break;
                }
                case "2": {
                    var files = fileService.listFiles(user.getUserId());
                    if (files.isEmpty()) {
                        System.out.println("You haven't uploaded any files yet.");
                    } else {
                        System.out.println("Your files:");
                        for (String f : files) {
                            System.out.println("  " + f);
                        }
                    }
                    break;
                }
                case "3": {
                    System.out.print("Enter the File ID to download (see option 2 for IDs): ");
                    String idInput = scanner.nextLine().trim();

                    try {
                        int fileId = Integer.parseInt(idInput);
                        System.out.print("Enter a folder to save the downloaded file (e.g. C:\\Users\\you\\Desktop\\downloads): ");
                        String downloadFolder = scanner.nextLine().trim();

                        boolean success = fileService.downloadFile(fileId, user.getUserId(), downloadFolder);
                        if (success) {
                            System.out.println("File downloaded and decrypted successfully!");
                        } else {
                            System.out.println("Download failed.");
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Please enter a valid numeric File ID.");
                    }
                    break;
                }
                case "4": {
                    System.out.print("Enter the File ID to delete (see option 2 for IDs): ");
                    String idInput = scanner.nextLine().trim();

                    try {
                        int fileId = Integer.parseInt(idInput);

                        System.out.print("Are you sure you want to delete this file? This cannot be undone. (yes/no): ");
                        String confirm = scanner.nextLine().trim().toLowerCase();

                        if (!confirm.equals("yes")) {
                            System.out.println("Delete cancelled.");
                            break;
                        }

                        boolean success = fileService.deleteFile(fileId, user.getUserId());
                        if (success) {
                            System.out.println("File deleted successfully.");
                        } else {
                            System.out.println("Delete failed — check the File ID and that it belongs to you.");
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Please enter a valid numeric File ID.");
                    }
                    break;
                }
                case "5": {
                    System.out.println("Logged out.");
                    return; // goes back to the main Register/Login menu
                }
                default: {
                    System.out.println("Invalid option, try again.");
                }
            }
        }
    }
}
