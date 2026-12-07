package freshlink.database.dao;

import freshlink.database.DBConnection;
import freshlink.database.model.Voucher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;

/**
 * SQL for the table vouchers.
 *
 * Database tier (tier 3), DAO (Data Access Object). Called by CartController (check a code typed
 * by the customer) and AdminController (list, add, turn on / off). The used_count of a voucher is
 * changed by OrderDAO inside the checkout / cancel transaction, not here.
 *
 * OOP concepts shown:
 * - implements the generic interface DAO&lt;Voucher&gt;;
 * - polymorphism: toVoucher() calls the factory method Voucher.create(...), which returns a
 *   PercentVoucher or a FixedVoucher depending on the column discount_type. The rest of the program
 *   only works with the abstract type Voucher.
 */
public class VoucherDAO implements DAO<Voucher> {

    /**
     * From the interface DAO: one voucher by its id.
     *
     * @param id voucher_id
     * @return the voucher, or null
     * @throws SQLException if the database cannot be read
     */
    @Override
    public Voucher findById(int id) throws SQLException {
        ArrayList<Voucher> list = query("SELECT * FROM vouchers WHERE voucher_id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * From the interface DAO: all vouchers, the ones that end last first (admin voucher screen).
     *
     * @return all vouchers
     * @throws SQLException if the database cannot be read
     */
    @Override
    public ArrayList<Voucher> findAll() throws SQLException {
        return query("SELECT * FROM vouchers ORDER BY end_date DESC, code", null);
    }

    /**
     * The voucher with this code (upper or lower case does not matter), or null.
     *
     * @param code the code typed by the customer, e.g. "fresh50k"
     * @return the voucher, or null if the code does not exist
     * @throws SQLException if the database cannot be read
     */
    public Voucher findByCode(String code) throws SQLException {
        // UPPER on both sides -> "fresh50k" finds "FRESH50K"; trim() removes spaces typed by mistake
        ArrayList<Voucher> list = query("SELECT * FROM vouchers WHERE UPPER(code) = UPPER(?)", code.trim());
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * Saves a new voucher (admin).
     *
     * @param v the voucher to save (its type decides discount_type)
     * @return the new voucher_id created by the database
     * @throws SQLException if it cannot be saved, e.g. the code already exists (UNIQUE)
     */
    public int insert(Voucher v) throws SQLException {
        // RETURNING voucher_id: PostgreSQL gives back the id of the new row (SERIAL), so the
        // statement is run with executeQuery and the id is read from the result
        String sql = "INSERT INTO vouchers (code, description, discount_type, discount_value, min_order_value, "
                + "max_discount, start_date, end_date, usage_limit, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "RETURNING voucher_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getCode().toUpperCase());   // codes are always stored in upper case
            ps.setString(2, v.getDescription());
            ps.setString(3, v.getType());                 // "PERCENT" or "FIXED" (dynamic dispatch)
            ps.setLong(4, v.getDiscountValue());
            ps.setLong(5, v.getMinOrderValue());
            // setObject with a SQL type: writes NULL when the Long / Integer is null ("no maximum", "no limit")
            ps.setObject(6, v.getMaxDiscount(), Types.BIGINT);
            // LocalDateTime -> java.sql.Timestamp for the TIMESTAMP columns
            ps.setTimestamp(7, Timestamp.valueOf(v.getStartDate()));
            ps.setTimestamp(8, Timestamp.valueOf(v.getEndDate()));
            ps.setObject(9, v.getUsageLimit(), Types.INTEGER);
            ps.setBoolean(10, v.isActive());
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getInt(1);   // the new id
        }
    }

    /**
     * Turns a voucher on (true) or off (false).
     *
     * @param voucherId the voucher
     * @param active    new state
     * @return true if one row was changed
     * @throws SQLException if the database cannot be changed
     */
    public boolean setActive(int voucherId, boolean active) throws SQLException {
        String sql = "UPDATE vouchers SET active = ? WHERE voucher_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, voucherId);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Helper: runs a SELECT on vouchers with at most one parameter and maps every row.
     *
     * @param sql   the SELECT statement
     * @param param value for the "?", or null when there is no "?"
     * @return the vouchers found
     * @throws SQLException if the database cannot be read
     */
    private ArrayList<Voucher> query(String sql, Object param) throws SQLException {
        ArrayList<Voucher> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // set the parameter only if the statement has one
            if (param != null) {
                ps.setObject(1, param);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(toVoucher(rs));
            }
        }
        return list;
    }

    /**
     * One row of vouchers -> a PercentVoucher or a FixedVoucher (depends on discount_type).
     * Nullable columns (max_discount, usage_limit) are read with getObject and a cast, so that
     * SQL NULL stays Java null.
     *
     * @param rs result set positioned on a row
     * @return the voucher object of that row
     * @throws SQLException if a column cannot be read
     */
    private static Voucher toVoucher(ResultSet rs) throws SQLException {
        return Voucher.create(rs.getString("discount_type"), rs.getInt("voucher_id"), rs.getString("code"),
                rs.getString("description"), rs.getLong("discount_value"), rs.getLong("min_order_value"),
                (Long) rs.getObject("max_discount"), rs.getTimestamp("start_date").toLocalDateTime(),
                rs.getTimestamp("end_date").toLocalDateTime(), (Integer) rs.getObject("usage_limit"),
                rs.getInt("used_count"), rs.getBoolean("active"));
    }
}
