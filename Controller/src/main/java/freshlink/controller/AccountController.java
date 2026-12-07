package freshlink.controller;

import freshlink.database.dao.UserDAO;
import freshlink.database.model.Address;
import freshlink.database.model.User;

import java.sql.SQLException;
import java.util.ArrayList;

/**
 * Profile and saved delivery addresses of the logged-in user.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Called by: AccountPanel ("Tài khoản" = "Account" tab) and CheckoutDialog (to choose a
 * delivery address) of the UI/UX tier.
 * Calls: UserDAO of the Database tier (tables users and addresses).
 *
 * Every method works on the user stored in Session, so a customer can only see and change
 * his or her own data (the user id never comes from the GUI).
 */
public class AccountController {

    /** Reads and writes the users and addresses tables (Database tier). */
    private final UserDAO userDAO = new UserDAO();

    /**
     * Saves a new full name, e-mail and phone number for the logged-in user.
     *
     * @param fullName the new full name (required)
     * @param email    the new e-mail (blank = no e-mail)
     * @param phone    the new phone, 10 digits starting with 0
     * @throws ShopException not logged in, empty name, wrong phone format, phone used by another
     *                       account, or no database
     */
    public void updateProfile(String fullName, String email, String phone) throws ShopException {
        User user = Session.getUser();
        // "Vui lòng đăng nhập" = "please log in"
        if (user == null) {
            throw new ShopException("Vui lòng đăng nhập");
        }
        // "Vui lòng nhập họ tên" = "please enter your full name"
        if (fullName.isBlank()) {
            throw new ShopException("Vui lòng nhập họ tên");
        }
        // same phone rule as in sign-up: "0" + 9 digits
        // "Số điện thoại phải có 10 số và bắt đầu bằng 0" = "phone must have 10 digits and start with 0"
        if (!phone.matches("0\\d{9}")) {
            throw new ShopException("Số điện thoại phải có 10 số và bắt đầu bằng 0");
        }
        try {
            // only if the phone was changed: it must not belong to another account
            // "Số điện thoại đã được đăng ký" = "this phone number is already registered"
            if (!phone.equals(user.getPhone()) && userDAO.phoneExists(phone)) {
                throw new ShopException("Số điện thoại đã được đăng ký");
            }
            // blank e-mail is stored as NULL in the database
            String mail = email.isBlank() ? null : email.trim();
            // UPDATE users SET full_name, email, phone WHERE user_id = the logged-in user
            userDAO.updateProfile(user.getUserId(), fullName.trim(), mail, phone);
            // keep the object in Session the same as the database (the window shows the new name)
            user.setFullName(fullName.trim());
            user.setEmail(mail);
            user.setPhone(phone);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * The saved delivery addresses of the logged-in user.
     *
     * @return the list of addresses, the default address first
     * @throws ShopException not logged in, or no database
     */
    public ArrayList<Address> getAddresses() throws ShopException {
        try {
            // SELECT * FROM addresses WHERE user_id = the logged-in user
            return userDAO.getAddresses(Session.userId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Adds a delivery address to the address book of the logged-in user.
     *
     * @param receiverName who receives the goods
     * @param phone        phone of the receiver (10 digits, starting with 0)
     * @param street       house number and street
     * @param ward         ward (phường)
     * @param district     district (quận / huyện)
     * @param city         province or city (tỉnh / thành phố)
     * @param makeDefault  true = this becomes the default address
     * @throws ShopException a field is empty, wrong phone format, not logged in, or no database
     */
    public void addAddress(String receiverName, String phone, String street, String ward, String district,
                           String city, boolean makeDefault) throws ShopException {
        // every part of the address is required
        // = "please enter receiver, house number/street, ward, district and province/city"
        if (receiverName.isBlank() || street.isBlank() || ward.isBlank() || district.isBlank() || city.isBlank()) {
            throw new ShopException("Vui lòng nhập đủ người nhận, số nhà/đường, phường, quận và tỉnh/thành");
        }
        // "Số điện thoại phải có 10 số và bắt đầu bằng 0" = "phone must have 10 digits and start with 0"
        if (!phone.matches("0\\d{9}")) {
            throw new ShopException("Số điện thoại phải có 10 số và bắt đầu bằng 0");
        }
        try {
            // the first address is always the default one
            boolean isDefault = makeDefault || userDAO.getAddresses(Session.userId()).isEmpty();
            // INSERT INTO addresses ... (id 0 = the database gives the real id)
            userDAO.addAddress(new Address(0, Session.userId(), receiverName.trim(), phone, street.trim(),
                    ward.trim(), district.trim(), city.trim(), isDefault));
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Makes this address the default one (the DAO clears the old default).
     *
     * @param address the address chosen in the list
     * @throws ShopException not logged in, or no database
     */
    public void setDefault(Address address) throws ShopException {
        try {
            // the user id comes from Session, so a user can only change his or her own addresses
            userDAO.setDefaultAddress(Session.userId(), address.getAddressId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    /**
     * Deletes an address. If it was the default one, the first remaining address becomes the default.
     *
     * @param address the address chosen in the list
     * @throws ShopException not logged in, or no database
     */
    public void delete(Address address) throws ShopException {
        try {
            // DELETE FROM addresses WHERE address_id = ? AND user_id = the logged-in user
            userDAO.deleteAddress(Session.userId(), address.getAddressId());
            // rule: if there are addresses left, one of them must always be the default
            ArrayList<Address> left = userDAO.getAddresses(Session.userId());
            if (address.isDefault() && !left.isEmpty()) {
                userDAO.setDefaultAddress(Session.userId(), left.get(0).getAddressId());
            }
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }
}
