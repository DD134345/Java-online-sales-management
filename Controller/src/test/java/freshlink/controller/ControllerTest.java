package freshlink.controller;

import freshlink.database.DBConnection;
import freshlink.database.DBSetup;
import freshlink.database.model.Address;
import freshlink.database.model.CartItem;
import freshlink.database.model.Category;
import freshlink.database.model.Customer;
import freshlink.database.model.Order;
import freshlink.database.model.OrderStatus;
import freshlink.database.model.PaymentMethod;
import freshlink.database.model.Product;
import freshlink.database.model.Recipe;
import freshlink.database.model.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

/** Tests of the business rules, on the test database (sample data is loaded before each test). */
class ControllerTest {

    private final AuthController auth = new AuthController();
    private final ProductController products = new ProductController();
    private final CartController cart = new CartController();
    private final OrderController orders = new OrderController();
    private final RecipeController recipes = new RecipeController();
    private final AccountController account = new AccountController();
    private final AdminController admin = new AdminController();
    private final ShipperController shipper = new ShipperController();

    @BeforeAll
    static void useTestDatabase() {
        DBConnection.useTestDatabase();
    }

    @BeforeEach
    void resetData() throws Exception {
        DBSetup.run();
        Session.logout();
    }

    @Test
    void passwordHashMatchesSampleData() {
        assertEquals(64, PasswordUtil.hash("x", PasswordUtil.newSalt()).length());
        assertTrue(PasswordUtil.check("Admin@123",
                "e6a2db3bc2db60eea0ccb1c6917e84cc28ec9c899c6b81997f0f45ffd8c083c1", "a1f3c9e27b4d8e60f2a5b7c913d4e6f8"));
    }

    @Test
    void loginGivesTheRightKindOfUser() throws Exception {
        User u = auth.login("lan.nguyen", "Fresh@123");
        assertTrue(u instanceof Customer);
        assertTrue(u.canShop());
        assertEquals(5, u.getScreens().length);
        assertEquals("ADMIN", auth.login("admin", "Admin@123").getRole());
        assertFalse(auth.login("shipper1", "Ship@123").canShop());
        ShopException e = assertThrows(ShopException.class, () -> auth.login("admin", "wrong"));
        assertEquals("Sai tên đăng nhập hoặc mật khẩu", e.getMessage());
    }

    @Test
    void registerChecksTheInput() throws Exception {
        assertThrows(ShopException.class, () -> auth.register("ab", "12345678", "12345678", "A", "", "0911111111"));
        assertThrows(ShopException.class, () -> auth.register("new.user", "123", "123", "A", "", "0911111111"));
        assertThrows(ShopException.class, () -> auth.register("new.user", "12345678", "12345678", "A", "", "123"));
        assertThrows(ShopException.class, () -> auth.register("admin", "12345678", "12345678", "A", "", "0911111111"));
        auth.register("new.user", "12345678", "12345678", "Người Mới", "moi@gmail.com", "0911111111");
        assertEquals("Người Mới", auth.login("new.user", "12345678").getFullName());
    }

    @Test
    void lockedUserCannotLogin() throws Exception {
        auth.login("admin", "Admin@123");
        User hoa = admin.getUsers("hoa").get(0);
        admin.toggleUser(hoa);
        assertThrows(ShopException.class, () -> auth.login("hoa.le", "Fresh@123"));
    }

    @Test
    void overloadedSearch() throws Exception {
        assertEquals(1, products.search("ST25").size());
        Category thitHeo = products.getCategories().get(1);   // first sub-category of the first main category
        assertEquals("Thịt heo", thitHeo.getName());
        assertEquals(1, products.search("sườn", thitHeo).size());
        for (Product p : products.search(0, 10000)) {
            assertTrue(p.getFinalPrice() <= 10000);
        }
        assertThrows(ShopException.class, () -> products.search(5000, 1000));
    }

    @Test
    void onlyCustomersHaveACart() throws Exception {
        assertThrows(ShopException.class, () -> cart.getItems());   // nobody logged in
        auth.login("admin", "Admin@123");
        assertThrows(ShopException.class, () -> cart.getItems());   // an admin has no cart
    }

