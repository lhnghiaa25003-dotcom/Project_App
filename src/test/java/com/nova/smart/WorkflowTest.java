package com.nova.smart;

import static com.nova.smart.util.Rules.*;

import static org.junit.jupiter.api.Assertions.*;

import com.nova.smart.config.Database;
import com.nova.smart.model.CartItem;
import com.nova.smart.model.Session;
import com.nova.smart.service.AuthService;
import com.nova.smart.service.CatalogService;
import com.nova.smart.service.InventoryService;
import com.nova.smart.service.ReportService;
import com.nova.smart.service.SalesService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;

/** Integration tests exercise actual JDBC transactions and service permissions. */
class WorkflowTest {
    String mysqlSchema;
    Database db;
    AuthService auth;
    CatalogService catalog;
    InventoryService inventory;
    SalesService sales;
    ReportService reports;
    Session admin, sp, im, sm;

    @BeforeEach
    void setup() {
        String mysqlUrl = System.getProperty("nova.test.mysqlUrl");
        if (mysqlUrl == null) {
            db =
                    new Database(
                            "jdbc:h2:mem:n"
                                    + UUID.randomUUID()
                                    + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000");
        } else {
            mysqlSchema = "nova_test_" + UUID.randomUUID().toString().replace("-", "");
            try (var connection = java.sql.DriverManager.getConnection(mysqlUrl, "root", "");
                    var statement = connection.createStatement()) {
                statement.execute("CREATE DATABASE " + mysqlSchema + " CHARACTER SET utf8mb4");
            } catch (Exception error) {
                throw new IllegalStateException(error);
            }
            db = new Database(mysqlUrl + mysqlSchema + "?serverTimezone=Asia/Ho_Chi_Minh");
        }
        db.initialize();
        auth = new AuthService(db);
        catalog = new CatalogService(db);
        inventory = new InventoryService(db);
        sales = new SalesService(db);
        reports = new ReportService(db);
        admin = auth.login("admin", "Nova@12345");
        sp = auth.login("sales", "Nova@12345");
        im = auth.login("inventory", "Nova@12345");
        sm = auth.login("manager", "Nova@12345");
    }

    @org.junit.jupiter.api.AfterEach
    void close() {
        if (mysqlSchema != null) {
            if (!mysqlSchema.matches("nova_test_[a-f0-9]{32}")) {
                throw new IllegalStateException("Invalid test schema");
            }
            try (var connection =
                            java.sql.DriverManager.getConnection(
                                    System.getProperty("nova.test.mysqlUrl"), "root", "");
                    var statement = connection.createStatement()) {
                statement.execute("DROP DATABASE " + mysqlSchema);
            } catch (Exception error) {
                throw new IllegalStateException(error);
            }
        }
    }

    BigDecimal n(String value) {
        return new BigDecimal(value);
    }

    BigDecimal stock(long product) {
        return inventory.inventory(im).stream()
                .filter(r -> id(r, "product_id") == product)
                .map(r -> decimal(r.get("stock")))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    long sale(long product, String quantity) {
        return sales.checkout(
                sp, List.of(new CartItem(product, n(quantity))), "CASH", n("10000000"));
    }

    long line(long invoice) {
        return id(sales.invoiceLines(sp, invoice).getFirst(), "invoice_line_id");
    }

    long receipt(String delivered, String damaged) {
        return inventory.saveReceipt(
                im,
                null,
                1,
                LocalDate.now(),
                List.of(
                        new InventoryService.ReceiptLine(
                                1,
                                n(delivered),
                                n(delivered),
                                n(damaged),
                                n("20000"),
                                "TEST",
                                LocalDate.now(),
                                LocalDate.now().plusDays(20))));
    }

    Map<String, Object> product(String code) {
        return new HashMap<>(
                Map.of(
                        "product_code",
                        code,
                        "barcode",
                        "893" + code,
                        "name",
                        "Test product",
                        "category_id",
                        1L,
                        "unit_id",
                        1L,
                        "current_price",
                        n("10000"),
                        "status",
                        "ACTIVE"));
    }

    ReportService.Filter filter(Long product, Long unit) {
        return new ReportService.Filter(
                LocalDate.now().minusDays(40),
                LocalDate.now().plusDays(2),
                product,
                null,
                unit,
                null,
                45,
                10);
    }

    @Test
    void firstRunCreatesOnlyOneAdministrator() {
        Database empty =
                new Database(
                        "jdbc:h2:mem:first"
                                + UUID.randomUUID()
                                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                        false);
        empty.initialize();
        AuthService setup = new AuthService(empty);
        assertFalse(setup.hasAccounts());
        setup.createInitialAdmin("owner", "Owner", "OwnerPass@123");
        assertTrue(setup.hasAccounts());
        assertEquals("AD", setup.login("owner", "OwnerPass@123").role());
        assertThrows(
                IllegalArgumentException.class,
                () -> setup.createInitialAdmin("another", "Other", "OtherPass@123"));
    }

    @Test
    void authenticatesFourRolesAndAuditsFailure() {
        assertEquals("AD", admin.role());
        assertEquals("SP", sp.role());
        assertEquals("IM", im.role());
        assertEquals("SM", sm.role());
        assertThrows(IllegalArgumentException.class, () -> auth.login("admin", "wrong"));
        assertEquals(
                1,
                db.<Integer>read(
                                d ->
                                        d.list("SELECT * FROM login_events WHERE result='FAILED'")
                                                .size())
                        .intValue());
    }

    @Test
    void servicesRejectWrongRoleAndAnonymous() {
        assertThrows(IllegalArgumentException.class, () -> catalog.list(sp, "products"));
        assertThrows(IllegalArgumentException.class, () -> inventory.inventory(admin));
        assertThrows(IllegalArgumentException.class, () -> sales.products(im));
        assertThrows(
                IllegalArgumentException.class, () -> reports.report(sp, "best", filter(null, 1L)));
        assertThrows(IllegalArgumentException.class, () -> inventory.inventory(null));
    }

    @Test
    void lockedAccountCannotUseExistingSession() {
        db.tx(
                d -> {
                    d.run("UPDATE users SET status='LOCKED' WHERE user_id=?", sp.userId());
                    return null;
                });
        assertThrows(IllegalArgumentException.class, () -> auth.login("sales", "Nova@12345"));
        assertThrows(IllegalArgumentException.class, () -> sales.products(sp));
    }

    @Test
    void lastAdminCannotBeDeletedOrDemoted() {
        assertThrows(
                IllegalArgumentException.class,
                () -> catalog.delete(admin, "users", admin.userId()));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        catalog.save(
                                admin,
                                "users",
                                admin.userId(),
                                Map.of(
                                        "username",
                                        "admin",
                                        "full_name",
                                        "Admin",
                                        "role_id",
                                        2L,
                                        "status",
                                        "ACTIVE"),
                                "",
                                List.of()));
    }

    @Test
    void passwordResetInvalidatesOldPassword() {
        catalog.resetPassword(admin, sp.userId(), "NewPass@123");
        assertThrows(IllegalArgumentException.class, () -> auth.login("sales", "Nova@12345"));
        assertEquals("SP", auth.login("sales", "NewPass@123").role());
        assertTrue(
                catalog.list(admin, "users").stream()
                        .noneMatch(r -> r.containsKey("password_hash")));
    }

    @Test
    void masterRecordsValidateAndPreserveHistory() {
        long product = catalog.save(admin, "products", null, product("TEST"), "", List.of());
        assertThrows(
                IllegalArgumentException.class,
                () -> catalog.save(admin, "products", null, product("TEST"), "", List.of()));
        catalog.delete(admin, "products", product);
        assertTrue(
                catalog.list(admin, "products").stream()
                        .noneMatch(r -> id(r, "product_id") == product));
        catalog.delete(admin, "products", 1);
        assertEquals(
                "INACTIVE",
                catalog.list(admin, "products").stream()
                        .filter(r -> id(r, "product_id") == 1)
                        .findFirst()
                        .orElseThrow()
                        .get("status"));
    }

    @Test
    void usedUnitsAndCategoriesBecomeInactive() {
        catalog.delete(admin, "units", 1);
        catalog.delete(admin, "categories", 1);
        assertEquals(
                "INACTIVE",
                catalog.list(admin, "units").stream()
                        .filter(r -> id(r, "unit_id") == 1)
                        .findFirst()
                        .orElseThrow()
                        .get("status"));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        catalog.save(
                                admin,
                                "units",
                                2L,
                                Map.of(
                                        "unit_code",
                                        "KG",
                                        "name",
                                        "kg",
                                        "quantity_type",
                                        "INTEGER",
                                        "status",
                                        "ACTIVE"),
                                "",
                                List.of()));
    }

