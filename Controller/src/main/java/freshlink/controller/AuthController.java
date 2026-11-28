package freshlink.controller;

import freshlink.database.dao.UserDAO;
import freshlink.database.model.Customer;
import freshlink.database.model.User;

import java.sql.SQLException;

/** Login, logout, sign-up and password change. */
public class AuthController {

    private final UserDAO userDAO = new UserDAO();

    /** Logs in and returns the user (a Customer, Admin or Shipper object). */
    public User login(String username, String password) throws ShopException {
        if (username.isBlank() || password.isEmpty()) {
            throw new ShopException("Vui lòng nhập tên đăng nhập và mật khẩu");
        }
        try {
            User user = userDAO.findByUsername(username);
            // the same message for a wrong name and a wrong password: we do not tell which one is wrong
            if (user == null || !PasswordUtil.check(password, user.getPasswordHash(), user.getPasswordSalt())) {
                throw new ShopException("Sai tên đăng nhập hoặc mật khẩu");
            }
            if (!user.isActive()) {
                throw new ShopException("Tài khoản này đã bị khóa");
            }
            Session.setUser(user);
            return user;
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void logout() {
        Session.logout();
    }

    /** Creates a new customer account (a new account is always a customer). */
    public User register(String username, String password, String confirm, String fullName,
                         String email, String phone) throws ShopException {
        username = username.trim();
        if (!username.matches("[A-Za-z0-9._]{3,30}")) {
            throw new ShopException("Tên đăng nhập 3-30 ký tự, chỉ gồm chữ, số, dấu . và _");
        }
        checkPassword(password, confirm);
        if (fullName.isBlank()) {
            throw new ShopException("Vui lòng nhập họ tên");
        }
        if (!phone.matches("0\\d{9}")) {
            throw new ShopException("Số điện thoại phải có 10 số và bắt đầu bằng 0");
        }
        if (!email.isBlank() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new ShopException("Email không hợp lệ");
        }
        try {
            if (userDAO.findByUsername(username) != null) {
                throw new ShopException("Tên đăng nhập đã có người dùng");
            }
            if (userDAO.phoneExists(phone)) {
                throw new ShopException("Số điện thoại đã được đăng ký");
            }
            String salt = PasswordUtil.newSalt();
            User user = new Customer(0, username, PasswordUtil.hash(password, salt), salt, fullName.trim(),
                    email.isBlank() ? null : email.trim(), phone, true);
            userDAO.insert(user);
            return user;
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void changePassword(String oldPassword, String newPassword, String confirm) throws ShopException {
        User user = Session.getUser();
        if (user == null) {
            throw new ShopException("Vui lòng đăng nhập");
        }
        if (!PasswordUtil.check(oldPassword, user.getPasswordHash(), user.getPasswordSalt())) {
            throw new ShopException("Mật khẩu hiện tại không đúng");
        }
        checkPassword(newPassword, confirm);
        try {
            String salt = PasswordUtil.newSalt();
            String hash = PasswordUtil.hash(newPassword, salt);
            userDAO.changePassword(user.getUserId(), hash, salt);
            user.setPassword(hash, salt);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    private static void checkPassword(String password, String confirm) throws ShopException {
        if (password.length() < 8) {
            throw new ShopException("Mật khẩu phải có ít nhất 8 ký tự");
        }
        if (!password.equals(confirm)) {
            throw new ShopException("Hai mật khẩu không giống nhau");
        }
    }
}
