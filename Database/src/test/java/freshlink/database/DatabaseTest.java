package freshlink.database;

import freshlink.database.dao.CartDAO;
import freshlink.database.dao.OrderDAO;
import freshlink.database.dao.ProductDAO;
import freshlink.database.dao.RecipeDAO;
import freshlink.database.dao.ReviewDAO;
import freshlink.database.dao.UserDAO;
import freshlink.database.dao.VoucherDAO;
import freshlink.database.model.Address;
import freshlink.database.model.Admin;
import freshlink.database.model.CartItem;
import freshlink.database.model.Customer;
import freshlink.database.model.Order;
import freshlink.database.model.OrderItem;
import freshlink.database.model.OrderStatus;
import freshlink.database.model.PaymentMethod;
import freshlink.database.model.PercentVoucher;
import freshlink.database.model.Product;
import freshlink.database.model.Review;
import freshlink.database.model.Shipper;
import freshlink.database.model.User;
import freshlink.database.model.Voucher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests of the Database tier on the test database freshlink_test (sample data is loaded before each test).
 *
 * JUnit 5 unit tests (13 tests). Each test follows the pattern
 *   arrange (prepare data) -> act (call a DAO method) -> assert (check the result with assertXxx).
 * Because @BeforeEach reloads schema.sql + seed.sql, every test starts from the same known data,
 * so the expected numbers below (e.g. 6 users, 22 categories) come from seed.sql.
 * The real database freshlink is never touched: DBConnection.useTestDatabase() switches to freshlink_test.
 */
class DatabaseTest {

    // one object of every DAO under test
    private final UserDAO userDAO = new UserDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final CartDAO cartDAO = new CartDAO();
    private final VoucherDAO voucherDAO = new VoucherDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final ReviewDAO reviewDAO = new ReviewDAO();
    private final RecipeDAO recipeDAO = new RecipeDAO();

    /** Runs once before all tests: every DAO now connects to freshlink_test. */
    @BeforeAll
    static void useTestDatabase() {
        DBConnection.useTestDatabase();
    }

    /** Runs before EACH test: drop and create all tables, then insert the sample data again. */
    @BeforeEach
    void resetData() throws Exception {
        DBSetup.run();
    }

    /** Polymorphism: a row with role ADMIN / CUSTOMER / SHIPPER becomes the matching subclass of User. */
    @Test
    void usersBecomeTheRightSubclass() throws Exception {
        // instanceof checks the real class of the object returned as type User
        assertTrue(userDAO.findByUsername("admin") instanceof Admin);
        // upper case still finds "lan.nguyen" (LOWER in the SQL)
        assertTrue(userDAO.findByUsername("LAN.NGUYEN") instanceof Customer);
        assertTrue(userDAO.findByUsername("shipper1") instanceof Shipper);
        // unknown name -> null
        assertNull(userDAO.findByUsername("nobody"));
        // seed data: 2 shippers, 6 users in total
        assertEquals(2, userDAO.findByRole("SHIPPER").size());
        assertEquals(6, userDAO.findAll().size());
    }

    /** INSERT ... RETURNING gives an id; the role is taken from the subclass; locking works; search works. */
    @Test
    void insertUserAndLockIt() throws Exception {
        // arrange: a new customer object (hash and salt are dummy values in this test)
        User u = new Customer(0, "test.user", "h", "s", "Test User", null, "0911111111", true);
        // act: save it
        int id = userDAO.insert(u);
        // assert: read back as CUSTOMER, the phone is now taken
        assertEquals("CUSTOMER", userDAO.findById(id).getRole());
        assertTrue(userDAO.phoneExists("0911111111"));
        // lock the account and check it is locked
        assertTrue(userDAO.setActive(id, false));
        assertFalse(userDAO.findById(id).isActive());
        // search by part of the username
        assertEquals(1, userDAO.search("test.u").size());
    }

    /** Only one default address per user; a user cannot delete another user's address. */
    @Test
    void addressesKeepOneDefault() throws Exception {
        // user 2 (lan.nguyen) has 2 addresses in the seed data; the default one is listed first
        ArrayList<Address> list = userDAO.getAddresses(2);
        assertEquals(2, list.size());
        assertTrue(list.get(0).isDefault());
        // make the second address the default -> it moves to the top of the list
        int second = list.get(1).getAddressId();
        userDAO.setDefaultAddress(2, second);
        assertEquals(second, userDAO.getAddresses(2).get(0).getAddressId());
        assertFalse(userDAO.deleteAddress(3, second));   // another user cannot delete it
        assertTrue(userDAO.deleteAddress(2, second));    // the owner can
    }

