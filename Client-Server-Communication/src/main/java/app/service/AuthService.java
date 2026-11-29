package app.service;

import app.repository.iterface.UserRepository;
import app.util.FileLogger;
import app.util.PasswordHasher;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

public class AuthService {
    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final FileLogger logger;

    public AuthService(UserRepository userRepository, PasswordHasher passwordHasher, FileLogger logger) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.logger = logger;
    }

    public String authenticate(BufferedReader in, PrintWriter out) throws IOException {
        while (true) {
            out.println("Welcome! Type 1 to [Login] or 2 to [Register]: ");
            String choice = in.readLine();
            if (choice == null) return null;

            if ("1".equals(choice) || "2".equals(choice)) {
                out.println("Enter username:");
                String username = in.readLine();
                out.println("Enter password:");
                String plainPassword = in.readLine();

                if (username == null || plainPassword == null) return null;

                String hashedPassword = passwordHasher.hash(plainPassword);
                boolean isAuthenticated = "1".equals(choice)
                        ? userRepository.validateLogin(username, hashedPassword)
                        : userRepository.registerUser(username, hashedPassword);

                if (isAuthenticated) {
                    out.println("Authentication successful! Welcome, " + username);
                    logger.log(username + " authenticated.");
                    return username;
                } else {
                    out.println("1".equals(choice) ? "Login failed. Try again." : "Username already exists. Try again.");
                }
            } else {
                out.println("Invalid choice. Type 1 to [Login] or 2 to [Register].");
            }
        }
    }
}
