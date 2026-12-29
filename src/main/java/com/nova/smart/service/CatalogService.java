package com.nova.smart.service;

import static com.nova.smart.util.Rules.check;
import static com.nova.smart.util.Rules.decimal;
import static com.nova.smart.util.Rules.id;
import static com.nova.smart.util.Rules.quantity;
import static com.nova.smart.util.Rules.required;
import static com.nova.smart.util.Rules.text;

import com.nova.smart.config.Database;
import com.nova.smart.dao.Sql;
import com.nova.smart.dao.StoreDao;
import com.nova.smart.model.EntitySpec;
import com.nova.smart.model.Session;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Validates and maintains accounts, catalogues, suppliers and promotions. */
public final class CatalogService {
    private final Database database;

    public CatalogService(Database database) {
        this.database = database;
    }

    public List<Map<String, Object>> list(Session session, String table) {
        EntitySpec spec = EntitySpec.get(table);
        return database.read(
                dao -> {
                    AuthService.require(dao, session, spec.role());
                    var rows = dao.listEntity(spec);
                    if (table.equals("products")) {
                        for (var row : rows) {
                            row.put(
                                    "current_price",
                                    SalesService.price(
                                            dao, id(row, "product_id"), LocalDateTime.now()));
                        }
                    }
                    if (table.equals("promotions")) {
                        addPromotedProducts(dao, rows);
                    }
                    return rows;
                });
    }

    /** Thêm mã PR001 và danh sách sản phẩm để xem, tìm và xuất chương trình khuyến mãi. */
    private static void addPromotedProducts(StoreDao dao, List<Map<String, Object>> rows) {
        Map<Long, StringBuilder> names = new LinkedHashMap<>();
        for (var product : dao.list(Sql.SELECT_PROMOTED_NAMES)) {
            var line = names.computeIfAbsent(id(product, "promotion_id"), key -> new StringBuilder());
            line.append(line.isEmpty() ? "" : "; ")
                    .append(product.get("product_code"))
                    .append(' ')
                    .append(product.get("name"));
        }
        for (var row : rows) {
            long promotionId = id(row, "promotion_id");
            row.put("promotion_code", String.format("PR%03d", promotionId));
            row.put("products", names.getOrDefault(promotionId, new StringBuilder()).toString());
        }
    }

