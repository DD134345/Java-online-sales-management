package freshlink.database.model;

/**
 * A delivery driver of FreshLink.
 *
 * Database tier (tier 3), model class. One Shipper object = one row of the table users with role = 'SHIPPER'.
 * Created by User.create(...) when UserDAO reads a row; used by ShipperController (assigned orders,
 * picked up, delivered, failed) and by AdminController when an admin assigns a shipper to an order.
 *
 * OOP concepts shown:
 * - inheritance: Shipper extends the abstract class User;
 * - polymorphism / overriding: the abstract methods of User get shipper answers here;
 * - canShop() keeps the default "false" from User, so a shipper cannot order.
 */
public class Shipper extends User {

    /**
     * Creates a shipper account object from one row of the table users.
     * Every value is passed on to the constructor of User (super), see User for the meaning.
     *
     * @param userId       primary key users.user_id
     * @param username     login name
     * @param passwordHash PBKDF2 (HMAC-SHA256) hash of password + salt
     * @param passwordSalt random salt used for the hash
     * @param fullName     full name
     * @param email        e-mail (may be null)
     * @param phone        phone number
     * @param active       false if the account is locked
     */
    public Shipper(int userId, String username, String passwordHash, String passwordSalt,
                   String fullName, String email, String phone, boolean active) {
        super(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
    }

    /** @return "SHIPPER", the code stored in the column users.role */
    @Override
    public String getRole() {
        return "SHIPPER";
    }

    /** @return the role name on screen: "Nhân viên giao hàng" = "Delivery staff" */
    @Override
    public String getRoleName() {
        return "Nhân viên giao hàng";
    }

    /**
     * The tabs of the main window for a shipper.
     *
     * @return "Orders to deliver" and "Account" (in Vietnamese)
     */
    @Override
    public String[] getScreens() {
        return new String[] {"Đơn cần giao", "Tài khoản"};
    }
}
