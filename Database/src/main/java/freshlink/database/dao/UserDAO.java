package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.Address;
import freshlink.database.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/** SQL for the tables users and addresses. */
public class UserDAO implements DAO<User>, Searchable<User> {

    // ===================== users =====================

    @Override
    public User findById(int id) throws SQLException {
        ArrayList<User> list = query("SELECT * FROM users WHERE user_id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public ArrayList<User> findAll() throws SQLException {
        return query("SELECT * FROM users ORDER BY role, user_id", null);
    }

    /** Users whose username, name or phone contains the keyword. */
    @Override
    public ArrayList<User> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM users WHERE username ILIKE ? OR full_name ILIKE ? OR phone LIKE ? "
                + "ORDER BY role, user_id";
        String like = "%" + keyword.trim() + "%";
        ArrayList<User> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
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

    public User findByUsername(String username) throws SQLException {
        ArrayList<User> list = query("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", username.trim());
        return list.isEmpty() ? null : list.get(0);
    }

    /** All users with one role, e.g. "SHIPPER". */
    public ArrayList<User> findByRole(String role) throws SQLException {
        return query("SELECT * FROM users WHERE role = ? AND active ORDER BY full_name", role);
    }

    public boolean phoneExists(String phone) throws SQLException {
        return !query("SELECT * FROM users WHERE phone = ?", phone).isEmpty();
    }

    /** Saves a new user and returns its new id. The role comes from the subclass of the object. */
    public int insert(User user) throws SQLException {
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
            ps.setString(7, user.getRole());
            ResultSet rs = ps.executeQuery();
            rs.next();
            int id = rs.getInt(1);
            user.setUserId(id);
            return id;
        }
    }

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

    /** Locks (false) or unlocks (true) an account. */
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

    /** The saved addresses of a customer, the default one first. */
    public ArrayList<Address> getAddresses(int userId) throws SQLException {
        String sql = "SELECT * FROM addresses WHERE user_id = ? ORDER BY is_default DESC, address_id";
        ArrayList<Address> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Address(rs.getInt("address_id"), rs.getInt("user_id"), rs.getString("receiver_name"),
                        rs.getString("phone"), rs.getString("street"), rs.getString("ward"),
                        rs.getString("district"), rs.getString("city"), rs.getBoolean("is_default")));
            }
        }
        return list;
    }

    public int addAddress(Address a) throws SQLException {
        String sql = "INSERT INTO addresses (user_id, receiver_name, phone, street, ward, district, city, is_default) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING address_id";
        int id;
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
        if (a.isDefault()) {
            setDefaultAddress(a.getUserId(), id);
        }
        return id;
    }

    /** Makes one address the default and all other addresses of the user not default. */
    public boolean setDefaultAddress(int userId, int addressId) throws SQLException {
        String sql = "UPDATE addresses SET is_default = (address_id = ?) WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addressId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Deletes an address; userId makes sure a user can only delete his or her own address. */
    public boolean deleteAddress(int userId, int addressId) throws SQLException {
        String sql = "DELETE FROM addresses WHERE address_id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addressId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    // ===================== helpers =====================

    /** Runs a SELECT on users with zero or one parameter. */
    private ArrayList<User> query(String sql, Object param) throws SQLException {
        ArrayList<User> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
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

    /** One row of users -> a Customer, Admin or Shipper object (depends on the role column). */
    private static User toUser(ResultSet rs) throws SQLException {
        return User.create(rs.getString("role"), rs.getInt("user_id"), rs.getString("username"),
                rs.getString("password_hash"), rs.getString("password_salt"), rs.getString("full_name"),
                rs.getString("email"), rs.getString("phone"), rs.getBoolean("active"));
    }
}
