package freshlink.database.model;

/** How the customer pays. Online methods are paid at checkout (simulated), COD when the goods arrive. */
public enum PaymentMethod {
    COD("Tiền mặt khi nhận hàng (COD)", false),
    BANK_CARD("Thẻ ngân hàng", true),
    MOMO("Ví MoMo", true),
    ZALOPAY("Ví ZaloPay", true);

    private final String label;
    private final boolean online;

    PaymentMethod(String label, boolean online) {
        this.label = label;
        this.online = online;
    }

    public String getLabel() {
        return label;
    }

    public boolean isOnline() {
        return online;
    }

    @Override
    public String toString() {
        return label;
    }
}
