package freshlink.database.model;

/** A person who buys food at FreshLink. */
public class Customer extends User {

    public Customer(int userId, String username, String passwordHash, String passwordSalt,
                    String fullName, String email, String phone, boolean active) {
        super(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
    }

    @Override
    public String getRole() {
        return "CUSTOMER";
    }

    @Override
    public String getRoleName() {
        return "Khách hàng";
    }

    @Override
    public String[] getScreens() {
        return new String[] {"Cửa hàng", "Giỏ hàng", "Đơn hàng của tôi", "Hôm nay ăn gì?", "Tài khoản"};
    }

    @Override
    public boolean canShop() {
        return true;
    }
}
