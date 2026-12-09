package edu.uta.mavreserve.service;

import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.model.User;
import edu.uta.mavreserve.model.User.Role;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * FR1-FR5: sign-in and roles. Passwords are stored only as salted PBKDF2 hashes.
 * Every service method that changes data checks the acting user's role, so a
 * screen can never do something the role is not allowed to do.
 */
public class AuthService {

    private static final int ITERATIONS = 65_536;
    private static final SecureRandom RANDOM = new SecureRandom();

    static final String USER_SELECT =
        "SELECT u.*, o.name AS org_name FROM users u LEFT JOIN organizations o ON o.org_id = u.org_id";

    private User current;

    /** Returns the user if the email and password match an active account. */
    public Optional<User> login(String email, String password) {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        List<String[]> rows = Database.query(
            "SELECT user_id, password_hash FROM users WHERE email = ? AND status = 'active'",
            rs -> new String[] {String.valueOf(rs.getInt(1)), rs.getString(2)}, normalized);
        if (rows.isEmpty() || !verifyPassword(password == null ? "" : password, rows.get(0)[1])) {
            return Optional.empty();
        }
        current = findUser(Integer.parseInt(rows.get(0)[0]));
        return Optional.of(current);
    }

    public void logout() {
        current = null;
    }

    public User current() {
        return current;
    }

    public static User findUser(int userId) {
        return Database.query(USER_SELECT + " WHERE u.user_id = ?", AuthService::mapUser, userId)
            .stream().findFirst().orElseThrow(() -> new ServiceException("No such user."));
    }

    public static List<User> usersWithRole(Role role) {
        return Database.query(USER_SELECT + " WHERE u.role = ?", AuthService::mapUser, role.dbValue());
    }

    /** Throws unless the user has one of the roles. */
    public static void requireRole(User user, Role... allowed) {
        if (user == null) {
            throw new ServiceException("Sign in first.");
        }
        for (Role r : allowed) {
            if (user.getRole() == r) {
                return;
            }
        }
        throw new ServiceException("Your role (" + user.getRole().label() + ") cannot do this.");
    }

    static User mapUser(java.sql.ResultSet rs) throws java.sql.SQLException {
        int org = rs.getInt("org_id");
        return new User(rs.getInt("user_id"), rs.wasNull() ? null : org, rs.getString("org_name"),
            rs.getString("email"), rs.getString("full_name"), rs.getString("phone"),
            Role.fromDb(rs.getString("role")), rs.getString("status"));
    }

    // ------------------------------------------------------------------ password hashing

    public static String hashPassword(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(password, salt, ITERATIONS);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERATIONS + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(hash);
    }

    public static boolean verifyPassword(String password, String stored) {
        String[] parts = stored.split("\\$");
        if (parts.length != 4 || !"pbkdf2".equals(parts[0])) {
            return false;
        }
        Base64.Decoder b64 = Base64.getDecoder();
        byte[] expected = b64.decode(parts[3]);
        byte[] actual = pbkdf2(password, b64.decode(parts[2]), Integer.parseInt(parts[1]));
        return MessageDigest.isEqual(expected, actual);
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available in this Java runtime", e);
        } finally {
            spec.clearPassword();
        }
    }
}
