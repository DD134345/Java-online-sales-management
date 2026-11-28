package freshlink.controller;

import freshlink.database.model.User;

/** Remembers who is logged in. There is only one user per running program, so everything is static. */
public class Session {

    private static User currentUser;

    private Session() {
    }

    public static User getUser() {
        return currentUser;
    }

    static void setUser(User user) {
        currentUser = user;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static void logout() {
        currentUser = null;
    }

    /** The id of the user, or an exception if nobody is logged in. */
    static int userId() throws ShopException {
        if (currentUser == null) {
            throw new ShopException("Vui lòng đăng nhập");
        }
        return currentUser.getUserId();
    }

    /** Checks that the logged-in user has this role ("CUSTOMER", "ADMIN" or "SHIPPER"). */
    static void requireRole(String role) throws ShopException {
        if (currentUser == null || !currentUser.getRole().equals(role)) {
            throw new ShopException("Bạn không có quyền dùng chức năng này");
        }
    }
}
