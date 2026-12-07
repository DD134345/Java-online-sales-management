package freshlink.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Shows money and dates like Bách Hóa Xanh: 45.900₫, 28/11/2026.
 *
 * Controller tier (tier 2) of the MVC 3-tier design.
 * Used by: almost every Swing screen (ShopPanel, CartPanel, OrdersPanel, ...) and by
 * OrderController.exportReceipt(), so money and dates look the same everywhere.
 *
 * Java concepts shown:
 * - static utility class: only static methods, the constructor is private, so no object is made;
 * - constants: "private static final" formatters are created once and reused;
 * - java.time API: LocalDate / LocalDateTime with DateTimeFormatter.
 */
public class Format {

    /** Day/month/year, the Vietnamese date order. */
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Day/month/year plus hour:minute (24-hour clock). */
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Private constructor: this class only has static methods, nobody should create a Format object. */
    private Format() {
    }

    /**
     * Writes an amount of VND the Vietnamese way, e.g. 45900 becomes "45.900₫".
     *
     * @param amount the amount in VND (whole number)
     * @return the formatted text
     */
    public static String money(long amount) {
        // %,d puts a comma every 3 digits (45,900); Vietnam uses a dot, so we replace , by .
        return String.format("%,d₫", amount).replace(',', '.');
    }

    /**
     * Writes a date as dd/MM/yyyy.
     *
     * @param date the date, may be null
     * @return the formatted date, or "" when the date is null (so the GUI never shows "null")
     */
    public static String date(LocalDate date) {
        // conditional operator: empty text for null, otherwise the formatted date
        return date == null ? "" : date.format(DATE);
    }

    /**
     * Writes a date and time as dd/MM/yyyy HH:mm.
     *
     * @param time the date and time, may be null
     * @return the formatted text, or "" when time is null
     */
    public static String dateTime(LocalDateTime time) {
        return time == null ? "" : time.format(DATE_TIME);
    }
}
