package freshlink.database.model;

/**
 * A FreshLink staff member who runs the online shop.
 *
 * Database tier (tier 3), model class. One Admin object = one row of the table users with role = 'ADMIN'.
 * Created by User.create(...) when UserDAO reads a row; used by AdminController and the admin screens.
 *
 * OOP concepts shown:
 * - inheritance: Admin extends the abstract class User and gets all common fields and getters;
 * - polymorphism / overriding: getRole(), getRoleName() and getScreens() give the admin answers,
 *   so code that only holds a "User" still gets the admin behaviour at run time (dynamic dispatch);
 * - canShop() is NOT overridden, so an admin keeps the default "false" from User (admins cannot order).
 */
public class Admin extends User {

    /**
     * Creates an admin account object. All values come from one row of the table users.
     * The constructor only passes the values on to the constructor of User (super).
     *
     * @param userId       primary key users.user_id
     * @param username     login name
     * @param passwordHash PBKDF2 (HMAC-SHA256) hash of password + salt (the real password is never stored)
     * @param passwordSalt random salt used for the hash
     * @param fullName     full name of the person
     * @param email        e-mail address (may be null)
     * @param phone        phone number (10 digits)
     * @param active       false if the account is locked
     */
    public Admin(int userId, String username, String passwordHash, String passwordSalt,
                 String fullName, String email, String phone, boolean active) {
        super(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
    }

    /** @return "ADMIN", the code stored in the column users.role */
    @Override
    public String getRole() {
        return "ADMIN";
    }

    /** @return the role name shown on screen: "Quản trị viên" = "Administrator" */
    @Override
    public String getRoleName() {
        return "Quản trị viên";
    }

    /**
     * The tabs of the main window for an admin.
     *
     * @return "Order management", "Products", "Vouchers", "Users", "Account" (in Vietnamese)
     */
    @Override
    public String[] getScreens() {
        return new String[] {"Quản lý đơn hàng", "Sản phẩm", "Mã giảm giá", "Người dùng", "Tài khoản"};
    }
}