    @Test
    void effectivePriceTimeUsesDatabaseMillisecondPrecision() {
        LocalDateTime requested = LocalDateTime.now().minusSeconds(2).withNano(999999999);
        catalog.changePrice(admin, 3, n("9000"), requested);
        var row =
                db.read(
                        dao ->
                                dao.one(
                                        "SELECT changed_at FROM price_history WHERE product_id=3"
                                            + " ORDER BY changed_at DESC LIMIT 1"));
        assertEquals(
                requested.truncatedTo(java.time.temporal.ChronoUnit.MILLIS),
                ((java.sql.Timestamp) row.get("changed_at")).toLocalDateTime());
        assertEquals(
                0,
                decimal(
                                sales.products(sp).stream()
                                        .filter(r -> id(r, "product_id") == 3)
                                        .findFirst()
                                        .orElseThrow()
                                        .get("current_price"))
                        .compareTo(n("9000")));
    }

    @Test
    void priceChangesKeepOldInvoiceAndRespectFutureEffectiveTime() {
        long invoice = sale(3, "1");
        catalog.changePrice(admin, 3, n("9000"), LocalDateTime.now());
        assertEquals(
                0,
                sales.products(sp).stream()
                        .filter(r -> id(r, "product_id") == 3)
                        .map(r -> decimal(r.get("current_price")))
                        .findFirst()
                        .orElseThrow()
                        .compareTo(n("9000")));
        assertEquals(
                0,
                decimal(sales.invoiceLines(sp, invoice).getFirst().get("unit_price"))
                        .compareTo(n("6000")));
        catalog.changePrice(admin, 3, n("12000"), LocalDateTime.now().plusDays(1));
        assertEquals(
                0,
                decimal(
                                sales.products(sp).stream()
                                        .filter(r -> id(r, "product_id") == 3)
                                        .findFirst()
                                        .orElseThrow()
                                        .get("current_price"))
                        .compareTo(n("9000")));
        assertFalse(reports.report(admin, "price", filter(3L, null)).isEmpty());
    }

