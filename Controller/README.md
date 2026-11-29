# FreshLink – Controller tier

The middle tier: **UI/UX → Controller → Database**. Plain Java classes (no framework).
It holds the business rules and is the only tier the GUI talks to. It calls the DAO classes and never writes SQL.

| Class | Job |
|---|---|
| `Session` | who is logged in (static), role checks |
| `AuthController` | login, logout, sign-up, change password (`PasswordUtil`: PBKDF2 + salt) |
| `ProductController` | categories, hot deals, overloaded `search(...)`, product details, reviews |
| `CartController` | cart, stock check, shipping fee (free from 300.000đ, else 15.000đ), voucher check |
| `OrderController` | checkout (prices recalculated here), history, tracking, cancel, receipt file |
| `RecipeController` | recipes, "add all ingredients to the cart" |
| `AccountController` | profile and address book |
| `AdminController` | orders, products, stock, vouchers, users (admin only) |
| `ShipperController` | deliveries of the logged-in shipper |
| `SetupController` | database check / sample data at program start |
| `ShopException` | our own exception; its message is shown to the user |
| `Format` | money and dates: `45.900₫`, `28/11/2026` |

Tests: `mvn -f Controller/pom.xml test` (20 tests: ControllerTest 18 + PasswordUtilTest 2, needs the Database tier installed: `mvn -f Database/pom.xml install`).
