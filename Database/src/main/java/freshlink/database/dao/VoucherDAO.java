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

/** SQL for the table vouchers. */
public class VoucherDAO implements DAO<Voucher> {

    @Override
    public Voucher findById(int id) throws SQLException {
        ArrayList<Voucher> list = query("SELECT * FROM vouchers WHERE voucher_id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public ArrayList<Voucher> findAll() throws SQLException {
        return query("SELECT * FROM vouchers ORDER BY end_date DESC, code", null);
    }

    /** The voucher with this code (upper or lower case does not matter), or null. */
    public Voucher findByCode(String code) throws SQLException {
        ArrayList<Voucher> list = query("SELECT * FROM vouchers WHERE UPPER(code) = UPPER(?)", code.trim());
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(Voucher v) throws SQLException {
        String sql = "INSERT INTO vouchers (code, description, discount_type, discount_value, min_order_value, "
                + "max_discount, start_date, end_date, usage_limit, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "RETURNING voucher_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getCode().toUpperCase());
            ps.setString(2, v.getDescription());
            ps.setString(3, v.getType());
            ps.setLong(4, v.getDiscountValue());
            ps.setLong(5, v.getMinOrderValue());
            ps.setObject(6, v.getMaxDiscount(), Types.BIGINT);
            ps.setTimestamp(7, Timestamp.valueOf(v.getStartDate()));
            ps.setTimestamp(8, Timestamp.valueOf(v.getEndDate()));
            ps.setObject(9, v.getUsageLimit(), Types.INTEGER);
            ps.setBoolean(10, v.isActive());
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Turns a voucher on (true) or off (false). */
    public boolean setActive(int voucherId, boolean active) throws SQLException {
        String sql = "UPDATE vouchers SET active = ? WHERE voucher_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, voucherId);
            return ps.executeUpdate() == 1;
        }
    }

    private ArrayList<Voucher> query(String sql, Object param) throws SQLException {
        ArrayList<Voucher> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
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

    /** One row of vouchers -> a PercentVoucher or a FixedVoucher (depends on discount_type). */
    private static Voucher toVoucher(ResultSet rs) throws SQLException {
        return Voucher.create(rs.getString("discount_type"), rs.getInt("voucher_id"), rs.getString("code"),
                rs.getString("description"), rs.getLong("discount_value"), rs.getLong("min_order_value"),
                (Long) rs.getObject("max_discount"), rs.getTimestamp("start_date").toLocalDateTime(),
                rs.getTimestamp("end_date").toLocalDateTime(), (Integer) rs.getObject("usage_limit"),
                rs.getInt("used_count"), rs.getBoolean("active"));
    }
}
