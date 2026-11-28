package freshlink.database.model;

/**
 * An account of FreshLink. User is abstract: every account is a Customer, an Admin or a Shipper.
 * The common data is kept here (private, read with getters); each subclass says
 * which role it has and which screens its main window shows.
 */
public abstract class User {

    private int userId;
    private String username;
    private String passwordHash;
    private String passwordSalt;
    private String fullName;
    private String email;
    private String phone;
    private boolean active;

    protected User(int userId, String username, String passwordHash, String passwordSalt,
                   String fullName, String email, String phone, boolean active) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.active = active;
    }

    /** Creates the right subclass for a role read from the database (CUSTOMER, ADMIN, SHIPPER). */
    public static User create(String role, int userId, String username, String passwordHash, String passwordSalt,
                              String fullName, String email, String phone, boolean active) {
        switch (role) {
            case "ADMIN":
                return new Admin(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
            case "SHIPPER":
                return new Shipper(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
            default:
                return new Customer(userId, username, passwordHash, passwordSalt, fullName, email, phone, active);
        }
    }

    /** Role code stored in the column users.role. */
    public abstract String getRole();

    /** Role name shown on the screen. */
    public abstract String getRoleName();

    /** Names of the tabs of the main window for this kind of user. */
    public abstract String[] getScreens();

    /** Only customers may put products in a cart and order. */
    public boolean canShop() {
        return false;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getPasswordSalt() { return passwordSalt; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public boolean isActive() { return active; }

    public void setUserId(int userId) { this.userId = userId; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setActive(boolean active) { this.active = active; }

    public void setPassword(String passwordHash, String passwordSalt) {
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
    }

    @Override
    public String toString() {
        return fullName + " (" + username + ")";
    }
}
