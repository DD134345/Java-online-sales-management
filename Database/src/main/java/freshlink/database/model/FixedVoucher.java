package freshlink.database.model;

import java.time.LocalDateTime;

/** A voucher that takes a fixed amount off the order, e.g. FRESH50K = 50.000đ. */
public class FixedVoucher extends Voucher {

    public FixedVoucher(int voucherId, String code, String description, long amount, long minOrderValue,
                        Long maxDiscount, LocalDateTime startDate, LocalDateTime endDate,
                        Integer usageLimit, int usedCount, boolean active) {
        super(voucherId, code, description, amount, minOrderValue, maxDiscount, startDate, endDate,
                usageLimit, usedCount, active);
    }

    @Override
    public String getType() {
        return "FIXED";
    }

    @Override
    protected long calculate(long amount) {
        return getDiscountValue();
    }
}
