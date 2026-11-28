package freshlink.database.model;

/** A FreshLink staff member who runs the online shop. */
public class Admin extends User {

    public Admin(int userId, String username, String passwordHash, String passwordSalt,
                 String fullName, String email, String phone, boolean active) {
        super(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public String getRoleName() {
        return "Quản trị viên";
    }

    @Override
    public String[] getScreens() {
        return new String[] {"Quản lý đơn hàng", "Sản phẩm", "Mã giảm giá", "Người dùng", "Tài khoản"};
    }
}