    @Test
    void quoteDoesNotDeductAndMergesCartAndAppliesPromotion() {
        var rows = sales.quote(sp, List.of(new CartItem(1, n("1")), new CartItem(1, n("2"))));
        assertEquals(1, rows.size());
        assertEquals(0, decimal(rows.getFirst().get("net_amount")).compareTo(n("94500")));
        assertEquals(0, stock(1).compareTo(n("98")));
    }

    @Test
    void saleRejectsInsufficientMoneyOversellFractionalPiecesAndInvalidCard() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sales.checkout(sp, List.of(new CartItem(1, n("1"))), "CASH", n("1")));
        assertThrows(IllegalArgumentException.class, () -> sale(1, "99"));
        assertThrows(IllegalArgumentException.class, () -> sale(1, "0.5"));
        assertThrows(
                IllegalArgumentException.class,
                () -> sales.checkout(sp, List.of(new CartItem(3, n("1"))), "CARD", n("10000")));
        assertTrue(sales.invoices(sp).isEmpty());
        assertEquals(0, stock(1).compareTo(n("98")));
    }

    @Test
    void weightedSaleAndInvoiceSnapshots() {
        long invoice = sale(2, "0.125");
        var row = sales.invoiceLines(sp, invoice).getFirst();
        assertEquals(0, decimal(row.get("net_amount")).compareTo(n("4000")));
        assertEquals(0, stock(2).compareTo(n("97.875")));
    }

    @Test
    void fefoUsesEarliestExpiryAndRejectsExpiredStock() {
        long receipt = receipt("5", "0");
        inventory.confirmReceipt(im, receipt);
        long invoice = sale(1, "3");
        var allocation =
                db.read(
                        d ->
                                d.one(
                                        "SELECT b.batch_code FROM sale_allocations a JOIN batches b"
                                            + " ON b.batch_id=a.batch_id WHERE invoice_line_id=?",
                                        line(invoice)));
        assertEquals("LO-DEMO-1", allocation.get("batch_code"));
        inventory.editBatch(
                im, 1, "EXPIRED", LocalDate.now().minusDays(3), LocalDate.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> sale(1, "6"));
        assertEquals(
                0,
                decimal(
                                sales.products(sp).stream()
                                        .filter(r -> id(r, "product_id") == 1)
                                        .findFirst()
                                        .orElseThrow()
                                        .get("available"))
                        .compareTo(n("5")));
    }

    @Test
    void cancellationRestoresOnceAndPreservesInvoice() {
        long invoice = sale(3, "3");
        sales.cancel(sp, invoice, "Sai hóa đơn");
        assertEquals(0, stock(3).compareTo(n("98")));
        assertThrows(IllegalArgumentException.class, () -> sales.cancel(sp, invoice, "Lặp"));
        assertEquals("CANCELLED", sales.invoices(sp).getFirst().get("status"));
    }

    @Test
    void returnDraftEditDeleteDoNotChangeMoneyOrStock() {
        long invoice = sale(3, "3");
        long slip = sales.saveReturn(sp, null, line(invoice), n("1"), "Đổi ý", "SELLABLE");
        sales.saveReturn(sp, slip, line(invoice), n("2"), "Đổi ý", "DAMAGED");
        assertEquals(0, stock(3).compareTo(n("95")));
        sales.deleteReturn(sp, slip);
        assertTrue(sales.returns(sp).isEmpty());
    }

    @Test
    void returnRefundUsesDiscountAndOnlyRestocksGoodItems() {
        long invoice = sale(1, "3");
        long slip = sales.saveReturn(sp, null, line(invoice), n("1"), "Hoàn hàng", "SELLABLE");
        assertEquals(0, sales.confirmReturn(sp, slip).compareTo(n("31500")));
        assertEquals(0, stock(1).compareTo(n("96")));
        assertThrows(IllegalArgumentException.class, () -> sales.confirmReturn(sp, slip));
        assertThrows(IllegalArgumentException.class, () -> sales.cancel(sp, invoice, "Sai"));
        long damaged = sales.saveReturn(sp, null, line(invoice), n("2"), "Hỏng", "DAMAGED");
        sales.confirmReturn(sp, damaged);
        assertEquals(0, stock(1).compareTo(n("96")));
        assertThrows(
                IllegalArgumentException.class,
                () -> sales.saveReturn(sp, null, line(invoice), n("1"), "Vượt", "SELLABLE"));
    }

    @Test
    void cancelledInvoiceRejectsDraftReturnConfirmation() {
        long invoice = sale(3, "2");
        long slip = sales.saveReturn(sp, null, line(invoice), n("1"), "Lý do", "SELLABLE");
        sales.cancel(sp, invoice, "Sai");
        assertThrows(IllegalArgumentException.class, () -> sales.confirmReturn(sp, slip));
    }

    @Test
    void proportionalRefundsAbsorbRoundingRemainder() {
        long invoice = sale(2, "0.003");
        long line = line(invoice);
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < 3; i++) {
            long slip = sales.saveReturn(sp, null, line, n("0.001"), "Lý do", "SELLABLE");
            total = total.add(sales.confirmReturn(sp, slip));
        }
        assertEquals(
                0,
                total.compareTo(
                        decimal(sales.invoiceLines(sp, invoice).getFirst().get("net_amount"))));
    }

    @Test
    void expiredReturnsAreNotRestocked() {
        long invoice = sale(3, "2");
        inventory.editBatch(
                im, 3, "OLD", LocalDate.now().minusDays(2), LocalDate.now().minusDays(1));
        long slip = sales.saveReturn(sp, null, line(invoice), n("1"), "Lý do", "SELLABLE");
        sales.confirmReturn(sp, slip);
        assertEquals(0, stock(3).compareTo(n("96")));
        assertEquals(
                "EXPIRED",
                db.read(
                                d ->
                                        d.one(
                                                "SELECT condition_status FROM return_allocations"
                                                        + " WHERE return_id=?",
                                                slip))
                        .get("condition_status"));
    }

    @Test
    void receiptDraftEditDeleteAndConfirmOnce() {
        long receipt = receipt("10", "2");
        assertEquals(0, stock(1).compareTo(n("98")));
        inventory.confirmReceipt(im, receipt);
        assertEquals(0, stock(1).compareTo(n("106")));
        assertThrows(IllegalArgumentException.class, () -> inventory.confirmReceipt(im, receipt));
        assertThrows(IllegalArgumentException.class, () -> inventory.deleteReceipt(im, receipt));
        long draft = receipt("3", "0");
        inventory.deleteReceipt(im, draft);
        assertEquals(0, stock(1).compareTo(n("106")));
    }

    @Test
    void receiptRejectsInvalidDamageAndInactiveSupplier() {
        assertThrows(IllegalArgumentException.class, () -> receipt("2", "3"));
        catalog.delete(im, "suppliers", 1);
        assertThrows(IllegalArgumentException.class, () -> receipt("3", "0"));
    }

    @Test
    void countAdjustsExactlyOnceAndNeedsReason() {
        long count = inventory.saveCount(im, null, 1, n("90"), "");
        assertThrows(IllegalArgumentException.class, () -> inventory.confirmCount(im, count));
        inventory.saveCount(im, count, 1, n("90"), "Chênh lệch đếm");
        inventory.confirmCount(im, count);
        assertEquals(0, stock(1).compareTo(n("90")));
        assertThrows(IllegalArgumentException.class, () -> inventory.confirmCount(im, count));
        assertThrows(IllegalArgumentException.class, () -> inventory.deleteCount(im, count));
    }

    @Test
    void staleStockCountIsRejected() {
        long count = inventory.saveCount(im, null, 1, n("90"), "Đếm");
        sale(1, "1");
        assertThrows(IllegalArgumentException.class, () -> inventory.confirmCount(im, count));
        assertEquals(0, stock(1).compareTo(n("97")));
    }

    @Test
    void writeoffRespectsBalanceAndBatchDates() {
        inventory.writeoff(im, 1, n("2"), "DAMAGED", "Bao bì hỏng");
        assertEquals(0, stock(1).compareTo(n("96")));
        assertThrows(
                IllegalArgumentException.class,
                () -> inventory.writeoff(im, 1, n("97"), "DAMAGED", "Hỏng"));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        inventory.editBatch(
                                im, 1, "X", LocalDate.now(), LocalDate.now().minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> inventory.deleteBatch(im, 1));
    }

    /** TC-125, TC-126: chỉ xóa lô chưa có biến động kho và chưa nằm trong phiếu kiểm kê. */
    @Test
    void onlyUnusedBatchCanBeDeleted() {
        long unused = db.tx(LoadUnusedBatch::load);
        int batches = inventory.inventory(im).size();
        int movements = inventory.movements(im).size();
        assertEquals(unused, (long) db.tx(LoadUnusedBatch::load), "Chạy lại không tạo thêm lô");
        assertThrows(IllegalArgumentException.class, () -> inventory.deleteBatch(sp, unused));

        long count = inventory.saveCount(im, null, unused, null, "");
        var counted =
                assertThrows(
                        IllegalArgumentException.class, () -> inventory.deleteBatch(im, unused));
        assertTrue(counted.getMessage().contains("phiếu kiểm kê"), counted.getMessage());
        inventory.deleteCount(im, count);

        inventory.deleteBatch(im, unused);
        assertEquals(batches - 1, inventory.inventory(im).size());
        assertEquals(movements, inventory.movements(im).size());

        var used =
                assertThrows(IllegalArgumentException.class, () -> inventory.deleteBatch(im, 1));
        assertTrue(used.getMessage().contains("giao dịch kho"), used.getMessage());
        assertEquals(batches - 1, inventory.inventory(im).size());
        assertEquals(movements, inventory.movements(im).size());
    }

    @Test
    void promotionsValidateAndHistoricalDiscountsStayFixed() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        catalog.save(
                                sm,
                                "promotions",
                                null,
                                Map.of(
                                        "name",
                                        "Bad",
                                        "discount_type",
                                        "PERCENT",
                                        "discount_value",
                                        n("101"),
                                        "starts_at",
                                        LocalDateTime.now(),
                                        "ends_at",
                                        LocalDateTime.now().plusDays(1),
                                        "min_quantity",
                                        n("1"),
                                        "status",
                                        "ACTIVE"),
                                "",
                                List.of(1L)));
        long invoice = sale(1, "1");
        catalog.delete(sm, "promotions", 1);
        assertEquals(
                0,
                decimal(sales.invoiceLines(sp, invoice).getFirst().get("discount_amount"))
                        .compareTo(n("3500")));
        assertEquals("INACTIVE", catalog.list(sm, "promotions").getFirst().get("status"));
    }

    @Test
    void reportDataMatchesConfirmedRecordsAndUnits() {
        long receipt = receipt("100", "10");
        var before = reports.report(im, "damage", filter(null, null));
        assertTrue(
                before.stream()
                        .filter(r -> decimal(r.get("delivered")).signum() > 0)
                        .allMatch(r -> text(r, "assessment").contains("ĐẠT")));
        inventory.confirmReceipt(im, receipt);
        assertTrue(
                reports.report(im, "damage", filter(1L, null)).stream()
                        .anyMatch(r -> text(r, "assessment").equals("KHÔNG ĐẠT > 5%")));
        assertFalse(reports.report(im, "received", filter(null, null)).isEmpty());
        assertFalse(reports.report(im, "supplier", filter(null, null)).isEmpty());
        assertFalse(
                reports.report(
                                im,
                                "expiry",
                                new ReportService.Filter(
                                        LocalDate.now(),
                                        LocalDate.now().plusDays(2),
                                        null,
                                        null,
                                        null,
                                        null,
                                        45,
                                        10))
                        .isEmpty());
        long invoice = sale(3, "3");
        long slip = sales.saveReturn(sp, null, line(invoice), n("1"), "Trả", "DAMAGED");
        sales.confirmReturn(sp, slip);
        assertEquals(
                0,
                decimal(reports.report(sm, "best", filter(3L, 1L)).getFirst().get("value"))
                        .compareTo(n("2")));
        assertThrows(
                IllegalArgumentException.class,
                () -> reports.report(sm, "best", filter(null, null)));
    }

    @Test
    void failedMultiLineSaleRollsBackWholeTransaction() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        sales.checkout(
                                sp,
                                List.of(new CartItem(3, n("2")), new CartItem(1, n("1000"))),
                                "CASH",
                                n("10000000")));
        assertEquals(0, stock(3).compareTo(n("98")));
        assertTrue(sales.invoices(sp).isEmpty());
    }

    @Test
    void concurrentSalesCannotOversell() throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var results =
                    executor.invokeAll(
                            List.of(
                                    () -> {
                                        try {
                                            sale(3, "80");
                                            return true;
                                        } catch (IllegalArgumentException error) {
                                            return false;
                                        }
                                    },
                                    () -> {
                                        try {
                                            sale(3, "80");
                                            return true;
                                        } catch (IllegalArgumentException error) {
                                            return false;
                                        }
                                    }));
            long successes = 0;
            for (var result : results) {
                if (Boolean.TRUE.equals(result.get())) {
                    successes++;
                }
            }
            assertEquals(1, successes);
            assertEquals(0, stock(3).compareTo(n("18")));
        }
    }

    @Test
    void ledgerDatabaseConstraintsRejectDuplicateSourceAndMultipleSources() {
        assertThrows(
                RuntimeException.class,
                () ->
                        db.tx(
                                d -> {
                                    d.run(
                                            "INSERT INTO"
                                                + " stock_movements(batch_id,performed_by,movement_type,quantity_delta,receipt_line_id)"
                                                + " VALUES (1,3,'RECEIPT',98,1)");
                                    return null;
                                }));
        assertThrows(
                RuntimeException.class,
                () ->
                        db.tx(
                                d -> {
                                    d.run(
                                            "INSERT INTO"
                                                + " stock_movements(batch_id,performed_by,movement_type,quantity_delta,receipt_line_id,writeoff_id)"
                                                + " VALUES (1,3,'RECEIPT',1,1,999)");
                                    return null;
                                }));
    }

    /** Form 10, TC-127 và TC-128: tồn thực tế và tồn bán được theo sản phẩm, lô, danh mục. */
    @Test
    void stockLevelsSeparateSaleableStockAndFilterByBatch() {
        inventory.confirmReceipt(im, receipt("5", "0"));
        long expired =
                inventory.inventory(im).stream()
                        .mapToLong(r -> id(r, "batch_id"))
                        .max()
                        .orElseThrow();
        inventory.editBatch(
                im, expired, "OLD", LocalDate.now().minusDays(9), LocalDate.now().minusDays(1));
        var product = reports.stockLevels(im, new ReportService.StockFilter(1L, null, null, null));
        assertEquals(0, total(product, "stock").compareTo(n("103")));
        assertEquals(0, total(product, "sellable").compareTo(n("98")));
        var batch = reports.stockLevels(im, new ReportService.StockFilter(null, null, expired, null));
        assertEquals(1, batch.size());
        assertEquals(0, total(batch, "stock").compareTo(n("5")));
        assertTrue(
                reports.stockLevels(im, new ReportService.StockFilter(1L, 2L, null, null)).isEmpty());
        assertTrue(
                reports.stockLevels(im, new ReportService.StockFilter(null, null, null, 2L)).stream()
                        .allMatch(r -> id(r, "unit_id") == 2));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        reports.stockLevels(
                                sm, new ReportService.StockFilter(null, null, null, null)));
    }

    /** Form 10, TC-183 đến TC-186: doanh thu trừ tiền hoàn, bỏ hóa đơn hủy và phiếu trả nháp. */
    @Test
    void netRevenueDeductsConfirmedRefundsOnly() {
        long invoice = sale(1, "3");
        sales.cancel(sp, sale(3, "2"), "Sai");
        BigDecimal paid = n("94500");
        assertEquals(0, total(revenue(1L, "DAY"), "net_revenue").compareTo(paid));
        long slip = sales.saveReturn(sp, null, line(invoice), n("1"), "Trả", "SELLABLE");
        assertEquals(0, total(revenue(1L, "DAY"), "net_revenue").compareTo(paid));
        sales.confirmReturn(sp, slip);
        for (String interval : List.of("DAY", "WEEK", "MONTH")) {
            var rows = revenue(null, interval);
            assertEquals(1, rows.size());
            assertEquals(0, total(rows, "sales").compareTo(paid));
            assertEquals(0, total(rows, "refunds").compareTo(n("31500")));
            assertEquals(0, total(rows, "net_revenue").compareTo(n("63000")));
        }
        assertTrue(revenue(3L, "DAY").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> revenue(null, "YEAR"));
    }

    private List<Map<String, Object>> revenue(Long product, String interval) {
        return reports.netRevenue(
                sm,
                new ReportService.RevenueFilter(
                        LocalDate.now().minusDays(1), LocalDate.now(), product, null, interval));
    }

    private BigDecimal total(List<Map<String, Object>> rows, String key) {
        return rows.stream().map(r -> decimal(r.get(key))).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Form 10, TC-129 đến TC-131: chia khoảng hạn dùng và tách hàng đã hết hạn. */
    @Test
    void expiryAlertsGroupBatchesByInterval() {
        var rows =
                reports.report(
                        im,
                        "expiry",
                        new ReportService.Filter(
                                LocalDate.now(), LocalDate.now(), 1L, null, null, null, 30, 10));
        assertEquals("0-7", rows.getFirst().get("interval"));
        inventory.editBatch(im, 1, "X", LocalDate.now().minusDays(9), LocalDate.now().plusDays(8));
        assertEquals("8-14", expiryInterval(30));
        assertEquals("8-10", expiryInterval(10));
        inventory.editBatch(im, 1, "X", LocalDate.now().minusDays(9), LocalDate.now().minusDays(1));
        assertEquals("EXPIRED", expiryInterval(30));
    }

    private Object expiryInterval(int days) {
        return reports.report(
                        im,
                        "expiry",
                        new ReportService.Filter(
                                LocalDate.now(), LocalDate.now(), 1L, null, null, null, days, 10))
                .getFirst()
                .get("interval");
    }

    /** Form 10, TC-023, TC-024 và TC-029: khóa rồi mở lại tài khoản. */
    @Test
    void accountCanBeLockedAndReactivatedButNotTheLastAdmin() {
        catalog.toggleAccount(admin, sp.userId());
        assertThrows(IllegalArgumentException.class, () -> auth.login("sales", "Nova@12345"));
        catalog.toggleAccount(admin, sp.userId());
        assertEquals("SP", auth.login("sales", "Nova@12345").role());
        assertThrows(
                IllegalArgumentException.class,
                () -> catalog.toggleAccount(admin, admin.userId()));
    }

    /** Form 10, TC-056 và TC-102: mã vạch bắt buộc, sổ biến động ghi chứng từ nguồn. */
    @Test
    void barcodeIsRequiredAndMovementsNameTheirSource() {
        var product = product("NOBAR");
        product.remove("barcode");
        assertThrows(
                IllegalArgumentException.class,
                () -> catalog.save(admin, "products", null, product, "", List.of()));
        long invoice = sale(1, "1");
        var latest = inventory.movements(im).getFirst();
        assertEquals(
                sales.invoices(sp).stream()
                        .filter(r -> id(r, "invoice_id") == invoice)
                        .findFirst()
                        .orElseThrow()
                        .get("invoice_code"),
                latest.get("source"));
    }

    @Test
    void chartKeepsOnePointForEachRepeatedLabel() {
        assertEquals(
                List.of("17:04", "17:04 (2)", "17:05", "17:04 (3)"),
                com.nova.smart.util.ChartLabels.unique(
                        List.of("17:04", "17:04", "17:05", "17:04")));
    }

    /** Form 10, TC-065 đến TC-067: mọi sản phẩm, mỗi sản phẩm một dãy giá riêng. */
    @Test
    void priceHistoryKeepsEachProductSeparate() {
        var at = java.time.LocalDateTime.now().minusMinutes(5);
        catalog.changePrice(admin, 1, n("40000"), at);
        catalog.changePrice(admin, 1, n("38000"), at.plusSeconds(10));
        LocalDate today = LocalDate.now();
        var all = reports.priceHistory(admin, today, today, null);
        var one = reports.priceHistory(admin, today, today, 1L);
        assertTrue(all.stream().map(r -> r.get("product_code")).distinct().count() > 1);
        assertEquals(
                List.of("40000", "38000"),
                one.stream().skip(one.size() - 2).map(r -> r.get("value").toString()).toList());
        assertEquals(one, all.stream().filter(r -> id(r, "product_id") == 1).toList());
        assertThrows(
                IllegalArgumentException.class,
                () -> reports.priceHistory(admin, today, today.minusDays(1), null));
        assertThrows(
                IllegalArgumentException.class, () -> reports.priceHistory(im, today, today, null));
    }

    /** Form 10, TC-097, TC-129 đến TC-130 và UC09.2: lọc theo lô, theo đơn vị và số phiếu. */
    @Test
    void receivingAndExpiryReportsFilterByBatchAndUnit() {
        LocalDate today = LocalDate.now();
        long receipt = receipt("20", "2");
        inventory.confirmReceipt(im, receipt);
        long batch =
                inventory.inventory(im).stream().mapToLong(r -> id(r, "batch_id")).max().orElseThrow();
        var received =
                reports.report(
                        im,
                        "received",
                        new ReportService.Filter(
                                today, today, null, null, null, null, 30, 10, batch));
        assertEquals(1, received.size());
        assertEquals(0, total(received, "value").compareTo(n("18")));
        var history =
                reports.report(
                        im,
                        "supplier",
                        new ReportService.Filter(
                                today, today, null, null, null, null, 30, 10, batch));
        assertEquals(1, history.getFirst().get("receipt_count"));
        assertTrue(history.getFirst().get("receipt_code").toString().startsWith("PN-"));
        for (long unit : new long[] {1, 2}) {
            assertTrue(
                    reports
                            .report(
                                    im,
                                    "expiry",
                                    new ReportService.Filter(
                                            today, today, null, null, unit, null, 9999, 10))
                            .stream()
                            .allMatch(r -> id(r, "unit_id") == unit));
        }
    }

    /** Form 10, TC-186: hóa đơn đã hủy không để lại sản phẩm nào trong bảng xếp hạng. */
    @Test
    void cancelledSalesDoNotAppearInTheRanking() {
        sales.cancel(sp, sale(1, "3"), "Sai");
        assertTrue(reports.report(sm, "best", filter(1L, 1L)).isEmpty());
    }

    /** Form 2A, 3.10.3 và 3.10.6: lưu phiếu trước khi đếm, nhưng phải có số đếm mới xác nhận. */
    @Test
    void countCanBeSavedBeforeCountingButNotConfirmed() {
        long count = inventory.saveCount(im, null, 1, null, "");
        assertThrows(IllegalArgumentException.class, () -> inventory.confirmCount(im, count));
        inventory.saveCount(im, count, 1, n("97"), "Thiếu một");
        inventory.confirmCount(im, count);
        assertEquals(0, stock(1).compareTo(n("97")));
    }

    /** Form 10, TC-151 và TC-152: số còn được trả, đơn giá hoàn và hóa đơn đã hủy. */
    @Test
    void returnEligibilityShowsRemainingQuantityAndRefundPrice() {
        long line = line(sale(1, "5"));
        sales.confirmReturn(sp, sales.saveReturn(sp, null, line, n("2"), "Trả", "SELLABLE"));
        var eligible = sales.returnEligibility(sp, line);
        assertEquals(0, decimal(eligible.get("returnable")).compareTo(n("3")));
        assertEquals(0, decimal(eligible.get("unit_refund")).compareTo(n("31500")));
        long cancelled = sale(3, "1");
        sales.cancel(sp, cancelled, "Sai");
        assertThrows(
                IllegalArgumentException.class,
                () -> sales.returnEligibility(sp, line(cancelled)));
    }

    /** Form 10, TC-169 và TC-171: danh sách khuyến mãi có mã và sản phẩm áp dụng. */
    @Test
    void promotionListNamesItsProducts() {
        var row = catalog.list(sm, "promotions").getFirst();
        assertTrue(row.get("promotion_code").toString().matches("PR\\d{3,}"));
        assertFalse(row.get("products").toString().isBlank());
    }

    /** Form 2A, 3.4.3: danh mục đã ngừng thì sản phẩm cũ vẫn sửa được, sản phẩm mới thì không. */
    @Test
    void productKeepsItsDeactivatedCategory() {
        long id = catalog.save(admin, "products", null, product("KEEP"), "", List.of());
        catalog.delete(admin, "categories", 1);
        var values = product("KEEP");
        values.put("name", "Renamed");
        catalog.save(admin, "products", id, values, "", List.of());
        assertThrows(
                IllegalArgumentException.class,
                () -> catalog.save(admin, "products", null, product("NEW"), "", List.of()));
    }

    /** Form 2A, 3.11.1: lọc lô theo tình trạng. */
    @Test
    void batchesReportTheirStatus() {
        assertEquals("SELLABLE", inventory.inventory(im).getFirst().get("batch_status"));
        inventory.editBatch(im, 1, "X", LocalDate.now().minusDays(9), LocalDate.now().minusDays(1));
        assertEquals("EXPIRED", inventory.inventory(im).getFirst().get("batch_status"));
        inventory.writeoff(im, 1, stock(1), "EXPIRED", "Bỏ");
        assertEquals("EMPTY", inventory.inventory(im).getFirst().get("batch_status"));
    }
}
