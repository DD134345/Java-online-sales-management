package freshlink.controller;

import freshlink.database.dao.UserDAO;
import freshlink.database.model.Customer;
import freshlink.database.model.User;

import java.sql.SQLException;

/**
 * Login, logout, sign-up and password change.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Called by: LoginFrame (log in), RegisterDialog (create an account), MainFrame (log out)
 * and AccountPanel (change password) of the UI/UX tier.
 * Calls: UserDAO of the Database tier (find a user, insert a user, save a new password)
 * and PasswordUtil (hash and check passwords).
 *
 * Java concepts shown:
 * - encapsulation: the DAO is a private field, the GUI cannot reach the database;
 * - polymorphism: login() returns a User, but the real object is a Customer, Admin or Shipper;
 * - input validation with regular expressions (String.matches);
 * - custom checked exception ShopException for every broken rule.
 */
public class AuthController {

    /** Reads and writes the users table (Database tier). */
    private final UserDAO userDAO = new UserDAO();

    /**
     * Logs in and returns the user (a Customer, Admin or Shipper object).
     * The user is also stored in Session, so the other Controllers know who is logged in.
     *
     * @param username the user name typed in the login window
     * @param password the password typed in the login window
     * @return the logged-in user
     * @throws ShopException empty fields, wrong user name or password, locked account, or no database
     */
    public User login(String username, String password) throws ShopException {
        // rule 1: both fields must be filled
        // "Vui lòng nhập tên đăng nhập và mật khẩu" = "please enter user name and password"
        if (username.isBlank() || password.isEmpty()) {
            throw new ShopException("Vui lòng nhập tên đăng nhập và mật khẩu");
        }
        try {
            // SELECT the row of users with this user name (null if there is none)
            User user = userDAO.findByUsername(username);
            // the same message for a wrong name and a wrong password: we do not tell which one is wrong
            // (so an attacker cannot find out which user names exist)
            // the password is checked by hashing it again with the stored salt (see PasswordUtil)
            // "Sai tên đăng nhập hoặc mật khẩu" = "wrong user name or password"
            if (user == null || !PasswordUtil.check(password, user.getPasswordHash(), user.getPasswordSalt())) {
                throw new ShopException("Sai tên đăng nhập hoặc mật khẩu");
            }
            // rule 2: an admin can lock an account (users.active = false)
            // "Tài khoản này đã bị khóa" = "this account is locked"
            if (!user.isActive()) {
                throw new ShopException("Tài khoản này đã bị khóa");
            }
            // remember the user for the rest of the program
            Session.setUser(user);
            return user;
        } catch (SQLException e) {
            // a database error becomes a ShopException with a message for the user
            throw ShopException.database(e);
        }
    }

    /** Logs out: forgets the user stored in Session. */
    public void logout() {
        Session.logout();
    }

