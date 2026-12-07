package freshlink.database.model;

import java.time.LocalDateTime;

/**
 * A discount code typed at checkout. Voucher is abstract: a voucher is either a
 * PercentVoucher ("10% off") or a FixedVoucher ("50.000đ off").
 * The rules that are the same for both (dates, minimum order, usage limit, maximum discount)
 * are written once here; only the calculation is different in each subclass.
 *
 * Database tier (tier 3), model class. One object = one row of the table vouchers.
 * Read by VoucherDAO; used by CartController / OrderController (apply a code at checkout)
 * and AdminController (admin voucher screen).
 *
 * OOP concepts shown:
 * - abstract class and abstract methods (getType, calculate);
 * - template method: getDiscount() is final and fixes the steps, the subclasses only fill in calculate();
 * - polymorphism / dynamic method dispatch: calculate() of the real subclass runs at run time;
 * - method overloading: two check(...) methods with different parameter lists;
 * - static factory method: create(...) picks the subclass from the column discount_type;
 * - wrapper classes Long / Integer so a value can be null ("no maximum", "no limit").
 */
public abstract class Voucher {

    private int voucherId;          // primary key vouchers.voucher_id
    private String code;            // the code the customer types, e.g. "FRESH50K"
    private String description;     // text shown to the customer
    private long discountValue;     // percent (PercentVoucher) or amount in VND (FixedVoucher)
    private long minOrderValue;     // the order must be at least this amount
    private Long maxDiscount;      // null = no maximum
    private LocalDateTime startDate; // valid from
    private LocalDateTime endDate;   // valid until
    private Integer usageLimit;    // null = no limit
    private int usedCount;          // how many orders already used this code
    private boolean active;         // false = switched off by an admin

    /**
     * Sets all fields. Called by the subclasses with super(...).
     *
     * @param voucherId     primary key
     * @param code          voucher code
     * @param description   description
     * @param discountValue percent or amount (meaning depends on the subclass)
     * @param minOrderValue minimum order amount in VND
     * @param maxDiscount   maximum discount in VND, or null
     * @param startDate     start of the valid period
     * @param endDate       end of the valid period
     * @param usageLimit    total number of uses allowed, or null
     * @param usedCount     number of uses so far
     * @param active        true if the voucher is switched on
     */
    protected Voucher(int voucherId, String code, String description, long discountValue, long minOrderValue,
                      Long maxDiscount, LocalDateTime startDate, LocalDateTime endDate,
                      Integer usageLimit, int usedCount, boolean active) {
        // copy the parameters into the private fields (this. = the field of this object)
        this.voucherId = voucherId;
        this.code = code;
        this.description = description;
        this.discountValue = discountValue;
        this.minOrderValue = minOrderValue;
        this.maxDiscount = maxDiscount;
        this.startDate = startDate;
        this.endDate = endDate;
        this.usageLimit = usageLimit;
        this.usedCount = usedCount;
        this.active = active;
    }

    /**
     * Creates the right subclass for the column vouchers.discount_type ("PERCENT" or "FIXED").
     *
     * @param type the value of vouchers.discount_type
     * @return a PercentVoucher or a FixedVoucher (declared type: Voucher)
     */
    public static Voucher create(String type, int voucherId, String code, String description, long discountValue,
                                 long minOrderValue, Long maxDiscount, LocalDateTime startDate,
                                 LocalDateTime endDate, Integer usageLimit, int usedCount, boolean active) {
        // "PERCENT" -> percentage voucher
        if (type.equals("PERCENT")) {
            return new PercentVoucher(voucherId, code, description, discountValue, minOrderValue, maxDiscount,
                    startDate, endDate, usageLimit, usedCount, active);
        }
        // everything else ("FIXED") -> fixed-amount voucher
        return new FixedVoucher(voucherId, code, description, discountValue, minOrderValue, maxDiscount,
                startDate, endDate, usageLimit, usedCount, active);
    }

    /** "PERCENT" or "FIXED" (the value stored in the database). */
    public abstract String getType();

    /** The discount before the maximum is applied. Each subclass calculates it in its own way. */
    protected abstract long calculate(long amount);

