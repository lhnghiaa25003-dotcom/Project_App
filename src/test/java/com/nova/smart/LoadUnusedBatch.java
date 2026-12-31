package com.nova.smart;

import static com.nova.smart.util.Rules.*;

import com.nova.smart.config.Database;
import com.nova.smart.dao.Sql;
import com.nova.smart.dao.StoreDao;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Nạp lô thử B030 chưa có biến động kho để chạy TC-125 (Delete batch). Trong NetBeans: chuột phải
 * vào file này, chọn Run File. Lô gắn với phiếu nhập nháp PN-TEST-B030 nên tồn kho không đổi.
 */
public final class LoadUnusedBatch {
    private static final String BATCH = "B030";
    private static final String RECEIPT = "PN-TEST-B030";

    private LoadUnusedBatch() {}

    public static void main(String[] args) {
        Database database = new Database();
        database.initialize();
        database.tx(LoadUnusedBatch::load);
        System.out.println(
                "Lô " + BATCH + " đã sẵn sàng. Mở lại màn hình Tồn kho & lô hàng để thấy lô.");
    }

    static long load(StoreDao dao) {
        var existing = dao.list("SELECT batch_id FROM batches WHERE batch_code=?", BATCH);
        if (!existing.isEmpty()) {
            return id(existing.getFirst(), "batch_id");
        }
        String findLine =
                "SELECT l.receipt_line_id FROM stock_receipt_lines l JOIN stock_receipts r ON"
                        + " r.receipt_id=l.receipt_id WHERE r.receipt_code=? AND r.status='DRAFT'";
        if (dao.list(findLine, RECEIPT).isEmpty()) {
            long manager =
                    id(
                            dao.one(
                                    "SELECT u.user_id FROM users u JOIN roles r ON"
                                            + " r.role_id=u.role_id WHERE r.role_code='IM' AND"
                                            + " u.status='ACTIVE' ORDER BY u.user_id"),
                            "user_id");
            long supplier = id(dao.options("suppliers").getFirst(), "id");
            long product = id(dao.options("products").getFirst(), "id");
            long receipt =
                    dao.insert(
                            Sql.INSERT_STOCK_RECEIPTS_43,
                            RECEIPT,
                            supplier,
                            manager,
                            LocalDate.now());
            dao.run(
                    Sql.INSERT_STOCK_RECEIPT_LINES_47,
                    receipt,
                    product,
                    BigDecimal.ONE,
                    BigDecimal.ONE,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BATCH,
                    null,
                    null);
        }
        return dao.insert(
                Sql.INSERT_BATCHES_51,
                id(dao.one(findLine, RECEIPT), "receipt_line_id"),
                BATCH,
                BATCH,
                null,
                null);
    }
}
