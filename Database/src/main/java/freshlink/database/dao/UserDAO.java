package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.Address;
import freshlink.database.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * SQL for the tables users and addresses.
 *
 * Database tier (tier 3), DAO (Data Access Object). Called by AuthController (login, sign-up,
 * password), AccountController (profile, address book) and AdminController (user list, lock /
 * unlock, list of shippers).
 *
 * OOP concepts shown:
 * - implements the generic interfaces DAO&lt;User&gt; and Searchable&lt;User&gt;;
 * - polymorphism: toUser() calls the factory method User.create(...), which returns a Customer,
 *   an Admin or a Shipper depending on the column role; insert() asks the object for its role
 *   with user.getRole(), and each subclass answers differently (dynamic method dispatch).
 * Passwords are never stored in plain text: only the hash and the salt made by PasswordUtil.
 */
public class UserDAO implements DAO<User>, Searchable<User> {

    // ===================== users =====================

    /**
     * From the interface DAO: one user by id.
     *
     * @param id user_id
     * @return the user (Customer, Admin or Shipper), or null
     * @throws SQLException if the database cannot be read
     */
    @Override
    public User findById(int id) throws SQLException {
        ArrayList<User> list = query("SELECT * FROM users WHERE user_id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * From the interface DAO: all users, grouped by role.
     *
     * @return every user
     * @throws SQLException if the database cannot be read
     */
    @Override
    public ArrayList<User> findAll() throws SQLException {
        return query("SELECT * FROM users ORDER BY role, user_id", null);
    }

    /**
     * From the interface Searchable: users whose username, name or phone contains the keyword
     * (admin user screen).
     *
     * @param keyword search text
     * @return matching users
     * @throws SQLException if the database cannot be read
     */
    @Override
    public ArrayList<User> search(String keyword) throws SQLException {
        // ILIKE for the texts (ignores upper / lower case), LIKE for the phone (only digits)
        String sql = "SELECT * FROM users WHERE username ILIKE ? OR full_name ILIKE ? OR phone LIKE ? "
                + "ORDER BY role, user_id";
        String like = "%" + keyword.trim() + "%";
        ArrayList<User> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // the same pattern for the three columns
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toUser(rs));
            }
        }
        return list;
    }

    /**
     * Finds the account for a login name (used by login and by sign-up to see if the name is taken).
     *
     * @param username the login name; upper / lower case does not matter
     * @return the user, or null if the name does not exist
     * @throws SQLException if the database cannot be read
     */
    public User findByUsername(String username) throws SQLException {
        // LOWER on both sides: "Admin" and "admin" are the same account
        ArrayList<User> list = query("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", username.trim());
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * All users with one role, e.g. "SHIPPER" (the admin chooses a shipper for an order).
     *
     * @param role "CUSTOMER", "ADMIN" or "SHIPPER"
     * @return the active users with that role, sorted by name
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<User> findByRole(String role) throws SQLException {
        // locked accounts (active = false) are left out
        return query("SELECT * FROM users WHERE role = ? AND active ORDER BY full_name", role);
    }

    /**
     * Checks if a phone number is already registered (the column phone is UNIQUE).
     *
     * @param phone 10-digit phone number
     * @return true if some account already uses it
     * @throws SQLException if the database cannot be read
     */
    public boolean phoneExists(String phone) throws SQLException {
        // the list is not empty -> a user with this phone exists
        return !query("SELECT * FROM users WHERE phone = ?", phone).isEmpty();
    }

    /**
     * Saves a new user and returns its new id. The role comes from the subclass of the object.
     *
     * @param user the new user (password already hashed)
     * @return the new user_id (also written into the object)
     * @throws SQLException if it cannot be saved, e.g. the username or phone already exists
     */
    public int insert(User user) throws SQLException {
        // the columns active and created_at are not listed: the database uses their DEFAULT values
        String sql = "INSERT INTO users (username, password_hash, password_salt, full_name, email, phone, role) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING user_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getPasswordSalt());
            ps.setString(4, user.getFullName());
            ps.setString(5, user.getEmail());
            ps.setString(6, user.getPhone());
            ps.setString(7, user.getRole());   // polymorphism: "CUSTOMER", "ADMIN" or "SHIPPER"
            ResultSet rs = ps.executeQuery();
            rs.next();
            // store the generated id in the object, so the caller can use it at once
            int id = rs.getInt(1);
            user.setUserId(id);
            return id;
        }
    }

    /**
     * Saves a new name, e-mail and phone for an account (account screen).
     *
     * @param userId   the account
     * @param fullName new full name
     * @param email    new e-mail (may be null)
     * @param phone    new phone
     * @return true if one row was changed
     * @throws SQLException if it cannot be saved (e.g. the phone belongs to another account)
     */
    public boolean updateProfile(int userId, String fullName, String email, String phone) throws SQLException {
        String sql = "UPDATE users SET full_name = ?, email = ?, phone = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.setInt(4, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Stores a new password hash and a new salt (the plain password never reaches the database).
     *
     * @param userId       the account
     * @param passwordHash new hash from PasswordUtil
     * @param passwordSalt new random salt
     * @return true if one row was changed
     * @throws SQLException if it cannot be saved
     */
    public boolean changePassword(int userId, String passwordHash, String passwordSalt) throws SQLException {
        String sql = "UPDATE users SET password_hash = ?, password_salt = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setString(2, passwordSalt);
            ps.setInt(3, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Locks (false) or unlocks (true) an account. A locked user cannot log in.
     *
     * @param userId the account
     * @param active new state
     * @return true if one row was changed
     * @throws SQLException if it cannot be saved
     */
    public boolean setActive(int userId, boolean active) throws SQLException {
        String sql = "UPDATE users SET active = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    // ===================== addresses =====================

    /**
     * The saved addresses of a customer, the default one first.
     *
     * @param userId the customer
     * @return the address book
     * @throws SQLException if the database cannot be read
     */
    public ArrayList<Address> getAddresses(int userId) throws SQLException {
        // is_default DESC: TRUE comes before FALSE, so the default address is at the top
        String sql = "SELECT * FROM addresses WHERE user_id = ? ORDER BY is_default DESC, address_id";
        ArrayList<Address> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            // each row -> one Address object
            while (rs.next()) {
                list.add(new Address(rs.getInt("address_id"), rs.getInt("user_id"), rs.getString("receiver_name"),
                        rs.getString("phone"), rs.getString("street"), rs.getString("ward"),
                        rs.getString("district"), rs.getString("city"), rs.getBoolean("is_default")));
            }
        }
        return list;
    }

    /**
     * Saves a new address. If it should be the default, the other addresses stop being the default.
     *
     * @param a the new address
     * @return the new address_id
     * @throws SQLException if it cannot be saved
     */
    public int addAddress(Address a) throws SQLException {
        String sql = "INSERT INTO addresses (user_id, receiver_name, phone, street, ward, district, city, is_default) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING address_id";
        int id;
        // step 1: insert the address, always as "not default"
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, a.getUserId());
            ps.setString(2, a.getReceiverName());
            ps.setString(3, a.getPhone());
            ps.setString(4, a.getStreet());
            ps.setString(5, a.getWard());
            ps.setString(6, a.getDistrict());
            ps.setString(7, a.getCity());
            ps.setBoolean(8, false);
            ResultSet rs = ps.executeQuery();
            rs.next();
            id = rs.getInt(1);
        }
        // step 2: if it must be the default, setDefaultAddress makes it the only default address
        if (a.isDefault()) {
            setDefaultAddress(a.getUserId(), id);
        }
        return id;
    }

    /**
     * Makes one address the default and all other addresses of the user not default.
     *
     * @param userId    the customer
     * @param addressId the new default address
     * @return true if rows were changed
     * @throws SQLException if it cannot be saved
     */
    public boolean setDefaultAddress(int userId, int addressId) throws SQLException {
        // one UPDATE for all addresses of the user: is_default becomes the result of the
        // comparison (address_id = ?), i.e. TRUE for the chosen one and FALSE for all others
        String sql = "UPDATE addresses SET is_default = (address_id = ?) WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addressId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes an address; userId makes sure a user can only delete his or her own address.
     *
     * @param userId    the logged-in customer
     * @param addressId the address to delete
     * @return true if one row was deleted
     * @throws SQLException if it cannot be deleted
     */
    public boolean deleteAddress(int userId, int addressId) throws SQLException {
        // both conditions: the address id AND the owner (another user's address is never deleted)
        String sql = "DELETE FROM addresses WHERE address_id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addressId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    // ===================== helpers =====================

    /**
     * Runs a SELECT on users with zero or one parameter.
     *
     * @param sql   the SELECT statement
     * @param param value of the "?", or null when the statement has no "?"
     * @return the users found
     * @throws SQLException if the database cannot be read
     */
    private ArrayList<User> query(String sql, Object param) throws SQLException {
        ArrayList<User> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // set the parameter only if there is one
            if (param != null) {
                ps.setObject(1, param);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toUser(rs));
            }
        }
        return list;
    }

    /**
     * One row of users -> a Customer, Admin or Shipper object (depends on the role column).
     *
     * @param rs result set positioned on a row of users
     * @return the user object of the right subclass
     * @throws SQLException if a column cannot be read
     */
    private static User toUser(ResultSet rs) throws SQLException {
        return User.create(rs.getString("role"), rs.getInt("user_id"), rs.getString("username"),
                rs.getString("password_hash"), rs.getString("password_salt"), rs.getString("full_name"),
                rs.getString("email"), rs.getString("phone"), rs.getBoolean("active"));
    }
}
