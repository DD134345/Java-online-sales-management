package freshlink.database.model;

/** A delivery driver of FreshLink. */
public class Shipper extends User {

    public Shipper(int userId, String username, String passwordHash, String passwordSalt,
                   String fullName, String email, String phone, boolean active) {
        super(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
    }

    @Override
    public String getRole() {
        return "SHIPPER";
    }

    @Override
    public String getRoleName() {
        return "Nhân viên giao hàng";
    }

    @Override
    public String[] getScreens() {
        return new String[] {"Đơn cần giao", "Tài khoản"};
    }
}