    /** Tên và đơn vị của mọi sản phẩm, kể cả sản phẩm đã ngừng, để hiện trên phiếu nhập. */
    public Map<Long, Map<String, Object>> productUnits(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    Map<Long, Map<String, Object>> products = new LinkedHashMap<>();
                    for (var row : dao.list(Sql.SELECT_PRODUCT_UNITS)) {
                        products.put(id(row, "product_id"), row);
                    }
                    return products;
                });
    }

    public List<Map<String, Object>> options(Session session, String table) {
        check(
                List.of("roles", "categories", "units", "products", "suppliers").contains(table),
                "Danh sách không hợp lệ.");
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "AD", "IM", "SM", "SP");
                    check(
                            !table.equals("roles") || session.role().equals("AD"),
                            "Chỉ quản trị viên được truy cập danh sách vai trò.");
                    check(
                            !table.equals("suppliers") || session.role().equals("IM"),
                            "Chỉ quản lý kho được truy cập nhà cung cấp.");
                    return dao.options(table);
                });
    }

    public long save(
            Session session,
            String table,
            Long recordId,
            Map<String, Object> input,
            String password,
            List<Long> productIds) {
        EntitySpec spec = EntitySpec.get(table);
        return database.tx(
                dao -> {
                    AuthService.require(dao, session, spec.role());
                    Map<String, Object> values = new LinkedHashMap<>();
                    Map<String, Object> old =
                            recordId == null ? null : dao.findEntity(spec, recordId, true);
                    for (var field : spec.fields()) {
                        Object value = input.get(field.name());
                        if (field.kind().equals("optional")) {
                            value =
                                    value == null || value.toString().isBlank()
                                            ? null
                                            : value.toString().trim();
                        } else {
                            required(value, field.label());
                            value =
                                    switch (field.kind()) {
                                        case "money", "decimal" -> decimal(value);
                                        case "ref" -> Long.parseLong(value.toString());
                                        case "datetime" ->
                                                value instanceof LocalDateTime
                                                        ? value
                                                        : LocalDateTime.parse(
                                                                value.toString().replace(' ', 'T'));
                                        default -> value.toString().trim();
                                    };
                        }
                        if (field.kind().equals("money")) {
                            check(
                                    decimal(value).signum() >= 0
                                            && decimal(value).stripTrailingZeros().scale() <= 0,
                                    "Giá VND phải là số nguyên không âm.");
                        }
                        if (field.kind().equals("choice")) {
                            check(
                                    List.of(field.source().split(",")).contains(value),
                                    "Lựa chọn không hợp lệ.");
                        }
                        if (field.kind().equals("ref")) {
                            String refKey = field.name();
                            // Giữ nguyên danh mục hoặc đơn vị cũ thì được, dù nó đã ngừng.
                            if (old == null || id(old, refKey) != (Long) value) {
                                dao.reference(field.source(), refKey, value);
                            }
                        }
                        values.put(field.name(), value);
                    }
                    if (table.equals("products") && old != null) {
                        old.put(
                                "current_price",
                                SalesService.price(dao, recordId, LocalDateTime.now()));
                    }
                    if (table.equals("users")) {
                        if (old != null) {
                            protectLastAdmin(
                                    dao, recordId, values.get("role_id"), text(values, "status"));
                        }
                        values.put("updated_at", LocalDateTime.now());
                        if (recordId == null || (password != null && !password.isEmpty())) {
                            values.put("password_hash", AuthService.hash(password));
                        }
                    }
                    if (table.equals("units")
                            && old != null
                            && !old.get("quantity_type").equals(values.get("quantity_type"))) {
                        check(
                                dao.list(Sql.SELECT_PRODUCTS_71, recordId).isEmpty(),
                                "Không đổi kiểu đơn vị đã được sản phẩm sử dụng.");
                    }
                    if (table.equals("products")
                            && old != null
                            && !old.get("unit_id").equals(values.get("unit_id"))) {
                        check(
                                !hasProductHistory(dao, recordId),
                                "Không đổi đơn vị của sản phẩm có lịch sử.");
                    }
                    if (table.equals("promotions")) {
                        check(
                                decimal(values.get("discount_value")).signum() > 0,
                                "Mức giảm phải > 0.");
                        check(
                                !values.get("discount_type").equals("PERCENT")
                                        || decimal(values.get("discount_value"))
                                                        .compareTo(new BigDecimal("100"))
                                                <= 0,
                                "Phần trăm không vượt 100.");
                        quantity(values.get("min_quantity"), "DECIMAL");
                        check(
                                !((LocalDateTime) values.get("ends_at"))
                                        .isBefore((LocalDateTime) values.get("starts_at")),
                                "Ngày kết thúc phải sau ngày bắt đầu.");
                        check(
                                productIds != null && !productIds.isEmpty(),
                                "Chọn ít nhất một sản phẩm khuyến mãi.");
                        for (long pid : productIds) {
                            var product = dao.one(Sql.SELECT_PRODUCTS_72, pid);
                            check(
                                    !values.get("discount_type").equals("FIXED")
                                            || decimal(values.get("discount_value"))
                                                            .compareTo(
                                                                    decimal(
                                                                            product.get(
                                                                                    "current_price")))
                                                    <= 0,
                                    "Giảm cố định vượt giá sản phẩm: " + product.get("name"));
                        }
                    }
                    long saved;
                    if (recordId == null) {
                        if (table.equals("promotions")) {
                            values.put("created_by", session.userId());
                        }
                        saved = dao.insertEntity(spec, values);
                    } else {
                        dao.updateEntity(spec, recordId, values);
                        saved = recordId;
                    }
                    if (table.equals("products")
                            && (old == null
                                    || decimal(old.get("current_price"))
                                                    .compareTo(decimal(values.get("current_price")))
                                            != 0)) {
                        dao.run(
                                Sql.INSERT_PRICE_HISTORY_73,
                                saved,
                                session.userId(),
                                old == null ? null : old.get("current_price"),
                                values.get("current_price"),
                                LocalDateTime.now());
                    }
                    if (table.equals("promotions")) {
                        dao.run(Sql.DELETE_PROMOTION_PRODUCTS_74, saved);
                        for (long pid : productIds.stream().distinct().toList()) {
                            dao.run(Sql.INSERT_PROMOTION_PRODUCTS_75, saved, pid);
                        }
                    }
                    return saved;
                });
    }

    /** Sản phẩm đang bán kèm mã, danh mục và giá để chọn nhanh cho chương trình khuyến mãi. */
    public List<Map<String, Object>> promotionChoices(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SM");
                    return dao.list(Sql.SELECT_PROMOTION_CHOICES);
                });
    }

    public List<Long> promotionProducts(Session session, long promotionId) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "SM");
                    return dao.list(Sql.SELECT_PROMOTION_PRODUCTS_76, promotionId).stream()
                            .map(r -> id(r, "product_id"))
                            .toList();
                });
    }

    public void resetPassword(Session session, long userId, String password) {
        String hash = AuthService.hash(password);
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "AD");
                    dao.run(Sql.UPDATE_USERS_77, hash, LocalDateTime.now(), userId);
                    return null;
                });
    }

    /** Khóa tài khoản đang hoạt động hoặc mở lại tài khoản đã khóa; lịch sử được giữ nguyên. */
    public void toggleAccount(Session session, long userId) {
        EntitySpec spec = EntitySpec.get("users");
        database.tx(
                dao -> {
                    AuthService.require(dao, session, spec.role());
                    var account = dao.findEntity(spec, userId, true);
                    boolean isActive = text(account, "status").equals("ACTIVE");
                    if (isActive) {
                        protectLastAdmin(dao, userId, null, "LOCKED");
                    }
                    dao.updateEntity(
                            spec,
                            userId,
                            Map.of(
                                    "status",
                                    isActive ? "LOCKED" : "ACTIVE",
                                    "updated_at",
                                    LocalDateTime.now()));
                    return null;
                });
    }

    public void delete(Session session, String table, long recordId) {
        EntitySpec spec = EntitySpec.get(table);
        database.tx(
                dao -> {
                    AuthService.require(dao, session, spec.role());
                    dao.findEntity(spec, recordId, true);
                    if (table.equals("users")) {
                        protectLastAdmin(dao, recordId, null, "LOCKED");
                    }
                    boolean used =
                            switch (table) {
                                case "users" ->
                                        !dao.list(Sql.SELECT_LOGIN_EVENTS_78, recordId).isEmpty()
                                                || usedUser(dao, recordId);
                                case "categories" ->
                                        !dao.list(Sql.SELECT_PRODUCTS_79, recordId).isEmpty();
                                case "units" ->
                                        !dao.list(Sql.SELECT_PRODUCTS_71, recordId).isEmpty();
                                case "suppliers" ->
                                        !dao.list(Sql.SELECT_STOCK_RECEIPTS_80, recordId).isEmpty();
                                case "products" ->
                                        hasProductHistory(dao, recordId)
                                                || !dao.list(
                                                                Sql.SELECT_PROMOTION_PRODUCTS_81,
                                                                recordId)
                                                        .isEmpty();
                                default ->
                                        !dao.list(Sql.SELECT_INVOICE_LINES_82, recordId).isEmpty();
                            };
                    if (used) {
                        dao.updateEntity(
                                spec,
                                recordId,
                                Map.of("status", table.equals("users") ? "LOCKED" : "INACTIVE"));
                    } else {
                        if (table.equals("promotions")) {
                            dao.run(Sql.DELETE_PROMOTION_PRODUCTS_74, recordId);
                        }
                        if (table.equals("products")) {
                            dao.run(Sql.DELETE_PRICE_HISTORY_83, recordId);
                        }
                        dao.deleteEntity(spec, recordId);
                    }
                    return null;
                });
    }

    public void changePrice(
            Session session, long productId, BigDecimal price, LocalDateTime effective) {
        check(
                price.signum() >= 0 && price.stripTrailingZeros().scale() <= 0,
                "Giá phải là VND nguyên không âm.");
        check(effective != null, "Chọn thời điểm hiệu lực.");
        LocalDateTime effectiveAt = effective.truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "AD");
                    var product = dao.one(Sql.SELECT_PRODUCTS_84, productId);
                    var latest = dao.list(Sql.SELECT_PRICE_HISTORY_85, productId);
                    check(
                            latest.isEmpty()
                                    || !effectiveAt.isBefore(
                                            ((java.sql.Timestamp)
                                                            latest.getFirst().get("changed_at"))
                                                    .toLocalDateTime()),
                            "Thời điểm mới phải sau lịch sử gần nhất.");
                    BigDecimal old = SalesService.price(dao, productId, effectiveAt);
                    dao.run(
                            Sql.INSERT_PRICE_HISTORY_73,
                            productId,
                            session.userId(),
                            old,
                            price,
                            effectiveAt);
                    if (!effectiveAt.isAfter(LocalDateTime.now())) {
                        dao.run(Sql.UPDATE_PRODUCTS_86, price, productId);
                    }
                    return null;
                });
    }

    private static boolean hasProductHistory(StoreDao dao, long id) {
        return !dao.list(Sql.SELECT_STOCK_RECEIPT_LINES_87, id).isEmpty()
                || !dao.list(Sql.SELECT_INVOICE_LINES_88, id).isEmpty();
    }

    private static boolean usedUser(StoreDao dao, long id) {
        for (String[] ref :
                new String[][] {
                    {"stock_receipts", "created_by"},
                    {"stock_counts", "created_by"},
                    {"stock_writeoffs", "recorded_by"},
                    {"promotions", "created_by"},
                    {"invoices", "cashier_id"},
                    {"item_returns", "created_by"},
                    {"price_history", "changed_by"},
                    {"stock_movements", "performed_by"},
                    {"stock_receipts", "confirmed_by"},
                    {"stock_counts", "confirmed_by"},
                    {"invoices", "cancelled_by"},
                    {"item_returns", "confirmed_by"}
                }) {
            if (dao.hasReference(ref[0], ref[1], id)) {
                return true;
            }
        }
        return false;
    }

    private static void protectLastAdmin(
            StoreDao dao, long userId, Object newRole, String newStatus) {
        var user = dao.one(Sql.SELECT_USERS_89, userId);
        boolean removes =
                "AD".equals(user.get("role_code"))
                        && "ACTIVE".equals(user.get("status"))
                        && (!"ACTIVE".equals(newStatus) || !user.get("role_id").equals(newRole));
        if (removes) {
            check(
                    dao.list(Sql.SELECT_USERS_90, userId).size() > 0,
                    "Phải giữ ít nhất một quản trị viên hoạt động.");
        }
    }
}
