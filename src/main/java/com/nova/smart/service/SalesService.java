package com.nova.smart.service;

import static com.nova.smart.service.InventoryService.balance;
import static com.nova.smart.service.InventoryService.draft;
import static com.nova.smart.service.InventoryService.localDate;
import static com.nova.smart.service.InventoryService.lockBatch;
import static com.nova.smart.service.InventoryService.movement;
import static com.nova.smart.util.Rules.check;
import static com.nova.smart.util.Rules.code;
import static com.nova.smart.util.Rules.decimal;
import static com.nova.smart.util.Rules.id;
import static com.nova.smart.util.Rules.money;
import static com.nova.smart.util.Rules.quantity;
import static com.nova.smart.util.Rules.required;
import static com.nova.smart.util.Rules.text;

import com.nova.smart.config.Database;
import com.nova.smart.dao.Sql;
import com.nova.smart.dao.StoreDao;
import com.nova.smart.model.CartItem;
import com.nova.smart.model.Session;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Sales, FEFO batch allocation, invoice reversal and proportional refunds. */
public final class SalesService {
    private final Database database;

    public SalesService(Database database) {
        this.database = database;
    }

    public List<Map<String, Object>> products(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    var rows = dao.list(Sql.SELECT_PRODUCTS_6);
                    for (var row : rows) {
                        long product = id(row, "product_id");
                        row.put("current_price", price(dao, product, LocalDateTime.now()));
                        row.put("available", available(dao, product));
                    }
                    return rows;
                });
    }

    static BigDecimal price(StoreDao dao, long product, LocalDateTime at) {
        var rows = dao.list(Sql.SELECT_PRICE_HISTORY_7, product, at);
        return rows.isEmpty()
                ? decimal(dao.one(Sql.SELECT_PRODUCTS_8, product).get("current_price"))
                : decimal(rows.getFirst().get("new_price"));
    }

    static BigDecimal available(StoreDao dao, long product) {
        return decimal(dao.one(Sql.SELECT_BATCHES_9, product).get("qty"));
    }

    public List<Map<String, Object>> quote(Session session, List<CartItem> cart) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    return calculate(dao, cart);
                });
    }

    private static List<Map<String, Object>> calculate(StoreDao dao, List<CartItem> cart) {
        check(cart != null && !cart.isEmpty(), "Giỏ hàng đang trống.");
        Map<Long, BigDecimal> merged = new LinkedHashMap<>();
        for (CartItem item : cart) {
            check(item.quantity() != null && item.quantity().signum() > 0, "Số lượng phải > 0.");
            merged.merge(item.productId(), item.quantity(), BigDecimal::add);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (var item : merged.entrySet()) {
            long pid = item.getKey();
            BigDecimal qty = item.getValue();
            var product = dao.one(Sql.SELECT_PRODUCTS_10, pid);
            quantity(qty, text(product, "quantity_type"));
            check(
                    available(dao, pid).compareTo(qty) >= 0,
                    "Không đủ tồn bán được: " + product.get("name"));
            BigDecimal unitPrice = price(dao, pid, now);
            BigDecimal gross = money(unitPrice.multiply(qty));
            BigDecimal discount = BigDecimal.ZERO;
            Long promotion = null;
            for (var candidate : dao.list(Sql.SELECT_PROMOTIONS_11, pid, now, now, qty)) {
                BigDecimal value = decimal(candidate.get("discount_value"));
                BigDecimal amount =
                        money(
                                text(candidate, "discount_type").equals("PERCENT")
                                        ? gross.multiply(value).divide(new BigDecimal("100"))
                                        : value.multiply(qty));
                if (amount.compareTo(gross) <= 0 && amount.compareTo(discount) > 0) {
                    discount = amount;
                    promotion = id(candidate, "promotion_id");
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("product_id", pid);
            row.put("name", product.get("name"));
            row.put("unit", product.get("unit"));
            row.put("quantity", qty);
            row.put("unit_price", unitPrice);
            row.put("gross_amount", gross);
            row.put("discount_amount", discount);
            row.put("net_amount", gross.subtract(discount));
            row.put("promotion_id", promotion);
            result.add(row);
        }
        return result;
    }

    public long checkout(Session session, List<CartItem> cart, String method, BigDecimal received) {
        return database.tx(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    var lines = calculate(dao, cart);
                    check(
                            List.of("CASH", "CARD").contains(method),
                            "Phương thức thanh toán không hợp lệ.");
                    BigDecimal subtotal = BigDecimal.ZERO;
                    BigDecimal discounts = BigDecimal.ZERO;
                    for (var line : lines) {
                        subtotal = subtotal.add(decimal(line.get("gross_amount")));
                        discounts = discounts.add(decimal(line.get("discount_amount")));
                    }
                    BigDecimal total = subtotal.subtract(discounts);
                    check(
                            received != null
                                    && received.stripTrailingZeros().scale() <= 0
                                    && received.compareTo(total) >= 0,
                            "Tiền nhận chưa đủ hoặc không phải VND nguyên.");
                    check(
                            !method.equals("CARD") || received.compareTo(total) == 0,
                            "Thanh toán thẻ phải đúng số tiền hóa đơn.");
                    long invoice =
                            dao.insert(
                                    Sql.INSERT_INVOICES_12,
                                    code("HD"),
                                    session.userId(),
                                    LocalDateTime.now(),
                                    method,
                                    subtotal,
                                    discounts,
                                    total,
                                    received,
                                    received.subtract(total));
                    for (var line : lines) {
                        long lineId =
                                dao.insert(
                                        Sql.INSERT_INVOICE_LINES_13,
                                        invoice,
                                        line.get("product_id"),
                                        line.get("promotion_id"),
                                        line.get("quantity"),
                                        line.get("unit_price"),
                                        line.get("gross_amount"),
                                        line.get("discount_amount"),
                                        line.get("net_amount"));
                        BigDecimal remaining = decimal(line.get("quantity"));
                        var batches = dao.list(Sql.SELECT_BATCHES_14, line.get("product_id"));
                        for (var batch : batches) {
                            long batchId = id(batch, "batch_id");
                            lockBatch(dao, batchId);
                            BigDecimal allocated = balance(dao, batchId).min(remaining);
                            if (allocated.signum() > 0) {
                                long allocation =
                                        dao.insert(
                                                Sql.INSERT_SALE_ALLOCATIONS_15,
                                                lineId,
                                                batchId,
                                                allocated);
                                movement(
                                        dao,
                                        batchId,
                                        session.userId(),
                                        "SALE",
                                        allocated.negate(),
                                        "sale_allocation_id",
                                        allocation);
                                remaining = remaining.subtract(allocated);
                            }
                            if (remaining.signum() == 0) {
                                break;
                            }
                        }
                        check(
                                remaining.signum() == 0,
                                "Tồn kho đã thay đổi. Giao dịch đã hủy toàn bộ.");
                    }
                    return invoice;
                });
    }

    public List<Map<String, Object>> invoices(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    return dao.list(Sql.SELECT_INVOICES_16);
                });
    }

    public List<Map<String, Object>> invoiceLines(Session session, long invoiceId) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    return dao.list(Sql.SELECT_ITEM_RETURNS_17, invoiceId);
                });
    }

    public void cancel(Session session, long invoiceId, String reason) {
        required(reason, "lý do hủy");
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    var invoice = dao.one(Sql.SELECT_INVOICES_18, invoiceId);
                    check("COMPLETED".equals(invoice.get("status")), "Hóa đơn đã hủy.");
                    check(
                            dao.list(Sql.SELECT_ITEM_RETURNS_19, invoiceId).isEmpty(),
                            "Không hủy hóa đơn đã có hàng trả xác nhận.");
                    for (var allocation : dao.list(Sql.SELECT_SALE_ALLOCATIONS_20, invoiceId)) {
                        movement(
                                dao,
                                id(allocation, "batch_id"),
                                session.userId(),
                                "CANCEL",
                                decimal(allocation.get("quantity")),
                                "sale_allocation_id",
                                allocation.get("sale_allocation_id"));
                    }
                    dao.run(
                            Sql.UPDATE_INVOICES_21,
                            LocalDateTime.now(),
                            session.userId(),
                            reason,
                            invoiceId);
                    return null;
                });
    }

    public List<Map<String, Object>> returns(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    return dao.list(Sql.SELECT_ITEM_RETURNS_22);
                });
    }

    /** Kiểm tra điều kiện trả của một dòng hóa đơn: số còn được trả và đơn giá hoàn đã giảm. */
    public Map<String, Object> returnEligibility(Session session, long lineId) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    var line = dao.one(Sql.SELECT_INVOICE_LINES_32, lineId);
                    check(
                            "COMPLETED".equals(line.get("status")),
                            "Không thể trả hàng của hóa đơn đã hủy.");
                    BigDecimal sold = decimal(line.get("quantity"));
                    BigDecimal returned =
                            decimal(dao.one(Sql.SELECT_ITEM_RETURNS_33, lineId).get("qty"));
                    check(
                            sold.compareTo(returned) > 0,
                            "Dòng này đã trả hết, không còn số lượng để trả.");
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("returnable", sold.subtract(returned));
                    result.put(
                            "unit_refund",
                            decimal(line.get("net_amount")).divide(sold, 0, RoundingMode.HALF_UP));
                    return result;
                });
    }

    public long saveReturn(
            Session session,
            Long returnId,
            long lineId,
            BigDecimal qty,
            String reason,
            String condition) {
        required(reason, "lý do trả");
        check(
                List.of("SELLABLE", "DAMAGED", "EXPIRED").contains(condition),
                "Tình trạng không hợp lệ.");
        return database.tx(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    if (returnId != null) {
                        var existing = draft(dao, "item_returns", "return_id", returnId);
                        check(
                                id(existing, "invoice_line_id") == lineId,
                                "Không đổi dòng hóa đơn gốc của phiếu trả.");
                    }
                    var line = returnable(dao, lineId, qty);
                    if (returnId == null) {
                        return dao.insert(
                                Sql.INSERT_ITEM_RETURNS_23,
                                code("TH"),
                                lineId,
                                session.userId(),
                                qty,
                                reason,
                                condition);
                    }
                    dao.run(Sql.UPDATE_ITEM_RETURNS_24, lineId, qty, reason, condition, returnId);
                    return returnId;
                });
    }

    public void deleteReturn(Session session, long returnId) {
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    draft(dao, "item_returns", "return_id", returnId);
                    dao.run(Sql.DELETE_ITEM_RETURNS_25, returnId);
                    return null;
                });
    }

    public BigDecimal confirmReturn(Session session, long returnId) {
        return database.tx(
                dao -> {
                    AuthService.require(dao, session, "SP");
                    var slip = draft(dao, "item_returns", "return_id", returnId);
                    long lineId = id(slip, "invoice_line_id");
                    BigDecimal qty = decimal(slip.get("quantity"));
                    var line = returnable(dao, lineId, qty);
                    var previous = dao.one(Sql.SELECT_ITEM_RETURNS_26, lineId);
                    BigDecimal sold = decimal(line.get("quantity"));
                    BigDecimal net = decimal(line.get("net_amount"));
                    BigDecimal refund =
                            qty.add(decimal(previous.get("qty"))).compareTo(sold) == 0
                                    ? net.subtract(decimal(previous.get("refunds")))
                                    : net.multiply(qty).divide(sold, 0, RoundingMode.HALF_UP);
                    refund = refund.min(net.subtract(decimal(previous.get("refunds"))));
                    BigDecimal remaining = qty;
                    for (var allocation : dao.list(Sql.SELECT_SALE_ALLOCATIONS_27, lineId)) {
                        long allocationId = id(allocation, "sale_allocation_id");
                        BigDecimal used =
                                decimal(
                                        dao.one(Sql.SELECT_RETURN_ALLOCATIONS_28, allocationId)
                                                .get("qty"));
                        BigDecimal allocated =
                                decimal(allocation.get("quantity")).subtract(used).min(remaining);
                        if (allocated.signum() <= 0) {
                            continue;
                        }
                        long batchId = id(allocation, "batch_id");
                        var batch = lockBatch(dao, batchId);
                        String condition = text(slip, "condition_status");
                        LocalDate expiry = localDate(batch.get("expires_on"));
                        if (condition.equals("SELLABLE")
                                && expiry != null
                                && expiry.isBefore(LocalDate.now())) {
                            condition = "EXPIRED";
                        }
                        long returnAllocation =
                                dao.insert(
                                        Sql.INSERT_RETURN_ALLOCATIONS_29,
                                        returnId,
                                        allocationId,
                                        allocated,
                                        condition);
                        if (condition.equals("SELLABLE")) {
                            movement(
                                    dao,
                                    batchId,
                                    session.userId(),
                                    "RETURN",
                                    allocated,
                                    "return_allocation_id",
                                    returnAllocation);
                        }
                        remaining = remaining.subtract(allocated);
                        if (remaining.signum() == 0) {
                            break;
                        }
                    }
                    check(remaining.signum() == 0, "Không đủ phân bổ gốc để trả.");
                    dao.run(
                            Sql.UPDATE_ITEM_RETURNS_30,
                            refund,
                            session.userId(),
                            LocalDateTime.now(),
                            returnId);
                    return refund;
                });
    }

    private static Map<String, Object> returnable(StoreDao dao, long lineId, BigDecimal qty) {
        dao.one(Sql.SELECT_INVOICE_LINES_31, lineId);
        var line = dao.one(Sql.SELECT_INVOICE_LINES_32, lineId);
        check("COMPLETED".equals(line.get("status")), "Không thể trả hàng của hóa đơn đã hủy.");
        quantity(qty, text(line, "quantity_type"));
        BigDecimal previous = decimal(dao.one(Sql.SELECT_ITEM_RETURNS_33, lineId).get("qty"));
        check(
                qty.add(previous).compareTo(decimal(line.get("quantity"))) <= 0,
                "Vượt số lượng còn được trả.");
        return line;
    }
}
