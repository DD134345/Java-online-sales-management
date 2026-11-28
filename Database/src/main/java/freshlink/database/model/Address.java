package freshlink.database.model;

/** A saved delivery address of a customer. */
public class Address {

    private int addressId;
    private int userId;
    private String receiverName;
    private String phone;
    private String street;
    private String ward;
    private String district;
    private String city;
    private boolean isDefault;

    public Address(int addressId, int userId, String receiverName, String phone,
                   String street, String ward, String district, String city, boolean isDefault) {
        this.addressId = addressId;
        this.userId = userId;
        this.receiverName = receiverName;
        this.phone = phone;
        this.street = street;
        this.ward = ward;
        this.district = district;
        this.city = city;
        this.isDefault = isDefault;
    }

    /** The address on one line, e.g. "25 Nguyễn Thị Thập, Phường Tân Phú, Quận 7, TP. Hồ Chí Minh". */
    public String getFullAddress() {
        return street + ", " + ward + ", " + district + ", " + city;
    }

    public int getAddressId() { return addressId; }
    public int getUserId() { return userId; }
    public String getReceiverName() { return receiverName; }
    public String getPhone() { return phone; }
    public String getStreet() { return street; }
    public String getWard() { return ward; }
    public String getDistrict() { return district; }
    public String getCity() { return city; }
    public boolean isDefault() { return isDefault; }

    @Override
    public String toString() {
        return receiverName + " - " + phone + " - " + getFullAddress() + (isDefault ? " (mặc định)" : "");
    }
}
