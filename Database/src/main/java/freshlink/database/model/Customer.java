package freshlink.database.model;

/**
 * A person who buys food at FreshLink.
 *
 * Database tier (tier 3), model class. One Customer object = one row of the table users with
 * role = 'CUSTOMER'. Created by User.create(...) in UserDAO, or by AuthController when a guest registers.
 *
 * OOP concepts shown:
 * - inheritance: Customer extends the abstract class User;
 * - overriding / polymorphism: it gives its own answers for the abstract methods of User,
 *   and it overrides canShop() to return true (the only role that may use the cart and order).
 */
public class Customer extends User {

    /**
     * Creates a customer object. All values are passed on to the constructor of User (super).
     *
     * @param userId       primary key (0 for a new account not saved yet)
     * @param username     login name
     * @param passwordHash PBKDF2 (HMAC-SHA256) hash of password + salt
     * @param passwordSalt random salt
     * @param fullName     full name
     * @param email        e-mail (may be null)
     * @param phone        phone number
     * @param active       false if the account is locked
     */
    public Customer(int userId, String username, String passwordHash, String passwordSalt,
                    String fullName, String email, String phone, boolean active) {
        super(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
    }

    /** @return "CUSTOMER", the code stored in the column users.role */
    @Override
    public String getRole() {
        return "CUSTOMER";
    }

    /** @return the role name on screen: "Khách hàng" = "Customer" */
    @Override
    public String getRoleName() {
        return "Khách hàng";
    }

    /**
     * The tabs of the main window for a customer.
     *
     * @return "Shop", "Cart", "My orders", "What to eat today?" (recipes), "Account" (in Vietnamese)
     */
    @Override
    public String[] getScreens() {
        return new String[] {"Cửa hàng", "Giỏ hàng", "Đơn hàng của tôi", "Hôm nay ăn gì?", "Tài khoản"};
    }

    /** Overrides the default of User: a customer may shop. */
    @Override
    public boolean canShop() {
        return true;
    }
}
