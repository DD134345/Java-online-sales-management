package freshlink.database.model;

import java.time.LocalDateTime;

/** A voucher that takes a percentage off the order, e.g. TUOINGON10 = 10%, at most 30.000đ. */
public class PercentVoucher extends Voucher {

    public PercentVoucher(int voucherId, String code, String description, long percent, long minOrderValue,
                          Long maxDiscount, LocalDateTime startDate, LocalDateTime endDate,
                          Integer usageLimit, int usedCount, boolean active) {
        super(voucherId, code, description, percent, minOrderValue, maxDiscount, startDate, endDate,
                usageLimit, usedCount, active);
    }

    @Override
    public String getType() {
        return "PERCENT";
    }

    @Override
    protected long calculate(long amount) {
        return amount * getDiscountValue() / 100;
    }
}
