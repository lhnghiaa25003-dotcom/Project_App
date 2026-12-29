package com.nova.smart.service;

import static com.nova.smart.util.Rules.check;
import static com.nova.smart.util.Rules.decimal;
import static com.nova.smart.util.Rules.id;
import static com.nova.smart.util.Rules.money;
import static com.nova.smart.util.Rules.text;

import com.nova.smart.config.Database;
import com.nova.smart.dao.Sql;
import com.nova.smart.model.Session;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Eight reports computed from confirmed transactions, with units kept separate. */
public final class ReportService {
    private final Database database;

    public ReportService(Database database) {
        this.database = database;
    }

    public record Filter(
            LocalDate from,
            LocalDate to,
            Long productId,
            Long supplierId,
            Long unitId,
            Long categoryId,
            int days,
            int top,
            Long batchId) {
        public Filter(
                LocalDate from,
                LocalDate to,
                Long productId,
                Long supplierId,
                Long unitId,
                Long categoryId,
                int days,
                int top) {
            this(from, to, productId, supplierId, unitId, categoryId, days, top, null);
        }
    }

    /** Bộ lọc của báo cáo mức tồn kho; ô bỏ trống nghĩa là lấy tất cả. */
    public record StockFilter(Long productId, Long categoryId, Long batchId, Long unitId) {}

    /** Bộ lọc của báo cáo doanh thu thuần; interval là DAY, WEEK hoặc MONTH. */
    public record RevenueFilter(
            LocalDate from, LocalDate to, Long productId, Long categoryId, String interval) {}

