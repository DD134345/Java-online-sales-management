package freshlink.database.model;

/**
 * An account of FreshLink. User is abstract: every account is a Customer, an Admin or a Shipper.
 * The common data is kept here (private, read with getters); each subclass says
 * which role it has and which screens its main window shows.
 *
 * Database tier (tier 3), model class. One User object = one row of the table users.
 * UserDAO reads the row and calls User.create(...) to get the right subclass.
 * Used by AuthController (login), Session (the logged-in user), AccountController and AdminController.
 *
 * OOP concepts shown:
 * - abstract class: "new User(...)" is not allowed, only a Customer, Admin or Shipper can exist;
 * - abstract methods: getRole(), getRoleName(), getScreens() have no body here, every subclass must write them;
 * - inheritance: the subclasses reuse the fields, constructor (super) and getters of User;
 * - polymorphism: the UI holds a "User" and calls getScreens(); Java runs the method of the real subclass;
 * - encapsulation: all fields are private; only some can be changed, through setters;
 * - static factory method: create(...) decides which subclass to build from the role text;
 * - protected constructor: only subclasses (and classes in this package) can call it.
 */
public abstract class User {

    private int userId;          // primary key users.user_id (SERIAL, made by PostgreSQL)
    private String username;     // login name, unique
    private String passwordHash; // PBKDF2 (HMAC-SHA256) hash of (salt + password); the real password is never stored
    private String passwordSalt; // random text mixed into the password before hashing
    private String fullName;     // full name shown on screen
    private String email;        // e-mail address, may be null
    private String phone;        // phone number, unique
    private boolean active;      // false = account locked by an admin, cannot log in

    /**
     * Sets all common fields. Called by the constructors of the subclasses with super(...).
     *
     * @param userId       primary key (0 for an account that is not saved yet)
     * @param username     login name
     * @param passwordHash password hash
     * @param passwordSalt password salt
     * @param fullName     full name
     * @param email        e-mail (may be null)
     * @param phone        phone number
     * @param active       true if the account may log in
     */
    protected User(int userId, String username, String passwordHash, String passwordSalt,
                   String fullName, String email, String phone, boolean active) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.active = active;
    }

    /**
     * Creates the right subclass for a role read from the database (CUSTOMER, ADMIN, SHIPPER).
     * This is a static factory method: the caller (UserDAO) does not need to know the subclasses.
     *
     * @param role the value of the column users.role
     * @return an Admin, a Shipper or a Customer object (declared type: User)
     */
    public static User create(String role, int userId, String username, String passwordHash, String passwordSalt,
                              String fullName, String email, String phone, boolean active) {
        // switch on the role text and call the constructor of the matching subclass
        switch (role) {
            case "ADMIN":
                return new Admin(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
            case "SHIPPER":
                return new Shipper(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
            default:
                // "CUSTOMER" (and anything unknown) becomes a normal customer
                return new Customer(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
        }
    }

    /** Role code stored in the column users.role. */
    public abstract String getRole();

    /** Role name shown on the screen. */
    public abstract String getRoleName();

    /** Names of the tabs of the main window for this kind of user. */
    public abstract String[] getScreens();

    /**
     * Only customers may put products in a cart and order.
     * Default answer for every account is false; Customer overrides it to return true.
     */
    public boolean canShop() {
        return false;
    }

    // ---- Getters (encapsulation: the private fields are read through these) ----
    /** Getter: returns userId: primary key users.user_id (SERIAL, made by PostgreSQL). */
    public int getUserId() { return userId; }
    /** Getter: returns username: login name, unique. */
    public String getUsername() { return username; }
    /** Getter: returns passwordHash: PBKDF2 (HMAC-SHA256) hash of (salt + password); the real password is never stored. */
    public String getPasswordHash() { return passwordHash; }
    /** Getter: returns passwordSalt: random text mixed into the password before hashing. */
    public String getPasswordSalt() { return passwordSalt; }
    /** Getter: returns fullName: full name shown on screen. */
    public String getFullName() { return fullName; }
    /** Getter: returns email: e-mail address, may be null. */
    public String getEmail() { return email; }
    /** Getter: returns phone: phone number, unique. */
    public String getPhone() { return phone; }
    /** Getter: returns active: false = account locked by an admin, cannot log in. */
    public boolean isActive() { return active; }

    // ---- Setters: only the data that may change (the username and role never change) ----
    /** Setter: changes userId: primary key users.user_id (SERIAL, made by PostgreSQL). */
    public void setUserId(int userId) { this.userId = userId; }
    /** Setter: changes fullName: full name shown on screen. */
    public void setFullName(String fullName) { this.fullName = fullName; }
    /** Setter: changes email: e-mail address, may be null. */
    public void setEmail(String email) { this.email = email; }
    /** Setter: changes phone: phone number, unique. */
    public void setPhone(String phone) { this.phone = phone; }
    /** Setter: changes active: false = account locked by an admin, cannot log in. */
    public void setActive(boolean active) { this.active = active; }

    /**
     * Stores a new password (hash and salt always change together).
     *
     * @param passwordHash the new hash
     * @param passwordSalt the new salt
     */
    public void setPassword(String passwordHash, String passwordSalt) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
    }

    /** Text shown in lists, e.g. "Nguyễn Thị Lan (lan.nguyen)". */
    @Override
    public String toString() {
        return fullName + " (" + username + ")";
    }
}
