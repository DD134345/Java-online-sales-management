# FreshLink – UI/UX tier (Swing)

The top tier. It only calls Controller classes; it never uses a DAO or `java.sql`
(`TierRuleTest` checks this).

| Class | Screen |
|---|---|
| `App` | `main`: checks the database, opens the login window |
| `LoginFrame`, `RegisterDialog`, `DatabaseDialog` | login, sign-up, database settings |
| `MainFrame` | main window; its tabs come from `user.getScreens()` (customer, admin or shipper) |
| `ShopPanel`, `ProductDialog` | category menu, hot deals, search, product details, reviews |
| `CartPanel`, `CheckoutDialog` | cart, voucher, totals, checkout |
| `OrdersPanel`, `OrderDetailPanel` | order history, items, delivery timeline, cancel, receipt, review |
| `RecipePanel` | "Hôm nay ăn gì?" recipes |
| `AccountPanel` | profile, password, address book |
| `AdminOrderPanel`, `AdminProductPanel`, `AdminVoucherPanel`, `AdminUserPanel` | back office |
| `ShipperPanel` | deliveries of a shipper |
| `UI`, `Refreshable` | shared colors/helpers; interface of screens that reload their data |

Run: `mvn -f UI/UX/pom.xml exec:java` or `java -jar UI/UX/target/FreshLink.jar` (after `mvn install` in the root folder).