    /** Giá đầu kỳ và từng lần đổi giá; productId bỏ trống thì lấy mọi sản phẩm, mỗi món một nhóm. */
    public List<Map<String, Object>> priceHistory(
            Session session, LocalDate from, LocalDate to, Long productId) {
        check(from != null && to != null && !to.isBefore(from), "Khoảng ngày không hợp lệ.");
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "AD");
                    LocalDateTime start = from.atStartOfDay();
                    LocalDateTime end = to.plusDays(1).atStartOfDay();
                    Map<Long, List<Map<String, Object>>> products = new LinkedHashMap<>();
                    for (var row : dao.list(Sql.SELECT_ALL_PRICE_CHANGES, end)) {
                        if (!matches(row, "product_id", productId)) {
                            continue;
                        }
                        var changes =
                                products.computeIfAbsent(
                                        id(row, "product_id"), key -> new ArrayList<>());
                        LocalDateTime moment =
                                ((java.sql.Timestamp) row.get("changed_at")).toLocalDateTime();
                        boolean isOpening = !moment.isAfter(start);
                        if (isOpening) {
                            // Chỉ giữ giá gần nhất trước kỳ làm giá đầu kỳ.
                            changes.clear();
                        }
                        row.put("label", (isOpening ? start : moment).toString());
                        row.put("value", row.get("new_price"));
                        changes.add(row);
                    }
                    return products.values().stream().flatMap(List::stream).toList();
                });
    }

    /** So sánh tồn thực tế với tồn bán được, mỗi lô còn hàng một dòng. */
    public List<Map<String, Object>> stockLevels(Session session, StockFilter filter) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    List<Map<String, Object>> result = new ArrayList<>();
                    for (var row : dao.list(Sql.SELECT_STOCK_LEVELS)) {
                        if (decimal(row.get("stock")).signum() > 0
                                && matches(row, "product_id", filter.productId())
                                && matches(row, "category_id", filter.categoryId())
                                && matches(row, "batch_id", filter.batchId())
                                && matches(row, "unit_id", filter.unitId())) {
                            result.add(row);
                        }
                    }
                    return result;
                });
    }

    /** Tiền bán hoàn tất trừ tiền hoàn đã xác nhận, gộp theo ngày, tuần hoặc tháng. */
    public List<Map<String, Object>> netRevenue(Session session, RevenueFilter filter) {
        check(
                filter.from() != null
                        && filter.to() != null
                        && !filter.to().isBefore(filter.from()),
                "Khoảng ngày không hợp lệ.");
        check(
                List.of("DAY", "WEEK", "MONTH").contains(filter.interval()),
                "Lựa chọn không hợp lệ.");
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SM");
                    LocalDateTime start = filter.from().atStartOfDay();
                    LocalDateTime end = filter.to().plusDays(1).atStartOfDay();
                    Map<LocalDate, Map<String, Object>> periods = new TreeMap<>();
                    addRevenue(
                            periods, dao.list(Sql.SELECT_REVENUE_SALES, start, end), filter, "sales");
                    addRevenue(
                            periods,
                            dao.list(Sql.SELECT_REVENUE_REFUNDS, start, end),
                            filter,
                            "refunds");
                    for (var period : periods.values()) {
                        period.put(
                                "net_revenue",
                                decimal(period.get("sales")).subtract(decimal(period.get("refunds"))));
                    }
                    return new ArrayList<>(periods.values());
                });
    }

    private void addRevenue(
            Map<LocalDate, Map<String, Object>> periods,
            List<Map<String, Object>> rows,
            RevenueFilter filter,
            String column) {
        for (var row : rows) {
            if (!matches(row, "product_id", filter.productId())
                    || !matches(row, "category_id", filter.categoryId())) {
                continue;
            }
            LocalDate day = InventoryService.localDate(row.get("moment"));
            LocalDate first =
                    switch (filter.interval()) {
                        case "WEEK" ->
                                day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                        case "MONTH" -> day.withDayOfMonth(1);
                        default -> day;
                    };
            var period = periods.computeIfAbsent(first, key -> newPeriod(key, filter.interval()));
            period.put(column, decimal(period.get(column)).add(decimal(row.get("amount"))));
        }
    }

    private static Map<String, Object> newPeriod(LocalDate first, String interval) {
        Map<String, Object> period = new LinkedHashMap<>();
        period.put(
                "label",
                switch (interval) {
                    case "WEEK" -> first + " – " + first.plusDays(6);
                    case "MONTH" -> first.toString().substring(0, 7);
                    default -> first.toString();
                });
        period.put("sales", BigDecimal.ZERO);
        period.put("refunds", BigDecimal.ZERO);
        return period;
    }

    private static boolean matches(Map<String, Object> row, String key, Long wanted) {
        return wanted == null || id(row, key) == wanted;
    }

    /** Khoảng bảy ngày chứa hạn dùng, ví dụ "1-7"; ngày cuối không vượt số ngày đã chọn. */
    private static String expiryInterval(long daysLeft, int days) {
        long last = Math.max(1, (daysLeft + 6) / 7) * 7;
        return (last == 7 ? 0 : last - 6) + "-" + Math.min(last, days);
    }

    public List<Map<String, Object>> report(Session session, String kind, Filter filter) {
        check(
                filter.from() != null
                        && filter.to() != null
                        && (kind.equals("expiry") || !filter.to().isBefore(filter.from())),
                "Khoảng ngày không hợp lệ.");
        check(filter.days() >= 0 && filter.top() > 0, "Số ngày phải không âm và top phải > 0.");
        return database.read(
                dao -> {
                    AuthService.require(
                            dao,
                            session,
                            kind.equals("price") ? "AD" : kind.equals("best") ? "SM" : "IM");
                    LocalDateTime start = filter.from().atStartOfDay();
                    LocalDateTime end = filter.to().plusDays(1).atStartOfDay();
                    if (kind.equals("price")) {
                        check(
                                filter.productId() != null,
                                "Chọn đúng một sản phẩm để xem lịch sử giá.");
                        List<Map<String, Object>> result = new ArrayList<>();
                        var baseline =
                                dao.list(Sql.SELECT_PRICE_HISTORY_1, filter.productId(), start);
                        if (!baseline.isEmpty()) {
                            var row = new LinkedHashMap<>(baseline.getFirst());
                            row.put("label", start.toString());
                            row.put("value", row.get("new_price"));
                            result.add(row);
                        }
                        for (var row :
                                dao.list(
                                        Sql.SELECT_PRICE_HISTORY_2,
                                        filter.productId(),
                                        start,
                                        end)) {
                            row.put("label", row.get("changed_at").toString());
                            row.put("value", row.get("new_price"));
                            result.add(row);
                        }
                        return result;
                    }
                    if (kind.equals("best")) {
                        check(
                                filter.unitId() != null,
                                "Chọn đơn vị để so sánh số lượng cùng đơn vị.");
                        var rows =
                                dao.list(
                                        Sql.SELECT_INVOICE_LINES_3,
                                        start,
                                        end,
                                        start,
                                        end,
                                        filter.unitId());
                        return rows.stream()
                                // Món không bán được cái nào trong kỳ thì không xếp hạng.
                                .filter(r -> decimal(r.get("value")).signum() != 0)
                                .filter(
                                        r ->
                                                filter.categoryId() == null
                                                        || id(r, "category_id")
                                                                == filter.categoryId())
                                .filter(
                                        r ->
                                                filter.productId() == null
                                                        || id(r, "product_id")
                                                                == filter.productId())
                                .sorted(
                                        (a, b) ->
                                                decimal(b.get("value"))
                                                        .compareTo(decimal(a.get("value"))))
                                .limit(filter.top())
                                .peek(
                                        r ->
                                                r.put(
                                                        "label",
                                                        r.get("name") + " (" + r.get("unit") + ")"))
                                .toList();
                    }
                    if (kind.equals("expiry")) {
                        var rows = InventoryService.stockRows(dao);
                        List<Map<String, Object>> result = new ArrayList<>();
                        for (var row : rows) {
                            LocalDate expiry = InventoryService.localDate(row.get("expires_on"));
                            if (decimal(row.get("stock")).signum() <= 0
                                    || expiry == null
                                    || expiry.isAfter(filter.from().plusDays(filter.days()))) {
                                continue;
                            }
                            if (filter.productId() != null
                                    && id(row, "product_id") != filter.productId()) {
                                continue;
                            }
                            if (!matches(row, "unit_id", filter.unitId())) {
                                continue;
                            }
                            row.put(
                                    "condition",
                                    expiry.isBefore(filter.from()) ? "ĐÃ HẾT HẠN" : "SẮP HẾT HẠN");
                            row.put(
                                    "interval",
                                    expiry.isBefore(filter.from())
                                            ? "EXPIRED"
                                            : expiryInterval(
                                                    ChronoUnit.DAYS.between(filter.from(), expiry),
                                                    filter.days()));
                            row.put("label", row.get("batch_code") + " / " + row.get("unit"));
                            row.put("value", row.get("stock"));
                            result.add(row);
                        }
                        return result;
                    }
                    check(
                            List.of("damage", "received", "supplier").contains(kind),
                            "Báo cáo không hợp lệ.");
                    var rows = dao.list(Sql.SELECT_STOCK_RECEIPTS_4, filter.from(), filter.to());
                    Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
                    Map<String, Map<Long, String>> receipts = new LinkedHashMap<>();
                    for (var row : rows) {
                        if (filter.productId() != null
                                && id(row, "product_id") != filter.productId()) {
                            continue;
                        }
                        if (filter.supplierId() != null
                                && id(row, "supplier_id") != filter.supplierId()) {
                            continue;
                        }
                        if (filter.unitId() != null && id(row, "unit_id") != filter.unitId()) {
                            continue;
                        }
                        if (filter.batchId() != null
                                && (row.get("batch_id") == null
                                        || id(row, "batch_id") != filter.batchId())) {
                            continue;
                        }
                        if (kind.equals("received")
                                && decimal(row.get("accepted_qty")).signum() == 0) {
                            continue;
                        }
                        String label =
                                switch (kind) {
                                    case "damage" -> row.get("supplier") + " / " + row.get("unit");
                                    case "received" ->
                                            row.get("batch_code")
                                                    + " / "
                                                    + row.get("product")
                                                    + " / "
                                                    + row.get("unit")
                                                    + " / "
                                                    + row.get("receipt_date");
                                    default ->
                                            row.get("supplier") + " / " + row.get("receipt_date");
                                };
                        String groupKey =
                                kind.equals("damage")
                                        ? row.get("supplier_id") + "/" + row.get("unit_id")
                                        : kind.equals("supplier")
                                                ? row.get("supplier_id")
                                                        + "/"
                                                        + row.get("receipt_date")
                                                : label;
                        var total =
                                grouped.computeIfAbsent(
                                        groupKey,
                                        key -> {
                                            var m = new LinkedHashMap<String, Object>();
                                            m.put("label", label);
                                            m.put("delivered", BigDecimal.ZERO);
                                            m.put("damaged", BigDecimal.ZERO);
                                            m.put("accepted", BigDecimal.ZERO);
                                            m.put("purchase_value", BigDecimal.ZERO);
                                            return m;
                                        });
                        for (String[] pair :
                                new String[][] {
                                    {"delivered", "delivered_qty"},
                                    {"damaged", "damaged_qty"},
                                    {"accepted", "accepted_qty"}
                                }) {
                            total.put(
                                    pair[0],
                                    decimal(total.get(pair[0])).add(decimal(row.get(pair[1]))));
                        }
                        total.put(
                                "purchase_value",
                                decimal(total.get("purchase_value"))
                                        .add(
                                                money(
                                                        decimal(row.get("accepted_qty"))
                                                                .multiply(
                                                                        decimal(
                                                                                row.get(
                                                                                        "unit_cost"))))));
                        receipts.computeIfAbsent(groupKey, key -> new LinkedHashMap<>())
                                .put(id(row, "receipt_id"), text(row, "receipt_code"));
                    }
                    if (kind.equals("damage")) {
                        for (var supplier : dao.list(Sql.SELECT_SUPPLIERS_5)) {
                            if (filter.supplierId() != null
                                    && id(supplier, "supplier_id") != filter.supplierId()) {
                                continue;
                            }
                            boolean present =
                                    rows.stream()
                                            .anyMatch(
                                                    r ->
                                                            id(r, "supplier_id")
                                                                            == id(
                                                                                    supplier,
                                                                                    "supplier_id")
                                                                    && (filter.productId() == null
                                                                            || id(r, "product_id")
                                                                                    == filter
                                                                                            .productId())
                                                                    && (filter.unitId() == null
                                                                            || id(r, "unit_id")
                                                                                    == filter
                                                                                            .unitId()));
                            if (!present) {
                                String label = text(supplier, "name") + " / Chưa có hàng kiểm";
                                var empty = new LinkedHashMap<String, Object>();
                                empty.put("label", label);
                                empty.put("delivered", BigDecimal.ZERO);
                                empty.put("damaged", BigDecimal.ZERO);
                                empty.put("accepted", BigDecimal.ZERO);
                                empty.put("purchase_value", BigDecimal.ZERO);
                                grouped.put(label, empty);
                                receipts.put(label, Map.of());
                            }
                        }
                    }
                    for (var entry : grouped.entrySet()) {
                        var row = entry.getValue();
                        BigDecimal delivered = decimal(row.get("delivered"));
                        if (kind.equals("damage")) {
                            BigDecimal rate =
                                    delivered.signum() == 0
                                            ? BigDecimal.ZERO
                                            : decimal(row.get("damaged"))
                                                    .multiply(new BigDecimal("100"))
                                                    .divide(delivered, 2, RoundingMode.HALF_UP);
                            row.put("value", rate);
                            row.put(
                                    "assessment",
                                    delivered.signum() == 0
                                            ? "Chưa đánh giá"
                                            : decimal(row.get("damaged"))
                                                                    .multiply(new BigDecimal("100"))
                                                                    .compareTo(
                                                                            delivered.multiply(
                                                                                    new BigDecimal(
                                                                                            "5")))
                                                            <= 0
                                                    ? "ĐẠT ≤ 5%"
                                                    : "KHÔNG ĐẠT > 5%");
                        } else {
                            row.put(
                                    "value",
                                    row.get(
                                            kind.equals("received")
                                                    ? "accepted"
                                                    : "purchase_value"));
                        }
                        var documents = receipts.get(entry.getKey());
                        row.put("receipt_count", documents.size());
                        row.put("receipt_code", String.join(", ", documents.values()));
                    }
                    return new ArrayList<>(grouped.values());
                });
    }
}
