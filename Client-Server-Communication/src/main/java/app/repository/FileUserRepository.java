package app.repository;

import app.repository.iterface.UserRepository;
import app.util.FileLogger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

public class FileUserRepository implements UserRepository {
    private final String filePath;
    private final FileLogger logger;

    public FileUserRepository(String filePath, FileLogger logger) {
        this.filePath = filePath;
        this.logger = logger;
    }

    @Override
    public synchronized boolean userExists(String username) {
        try (BufferedReader reader = new BufferedReader(new java.io.FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(":");
                if (parts[0].equals(username)) return true;
            }
        } catch (IOException e) {
            logger.log("Error checking if user exists.");
        }
        return false;
    }

    @Override
    public synchronized boolean registerUser(String username, String password) {
        if (userExists(username)) return false;

        try (PrintWriter writer = new PrintWriter(new java.io.FileWriter(filePath, true))) {
            writer.println(username + ":" + password);
            return true;
        } catch (IOException e) {
            logger.log("Error registering user.");
            return false;
        }
    }

    @Override
    public synchronized boolean validateLogin(String username, String hashedPassword) {
        try (BufferedReader reader = new BufferedReader(new java.io.FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(":");
                if (parts[0].equals(username) && parts[1].equals(hashedPassword)) {
                    return true;
                }
            }
        } catch (IOException e) {
            logger.log("Error validating login.");
        }
        return false;
    }

    @Override
    public synchronized boolean updateUsername(String oldUsername, String newUsername) {
        try {
            java.io.File file = new java.io.File(filePath);
            java.util.List<String> lines = new java.util.ArrayList<>();
            String password = null;

            // Read users
            try (BufferedReader reader = new BufferedReader(new java.io.FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split(":");
                    if (parts[0].equals(oldUsername)) {
                        password = parts[1]; // Save password
                        continue; // Skip old line
                    }
                    lines.add(line);
                }
            }

            // If not found, return false
            if (password == null) return false;

            // Add new nickname with same password
            lines.add(newUsername + ":" + password);

            // Write back all lines
            try (PrintWriter writer = new PrintWriter(new java.io.FileWriter(file))) {
                for (String l : lines) writer.println(l);
            }

            return true;

        } catch (IOException e) {
            logger.log("Error updating nickname in file: " + e.getMessage());
            return false;
        }
    }
}
