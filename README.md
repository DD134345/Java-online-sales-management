# FreshLink – Online Fresh-Food Market

Course project for **VGU – 61CSE215 Object-Oriented Programming in Java (WS2026)**.
Lecturer: Dr. Tran Hong Ngoc.

| Member | Student ID |
|---|---|
| Nguyễn Duy Đức Trọng | 104240045 |
| Lý Bá Gia Bảo | 104240712 |

FreshLink is a desktop application for an online fresh-food market in the style of
[Bách Hóa Xanh](https://www.bachhoaxanh.com/). Customers browse products by category, search with a price
filter, add products (or all ingredients of a recipe) to a cart, check out with a voucher, a delivery day,
a time slot and a payment method, follow the delivery and review what they received.
Admins manage orders, products, stock, vouchers and accounts. Shippers deliver the orders.
All money is in Vietnamese đồng (VND).

## Technology

| | |
|---|---|
| Language | Java 21 (plain classes, no framework) |
| GUI | Swing |
| Database | PostgreSQL 15/16, plain JDBC (`PreparedStatement`), SQL written by hand, no ORM |
| Build | Maven (one module per tier) |
| Tests | JUnit 5 (34 tests on a separate test database) |
| Architecture | MVC 3-tier: **UI/UX → Controller → Database** |

## Project structure

```
Java-online-sales-management/
├── pom.xml          builds the three tiers in order
├── run.bat          builds (first time) and starts the application on Windows
├── Database/        tier 3: SQL files, model classes, DAO classes (all SQL is here)
├── Controller/      tier 2: business rules, login/session, validation, prices, roles
└── UI/UX/           tier 1: Swing windows; talks only to the Controller tier
```

Each tier only uses the tier next to it. `UI/UX` never calls a DAO or JDBC
(checked by `UI/UX/src/test/java/freshlink/ui/TierRuleTest.java`).

## How to run

Needed: **JDK 21**, **Maven 3.9+**, **PostgreSQL 15 or 16**.

1. Create the two databases (once):
   ```
   createdb -U postgres freshlink
   createdb -U postgres freshlink_test
   ```
2. Copy `Database/src/main/resources/db.properties.example` to `db.properties` (same folder) and write your
   PostgreSQL password into it. `db.properties` is in `.gitignore`, so the password is never committed.
   This file is used by the tests and the command-line commands. It is **not** packed into `FreshLink.jar`
   (so the password never ends up in the program), which is why the application asks for the password
   once more on its first start, as described below.
3. Build and start:
   ```
   mvn install -DskipTests
   java -jar UI/UX/target/FreshLink.jar
   ```
   or on Windows just double-click **`run.bat`**.

If the database cannot be reached, or the tables do not exist yet, the application opens the
**database settings** window first: type the password, press *Lưu và kiểm tra*, then *Tạo dữ liệu mẫu*
(creates all tables and the sample data). The settings are saved in `db.properties` next to the program.

To (re)create the sample data from the command line: `mvn -f Database/pom.xml compile exec:java`.

### Demo accounts

| Role | Username | Password |
|---|---|---|
| Customer | `lan.nguyen` (also `minh.tran`, `hoa.le`) | `Fresh@123` |
| Admin | `admin` | `Admin@123` |
| Shipper | `shipper1`, `shipper2` | `Ship@123` |

Vouchers to try: `FRESH50K` (50.000đ off from 300.000đ), `TUOINGON10` (10%, max 30.000đ, from 150.000đ),
`GIAM15K`; `TET2026` is expired and `VIP100K` has no uses left.

## Tests

```
mvn install          # runs all 34 tests (needs the database freshlink_test)
```

* `Database/src/test/.../DatabaseTest.java` – 13 tests of the DAO classes (transaction, rollback, stock, …)
* `Controller/src/test/.../ControllerTest.java` – 18 tests of the business rules (login, cart, checkout, roles, …)
* `Controller/src/test/.../PasswordUtilTest.java` – 2 tests of the password hashing
* `UI/UX/src/test/.../TierRuleTest.java` – the GUI does not use the Database tier

## Main functions

| Role | Functions |
|---|---|
| Guest | create an account, log in |
| Customer | category menu, hot deals, search (keyword, category, price), product details and reviews, cart, voucher, checkout (address, day, time slot, COD / card / MoMo / ZaloPay), order history, delivery timeline, cancel, receipt as `.txt`, review delivered products, recipes "Hôm nay ăn gì?" with "add all ingredients to cart", profile, password, address book |
| Admin | orders (filter by status, next step, cancel, assign a shipper), products (add, edit, add stock, hide/show, low-stock list), vouchers (add, on/off), users (search, lock/unlock) |
| Shipper | assigned orders, "picked up", "delivered" (cash orders become paid), "failed" with a reason |