    /**
     * Checks the voucher for an order amount today. Returns null if it can be used, else the reason.
     *
     * @param amount the order amount in VND that the voucher would apply to
     * @return null = OK, otherwise an error message for the customer
     */
    public String check(long amount) {
        // use the current date and time; the real work is in the overloaded method below
        return check(amount, LocalDateTime.now());
    }

    /**
     * Overloaded: the same check at a given time (used by the tests).
     * The checks run in a fixed order and the first problem found is returned.
     *
     * @param amount the order amount in VND
     * @param time   the moment to check (lets the tests pretend it is another day)
     * @return null = OK, otherwise the reason in Vietnamese
     */
    public String check(long amount, LocalDateTime time) {
        // 1. switched off by an admin: "Mã ... đã bị tắt" = "Code ... is switched off"
        if (!active) {
            return "Mã " + code + " đã bị tắt";
        }
        // 2. too early: "chưa đến thời gian sử dụng" = "cannot be used yet"
        if (time.isBefore(startDate)) {
            return "Mã " + code + " chưa đến thời gian sử dụng";
        }
        // 3. too late: "đã hết hạn" = "has expired"
        if (time.isAfter(endDate)) {
            return "Mã " + code + " đã hết hạn";
        }
        // 4. all uses taken (only when there is a limit): "đã hết lượt sử dụng" = "has no uses left"
        if (usageLimit != null && usedCount >= usageLimit) {
            return "Mã " + code + " đã hết lượt sử dụng";
        }
        // 5. order too small: "chỉ áp dụng cho đơn từ X đ" = "only for orders from X VND".
        //    String.format("%,d") writes 300,000 and replace turns it into the Vietnamese style 300.000
        if (amount < minOrderValue) {
            return "Mã " + code + " chỉ áp dụng cho đơn từ " + String.format("%,d", minOrderValue).replace(',', '.') + "đ";
        }
        // all checks passed
        return null;
    }

    /**
     * The discount in VND for an order amount (0 if the voucher cannot be used).
     * final: subclasses must not change these rules, they only provide calculate().
     *
     * @param amount the order amount in VND
     * @return the discount in VND, never more than maxDiscount and never more than the amount
     */
    public final long getDiscount(long amount) {
        // a voucher that fails any check gives no discount
        if (check(amount) != null) {
            return 0;
        }
        long discount = calculate(amount);          // dynamic method dispatch
        // limit to the maximum discount if the voucher has one
        if (maxDiscount != null && discount > maxDiscount) {
            discount = maxDiscount;
        }
        // the discount can never make the price negative
        return Math.min(discount, amount);
    }

    // ---- Getters (encapsulation: the private fields are read through these) ----
    /** Getter: returns voucherId: primary key vouchers.voucher_id. */
    public int getVoucherId() { return voucherId; }
    /** Getter: returns code: the code the customer types, e.g. "FRESH50K". */
    public String getCode() { return code; }
    /** Getter: returns description: text shown to the customer. */
    public String getDescription() { return description; }
    /** Getter: returns discountValue: percent (PercentVoucher) or amount in VND (FixedVoucher). */
    public long getDiscountValue() { return discountValue; }
    /** Getter: returns minOrderValue: the order must be at least this amount. */
    public long getMinOrderValue() { return minOrderValue; }
    /** Getter: returns maxDiscount: null = no maximum. */
    public Long getMaxDiscount() { return maxDiscount; }
    /** Getter: returns startDate: valid from. */
    public LocalDateTime getStartDate() { return startDate; }
    /** Getter: returns endDate: valid until. */
    public LocalDateTime getEndDate() { return endDate; }
    /** Getter: returns usageLimit: null = no limit. */
    public Integer getUsageLimit() { return usageLimit; }
    /** Getter: returns usedCount: how many orders already used this code. */
    public int getUsedCount() { return usedCount; }
    /** Getter: returns active: false = switched off by an admin. */
    public boolean isActive() { return active; }

    /** Text shown in lists, e.g. "FRESH50K - Giảm 50.000đ ...". */
    @Override
    public String toString() {
        return code + " - " + description;
    }
}
