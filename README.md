# Secure File Vault

A Java + MySQL console application for secure user authentication and encrypted file storage. Built as a personal project to apply cybersecurity concepts learned in coursework — password hashing, AES file encryption, and integrity verification — in a working system.

## Features

- **User authentication** — registration and login with BCrypt password hashing (passwords are never stored in plain text)
- **AES-256 file encryption** — uploaded files are encrypted before being stored on disk
- **SHA-256 integrity verification** — detects if a stored file has been tampered with between upload and download
- **File ownership checks** — users can only download or delete their own files
- **Activity logging** — every register, login, upload, download, and delete action is logged with a timestamp (audit trail)
- **Input validation** — username/password rules and file size/existence checks before processing

## Tech Stack

- **Language:** Java (JDK 17+)
- **Database:** MySQL 8.0
- **Libraries:** jBCrypt (password hashing), MySQL Connector/J (JDBC driver), `javax.crypto` (built-in AES)
- **Interface:** Console-based menu

## How It Works

### Authentication
Passwords are hashed using BCrypt before being stored — never saved as plain text. BCrypt automatically generates a random salt per password, so even identical passwords produce different stored hashes. Login works by re-hashing the typed password and comparing it to the stored hash; the original password is never recoverable, by design.

### File Encryption
Each uploaded file is encrypted with AES-256 using a locally generated secret key (`secret.key`, created on first run and reused afterward). The encrypted file is saved to a `vault_storage` folder on disk; only metadata (original filename, encrypted file path, and a SHA-256 hash) is stored in MySQL — the database never holds raw file content.

On download, the file is decrypted and its hash is recomputed and compared against the hash stored at upload time. If they don't match, the system flags the file as potentially tampered with rather than silently returning a corrupted file.

### Database Schema
Three tables: `users` (credentials), `files` (metadata for each uploaded file, linked to its owner), and `activity_log` (audit trail of every significant action).

## Setup

### Prerequisites
- Java JDK 17 or later
- MySQL Server 8.0
- The two JAR files in `/libs` (already included): `mysql-connector-j-8.3.0.jar`, `jbcrypt-0.4.jar`

### 1. Create the database
Run the schema file in MySQL Workbench or via command line:
```
mysql -u root -p < sql/schema.sql
```
This creates the `secure_file_vault` database with all required tables.

### 2. Configure your database password
Open `src/main/java/com/securevault/DatabaseConnection.java` and set your MySQL password:
```java
private static final String DB_PASSWORD = "your_mysql_password_here";
```

### 3. Compile and run
From the project root:
```
javac -cp "libs/mysql-connector-j-8.3.0.jar;libs/jbcrypt-0.4.jar" -d out src/main/java/com/securevault/*.java
java -cp "out;libs/mysql-connector-j-8.3.0.jar;libs/jbcrypt-0.4.jar" com.securevault.Main
```

Or use the included `run.bat` (Windows) which does both steps automatically.

## Project Structure

```
SecureFileVault/
├── sql/
│   └── schema.sql              # Database schema (3 tables)
├── src/main/java/com/securevault/
│   ├── DatabaseConnection.java # MySQL connection handling
│   ├── User.java                # User data model
│   ├── AuthService.java         # Register/login logic (BCrypt hashing)
│   ├── ActivityLogger.java      # Audit trail logging
│   ├── EncryptionUtil.java      # AES-256 encrypt/decrypt + key management
│   ├── FileService.java         # Upload/download/delete logic (encryption + integrity checks)
│   ├── ValidationUtil.java      # Input validation rules
│   └── Main.java                 # Console menu / entry point
├── libs/                        # Required JAR dependencies
├── pom.xml                      # Maven config (optional — project also runs without Maven)
└── run.bat                      # One-click compile + run (Windows)
```

## Example Usage

```
===== Secure File Vault =====
1. Register
2. Login
3. Exit

----- File Vault Menu -----
1. Upload a file
2. List my files
3. Download a file
4. Delete a file
5. Log out
```

## Security Notes

This is a learning project built to demonstrate applied security concepts, not a production-hardened system. A few things worth knowing if you read the code closely:

- A single shared AES key is used for all files in this version (key rotation / per-user keys would be a natural next step)
- The database password is currently set directly in `DatabaseConnection.java` for simplicity — a production system would use environment variables or a secrets manager instead
- No password complexity requirements beyond minimum length are enforced yet

## Roadmap

- [x] User registration/login with hashed passwords
- [x] AES-256 file encryption and decryption
- [x] SHA-256 integrity verification
- [x] Input validation and delete functionality
- [ ] Swing-based GUI (currently console-only)
- [ ] Per-user encryption keys

## Author

Kuldeep Patel — B.Tech Cybersecurity, IES College of Technology, Bhopal