    @Test
    void cartChecksTheStock() throws Exception {
        auth.login("minh.tran", "Fresh@123");
        Product beef = products.getProduct(4);   // 30 in stock
        cart.add(beef, 2);
        cart.add(beef, 3);
        assertEquals(5, cart.getItems().get(0).getQuantity());
        assertThrows(ShopException.class, () -> cart.add(beef, 100));
        assertThrows(ShopException.class, () -> cart.add(products.getProduct(33), 1));   // out of stock
    }

    @Test
    void shippingFeeRule() {
        assertEquals(15000, CartController.getShippingFee(299999));
        assertEquals(0, CartController.getShippingFee(300000));
    }

    @Test
    void checkoutWithVoucher() throws Exception {
        auth.login("lan.nguyen", "Fresh@123");
        cart.add(products.getProduct(21), 2);   // Gạo ST25 2 x 185.000 = 370.000
        Address home = account.getAddresses().get(0);
        Order o = orders.checkout(home, LocalDate.now().plusDays(1), OrderController.DELIVERY_SLOTS[0],
                PaymentMethod.MOMO, "fresh50k", "Gọi trước");
        assertEquals(370000, o.getSubtotal());
        assertEquals(50000, o.getDiscount());
        assertEquals(0, o.getShippingFee());
        assertEquals(320000, o.getTotal());
        assertEquals("PAID", o.getPaymentStatus());          // online payment (simulated)
        assertTrue(cart.getItems().isEmpty());
        assertEquals(43, products.getProduct(21).getStock());
    }

    @Test
    void voucherOnlyCountsEligibleProducts() throws Exception {
        auth.login("lan.nguyen", "Fresh@123");
        cart.add(products.getProduct(20), 3);   // Táo Envy 3 x 119.000, not voucher eligible
        ArrayList<CartItem> items = cart.getItems();
        assertThrows(ShopException.class, () -> cart.checkVoucher("TUOINGON10", items));
        assertThrows(ShopException.class, () -> cart.checkVoucher("KHONGCO", items));
    }

    @Test
    void checkoutRules() throws Exception {
        auth.login("hoa.le", "Fresh@123");
        Address a = account.getAddresses().get(0);
        assertThrows(ShopException.class,
                () -> orders.checkout(a, LocalDate.now(), "08:00-10:00", PaymentMethod.COD, null, null)); // empty cart
        cart.add(products.getProduct(8), 1);
        assertThrows(ShopException.class,
                () -> orders.checkout(a, LocalDate.now().minusDays(1), "08:00-10:00", PaymentMethod.COD, null, null));
        Order o = orders.checkout(a, LocalDate.now(), "08:00-10:00", PaymentMethod.COD, "", null);
        assertEquals(38000 + 15000, o.getTotal());
        assertEquals("UNPAID", o.getPaymentStatus());
    }

    @Test
    void customerCancelsOnlyOwnEarlyOrders() throws Exception {
        auth.login("hoa.le", "Fresh@123");
        Order mine = orders.getMyOrders().get(0);   // order 4, PENDING
        orders.cancel(mine);
        assertEquals(OrderStatus.CANCELLED, orders.getMyOrders().get(0).getStatus());
        auth.login("lan.nguyen", "Fresh@123");
        for (Order o : orders.getMyOrders()) {
            if (o.getStatus() == OrderStatus.SHIPPING) {
                assertThrows(ShopException.class, () -> orders.cancel(o));
            }
        }
    }

