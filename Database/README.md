# FreshLink – Database tier

PostgreSQL + JDBC. **All SQL of the project is in this folder.** The other tiers never write SQL.

```
Database/src/main/
├── java/freshlink/database/
│   ├── DBConnection.java       opens connections (settings from db.properties)
│   ├── DBSetup.java            runs schema.sql + seed.sql
│   ├── CheckoutException.java  our own exception: not enough stock / voucher used up
│   ├── model/                  the objects passed between the tiers
│   │   ├── User (abstract) → Customer, Admin, Shipper
│   │   ├── Voucher (abstract) → PercentVoucher, FixedVoucher
│   │   ├── OrderStatus, PaymentMethod (enums)
│   │   └── Address, Category, Product, CartItem, Order, OrderItem, OrderTracking, Review, Recipe, RecipeIngredient
│   └── dao/                    one class per topic, every query is a PreparedStatement
│       ├── DAO<T>, Searchable<T>   generic interfaces
│       ├── UserDAO       users + addresses
│       ├── ProductDAO    categories + products
│       ├── CartDAO       cart_items
│       ├── VoucherDAO    vouchers
│       ├── OrderDAO      orders, order_items, order_tracking (checkout = one transaction)
│       ├── ReviewDAO     reviews
│       └── RecipeDAO     recipes + recipe_ingredients
└── resources/
    ├── schema.sql              12 tables
    ├── seed.sql                sample data in Vietnamese
    └── db.properties.example   copy to db.properties and add your password
```

## Tables

| Table | Content |
|---|---|
| users | customers, admins and shippers (`role`), password hash + salt, active flag |
| addresses | delivery addresses of a customer, one is the default |
| categories | main categories and sub-categories (`parent_id`) |
| products | name, unit ("Khay 300g"), price, sale price, stock, origin, voucher eligible, active |
| cart_items | the cart of each customer (kept after logout) |
| vouchers | PERCENT or FIXED, minimum order, maximum discount, dates, usage limit |
| orders | receiver, address, delivery day + slot, money, payment, status, shipper |
| order_items | products of an order (name and price copied at checkout) |
| order_tracking | one row per status change (delivery timeline) |
| reviews | 1–5 stars, only for received products, one per customer and product |
| recipes, recipe_ingredients | recipes; ingredients linked to products |

Order status: `PENDING → CONFIRMED → PACKING → SHIPPING → DELIVERED`, or `CANCELLED` before shipping.

## Commands

```
mvn -f Database/pom.xml compile exec:java                       # create tables + sample data (freshlink)
mvn -f Database/pom.xml compile exec:java -Dexec.args="--test"  # same for freshlink_test
mvn -f Database/pom.xml test                                    # 13 tests
```
