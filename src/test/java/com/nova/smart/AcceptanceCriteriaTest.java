package com.nova.smart;

import static com.nova.smart.util.Rules.*;

import static org.junit.jupiter.api.Assertions.*;

import com.nova.smart.model.CartItem;
import com.nova.smart.service.InventoryService;
import com.nova.smart.service.ReportService;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** One service-level acceptance scenario for each item in Form 02B (1–60). */
class AcceptanceCriteriaTest {
    @TestFactory
    Stream<DynamicTest> acceptanceCriteria() {
        return IntStream.rangeClosed(1, 60)
                .mapToObj(
                        number ->
                                DynamicTest.dynamicTest(
                                        "AC" + String.format("%02d", number),
                                        () -> verify(number)));
    }

    private void verify(int number) {
        WorkflowTest f = new WorkflowTest();
        f.setup();
        try {
            switch (number) {
                case 1 -> {
                    assertEquals("AD", f.auth.login("admin", "Nova@12345").role());
                    assertThrows(
                            IllegalArgumentException.class, () -> f.auth.login("admin", "bad"));
                }
                case 2 -> {
                    var p =
                            f.sales.products(f.sp).stream()
                                    .filter(r -> text(r, "product_code").equals("SP003"))
                                    .findFirst()
                                    .orElseThrow();
                    assertEquals("893000000102", p.get("barcode"));
                    assertEquals(0, decimal(p.get("available")).compareTo(f.n("98")));
                }
                case 3 -> {
                    var q =
                            f.sales.quote(
                                    f.sp,
                                    List.of(new CartItem(3, f.n("1")), new CartItem(3, f.n("2"))));
                    assertEquals(0, decimal(q.getFirst().get("quantity")).compareTo(f.n("3")));
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> f.sales.quote(f.sp, List.of(new CartItem(3, f.n("99")))));
                }
                case 4 -> {
                    f.sales.quote(f.sp, List.of(new CartItem(3, f.n("2"))));
                    assertEquals(0, f.stock(3).compareTo(f.n("98")));
                    assertThrows(
                            IllegalArgumentException.class,
                            () ->
                                    f.sales.checkout(
                                            f.sp,
                                            List.of(new CartItem(3, f.n("2"))),
                                            "CASH",
                                            f.n("1")));
                }
                case 5 -> {
                    long id = f.sale(3, "2");
                    assertFalse(f.sales.invoices(f.sp).isEmpty());
                    assertEquals(0, f.stock(3).compareTo(f.n("96")));
                    assertEquals(
                            0,
                            decimal(f.sales.invoiceLines(f.sp, id).getFirst().get("unit_price"))
                                    .compareTo(f.n("6000")));
                }
                case 6 -> {
                    long id = f.sale(3, "2");
                    assertEquals(1, f.sales.invoiceLines(f.sp, id).size());
                    assertNotNull(f.sales.invoices(f.sp).getFirst().get("invoice_code"));
                }
                case 7 -> f.cancellationRestoresOnceAndPreservesInvoice();
                case 8 -> {
                    long id = f.sale(3, "3");
                    assertEquals(
                            0,
                            decimal(f.sales.invoiceLines(f.sp, id).getFirst().get("returnable"))
                                    .compareTo(f.n("3")));
                }
                case 9 -> {
                    long id = f.sale(3, "3");
                    f.sales.saveReturn(f.sp, null, f.line(id), f.n("1"), "Đổi ý", "SELLABLE");
                    assertEquals("DRAFT", f.sales.returns(f.sp).getFirst().get("status"));
                    assertEquals(0, f.stock(3).compareTo(f.n("95")));
                }
                case 10 -> f.returnDraftEditDeleteDoNotChangeMoneyOrStock();
                case 11 -> f.returnDraftEditDeleteDoNotChangeMoneyOrStock();
                case 12 -> f.returnRefundUsesDiscountAndOnlyRestocksGoodItems();
                case 13 -> {
                    long id = f.sale(3, "2");
                    long r =
                            f.sales.saveReturn(
                                    f.sp, null, f.line(id), f.n("1"), "Đổi ý", "DAMAGED");
                    f.sales.confirmReturn(f.sp, r);
                    var row = f.sales.returns(f.sp).getFirst();
                    assertNotNull(row.get("invoice_code"));
                    assertEquals(0, decimal(row.get("refund_amount")).compareTo(f.n("6000")));
                }
                case 14 -> {
                    f.receipt("10", "1");
                    assertEquals(0, f.stock(1).compareTo(f.n("98")));
                }
                case 15 -> {
                    long r = f.receipt("10", "1");
                    f.inventory.saveReceipt(
                            f.im,
                            r,
                            1,
                            LocalDate.now(),
                            List.of(
                                    new InventoryService.ReceiptLine(
                                            1,
                                            f.n("20"),
                                            f.n("20"),
                                            f.n("0"),
                                            f.n("20000"),
                                            "EDIT",
                                            null,
                                            null)));
                    assertEquals(
                            0,
                            decimal(
                                            f.inventory
                                                    .receiptLines(f.im, r)
                                                    .getFirst()
                                                    .get("delivered_qty"))
                                    .compareTo(f.n("20")));
                    assertEquals(0, f.stock(1).compareTo(f.n("98")));
                }
                case 16 -> {
                    long r = f.receipt("10", "1");
                    f.inventory.deleteReceipt(f.im, r);
                    assertTrue(
                            f.inventory.receipts(f.im).stream()
                                    .noneMatch(row -> id(row, "receipt_id") == r));
                }
                case 17 -> f.receiptDraftEditDeleteAndConfirmOnce();
                case 18 -> {
                    long r = f.receipt("10", "1");
                    assertTrue(
                            f.inventory.receipts(f.im).stream()
                                    .anyMatch(row -> id(row, "receipt_id") == r));
                    assertFalse(f.inventory.receiptLines(f.im, r).isEmpty());
                }
                case 19 -> {
                    long s = supplier(f, "NEW");
                    assertThrows(IllegalArgumentException.class, () -> supplier(f, "NEW"));
                    assertTrue(
                            f.catalog.list(f.im, "suppliers").stream()
                                    .anyMatch(r -> id(r, "supplier_id") == s));
                }
                case 20 -> {
                    long s = supplier(f, "NEW");
                    f.catalog.delete(f.im, "suppliers", s);
                    assertTrue(
                            f.catalog.options(f.im, "suppliers").stream()
                                    .noneMatch(r -> id(r, "id") == s));
                }
                case 21 -> {
                    f.catalog.delete(f.im, "suppliers", 1);
                    assertEquals(
                            "INACTIVE",
                            f.catalog.list(f.im, "suppliers").stream()
                                    .filter(r -> id(r, "supplier_id") == 1)
                                    .findFirst()
                                    .orElseThrow()
                                    .get("status"));
                }
                case 22 -> {
                    assertFalse(f.catalog.list(f.im, "suppliers").isEmpty());
                    assertFalse(f.inventory.receipts(f.im).isEmpty());
                }
                case 23 -> {
                    assertEquals(8, f.inventory.inventory(f.im).size());
                    assertThrows(
                            IllegalArgumentException.class, () -> f.inventory.inventory(f.admin));
                }
                case 24 -> {
                    f.inventory.saveCount(f.im, null, 1, f.n("90"), "Đếm");
                    assertEquals(0, f.stock(1).compareTo(f.n("98")));
                }
                case 25 -> {
                    long c = f.inventory.saveCount(f.im, null, 1, f.n("90"), "Đếm");
                    f.inventory.saveCount(f.im, c, 1, f.n("95"), "Đếm lại");
                    assertEquals(
                            0,
                            decimal(f.inventory.counts(f.im).getFirst().get("actual_qty"))
                                    .compareTo(f.n("95")));
                }
                case 26 -> {
                    long c = f.inventory.saveCount(f.im, null, 1, f.n("90"), "Đếm");
                    f.inventory.deleteCount(f.im, c);
                    assertTrue(f.inventory.counts(f.im).isEmpty());
                }
                case 27 -> f.countAdjustsExactlyOnceAndNeedsReason();
                case 28 -> f.writeoffRespectsBalanceAndBatchDates();
                case 29 -> {
                    f.inventory.editBatch(
                            f.im, 1, "CORRECT", LocalDate.now(), LocalDate.now().plusDays(5));
                    assertEquals(
                            "CORRECT", f.inventory.inventory(f.im).getFirst().get("supplier_lot"));
                    assertThrows(
                            IllegalArgumentException.class, () -> f.inventory.deleteBatch(f.im, 1));
                }
                case 30 -> {
                    f.sale(3, "2");
                    assertFalse(f.inventory.movements(f.im).isEmpty());
                    assertTrue(
                            f.inventory.inventory(f.im).stream()
                                    .anyMatch(r -> r.get("expires_on") != null));
                }
                case 31 -> {
                    var rows = f.reports.report(f.im, "damage", f.filter(null, null));
                    assertTrue(
                            rows.stream()
                                    .anyMatch(r -> text(r, "assessment").equals("Chưa đánh giá")));
                    assertTrue(
                            rows.stream()
                                    .anyMatch(
                                            r -> decimal(r.get("value")).compareTo(f.n("2")) == 0));
                }
                case 32 -> {
                    var before = f.reports.report(f.im, "received", f.filter(1L, null));
                    f.receipt("10", "1");
                    var after = f.reports.report(f.im, "received", f.filter(1L, null));
                    assertEquals(before, after);
                }
                case 33 -> {
                    var rows = f.reports.report(f.im, "supplier", f.filter(null, null));
                    assertEquals(1, ((Number) rows.getFirst().get("receipt_count")).intValue());
                    assertTrue(decimal(rows.getFirst().get("purchase_value")).signum() > 0);
                }
                case 34 -> {
                    var filter =
                            new ReportService.Filter(
                                    LocalDate.now(),
                                    LocalDate.now(),
                                    null,
                                    null,
                                    null,
                                    null,
                                    10,
                                    10);
                    var rows = f.reports.report(f.im, "expiry", filter);
                    assertEquals(1, rows.size());
                    assertEquals("SẮP HẾT HẠN", rows.getFirst().get("condition"));
                }
                case 35 -> {
                    long p = promotion(f, "TEST", 10);
                    assertThrows(IllegalArgumentException.class, () -> promotion(f, "BAD", 101));
                    assertTrue(
                            f.catalog.list(f.sm, "promotions").stream()
                                    .anyMatch(r -> id(r, "promotion_id") == p));
                }
                case 36 -> {
                    long invoice = f.sale(1, "1");
                    long p = promotion(f, "BIGGER", 20);
                    assertEquals(
                            0,
                            decimal(
                                            f.sales
                                                    .invoiceLines(f.sp, invoice)
                                                    .getFirst()
                                                    .get("discount_amount"))
                                    .compareTo(f.n("3500")));
                }
                case 37 -> f.promotionsValidateAndHistoricalDiscountsStayFixed();
                case 38 -> {
                    assertFalse(f.catalog.list(f.sm, "promotions").isEmpty());
                    assertEquals(List.of(1L), f.catalog.promotionProducts(f.sm, 1));
                }
                case 39 -> {
                    long inv = f.sale(3, "3");
                    long r =
                            f.sales.saveReturn(
                                    f.sp, null, f.line(inv), f.n("1"), "Đổi ý", "SELLABLE");
                    f.sales.confirmReturn(f.sp, r);
                    assertEquals(
                            0,
                            decimal(
                                            f.reports
                                                    .report(f.sm, "best", f.filter(3L, 1L))
                                                    .getFirst()
                                                    .get("value"))
                                    .compareTo(f.n("2")));
                }
                case 40 -> {
                    long u = user(f, "newuser");
                    assertThrows(IllegalArgumentException.class, () -> user(f, "newuser"));
                    assertEquals("SP", f.auth.login("newuser", "Password@123").role());
                    assertTrue(
                            f.catalog.list(f.admin, "users").stream()
                                    .noneMatch(r -> r.containsKey("password_hash")));
                }
                case 41 -> f.lockedAccountCannotUseExistingSession();
                case 42 -> f.lastAdminCannotBeDeletedOrDemoted();
                case 43 -> {
                    assertEquals(4, f.catalog.list(f.admin, "users").size());
                    assertFalse(
                            f.catalog
                                    .list(f.admin, "users")
                                    .getFirst()
                                    .containsKey("password_hash"));
                }
                case 44 -> f.servicesRejectWrongRoleAndAnonymous();
                case 45 -> f.passwordResetInvalidatesOldPassword();
                case 46 -> {
                    category(f, "NEW");
                    assertThrows(IllegalArgumentException.class, () -> category(f, "NEW"));
                }
                case 47 -> {
                    long c = category(f, "NEW");
                    f.catalog.save(
                            f.admin,
                            "categories",
                            c,
                            Map.of("category_code", "NEW", "name", "Edited", "status", "ACTIVE"),
                            "",
                            List.of());
                    assertTrue(
                            f.catalog.list(f.admin, "categories").stream()
                                    .anyMatch(r -> text(r, "name").equals("Edited")));
                }
                case 48 -> {
                    f.catalog.delete(f.admin, "categories", 1);
                    assertTrue(
                            f.catalog.list(f.admin, "categories").stream()
                                    .anyMatch(r -> text(r, "status").equals("INACTIVE")));
                }
                case 49 -> assertFalse(f.catalog.list(f.admin, "categories").isEmpty());
                case 50 -> {
                    unit(f, "NEW");
                    assertThrows(IllegalArgumentException.class, () -> unit(f, "NEW"));
                }
                case 51 -> f.usedUnitsAndCategoriesBecomeInactive();
                case 52 -> {
                    f.catalog.delete(f.admin, "units", 1);
                    assertTrue(
                            f.catalog.list(f.admin, "units").stream()
                                    .anyMatch(r -> text(r, "status").equals("INACTIVE")));
                }
                case 53 -> assertEquals(2, f.catalog.list(f.admin, "units").size());
                case 54 -> f.masterRecordsValidateAndPreserveHistory();
                case 55 -> {
                    f.catalog.delete(f.admin, "products", 1);
                    assertTrue(
                            f.sales.products(f.sp).stream()
                                    .noneMatch(r -> id(r, "product_id") == 1));
                }
                case 56 -> f.masterRecordsValidateAndPreserveHistory();
                case 57 -> assertEquals(8, f.catalog.list(f.admin, "products").size());
                case 58 -> f.priceChangesKeepOldInvoiceAndRespectFutureEffectiveTime();
                case 59 -> {
                    f.catalog.changePrice(f.admin, 3, f.n("7000"), LocalDateTime.now());
                    var rows = f.reports.report(f.admin, "price", f.filter(3L, null));
                    assertTrue(
                            rows.stream()
                                    .anyMatch(
                                            r ->
                                                    decimal(r.get("value")).compareTo(f.n("7000"))
                                                            == 0));
                }
                case 60 -> {
                    var rows = f.reports.report(f.admin, "price", f.filter(3L, null));
                    assertFalse(rows.isEmpty());
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> f.reports.report(f.admin, "price", f.filter(null, null)));
                }
                default -> fail("Unknown criterion");
            }
        } finally {
            f.close();
        }
    }

    private long supplier(WorkflowTest f, String code) {
        return f.catalog.save(
                f.im,
                "suppliers",
                null,
                Map.of(
                        "supplier_code",
                        code,
                        "name",
                        "Test",
                        "phone",
                        "0123456789",
                        "address",
                        "Cần Thơ",
                        "status",
                        "ACTIVE"),
                "",
                List.of());
    }

    private long category(WorkflowTest f, String code) {
        return f.catalog.save(
                f.admin,
                "categories",
                null,
                Map.of("category_code", code, "name", "Test", "status", "ACTIVE"),
                "",
                List.of());
    }

    private long unit(WorkflowTest f, String code) {
        return f.catalog.save(
                f.admin,
                "units",
                null,
                Map.of(
                        "unit_code",
                        code,
                        "name",
                        "Test",
                        "quantity_type",
                        "INTEGER",
                        "status",
                        "ACTIVE"),
                "",
                List.of());
    }

    private long user(WorkflowTest f, String username) {
        return f.catalog.save(
                f.admin,
                "users",
                null,
                Map.of(
                        "username",
                        username,
                        "full_name",
                        "Test",
                        "role_id",
                        2L,
                        "status",
                        "ACTIVE"),
                "Password@123",
                List.of());
    }

    private long promotion(WorkflowTest f, String name, int percent) {
        return f.catalog.save(
                f.sm,
                "promotions",
                null,
                Map.of(
                        "name",
                        name,
                        "discount_type",
                        "PERCENT",
                        "discount_value",
                        f.n("" + percent),
                        "starts_at",
                        LocalDateTime.now().minusDays(1),
                        "ends_at",
                        LocalDateTime.now().plusDays(1),
                        "min_quantity",
                        f.n("1"),
                        "status",
                        "ACTIVE"),
                "",
                List.of(1L));
    }
}
