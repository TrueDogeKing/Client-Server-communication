package app.repository;

public interface UserRepository {
    boolean userExists(String username);
    boolean registerUser(String username, String hashedPassword);
    boolean validateLogin(String username, String hashedPassword);
    boolean updateUsername(String oldUsername, String newUsername);
}
