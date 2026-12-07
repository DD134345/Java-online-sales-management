package freshlink.controller;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Hashes and checks passwords. The sample data in Database/seed.sql was made with
 * exactly these settings, so the demo logins (admin / Admin@123 ...) work with this class.
 * Do not change the settings, or nobody can log in any more.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Used by: AuthController (login, register, change password). The UI never calls it directly.
 *
 * How passwords are stored (security):
 * - We NEVER store the password itself. If the database were stolen, plain passwords
 *   could be read and reused on other websites. We store only two values per user:
 *   users.password_hash and users.password_salt.
 * - Salt: a random value, different for every user (16 random bytes from SecureRandom).
 *   It is mixed into the hash, so two users with the same password still get different
 *   hashes, and pre-computed tables of common password hashes ("rainbow tables") do not work.
 * - Hash: PBKDF2 with HMAC-SHA256 (algorithm "PBKDF2WithHmacSHA256"). PBKDF2 repeats
 *   HMAC-SHA256 65536 times on purpose. This makes one hash slow (a few milliseconds), which
 *   does not matter for one login but makes guessing millions of passwords very slow.
 *   The result is a 256-bit key, written as 64 hex characters.
 * - A hash is one-way: we cannot get the password back from it. To check a login we hash the
 *   typed password again with the stored salt and compare the two hashes.
 *
 * Java concepts shown: static utility methods, constants (static final), the Java
 * cryptography API (SecretKeyFactory, PBEKeySpec, SecureRandom), wrapping a checked exception
 * into a RuntimeException.
 */
public class PasswordUtil {

    /** How many times PBKDF2 repeats HMAC-SHA256. More = slower to guess. Must match seed.sql. */
    private static final int ITERATIONS = 65536;
    /** Length of the produced key in bits: 256 bits = 32 bytes = 64 hex characters. */
    private static final int KEY_LENGTH = 256;

    /**
     * Makes a new random salt (32 hex characters). Use one new salt per user.
     *
     * @return 16 random bytes written as 32 hex characters
     */
    public static String newSalt() {
        byte[] salt = new byte[16];
        // SecureRandom is a random generator made for security (not predictable like java.util.Random)
        new SecureRandom().nextBytes(salt);
        // bytes -> text such as "a1f3c9e2..." so it can be stored in a VARCHAR column
        return HexFormat.of().formatHex(salt);
    }

    /**
     * Returns the hash (64 hex characters) to store in users.password_hash.
     *
     * @param password the password typed by the user
     * @param salt     the salt of this user (32 hex characters)
     * @return the PBKDF2-HMAC-SHA256 hash as 64 hex characters
     */
    public static String hash(String password, String salt) {
        try {
            // the input of PBKDF2: password, salt (hex text turned back into bytes), repetitions, key length
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), HexFormat.of().parseHex(salt),
                    ITERATIONS, KEY_LENGTH);
            // run PBKDF2 with HMAC-SHA256 and take the resulting key bytes
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            // bytes -> 64 hex characters
            return HexFormat.of().formatHex(key);
        } catch (Exception e) {
            // only happens if the Java installation has no PBKDF2 (it always has): a programming
            // error, not a user error, so an unchecked RuntimeException is used
            throw new RuntimeException("Cannot hash password", e);
        }
    }

    /**
     * True if the typed password matches the stored hash and salt.
     *
     * @param password   the password typed in the login window
     * @param storedHash users.password_hash from the database
     * @param salt       users.password_salt from the database
     * @return true if hashing the typed password with the same salt gives the same hash
     */
    public static boolean check(String password, String storedHash, String salt) {
        // hash the typed password the same way and compare the texts
        return hash(password, salt).equals(storedHash);
    }
}
