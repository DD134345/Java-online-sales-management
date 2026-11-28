package freshlink.controller;

import freshlink.database.dao.UserDAO;
import freshlink.database.model.Address;
import freshlink.database.model.User;

import java.sql.SQLException;
import java.util.ArrayList;

/** Profile and saved delivery addresses of the logged-in user. */
public class AccountController {

    private final UserDAO userDAO = new UserDAO();

    public void updateProfile(String fullName, String email, String phone) throws ShopException {
        User user = Session.getUser();
        if (user == null) {
            throw new ShopException("Vui lòng đăng nhập");
        }
        if (fullName.isBlank()) {
            throw new ShopException("Vui lòng nhập họ tên");
        }
        if (!phone.matches("0\\d{9}")) {
            throw new ShopException("Số điện thoại phải có 10 số và bắt đầu bằng 0");
        }
        try {
            if (!phone.equals(user.getPhone()) && userDAO.phoneExists(phone)) {
                throw new ShopException("Số điện thoại đã được đăng ký");
            }
            String mail = email.isBlank() ? null : email.trim();
            userDAO.updateProfile(user.getUserId(), fullName.trim(), mail, phone);
            user.setFullName(fullName.trim());
            user.setEmail(mail);
            user.setPhone(phone);
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public ArrayList<Address> getAddresses() throws ShopException {
        try {
            return userDAO.getAddresses(Session.userId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void addAddress(String receiverName, String phone, String street, String ward, String district,
                           String city, boolean makeDefault) throws ShopException {
        if (receiverName.isBlank() || street.isBlank() || ward.isBlank() || district.isBlank() || city.isBlank()) {
            throw new ShopException("Vui lòng nhập đủ người nhận, số nhà/đường, phường, quận và tỉnh/thành");
        }
        if (!phone.matches("0\\d{9}")) {
            throw new ShopException("Số điện thoại phải có 10 số và bắt đầu bằng 0");
        }
        try {
            // the first address is always the default one
            boolean isDefault = makeDefault || userDAO.getAddresses(Session.userId()).isEmpty();
            userDAO.addAddress(new Address(0, Session.userId(), receiverName.trim(), phone, street.trim(),
                    ward.trim(), district.trim(), city.trim(), isDefault));
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void setDefault(Address address) throws ShopException {
        try {
            userDAO.setDefaultAddress(Session.userId(), address.getAddressId());
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }

    public void delete(Address address) throws ShopException {
        try {
            userDAO.deleteAddress(Session.userId(), address.getAddressId());
            ArrayList<Address> left = userDAO.getAddresses(Session.userId());
            if (address.isDefault() && !left.isEmpty()) {
                userDAO.setDefaultAddress(Session.userId(), left.get(0).getAddressId());
            }
        } catch (SQLException e) {
            throw ShopException.database(e);
        }
    }
}
