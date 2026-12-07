package freshlink.database.model;

/**
 * A saved delivery address of a customer.
 *
 * Database tier (tier 3), model class. One Address object = one row of the table addresses.
 * Read and written by UserDAO; used by AccountController (address book) and by the checkout
 * window, where the customer picks the address for the delivery.
 *
 * OOP concept shown: encapsulation - all fields are private and can only be read with getters.
 * The class has no setters, so an Address object cannot be changed after it is created
 * (to change an address the program writes a new row through the DAO).
 */
public class Address {

    private int addressId;        // primary key addresses.address_id
    private int userId;           // the customer who owns this address (foreign key to users)
    private String receiverName;  // person who receives the parcel
    private String phone;         // phone number of the receiver
    private String street;        // house number and street
    private String ward;          // ward (phường / xã)
    private String district;      // district (quận / huyện)
    private String city;          // city or province
    private boolean isDefault;    // true = chosen first at checkout

    /**
     * Creates an address object from one row of the table addresses.
     *
     * @param addressId    primary key (0 for a new address that is not saved yet)
     * @param userId       owner of the address
     * @param receiverName receiver name
     * @param phone        receiver phone
     * @param street       house number and street
     * @param ward         ward
     * @param district     district
     * @param city         city or province
     * @param isDefault    true if this is the default address of the customer
     */
    public Address(int addressId, int userId, String receiverName, String phone,
                   String street, String ward, String district, String city, boolean isDefault) {
        // copy the parameters into the private fields (this. = the field of this object)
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
        // join the four parts with commas (this text is copied into orders.delivery_address at checkout)
        return street + ", " + ward + ", " + district + ", " + city;
    }

    // ---- Getters (encapsulation: the private fields are read through these) ----
    /** Getter: returns addressId: primary key addresses.address_id. */
    public int getAddressId() { return addressId; }
    /** Getter: returns userId: the customer who owns this address (foreign key to users). */
    public int getUserId() { return userId; }
    /** Getter: returns receiverName: person who receives the parcel. */
    public String getReceiverName() { return receiverName; }
    /** Getter: returns phone: phone number of the receiver. */
    public String getPhone() { return phone; }
    /** Getter: returns street: house number and street. */
    public String getStreet() { return street; }
    /** Getter: returns ward: ward (phường / xã). */
    public String getWard() { return ward; }
    /** Getter: returns district: district (quận / huyện). */
    public String getDistrict() { return district; }
    /** Getter: returns city: city or province. */
    public String getCity() { return city; }
    /** Getter: returns isDefault: true = chosen first at checkout. */
    public boolean isDefault() { return isDefault; }

    /**
     * Text shown in lists and combo boxes (Swing calls toString() to draw an item).
     * "(mặc định)" = "(default)" is added for the default address.
     */
    @Override
    public String toString() {
        return receiverName + " - " + phone + " - " + getFullAddress() + (isDefault ? " (mặc định)" : "");
    }
}