    /**
     * Creates a new customer account (a new account is always a customer).
     * Admin and shipper accounts are only created in the sample data, never from the sign-up window.
     *
     * @param username user name, 3-30 letters, digits, dot or underscore
     * @param password the new password (at least 8 characters)
     * @param confirm  the password typed a second time
     * @param fullName full name (required)
     * @param email    e-mail address (optional, may be blank)
     * @param phone    phone number, 10 digits starting with 0 (Vietnamese mobile number)
     * @return the new Customer
     * @throws ShopException any field is not valid, the user name or phone number is already used,
     *                       or the database cannot be reached
     */
    public User register(String username, String password, String confirm, String fullName,
                         String email, String phone) throws ShopException {
        username = username.trim();
        // user name rule (regular expression): 3-30 characters from A-Z, a-z, 0-9, . and _
        // "Tên đăng nhập 3-30 ký tự, chỉ gồm chữ, số, dấu . và _"
        //   = "user name 3-30 characters, only letters, digits, . and _"
        if (!username.matches("[A-Za-z0-9._]{3,30}")) {
            throw new ShopException("Tên đăng nhập 3-30 ký tự, chỉ gồm chữ, số, dấu . và _");
        }
        // password rules: at least 8 characters and both fields the same
        checkPassword(password, confirm);
        // "Vui lòng nhập họ tên" = "please enter your full name"
        if (fullName.isBlank()) {
            throw new ShopException("Vui lòng nhập họ tên");
        }
        checkPhone(phone);
        // e-mail is optional; if given it must look like text@text.text
        // "Email không hợp lệ" = "e-mail is not valid"
        if (!email.isBlank() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new ShopException("Email không hợp lệ");
        }
        try {
            // the user name must be unique (also a UNIQUE column in the database)
            // "Tên đăng nhập đã có người dùng" = "this user name is already taken"
            if (userDAO.findByUsername(username) != null) {
                throw new ShopException("Tên đăng nhập đã có người dùng");
            }
            // the phone number must be unique too
            // "Số điện thoại đã được đăng ký" = "this phone number is already registered"
            if (userDAO.phoneExists(phone)) {
                throw new ShopException("Số điện thoại đã được đăng ký");
            }
            // new random salt for this user, then store only hash + salt (never the password)
            String salt = PasswordUtil.newSalt();
            // id 0 = not saved yet; the database gives the real id (SERIAL). The account is active.
            User user = new Customer(0, username, PasswordUtil.hash(password, salt), salt, fullName.trim(),
                    email.isBlank() ? null : email.trim(), phone, true);
            // INSERT INTO users ...
            userDAO.insert(user);
            return user;
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Changes the password of the logged-in user.
     *
     * @param oldPassword the current password (asked again for safety)
     * @param newPassword the new password (at least 8 characters)
     * @param confirm     the new password typed a second time
     * @throws ShopException not logged in, the current password is wrong, the new password breaks
     *                       the rules, or the database cannot be reached
     */
    public void changePassword(String oldPassword, String newPassword, String confirm) throws ShopException {
        // throws "Vui lòng đăng nhập" (= "please log in") when nobody is logged in
        User user = Session.requireLogin();
        // the user must prove that he or she knows the current password
        // "Mật khẩu hiện tại không đúng" = "the current password is wrong"
        if (!PasswordUtil.check(oldPassword, user.getPasswordHash(), user.getPasswordSalt())) {
            throw new ShopException("Mật khẩu hiện tại không đúng");
        }
        checkPassword(newPassword, confirm);
        try {
            // a new salt is made for the new password, then the new hash
            String salt = PasswordUtil.newSalt();
            String hash = PasswordUtil.hash(newPassword, salt);
            // UPDATE users SET password_hash = ?, password_salt = ? WHERE user_id = ?
            userDAO.changePassword(user.getUserId(), hash, salt);
            // also update the object in memory, so the next check in this session uses the new password
            user.setPassword(hash, salt);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The password rules, shared by register() and changePassword() (written once, used twice).
     *
     * @param password the new password
     * @param confirm  the same password typed again
     * @throws ShopException shorter than 8 characters, or the two passwords are different
     */
    private static void checkPassword(String password, String confirm) throws ShopException {
        // "Mật khẩu phải có ít nhất 8 ký tự" = "the password must have at least 8 characters"
        if (password.length() < 8) {
            throw new ShopException("Mật khẩu phải có ít nhất 8 ký tự");
        }
        // "Hai mật khẩu không giống nhau" = "the two passwords are not the same"
        if (!password.equals(confirm)) {
            throw new ShopException("Hai mật khẩu không giống nhau");
        }
    }

    /**
     * The phone rule of the shop: "0" followed by exactly 9 digits.
     * Package-private so that AccountController (profile, address book) uses the same rule.
     *
     * @param phone the phone number typed by the user
     * @throws ShopException "Số điện thoại phải có 10 số và bắt đầu bằng 0"
     *                       (= "phone must have 10 digits and start with 0")
     */
    static void checkPhone(String phone) throws ShopException {
        if (!phone.matches("0\\d{9}")) {
            throw new ShopException("Số điện thoại phải có 10 số và bắt đầu bằng 0");
        }
    }
}
