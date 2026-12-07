package freshlink.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that PasswordUtil matches the demo accounts in Database/seed.sql (no database needed).
 *
 * JUnit 5 unit test of the Controller tier (2 tests). It proves that the hashing settings
 * (PBKDF2 with HMAC-SHA256, 65536 iterations, 256-bit key) are the same as the ones used to make
 * the sample data, otherwise nobody could log in with the demo accounts.
 */
class PasswordUtilTest {

    /** The stored hash + salt of the admin account accept "Admin@123" and refuse a different case. */
    @Test
    void demoAdminPasswordMatchesSeedData() {
        // arrange: the values of the user admin copied from seed.sql
        String hash = "e6a2db3bc2db60eea0ccb1c6917e84cc28ec9c899c6b81997f0f45ffd8c083c1";
        String salt = "a1f3c9e27b4d8e60f2a5b7c913d4e6f8";
        // act + assert: the right password matches
        assertTrue(PasswordUtil.check("Admin@123", hash, salt));
        // passwords are case-sensitive: a small "a" gives another hash
        assertFalse(PasswordUtil.check("admin@123", hash, salt));
    }

    /** A new salt and hash have the lengths of the database columns, and the password can be checked again. */
    @Test
    void newPasswordCanBeChecked() {
        // 16 random bytes -> 32 hex characters (column password_salt VARCHAR(32))
        String salt = PasswordUtil.newSalt();
        assertEquals(32, salt.length());
        // 256-bit key -> 64 hex characters (column password_hash VARCHAR(64))
        String hash = PasswordUtil.hash("MyPass@1", salt);
        assertEquals(64, hash.length());
        // the same password + the same salt gives the same hash again
        assertTrue(PasswordUtil.check("MyPass@1", hash, salt));
    }
}