    /** Category tree, products of a main category (with sub-categories), search filters, hot deals, low stock. */
    @Test
    void productsCategoriesAndSearch() throws Exception {
        // 22 categories; the first one in the tree order is a main category
        assertEquals(22, productDAO.getCategories().size());
        assertTrue(productDAO.getCategories().get(0).isMainCategory());
        assertEquals(9, productDAO.findByCategory(1).size());          // main category 1 = 4 sub-categories
        // keyword search: only one product contains "ST25" (rice)
        assertEquals(1, productDAO.search("ST25").size());
        // empty keyword + category filter 7
        assertEquals(3, productDAO.search("", 7, 0, Long.MAX_VALUE).size()); // Thịt heo
        assertFalse(productDAO.getSaleProducts().isEmpty());
        assertEquals(33, productDAO.getLowStock(0).get(0).getProductId());   // snack has 0 left
    }

    /** Insert and read a product, stock may not become negative, hidden products are not found. */
    @Test
    void insertUpdateAndStock() throws Exception {
        // arrange + act: a new product with 5 in stock ("Rau dền" = amaranth, "Bó" = bunch)
        Product p = new Product(0, 11, "Rau dền", "Bó 300g", 10000, null, 5, "Việt Nam", null, true, true);
        int id = productDAO.insert(p);
        assertEquals("Rau dền", productDAO.findById(id).getName());
        // +10 works (5 -> 15), -100 is refused
        assertTrue(productDAO.changeStock(id, 10));
        assertFalse(productDAO.changeStock(id, -100));                // would be negative
        assertEquals(15, productDAO.findById(id).getStock());
        // hide it -> the shop search does not show it any more
        assertTrue(productDAO.setActive(id, false));
        assertTrue(productDAO.search("Rau dền").isEmpty());           // hidden products are not found
    }

    /** Adding the same product twice adds the quantities (ON CONFLICT ... DO UPDATE). */
    @Test
    void cartAddsQuantities() throws Exception {
        // customer 3 adds product 1 twice: 2 + 1
        cartDAO.addToCart(3, 1, 2);
        cartDAO.addToCart(3, 1, 1);
        assertEquals(3, cartDAO.getQuantity(3, 1));
        // still ONE line in the cart, priced with the sale price 45.900đ
        ArrayList<CartItem> cart = cartDAO.getCart(3);
        assertEquals(1, cart.size());
        assertEquals(45900 * 3, cart.get(0).getLineTotal());          // sale price is used
        // clear() empties the cart
        cartDAO.clear(3);
        assertTrue(cartDAO.getCart(3).isEmpty());
    }

    /** The factory makes the right Voucher subclass and the discount rules (max, expiry, limit) work. */
    @Test
    void vouchersArePercentOrFixed() throws Exception {
        // lower case code still found; it is a PercentVoucher
        Voucher v = voucherDAO.findByCode("tuoingon10");
        assertTrue(v instanceof PercentVoucher);
        assertEquals(20000, v.getDiscount(200000));                   // 10%
        assertEquals(30000, v.getDiscount(900000));                   // at most 30.000đ
        // FixedVoucher: always 50.000đ
        assertEquals(50000, voucherDAO.findByCode("FRESH50K").getDiscount(300000));
        // check(...) returns an error text (not null) when the voucher cannot be used
        assertNotNull(voucherDAO.findByCode("TET2026").check(100000));  // expired
        assertNotNull(voucherDAO.findByCode("VIP100K").check(600000));  // no uses left
    }

    /** Checkout saves the order, takes stock, empties the cart and writes the first tracking step. */
    @Test
    void placeOrderIsOneTransaction() throws Exception {
        // arrange: customer 4 puts 1 bag of rice in the cart and the cart lines become order items
        cartDAO.addToCart(4, 21, 1);   // Gạo ST25, stock 45
        ArrayList<OrderItem> items = new ArrayList<>();
        for (CartItem c : cartDAO.getCart(4)) {
            items.add(new OrderItem(c));
        }
        Order o = new Order(4, "Lê Thị Hoa", "0933221100", "Bình Dương", LocalDate.now().plusDays(1),
                "08:00-10:00", PaymentMethod.COD, null);
        o.setAmounts(185000, 0, 15000);
        // act: place the order
        int id = orderDAO.placeOrder(o, items);
        // assert: every step of the transaction happened
        Order saved = orderDAO.findById(id);
        assertEquals(200000, saved.getTotal());                       // 185.000 + 15.000 shipping
        assertEquals(OrderStatus.PENDING, saved.getStatus());
        assertEquals(44, productDAO.findById(21).getStock());        // 45 - 1
        assertTrue(cartDAO.getCart(4).isEmpty());
        assertEquals(1, orderDAO.getTracking(id).size());
    }

