package freshlink.controller;

import freshlink.database.model.User;

/**
 * Remembers who is logged in. There is only one user per running program, so everything is static.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Set by: AuthController.login(); cleared by AuthController.logout().
 * Read by: every Controller, to know the id of the user (Session.userId()) and to check
 * permissions (Session.requireRole("ADMIN")). ProductDialog in the UI reads getUser() to know
 * whether to show the review box.
 *
 * Java concepts shown:
 * - static field and static methods: one shared "current user" for the whole program
 *   (it works like a singleton: there is exactly one session);
 * - private constructor: no Session objects are created;
 * - access modifiers: setUser, userId and requireRole have no modifier (package-private), so only
 *   classes in freshlink.controller can call them. The GUI (another package) can read the user
 *   but cannot change who is logged in or skip the permission checks;
 * - polymorphism: currentUser has the type User, but the object is a Customer, Admin or Shipper.
 */
public class Session {

    /** The logged-in user (a Customer, Admin or Shipper object), or null when nobody is logged in. */
    private static User currentUser;

    /** Private constructor: only static methods, no objects. */
    private Session() {
    }

    /**
     * @return the logged-in user, or null if nobody is logged in
     */
    public static User getUser() {
        return currentUser;
    }

    /**
     * Stores the user after a successful login. Package-private: only AuthController calls it.
     *
     * @param user the user who just logged in
     */
    static void setUser(User user) {
        currentUser = user;
    }

    /** Forgets the logged-in user (used by the "log out" button). */
    public static void logout() {
        currentUser = null;
    }

    /**
     * The logged-in user, or an exception if nobody is logged in.
     * Every Controller method that needs a user starts with this check.
     *
     * @return the logged-in user
     * @throws ShopException "Vui lòng đăng nhập" (= "please log in") when nobody is logged in
     */
    static User requireLogin() throws ShopException {
        if (currentUser == null) {
            throw new ShopException("Vui lòng đăng nhập");
        }
        return currentUser;
    }

    /**
     * The id of the logged-in user.
     *
     * @return users.user_id of the logged-in user
     * @throws ShopException "Vui lòng đăng nhập" (= "please log in") when nobody is logged in
     */
    static int userId() throws ShopException {
        return requireLogin().getUserId();
    }

    /**
     * Checks that the logged-in user has this role ("CUSTOMER", "ADMIN" or "SHIPPER").
     * Called at the start of Controller methods: this is the permission check of the program.
     * Even if a GUI button were shown by mistake, the Controller still refuses the action.
     *
     * @param role the role that is needed
     * @throws ShopException "Bạn không có quyền dùng chức năng này" (= "you are not allowed to use
     *                       this function") when nobody is logged in or the role is different
     */
    static void requireRole(String role) throws ShopException {
        // getRole() is abstract in User: each subclass returns its own role (dynamic method dispatch)
        if (currentUser == null || !currentUser.getRole().equals(role)) {
            throw new ShopException("Bạn không có quyền dùng chức năng này");
        }
    }
}