    @Test
    void adminAndShipperMoveAnOrderToDelivered() throws Exception {
        auth.login("admin", "Admin@123");
        Order o = admin.getOrders(OrderStatus.PENDING).get(0);   // order 4 (COD)
        assertEquals(OrderStatus.CONFIRMED, admin.moveToNextStep(o));
        o = findOrder(admin.getOrders(null), o.getOrderId());
        assertEquals(OrderStatus.PACKING, admin.moveToNextStep(o));
        Order packing = findOrder(admin.getOrders(null), o.getOrderId());
        assertThrows(ShopException.class, () -> admin.moveToNextStep(packing));   // no shipper yet
        admin.assignShipper(packing, admin.getShippers().get(0));                 // Lê Văn Giao (id 5)

        auth.login("shipper1", "Ship@123");
        Order job = findOrder(shipper.getMyDeliveries(), o.getOrderId());
        shipper.pickUp(job);
        job = findOrder(shipper.getMyDeliveries(), o.getOrderId());
        shipper.delivered(job);
        auth.login("admin", "Admin@123");
        Order done = findOrder(admin.getOrders(null), o.getOrderId());
        assertEquals(OrderStatus.DELIVERED, done.getStatus());
        assertEquals("PAID", done.getPaymentStatus());
    }

    @Test
    void shipperCannotTouchOtherOrders() throws Exception {
        auth.login("shipper2", "Ship@123");
        assertTrue(shipper.getMyDeliveries().isEmpty());
        auth.login("admin", "Admin@123");
        Order other = findOrder(admin.getOrders(null), 6);
        auth.login("shipper2", "Ship@123");
        assertThrows(ShopException.class, () -> shipper.pickUp(other));
    }

    @Test
    void adminRules() throws Exception {
        assertThrows(ShopException.class, () -> admin.getAllProducts());   // not logged in
        auth.login("admin", "Admin@123");
        Product p = new Product(0, 14, "Xoài cát Hòa Lộc", "kg", 80000, 90000L, 10, "Tiền Giang", null, true, true);
        assertThrows(ShopException.class, () -> admin.saveProduct(p));   // sale price > price
        admin.saveProduct(new Product(0, 14, "Xoài cát Hòa Lộc", "kg", 80000, 70000L, 10, "Tiền Giang", null, true, true));
        assertEquals(1, products.search("Xoài").size());
        admin.addVoucher("noel2026", "Giảm 20.000đ", "FIXED", 20000, 0, null,
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(30), 100);
        assertThrows(ShopException.class, () -> admin.addVoucher("NOEL2026", "x", "FIXED", 1, 0, null,
                LocalDateTime.now(), LocalDateTime.now().plusDays(1), null));
        assertThrows(ShopException.class, () -> admin.toggleUser(Session.getUser()));   // cannot lock himself
        assertFalse(admin.getLowStockProducts().isEmpty());
    }

    @Test
    void recipeIngredientsGoIntoTheCart() throws Exception {
        auth.login("minh.tran", "Fresh@123");
        Recipe canhChua = recipes.search("Canh chua").get(0);
        ArrayList<String> added = recipes.addIngredientsToCart(canhChua);
        assertEquals(5, added.size());              // me chua and bạc hà are not sold
        assertEquals(5, cart.getItems().size());
    }

    @Test
    void addressesAndReceipt() throws Exception {
        auth.login("minh.tran", "Fresh@123");
        assertThrows(ShopException.class, () -> account.addAddress("A", "12", "x", "x", "x", "x", false));
        account.addAddress("Trần Văn Minh", "0987654321", "1 Lê Lợi", "Bến Nghé", "Quận 1", "TP. Hồ Chí Minh", true);
        assertEquals("1 Lê Lợi", account.getAddresses().get(0).getStreet());
        File f = File.createTempFile("receipt", ".txt");
        orders.exportReceipt(orders.getMyOrders().get(0), f);
        assertTrue(Files.readString(f.toPath()).contains("TỔNG CỘNG"));
        f.delete();
    }

    @Test
    void reviewOnlyReceivedProducts() throws Exception {
        auth.login("minh.tran", "Fresh@123");
        assertTrue(products.canReview(products.getProduct(11)));     // received in order 2
        assertFalse(products.canReview(products.getProduct(1)));     // never bought
        products.addReview(products.getProduct(11), 5, "Rau tươi");
        assertFalse(products.canReview(products.getProduct(11)));
        assertThrows(ShopException.class, () -> products.addReview(products.getProduct(1), 5, ""));
    }

    private static Order findOrder(ArrayList<Order> list, int id) {
        for (Order o : list) {
            if (o.getOrderId() == id) {
                return o;
            }
        }
        throw new AssertionError("order " + id + " not found");
    }
}
