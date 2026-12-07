-- FreshLink database schema (PostgreSQL)
-- All prices are in VND (whole numbers), stored as BIGINT.
--
-- Database tier (tier 3). DBSetup.run() sends this whole file to PostgreSQL in one statement,
-- then seed.sql. The Java code never creates tables itself, all DDL is here.
-- Words used below:
--   SERIAL PRIMARY KEY = an INT id that PostgreSQL numbers automatically (1, 2, 3, ...)
--   REFERENCES         = foreign key, the value must exist in the other table
--   ON DELETE CASCADE  = when the parent row is deleted, these rows are deleted too
--   CHECK (...)        = the database refuses rows that break the rule, even if the Java code has a bug
--   UNIQUE             = no two rows may have the same value
--   DEFAULT            = value used when the INSERT does not give one

-- Delete the old tables first, so the script can be run again (CASCADE also drops the foreign keys
-- that point to them). This deletes ALL data.
DROP TABLE IF EXISTS recipe_ingredients, recipes, reviews, order_tracking, order_items, orders,
    vouchers, cart_items, products, categories, addresses, users CASCADE;

-- Accounts: customers, admins and delivery drivers (shippers)
-- One table for all three roles. The column role tells Java which subclass of User to create
-- (Customer, Admin or Shipper). Only the PBKDF2 hash and its salt are stored, never the password.
CREATE TABLE users (
    user_id       SERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,          -- login name, no two accounts with the same name
    password_hash VARCHAR(64)  NOT NULL,                 -- 64 hex characters = 256-bit PBKDF2 hash
    password_salt VARCHAR(32)  NOT NULL,                 -- 32 hex characters = 16 random bytes
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(100),                          -- optional
    phone         VARCHAR(10)  NOT NULL UNIQUE,          -- Vietnamese phone, 10 digits, one account per phone
    role          VARCHAR(10)  NOT NULL DEFAULT 'CUSTOMER' CHECK (role IN ('CUSTOMER', 'ADMIN', 'SHIPPER')),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,    -- FALSE = locked by the admin, cannot log in
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()    -- when the account was made
);

-- Saved delivery addresses of a customer
-- One user has many addresses (one-to-many). Exactly one of them is the default, this is kept
-- by UserDAO.setDefaultAddress. Deleting a user also deletes his or her addresses (CASCADE).
CREATE TABLE addresses (
    address_id    SERIAL PRIMARY KEY,
    user_id       INT          NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    receiver_name VARCHAR(100) NOT NULL,                 -- may be another person than the account owner
    phone         VARCHAR(10)  NOT NULL,
    street        VARCHAR(200) NOT NULL,                 -- house number and street
    ward          VARCHAR(100) NOT NULL,                 -- phường / xã
    district      VARCHAR(100) NOT NULL,                 -- quận / huyện
    city          VARCHAR(100) NOT NULL,                 -- tỉnh / thành phố
    is_default    BOOLEAN      NOT NULL DEFAULT FALSE    -- TRUE = chosen first at checkout
);

-- Categories: parent_id is NULL for main categories
-- A self-referencing foreign key (parent_id points to the same table) makes a two-level tree:
-- main category, then sub-categories.
CREATE TABLE categories (
    category_id SERIAL PRIMARY KEY,
    parent_id   INT REFERENCES categories(category_id),  -- NULL = main category
    name        VARCHAR(100) NOT NULL
);

-- Products. unit = how it is sold, e.g. 'Khay 300g', 'kg'.
-- sale_price is NULL when the product is not on sale.
-- voucher_eligible = FALSE for clearance products (vouchers do not apply).
-- Products are never deleted (old orders point to them), the admin hides them with active = FALSE.
CREATE TABLE products (
    product_id       SERIAL PRIMARY KEY,
    category_id      INT          NOT NULL REFERENCES categories(category_id),
    name             VARCHAR(150) NOT NULL,
    unit             VARCHAR(50)  NOT NULL,
    price            BIGINT       NOT NULL CHECK (price > 0),                         -- normal price
    sale_price       BIGINT       CHECK (sale_price > 0 AND sale_price < price),      -- must be cheaper
    stock            INT          NOT NULL DEFAULT 0 CHECK (stock >= 0),              -- never negative
    origin           VARCHAR(100),                                                    -- e.g. Đà Lạt
    description      TEXT,                                                            -- long text
    image_url        VARCHAR(255),                                                    -- not used yet by the GUI
    voucher_eligible BOOLEAN      NOT NULL DEFAULT TRUE,
    active           BOOLEAN      NOT NULL DEFAULT TRUE                               -- FALSE = hidden
);

-- Shopping cart: one row per product per customer
-- The composite primary key (user_id, product_id) means a product appears only once in a cart.
-- CartDAO.addToCart uses ON CONFLICT on this key to add the quantities together.
CREATE TABLE cart_items (
    user_id    INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    product_id INT NOT NULL REFERENCES products(product_id),
    quantity   INT NOT NULL CHECK (quantity > 0),       -- a line with 0 is deleted instead
    PRIMARY KEY (user_id, product_id)
);

