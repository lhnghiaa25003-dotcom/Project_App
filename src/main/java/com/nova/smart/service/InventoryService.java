package com.nova.smart.service;

import static com.nova.smart.util.Rules.check;
import static com.nova.smart.util.Rules.code;
import static com.nova.smart.util.Rules.decimal;
import static com.nova.smart.util.Rules.id;
import static com.nova.smart.util.Rules.quantity;
import static com.nova.smart.util.Rules.required;
import static com.nova.smart.util.Rules.text;

import com.nova.smart.config.Database;
import com.nova.smart.dao.Sql;
import com.nova.smart.dao.StoreDao;
import com.nova.smart.model.Session;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Receipt, batch, stock-count and write-off workflows with an append-only stock ledger. */
public final class InventoryService {
    private final Database database;

    public InventoryService(Database database) {
        this.database = database;
    }

    public record ReceiptLine(
            long productId,
            BigDecimal planned,
            BigDecimal delivered,
            BigDecimal damaged,
            BigDecimal cost,
            String lot,
            LocalDate manufactured,
            LocalDate expires) {}

    public List<Map<String, Object>> inventory(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    var rows = stockRows(dao);
                    for (var row : rows) {
                        row.put("batch_status", batchStatus(row));
                    }
                    return rows;
                });
    }

    /** Hết hàng, hết hạn hoặc còn bán được, để lọc lô theo tình trạng. */
    private static String batchStatus(Map<String, Object> row) {
        if (decimal(row.get("stock")).signum() <= 0) {
            return "EMPTY";
        }
        return decimal(row.get("sellable")).signum() > 0 ? "SELLABLE" : "EXPIRED";
    }

    static List<Map<String, Object>> stockRows(StoreDao dao) {
        return dao.list(Sql.SELECT_BATCHES_39);
    }

    public List<Map<String, Object>> receipts(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    return dao.list(Sql.SELECT_STOCK_RECEIPTS_40);
                });
    }

    public List<Map<String, Object>> receiptLines(Session session, long receiptId) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    return dao.list(Sql.SELECT_STOCK_RECEIPT_LINES_41, receiptId);
                });
    }

    public long saveReceipt(
            Session session,
            Long receiptId,
            long supplierId,
            LocalDate date,
            List<ReceiptLine> lines) {
        check(
                date != null && lines != null && !lines.isEmpty(),
                "Cần ngày nhập và ít nhất một dòng hàng.");
        return database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    dao.one(Sql.SELECT_SUPPLIERS_42, supplierId);
                    long saved;
                    if (receiptId == null) {
                        saved =
                                dao.insert(
                                        Sql.INSERT_STOCK_RECEIPTS_43,
                                        code("PN"),
                                        supplierId,
                                        session.userId(),
                                        date);
                    } else {
                        draft(dao, "stock_receipts", "receipt_id", receiptId);
                        saved = receiptId;
                        dao.run(Sql.UPDATE_STOCK_RECEIPTS_44, supplierId, date, saved);
                        dao.run(Sql.DELETE_STOCK_RECEIPT_LINES_45, saved);
                    }
                    for (ReceiptLine line : lines) {
                        var product = dao.one(Sql.SELECT_PRODUCTS_46, line.productId());
                        String type = text(product, "quantity_type");
                        quantity(line.planned(), type);
                        quantity(line.delivered(), type);
                        check(
                                line.damaged().signum() >= 0
                                        && line.damaged().compareTo(line.delivered()) <= 0,
                                "Số hỏng phải từ 0 đến số giao.");
                        if (line.damaged().signum() > 0) {
                            quantity(line.damaged(), type);
                        }
                        check(
                                line.cost().signum() >= 0
                                        && line.cost().stripTrailingZeros().scale() <= 0,
                                "Giá nhập phải là VND nguyên không âm.");
                        validateDates(line.manufactured(), line.expires());
                        dao.run(
                                Sql.INSERT_STOCK_RECEIPT_LINES_47,
                                saved,
                                line.productId(),
                                line.planned(),
                                line.delivered(),
                                line.damaged(),
                                line.cost(),
                                line.lot(),
                                line.manufactured(),
                                line.expires());
                    }
                    return saved;
                });
    }

    public void confirmReceipt(Session session, long receiptId) {
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    var receipt = draft(dao, "stock_receipts", "receipt_id", receiptId);
                    dao.one(Sql.SELECT_SUPPLIERS_42, receipt.get("supplier_id"));
                    var lines = dao.list(Sql.SELECT_STOCK_RECEIPT_LINES_48, receiptId);
                    check(!lines.isEmpty(), "Phiếu nhập chưa có hàng.");
                    for (var line : lines) {
                        BigDecimal accepted =
                                decimal(line.get("delivered_qty"))
                                        .subtract(decimal(line.get("damaged_qty")));
                        var product = dao.one(Sql.SELECT_PRODUCTS_49, line.get("product_id"));
                        check(
                                "ACTIVE".equals(product.get("status")),
                                "Sản phẩm đã ngừng hoạt động.");
                        check(accepted.signum() >= 0, "Số nhận không hợp lệ.");
                        LocalDate expiry = localDate(line.get("expires_on"));
                        check(
                                accepted.signum() == 0
                                        || expiry == null
                                        || !expiry.isBefore(LocalDate.now()),
                                "Không nhập kho bán được với hàng hết hạn.");
                        dao.run(
                                Sql.UPDATE_STOCK_RECEIPT_LINES_50,
                                accepted,
                                line.get("receipt_line_id"));
                        if (accepted.signum() > 0) {
                            long batch =
                                    dao.insert(
                                            Sql.INSERT_BATCHES_51,
                                            line.get("receipt_line_id"),
                                            code("LO"),
                                            line.get("supplier_lot"),
                                            line.get("manufactured_on"),
                                            line.get("expires_on"));
                            movement(
                                    dao,
                                    batch,
                                    session.userId(),
                                    "RECEIPT",
                                    accepted,
                                    "receipt_line_id",
                                    line.get("receipt_line_id"));
                        }
                    }
                    dao.run(
                            Sql.UPDATE_STOCK_RECEIPTS_52,
                            session.userId(),
                            LocalDateTime.now(),
                            receiptId);
                    return null;
                });
    }

    public void deleteReceipt(Session session, long receiptId) {
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    draft(dao, "stock_receipts", "receipt_id", receiptId);
                    dao.run(Sql.DELETE_STOCK_RECEIPT_LINES_45, receiptId);
                    dao.run(Sql.DELETE_STOCK_RECEIPTS_53, receiptId);
                    return null;
                });
    }

    public List<Map<String, Object>> counts(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    return dao.list(Sql.SELECT_STOCK_COUNTS_54);
                });
    }

    public long saveCount(
            Session session, Long countId, long batchId, BigDecimal actual, String reason) {
        return database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    var batch = lockBatch(dao, batchId);
                    // Phiếu nháp có thể lưu trước khi đếm; khi xác nhận mới bắt buộc có số đếm.
                    check(actual == null || actual.signum() >= 0, "Số đếm không được âm.");
                    if (actual != null && actual.signum() > 0) {
                        quantity(actual, text(batch, "quantity_type"));
                    }
                    if (countId == null) {
                        long saved =
                                dao.insert(
                                        Sql.INSERT_STOCK_COUNTS_55,
                                        code("KK"),
                                        session.userId(),
                                        LocalDateTime.now());
                        dao.run(
                                Sql.INSERT_STOCK_COUNT_LINES_56,
                                saved,
                                batchId,
                                balance(dao, batchId),
                                actual,
                                reason);
                        return saved;
                    }
                    draft(dao, "stock_counts", "count_id", countId);
                    var line = dao.one(Sql.SELECT_STOCK_COUNT_LINES_57, countId);
                    check(
                            id(line, "batch_id") == batchId,
                            "Không đổi lô của ảnh chụp kiểm kê. Tạo phiếu mới.");
                    dao.run(Sql.UPDATE_STOCK_COUNT_LINES_58, actual, reason, countId);
                    return countId;
                });
    }

    public void confirmCount(Session session, long countId) {
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    draft(dao, "stock_counts", "count_id", countId);
                    for (var line : dao.list(Sql.SELECT_STOCK_COUNT_LINES_59, countId)) {
                        long batchId = id(line, "batch_id");
                        lockBatch(dao, batchId);
                        BigDecimal recorded = decimal(line.get("system_qty"));
                        check(
                                recorded.compareTo(balance(dao, batchId)) == 0,
                                "Tồn kho đã thay đổi sau lúc tạo phiếu. Hãy tạo phiếu kiểm kê"
                                        + " mới.");
                        check(line.get("actual_qty") != null, "Chưa nhập số đếm thực tế.");
                        BigDecimal diff = decimal(line.get("actual_qty")).subtract(recorded);
                        if (diff.signum() != 0) {
                            required(line.get("reason"), "lý do chênh lệch");
                            movement(
                                    dao,
                                    batchId,
                                    session.userId(),
                                    "ADJUST",
                                    diff,
                                    "count_line_id",
                                    line.get("count_line_id"));
                        }
                    }
                    dao.run(
                            Sql.UPDATE_STOCK_COUNTS_60,
                            session.userId(),
                            LocalDateTime.now(),
                            countId);
                    return null;
                });
    }

    public void deleteCount(Session session, long countId) {
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    draft(dao, "stock_counts", "count_id", countId);
                    dao.run(Sql.DELETE_STOCK_COUNT_LINES_61, countId);
                    dao.run(Sql.DELETE_STOCK_COUNTS_62, countId);
                    return null;
                });
    }

    public void writeoff(
            Session session, long batchId, BigDecimal quantity, String reason, String note) {
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    var batch = lockBatch(dao, batchId);
                    quantity(quantity, text(batch, "quantity_type"));
                    check(
                            List.of("DAMAGED", "BROKEN", "EXPIRED").contains(reason),
                            "Lý do không hợp lệ.");
                    required(note, "ghi chú xử lý");
                    if (reason.equals("EXPIRED")) {
                        LocalDate expiry = localDate(batch.get("expires_on"));
                        check(
                                expiry != null && expiry.isBefore(LocalDate.now()),
                                "Lô chưa hết hạn.");
                    }
                    check(balance(dao, batchId).compareTo(quantity) >= 0, "Số xử lý vượt tồn kho.");
                    long saved =
                            dao.insert(
                                    Sql.INSERT_STOCK_WRITEOFFS_63,
                                    batchId,
                                    session.userId(),
                                    quantity,
                                    reason,
                                    note);
                    movement(
                            dao,
                            batchId,
                            session.userId(),
                            "DAMAGE",
                            quantity.negate(),
                            "writeoff_id",
                            saved);
                    return null;
                });
    }

    public void editBatch(
            Session session, long batchId, String lot, LocalDate manufactured, LocalDate expires) {
        validateDates(manufactured, expires);
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    lockBatch(dao, batchId);
                    dao.run(Sql.UPDATE_BATCHES_64, lot, manufactured, expires, batchId);
                    return null;
                });
    }

    public void deleteBatch(Session session, long batchId) {
        database.tx(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    lockBatch(dao, batchId);
                    check(
                            dao.list(Sql.SELECT_STOCK_MOVEMENTS_65, batchId).isEmpty(),
                            "Lô đã có giao dịch kho nên không xóa được. Hàng hỏng hoặc hết hạn thì"
                                    + " dùng nút Hỏng / hết hạn.");
                    // Phiếu kiểm kê nháp chưa ghi biến động nhưng vẫn đang tham chiếu tới lô.
                    check(
                            dao.list(Sql.SELECT_STOCK_COUNT_LINES_65B, batchId).isEmpty(),
                            "Lô đang có phiếu kiểm kê nên không xóa được.");
                    dao.run(Sql.DELETE_BATCHES_66, batchId);
                    return null;
                });
    }

    public List<Map<String, Object>> movements(Session session) {
        return database.read(
                dao -> {
                    AuthService.require(dao, session, "IM");
                    return dao.list(Sql.SELECT_STOCK_MOVEMENTS_67);
                });
    }

    static BigDecimal balance(StoreDao dao, long batchId) {
        return decimal(dao.one(Sql.SELECT_STOCK_MOVEMENTS_68, batchId).get("qty"));
    }

    static Map<String, Object> lockBatch(StoreDao dao, long batchId) {
        dao.one(Sql.SELECT_BATCHES_69, batchId);
        return dao.one(Sql.SELECT_BATCHES_70, batchId);
    }

    static void movement(
            StoreDao dao,
            long batch,
            long user,
            String type,
            BigDecimal delta,
            String source,
            Object sourceId) {
        check(
                List.of(
                                "receipt_line_id",
                                "sale_allocation_id",
                                "return_allocation_id",
                                "count_line_id",
                                "writeoff_id")
                        .contains(source),
                "Nguồn biến động không hợp lệ.");
        lockBatch(dao, batch);
        check(balance(dao, batch).add(delta).signum() >= 0, "Giao dịch gây tồn kho âm.");
        dao.insertMovement(batch, user, type, delta, source, sourceId);
    }

    static Map<String, Object> draft(StoreDao dao, String table, String key, long id) {
        check(
                List.of("stock_receipts", "stock_counts", "item_returns").contains(table),
                "Loại phiếu không hợp lệ.");
        var row = dao.findDocument(table, key, id);
        check(
                "DRAFT".equals(row.get("status")),
                "Chỉ được thao tác trên phiếu nháp. Phiếu đã xác nhận không được xử lý lại.");
        return row;
    }

    static LocalDate localDate(Object date) {
        return date == null ? null : LocalDate.parse(date.toString().substring(0, 10));
    }

    static void validateDates(LocalDate manufactured, LocalDate expires) {
        check(
                manufactured == null || expires == null || !expires.isBefore(manufactured),
                "Hạn dùng phải từ ngày sản xuất trở đi.");
    }
}
