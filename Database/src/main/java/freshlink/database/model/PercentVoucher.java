package freshlink.database.model;

import java.time.LocalDateTime;

/**
 * A voucher that takes a percentage off the order, e.g. TUOINGON10 = 10%, at most 30.000đ.
 *
 * Database tier (tier 3), model class. One object = one row of the table vouchers with
 * discount_type = 'PERCENT'. Created by Voucher.create(...) inside VoucherDAO.
 *
 * OOP concepts shown:
 * - inheritance: all shared rules are in Voucher;
 * - polymorphism: only calculate() is written here; Voucher.getDiscount() calls it through
 *   dynamic method dispatch and then applies the maximum discount (maxDiscount).
 */
public class PercentVoucher extends Voucher {

    /**
     * Creates a percentage voucher from one row of the table vouchers.
     *
     * @param voucherId     primary key
     * @param code          the code, e.g. "TUOINGON10"
     * @param description   text shown to the customer
     * @param percent       the percentage, e.g. 10 for 10% (stored in Voucher as discountValue)
     * @param minOrderValue minimum order amount in VND
     * @param maxDiscount   maximum discount in VND, or null for no maximum
     * @param startDate     start of the valid period
     * @param endDate       end of the valid period
     * @param usageLimit    total number of uses allowed, or null
     * @param usedCount     number of uses so far
     * @param active        false if switched off
     */
    public PercentVoucher(int voucherId, String code, String description, long percent, long minOrderValue,
                          Long maxDiscount, LocalDateTime startDate, LocalDateTime endDate,
                          Integer usageLimit, int usedCount, boolean active) {
        super(voucherId, code, description, percent, minOrderValue, maxDiscount, startDate, endDate,
                usageLimit, usedCount, active);
    }

    /** @return "PERCENT", the value stored in the column vouchers.discount_type */
    @Override
    public String getType() {
        return "PERCENT";
    }

    /**
     * Percentage of the order amount.
     * Integer arithmetic: multiply first, then divide, so no decimals are needed (VND has no cents).
     *
     * @param amount the order amount in VND
     * @return amount x percent / 100
     */
    @Override
    protected long calculate(long amount) {
        return amount * getDiscountValue() / 100;
    }
}