    /** Rollback: when one product has not enough stock, NOTHING of the order is saved. */
    @Test
    void notEnoughStockSavesNothing() throws Exception {
        // arrange: remember the number of orders, then try to buy 1000 of a product with 30 left
        int ordersBefore = orderDAO.findAll().size();
        ArrayList<OrderItem> items = new ArrayList<>();
        items.add(new OrderItem(0, 0, 4, "Thăn bò Úc", 119000, 1000));   // only 30 left
        Order o = new Order(2, "Lan", "0912345678", "Q7", LocalDate.now(), "08:00-10:00", PaymentMethod.MOMO, null);
        o.setAmounts(119000000, 0, 0);
        // act + assert: our own exception is thrown (lambda = the code that should throw)
        assertThrows(CheckoutException.class, () -> orderDAO.placeOrder(o, items));
        // the order row inserted in step 1 was undone, and the stock is unchanged
        assertEquals(ordersBefore, orderDAO.findAll().size());          // rollback
        assertEquals(30, productDAO.findById(4).getStock());
    }

    /** Cancelling an order puts its products back into stock. */
    @Test
    void cancelGivesStockBack() throws Exception {
        Order o = orderDAO.findById(4);                                 // PENDING, 1 x Trứng gà ta
        int stock = productDAO.findById(8).getStock();
        orderDAO.updateStatus(o, OrderStatus.CANCELLED, "Khách hủy");   // "customer cancelled"
        assertEquals(OrderStatus.CANCELLED, orderDAO.findById(4).getStatus());
        assertEquals(stock + 1, productDAO.findById(8).getStock());
    }

    /** A COD order becomes PAID when delivered; shipper list and shipper assignment work. */
    @Test
    void deliveringCodMarksPaidAndShipperList() throws Exception {
        // shipper 5 has two open orders in the seed data
        assertEquals(2, orderDAO.findByShipper(5).size());              // orders 3 and 6
        // move order 6 step by step to DELIVERED (re-read it each time to get the new status)
        Order o = orderDAO.findById(6);
        orderDAO.updateStatus(o, OrderStatus.PACKING, null);
        orderDAO.updateStatus(orderDAO.findById(6), OrderStatus.SHIPPING, null);
        orderDAO.updateStatus(orderDAO.findById(6), OrderStatus.DELIVERED, null);
        // cash on delivery -> paid now
        assertEquals("PAID", orderDAO.findById(6).getPaymentStatus());
        // give order 4 to shipper 6
        assertTrue(orderDAO.assignShipper(4, 6));
        assertEquals(6, orderDAO.findById(4).getShipperId());
    }

    /** Only buyers of a delivered product may review it, and only once. */
    @Test
    void reviewsOnlyAfterDelivery() throws Exception {
        assertFalse(reviewDAO.canReview(2, 1));      // already reviewed
        assertTrue(reviewDAO.canReview(2, 25));      // delivered, not reviewed yet
        assertFalse(reviewDAO.canReview(4, 8));      // order not delivered
        // add a 4-star review ("Ngon" = "tasty") and read it back with the average
        reviewDAO.addReview(new Review(25, 2, null, 4, "Ngon", null));
        assertEquals(1, reviewDAO.getReviews(25).size());
        assertEquals(4.0, reviewDAO.getAverageRating(25), 0.001);   // 0.001 = allowed rounding error for doubles
    }

    /** Recipes: list, search, ingredients, and recipes that use a product. */
    @Test
    void recipesAndIngredients() throws Exception {
        assertEquals(4, recipeDAO.findAll().size());
        assertEquals(1, recipeDAO.search("canh").size());          // "canh" = soup
        assertEquals(6, recipeDAO.getIngredients(1).size());
        assertEquals(3, recipeDAO.findByProduct(25).size());      // nước mắm is in 3 recipes
    }
}