-- Discount codes. PERCENT: value is 1-100. FIXED: value is VND.
-- discount_type tells Java which subclass to create: PercentVoucher or FixedVoucher.
CREATE TABLE vouchers (
    voucher_id      SERIAL PRIMARY KEY,
    code            VARCHAR(30)  NOT NULL UNIQUE,        -- what the customer types, stored in upper case
    description     VARCHAR(255) NOT NULL,
    discount_type   VARCHAR(10)  NOT NULL CHECK (discount_type IN ('PERCENT', 'FIXED')),
    discount_value  BIGINT       NOT NULL CHECK (discount_value > 0),
    min_order_value BIGINT       NOT NULL DEFAULT 0,     -- smallest order amount for the code to work
    max_discount    BIGINT,                              -- NULL = no maximum
    start_date      TIMESTAMP    NOT NULL,               -- valid from
    end_date        TIMESTAMP    NOT NULL,               -- valid until
    usage_limit     INT,                                 -- NULL = unlimited uses
    used_count      INT          NOT NULL DEFAULT 0,     -- +1 at checkout, -1 when an order is cancelled
    active          BOOLEAN      NOT NULL DEFAULT TRUE   -- FALSE = turned off by the admin
);

-- Orders. Receiver and address are copied here so old orders do not change.
-- total = subtotal - discount + shipping_fee (calculated by the Controller tier).
-- status follows PENDING, CONFIRMED, PACKING, SHIPPING, DELIVERED, or CANCELLED.
CREATE TABLE orders (
    order_id         SERIAL PRIMARY KEY,
    user_id          INT          NOT NULL REFERENCES users(user_id),       -- the customer
    receiver_name    VARCHAR(100) NOT NULL,
    receiver_phone   VARCHAR(10)  NOT NULL,
    delivery_address VARCHAR(500) NOT NULL,                                 -- full address as one text
    delivery_date    DATE         NOT NULL,
    delivery_slot    VARCHAR(20)  NOT NULL,   -- e.g. '08:00-10:00'
    voucher_id       INT REFERENCES vouchers(voucher_id),                   -- NULL = no voucher
    subtotal         BIGINT       NOT NULL,                                 -- sum of the lines
    discount         BIGINT       NOT NULL DEFAULT 0,                       -- voucher discount
    shipping_fee     BIGINT       NOT NULL DEFAULT 0,                       -- 0 or 15.000 VND
    total            BIGINT       NOT NULL,                                 -- amount to pay
    payment_method   VARCHAR(15)  NOT NULL CHECK (payment_method IN ('COD', 'BANK_CARD', 'MOMO', 'ZALOPAY')),
    payment_status   VARCHAR(10)  NOT NULL DEFAULT 'UNPAID' CHECK (payment_status IN ('UNPAID', 'PAID', 'REFUNDED')),
    status           VARCHAR(15)  NOT NULL DEFAULT 'PENDING'
                     CHECK (status IN ('PENDING', 'CONFIRMED', 'PACKING', 'SHIPPING', 'DELIVERED', 'CANCELLED')),
    note             VARCHAR(255),                                          -- note from the customer
    shipper_id       INT REFERENCES users(user_id),   -- NULL until the admin gives the order to a shipper
    created_at       TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Products in an order. Name and price are copied at checkout.
-- So a later price change or a renamed product does not change old orders and receipts.
-- Deleting an order deletes its lines (CASCADE).
CREATE TABLE order_items (
    order_item_id SERIAL PRIMARY KEY,
    order_id      INT          NOT NULL REFERENCES orders(order_id) ON DELETE CASCADE,
    product_id    INT          NOT NULL REFERENCES products(product_id),
    product_name  VARCHAR(150) NOT NULL,                 -- copy of products.name
    unit_price    BIGINT       NOT NULL,                 -- copy of the price paid (sale price if any)
    quantity      INT          NOT NULL CHECK (quantity > 0)
);

-- Delivery tracking: one row each time the order status changes
-- Read in time order, these rows are the delivery timeline shown to the customer.
CREATE TABLE order_tracking (
    tracking_id SERIAL PRIMARY KEY,
    order_id    INT         NOT NULL REFERENCES orders(order_id) ON DELETE CASCADE,
    status      VARCHAR(15) NOT NULL,                    -- the status that was reached
    note        VARCHAR(255),                            -- text for the timeline
    created_at  TIMESTAMP   NOT NULL DEFAULT NOW()       -- when it happened
);

-- Product reviews: one review per customer per product
-- UNIQUE (product_id, user_id) stops a second review even if the Java check is skipped.
CREATE TABLE reviews (
    review_id  SERIAL PRIMARY KEY,
    product_id INT       NOT NULL REFERENCES products(product_id) ON DELETE CASCADE,
    user_id    INT       NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    rating     INT       NOT NULL CHECK (rating BETWEEN 1 AND 5),      -- 1 to 5 stars
    comment    VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (product_id, user_id)
);

-- Cooking recipes
-- Shown in the screen Hôm nay ăn gì (What should we eat today).
CREATE TABLE recipes (
    recipe_id    SERIAL PRIMARY KEY,
    title        VARCHAR(150) NOT NULL,
    description  VARCHAR(500),
    instructions TEXT         NOT NULL,   -- the cooking steps
    cook_time    INT          NOT NULL,   -- minutes
    servings     INT          NOT NULL    -- number of people
);

-- Ingredients of a recipe. product_id is NULL if the shop does not sell it.
-- ON DELETE SET NULL: if a product is ever deleted, the ingredient stays but is no longer linked.
CREATE TABLE recipe_ingredients (
    ingredient_id SERIAL PRIMARY KEY,
    recipe_id     INT          NOT NULL REFERENCES recipes(recipe_id) ON DELETE CASCADE,
    name          VARCHAR(100) NOT NULL,
    amount        VARCHAR(50)  NOT NULL,                 -- free text, e.g. 500g or 2 quả
    product_id    INT REFERENCES products(product_id) ON DELETE SET NULL
);
