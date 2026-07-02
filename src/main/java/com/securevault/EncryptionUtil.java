package com.securevault;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.CipherOutputStream;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Handles AES-256 encryption and decryption of files.
 *
 * KEY CONCEPT: AES is "symmetric" encryption — the SAME key is used to
 * both encrypt and decrypt. This is different from BCrypt (used for
 * passwords), which is one-way hashing and can never be reversed.
 *
 * For this project, we generate ONE secret key when the app first runs,
 * save it to a local file (secret.key), and reuse it for every file
 * upload/download. In a more advanced version, each user or each file
 * could have its own key — but a single shared key keeps Week 2 simple
 * while still demonstrating real encryption.
 */
public class EncryptionUtil {

    private static final String ALGORITHM = "AES";
    private static final String KEY_FILE = "secret.key";

    /**
     * Loads the AES key from secret.key if it exists, otherwise generates
     * a brand new one and saves it. This way the key stays the same across
     * every run of the program (important — if the key changed every time,
     * you could never decrypt a file you uploaded earlier!).
     */
    public static SecretKey getOrCreateKey() throws Exception {
        File keyFile = new File(KEY_FILE);

        if (keyFile.exists()) {
            // Read existing key from file
            String encodedKey = new String(java.nio.file.Files.readAllBytes(keyFile.toPath()));
            byte[] decodedKey = Base64.getDecoder().decode(encodedKey);
            return new SecretKeySpec(decodedKey, ALGORITHM);
        } else {
            // Generate a new 256-bit AES key
            KeyGenerator keyGen = KeyGenerator.getInstance(ALGORITHM);
            keyGen.init(256);
            SecretKey key = keyGen.generateKey();

            // Save it (Base64-encoded so it's safe to store as text)
            String encodedKey = Base64.getEncoder().encodeToString(key.getEncoded());
            try (FileWriter writer = new FileWriter(keyFile)) {
                writer.write(encodedKey);
            }

            return key;
        }
    }

    /**
     * Encrypts a file and writes the encrypted bytes to outputFile.
     */
    public static void encryptFile(File inputFile, File outputFile, SecretKey key) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key);

        try (InputStream in = new FileInputStream(inputFile);
             OutputStream rawOut = new FileOutputStream(outputFile);
             CipherOutputStream out = new CipherOutputStream(rawOut, cipher)) {

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }

    /**
     * Decrypts an encrypted file and writes the original bytes to outputFile.
     */
    public static void decryptFile(File inputFile, File outputFile, SecretKey key) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key);

        try (InputStream rawIn = new FileInputStream(inputFile);
             CipherInputStream in = new CipherInputStream(rawIn, cipher);
             OutputStream out = new FileOutputStream(outputFile)) {

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }
}
