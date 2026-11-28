package freshlink.database.model;

import java.time.LocalDateTime;

/**
 * A discount code typed at checkout. Voucher is abstract: a voucher is either a
 * PercentVoucher ("10% off") or a FixedVoucher ("50.000đ off").
 * The rules that are the same for both (dates, minimum order, usage limit, maximum discount)
 * are written once here; only the calculation is different in each subclass.
 */
public abstract class Voucher {

    private int voucherId;
    private String code;
    private String description;
    private long discountValue;
    private long minOrderValue;
    private Long maxDiscount;      // null = no maximum
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Integer usageLimit;    // null = no limit
    private int usedCount;
    private boolean active;

    protected Voucher(int voucherId, String code, String description, long discountValue, long minOrderValue,
                      Long maxDiscount, LocalDateTime startDate, LocalDateTime endDate,
                      Integer usageLimit, int usedCount, boolean active) {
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

    /** Creates the right subclass for the column vouchers.discount_type ("PERCENT" or "FIXED"). */
    public static Voucher create(String type, int voucherId, String code, String description, long discountValue,
                                 long minOrderValue, Long maxDiscount, LocalDateTime startDate,
                                 LocalDateTime endDate, Integer usageLimit, int usedCount, boolean active) {
        if (type.equals("PERCENT")) {
            return new PercentVoucher(voucherId, code, description, discountValue, minOrderValue, maxDiscount,
                    startDate, endDate, usageLimit, usedCount, active);
        }
        return new FixedVoucher(voucherId, code, description, discountValue, minOrderValue, maxDiscount,
                startDate, endDate, usageLimit, usedCount, active);
    }

    /** "PERCENT" or "FIXED" (the value stored in the database). */
    public abstract String getType();

    /** The discount before the maximum is applied. Each subclass calculates it in its own way. */
    protected abstract long calculate(long amount);

    /** Checks the voucher for an order amount today. Returns null if it can be used, else the reason. */
    public String check(long amount) {
        return check(amount, LocalDateTime.now());
    }

    /** Overloaded: the same check at a given time (used by the tests). */
    public String check(long amount, LocalDateTime time) {
        if (!active) {
            return "Mã " + code + " đã bị tắt";
        }
        if (time.isBefore(startDate)) {
            return "Mã " + code + " chưa đến thời gian sử dụng";
        }
        if (time.isAfter(endDate)) {
            return "Mã " + code + " đã hết hạn";
        }
        if (usageLimit != null && usedCount >= usageLimit) {
            return "Mã " + code + " đã hết lượt sử dụng";
        }
        if (amount < minOrderValue) {
            return "Mã " + code + " chỉ áp dụng cho đơn từ " + String.format("%,d", minOrderValue).replace(',', '.') + "đ";
        }
        return null;
    }

    /**
     * The discount in VND for an order amount (0 if the voucher cannot be used).
     * final: subclasses must not change these rules, they only provide calculate().
     */
    public final long getDiscount(long amount) {
        if (check(amount) != null) {
            return 0;
        }
        long discount = calculate(amount);          // dynamic method dispatch
        if (maxDiscount != null && discount > maxDiscount) {
            discount = maxDiscount;
        }
        return Math.min(discount, amount);
    }

    public int getVoucherId() { return voucherId; }
    public String getCode() { return code; }
    public String getDescription() { return description; }
    public long getDiscountValue() { return discountValue; }
    public long getMinOrderValue() { return minOrderValue; }
    public Long getMaxDiscount() { return maxDiscount; }
    public LocalDateTime getStartDate() { return startDate; }
    public LocalDateTime getEndDate() { return endDate; }
    public Integer getUsageLimit() { return usageLimit; }
    public int getUsedCount() { return usedCount; }
    public boolean isActive() { return active; }

    @Override
    public String toString() {
        return code + " - " + description;
    }
}
