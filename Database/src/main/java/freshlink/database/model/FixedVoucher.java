package freshlink.database.model;

import java.time.LocalDateTime;

/**
 * A voucher that takes a fixed amount off the order, e.g. FRESH50K = 50.000đ.
 *
 * Database tier (tier 3), model class. One object = one row of the table vouchers with
 * discount_type = 'FIXED'. Created by Voucher.create(...) inside VoucherDAO.
 *
 * OOP concepts shown:
 * - inheritance: all common rules (dates, minimum order, usage limit, maximum) are in Voucher;
 * - polymorphism: only calculate() is different. Voucher.getDiscount() calls calculate(),
 *   and Java runs THIS version for a FixedVoucher (dynamic method dispatch).
 */
public class FixedVoucher extends Voucher {

    /**
     * Creates a fixed-amount voucher from one row of the table vouchers.
     *
     * @param voucherId     primary key vouchers.voucher_id
     * @param code          the code the customer types, e.g. "FRESH50K"
     * @param description   text shown to the customer
     * @param amount        the amount in VND taken off (stored in Voucher as discountValue)
     * @param minOrderValue the order must be at least this amount
     * @param maxDiscount   maximum discount, or null for no maximum
     * @param startDate     first moment the voucher can be used
     * @param endDate       last moment the voucher can be used
     * @param usageLimit    how many times it can be used in total, or null for no limit
     * @param usedCount     how many times it was already used
     * @param active        false if an admin switched it off
     */
    public FixedVoucher(int voucherId, String code, String description, long amount, long minOrderValue,
                        Long maxDiscount, LocalDateTime startDate, LocalDateTime endDate,
                        Integer usageLimit, int usedCount, boolean active) {
        super(voucherId, code, description, amount, minOrderValue, maxDiscount, startDate, endDate,
                usageLimit, usedCount, active);
    }

    /** @return "FIXED", the value stored in the column vouchers.discount_type */
    @Override
    public String getType() {
        return "FIXED";
    }

    /**
     * The discount of a fixed voucher does not depend on the order amount: it is always the stored value.
     * (Voucher.getDiscount() later makes sure it is never bigger than the order itself.)
     *
     * @param amount the order amount in VND (not needed here)
     * @return the fixed discount in VND
     */
    @Override
    protected long calculate(long amount) {
        return getDiscountValue();
    }
}
