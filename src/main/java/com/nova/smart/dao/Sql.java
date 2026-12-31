package com.nova.smart.dao;

/** Prepared SQL statements used by the JDBC gateway. */
public final class Sql {
    private Sql() {}

    public static final String SELECT_PRICE_HISTORY_1 =
            "SELECT changed_at,new_price,old_price,changed_by FROM price_history WHERE product_id=?"
                    + " AND changed_at<=? ORDER BY changed_at DESC,price_history_id DESC LIMIT 1";
    public static final String SELECT_PRICE_HISTORY_2 =
            "SELECT h.changed_at,h.old_price,h.new_price,u.full_name FROM price_history h JOIN"
                    + " users u ON u.user_id=h.changed_by WHERE product_id=? AND changed_at>? AND"
                    + " changed_at<? ORDER BY changed_at,price_history_id";
    public static final String SELECT_INVOICE_LINES_3 =
            "SELECT p.product_id,p.category_id,p.name,u.name AS unit,COALESCE((SELECT"
                    + " SUM(l.quantity) FROM invoice_lines l JOIN invoices i ON"
                    + " i.invoice_id=l.invoice_id WHERE l.product_id=p.product_id AND"
                    + " i.status='COMPLETED' AND i.sold_at>=? AND i.sold_at<?),0)-COALESCE((SELECT"
                    + " SUM(r.quantity) FROM item_returns r JOIN invoice_lines l ON"
                    + " l.invoice_line_id=r.invoice_line_id JOIN invoices i ON"
                    + " i.invoice_id=l.invoice_id WHERE l.product_id=p.product_id AND"
                    + " r.status='CONFIRMED' AND i.status='COMPLETED' AND r.confirmed_at>=? AND"
                    + " r.confirmed_at<?),0) AS `value` FROM products p JOIN units u ON"
                    + " u.unit_id=p.unit_id WHERE p.unit_id=?";
    public static final String SELECT_STOCK_RECEIPTS_4 =
            "SELECT r.receipt_id,r.receipt_code,r.receipt_date,r.supplier_id,s.name AS"
                + " supplier,l.product_id,p.name AS product,u.name AS"
                + " unit,u.unit_id,l.delivered_qty,l.damaged_qty,l.accepted_qty,l.unit_cost,b.batch_id,b.batch_code"
                + " FROM stock_receipts r JOIN suppliers s ON s.supplier_id=r.supplier_id JOIN"
                + " stock_receipt_lines l ON l.receipt_id=r.receipt_id JOIN products p ON"
                + " p.product_id=l.product_id JOIN units u ON u.unit_id=p.unit_id LEFT JOIN batches"
                + " b ON b.receipt_line_id=l.receipt_line_id WHERE r.status='CONFIRMED' AND"
                + " r.receipt_date>=? AND r.receipt_date<=? ORDER BY r.receipt_date,r.receipt_id";
    public static final String SELECT_SUPPLIERS_5 = "SELECT supplier_id,name FROM suppliers";
    public static final String SELECT_PRODUCTS_6 =
            "SELECT p.product_id,p.product_code,p.barcode,p.name,u.name AS"
                    + " unit,u.quantity_type,p.current_price FROM products p JOIN units u ON"
                    + " u.unit_id=p.unit_id WHERE p.status='ACTIVE' ORDER BY p.name";
    public static final String SELECT_PRICE_HISTORY_7 =
            "SELECT new_price FROM price_history WHERE product_id=? AND changed_at<=? ORDER BY"
                    + " changed_at DESC,price_history_id DESC LIMIT 1";
    public static final String SELECT_PRODUCTS_8 =
            "SELECT current_price FROM products WHERE product_id=?";
    public static final String SELECT_BATCHES_9 =
            "SELECT COALESCE(SUM(m.quantity_delta),0) AS qty FROM batches b JOIN"
                    + " stock_receipt_lines l ON l.receipt_line_id=b.receipt_line_id LEFT JOIN"
                    + " stock_movements m ON m.batch_id=b.batch_id WHERE l.product_id=? AND"
                    + " (b.expires_on IS NULL OR b.expires_on>=CURRENT_DATE)";
    public static final String SELECT_PRODUCTS_10 =
            "SELECT p.*,u.quantity_type,u.name AS unit FROM products p JOIN units u ON"
                    + " u.unit_id=p.unit_id WHERE product_id=? AND p.status='ACTIVE'";
    public static final String SELECT_PROMOTIONS_11 =
            "SELECT p.* FROM promotions p JOIN promotion_products pp ON"
                + " pp.promotion_id=p.promotion_id WHERE pp.product_id=? AND p.status='ACTIVE' AND"
                + " p.starts_at<=? AND p.ends_at>=? AND p.min_quantity<=? ORDER BY p.promotion_id";
    public static final String INSERT_INVOICES_12 =
            "INSERT INTO"
                + " invoices(invoice_code,cashier_id,sold_at,status,payment_method,subtotal,discount_total,net_total,amount_received,change_amount)"
                + " VALUES (?,?,?,'COMPLETED',?,?,?,?,?,?)";
    public static final String INSERT_INVOICE_LINES_13 =
            "INSERT INTO"
                + " invoice_lines(invoice_id,product_id,promotion_id,quantity,unit_price,gross_amount,discount_amount,net_amount)"
                + " VALUES (?,?,?,?,?,?,?,?)";
    public static final String SELECT_BATCHES_14 =
            "SELECT b.batch_id FROM batches b JOIN stock_receipt_lines l ON"
                + " l.receipt_line_id=b.receipt_line_id WHERE l.product_id=? AND (b.expires_on IS"
                + " NULL OR b.expires_on>=CURRENT_DATE) ORDER BY CASE WHEN b.expires_on IS NULL"
                + " THEN 1 ELSE 0 END,b.expires_on,b.created_at,b.batch_id";
    public static final String INSERT_SALE_ALLOCATIONS_15 =
            "INSERT INTO sale_allocations(invoice_line_id,batch_id,quantity) VALUES (?,?,?)";
    public static final String SELECT_INVOICES_16 =
            "SELECT i.*,u.full_name AS cashier FROM invoices i JOIN users u ON"
                    + " u.user_id=i.cashier_id ORDER BY invoice_id DESC";
    public static final String SELECT_ITEM_RETURNS_17 =
            "SELECT l.*,p.name,l.quantity-COALESCE((SELECT SUM(r.quantity) FROM item_returns r"
                + " WHERE r.invoice_line_id=l.invoice_line_id AND r.status='CONFIRMED'),0) AS"
                + " returnable FROM invoice_lines l JOIN products p ON p.product_id=l.product_id"
                + " WHERE l.invoice_id=?";
    public static final String SELECT_INVOICES_18 =
            "SELECT status FROM invoices WHERE invoice_id=? FOR UPDATE";
    public static final String SELECT_ITEM_RETURNS_19 =
            "SELECT r.return_id FROM item_returns r JOIN invoice_lines l ON"
                    + " l.invoice_line_id=r.invoice_line_id WHERE l.invoice_id=? AND"
                    + " r.status='CONFIRMED'";
    public static final String SELECT_SALE_ALLOCATIONS_20 =
            "SELECT a.* FROM sale_allocations a JOIN invoice_lines l ON"
                + " l.invoice_line_id=a.invoice_line_id WHERE l.invoice_id=? ORDER BY a.batch_id";
    public static final String UPDATE_INVOICES_21 =
            "UPDATE invoices SET status='CANCELLED',cancelled_at=?,cancelled_by=?,cancel_reason=?"
                    + " WHERE invoice_id=?";
    public static final String SELECT_ITEM_RETURNS_22 =
            "SELECT r.*,i.invoice_code,p.name FROM item_returns r JOIN invoice_lines l ON"
                + " l.invoice_line_id=r.invoice_line_id JOIN invoices i ON"
                + " i.invoice_id=l.invoice_id JOIN products p ON p.product_id=l.product_id ORDER BY"
                + " return_id DESC";
    public static final String INSERT_ITEM_RETURNS_23 =
            "INSERT INTO"
                + " item_returns(return_code,invoice_line_id,created_by,quantity,reason,status,condition_status)"
                + " VALUES (?,?,?,?,?,'DRAFT',?)";
    public static final String UPDATE_ITEM_RETURNS_24 =
            "UPDATE item_returns SET invoice_line_id=?,quantity=?,reason=?,condition_status=? WHERE"
                    + " return_id=?";
    public static final String DELETE_ITEM_RETURNS_25 =
            "DELETE FROM item_returns WHERE return_id=?";
    public static final String SELECT_ITEM_RETURNS_26 =
            "SELECT COALESCE(SUM(quantity),0) AS qty,COALESCE(SUM(refund_amount),0) AS refunds FROM"
                    + " item_returns WHERE invoice_line_id=? AND status='CONFIRMED'";
    public static final String SELECT_SALE_ALLOCATIONS_27 =
            "SELECT * FROM sale_allocations WHERE invoice_line_id=? ORDER BY sale_allocation_id";
    public static final String SELECT_RETURN_ALLOCATIONS_28 =
            "SELECT COALESCE(SUM(quantity),0) AS qty FROM return_allocations WHERE"
                    + " sale_allocation_id=?";
    public static final String INSERT_RETURN_ALLOCATIONS_29 =
            "INSERT INTO return_allocations(return_id,sale_allocation_id,quantity,condition_status)"
                    + " VALUES (?,?,?,?)";
    public static final String UPDATE_ITEM_RETURNS_30 =
            "UPDATE item_returns SET"
                    + " status='CONFIRMED',refund_amount=?,confirmed_by=?,confirmed_at=? WHERE"
                    + " return_id=?";
    public static final String SELECT_INVOICE_LINES_31 =
            "SELECT invoice_line_id FROM invoice_lines WHERE invoice_line_id=? FOR UPDATE";
    public static final String SELECT_INVOICE_LINES_32 =
            "SELECT l.*,i.status,u.quantity_type FROM invoice_lines l JOIN invoices i ON"
                    + " i.invoice_id=l.invoice_id JOIN products p ON p.product_id=l.product_id JOIN"
                    + " units u ON u.unit_id=p.unit_id WHERE l.invoice_line_id=?";
    public static final String SELECT_ITEM_RETURNS_33 =
            "SELECT COALESCE(SUM(quantity),0) AS qty FROM item_returns WHERE invoice_line_id=? AND"
                    + " status='CONFIRMED'";
    public static final String SELECT_USERS_34 = "SELECT user_id FROM users";
    public static final String INSERT_USERS_35 =
            "INSERT INTO users(role_id,username,full_name,password_hash,status,updated_at) VALUES"
                    + " ((SELECT role_id FROM roles WHERE role_code='AD'),?,?,?,'ACTIVE',?)";
    public static final String SELECT_USERS_36 =
            "SELECT u.*,r.role_code FROM users u JOIN roles r ON r.role_id=u.role_id WHERE"
                    + " username=?";
    public static final String INSERT_LOGIN_EVENTS_37 =
            "INSERT INTO login_events(user_id,attempted_username,result) VALUES (?,?,?)";
    public static final String SELECT_USERS_38 =
            "SELECT u.status,r.role_code FROM users u JOIN roles r ON u.role_id=r.role_id WHERE"
                    + " user_id=?";
    public static final String SELECT_BATCHES_39 =
            "SELECT b.batch_id,b.batch_code,p.product_id,p.unit_id,p.product_code,p.name,c.name AS"
                + " category,u.name AS"
                + " unit,u.quantity_type,b.supplier_lot,b.manufactured_on,b.expires_on,COALESCE(SUM(m.quantity_delta),0)"
                + " AS stock,CASE WHEN b.expires_on<CURRENT_DATE THEN 0 ELSE"
                + " COALESCE(SUM(m.quantity_delta),0) END AS sellable FROM batches b JOIN"
                + " stock_receipt_lines l ON l.receipt_line_id=b.receipt_line_id JOIN products p ON"
                + " p.product_id=l.product_id JOIN categories c ON c.category_id=p.category_id JOIN"
                + " units u ON u.unit_id=p.unit_id LEFT JOIN stock_movements m ON"
                + " m.batch_id=b.batch_id GROUP BY"
                + " b.batch_id,b.batch_code,p.product_id,p.unit_id,p.product_code,p.name,c.name,u.name,u.quantity_type,b.supplier_lot,b.manufactured_on,b.expires_on"
                + " ORDER BY b.batch_id";
    public static final String SELECT_STOCK_RECEIPTS_40 =
            "SELECT r.receipt_id,r.receipt_code,s.name AS"
                    + " supplier,r.supplier_id,r.receipt_date,r.status,r.confirmed_at FROM"
                    + " stock_receipts r JOIN suppliers s ON s.supplier_id=r.supplier_id ORDER BY"
                    + " r.receipt_id DESC";
    public static final String SELECT_STOCK_RECEIPT_LINES_41 =
            "SELECT l.*,p.name,u.name AS unit,b.batch_code FROM stock_receipt_lines l JOIN products"
                    + " p ON p.product_id=l.product_id JOIN units u ON u.unit_id=p.unit_id LEFT"
                    + " JOIN batches b ON b.receipt_line_id=l.receipt_line_id WHERE l.receipt_id=?"
                    + " ORDER BY l.receipt_line_id";
    public static final String SELECT_SUPPLIERS_42 =
            "SELECT supplier_id FROM suppliers WHERE supplier_id=? AND status='ACTIVE'";
    public static final String INSERT_STOCK_RECEIPTS_43 =
            "INSERT INTO stock_receipts(receipt_code,supplier_id,created_by,receipt_date,status)"
                    + " VALUES (?,?,?,?,'DRAFT')";
    public static final String UPDATE_STOCK_RECEIPTS_44 =
            "UPDATE stock_receipts SET supplier_id=?,receipt_date=? WHERE receipt_id=?";
    public static final String DELETE_STOCK_RECEIPT_LINES_45 =
            "DELETE FROM stock_receipt_lines WHERE receipt_id=?";
    public static final String SELECT_PRODUCTS_46 =
            "SELECT u.quantity_type FROM products p JOIN units u ON u.unit_id=p.unit_id WHERE"
                    + " p.product_id=? AND p.status='ACTIVE'";
    public static final String INSERT_STOCK_RECEIPT_LINES_47 =
            "INSERT INTO"
                + " stock_receipt_lines(receipt_id,product_id,planned_qty,delivered_qty,damaged_qty,unit_cost,supplier_lot,manufactured_on,expires_on)"
                + " VALUES (?,?,?,?,?,?,?,?,?)";
    public static final String SELECT_STOCK_RECEIPT_LINES_48 =
            "SELECT * FROM stock_receipt_lines WHERE receipt_id=? ORDER BY receipt_line_id";
    public static final String SELECT_PRODUCTS_49 =
            "SELECT status FROM products WHERE product_id=?";
    public static final String UPDATE_STOCK_RECEIPT_LINES_50 =
            "UPDATE stock_receipt_lines SET accepted_qty=? WHERE receipt_line_id=?";
    public static final String INSERT_BATCHES_51 =
            "INSERT INTO"
                    + " batches(receipt_line_id,batch_code,supplier_lot,manufactured_on,expires_on)"
                    + " VALUES (?,?,?,?,?)";
    public static final String UPDATE_STOCK_RECEIPTS_52 =
            "UPDATE stock_receipts SET status='CONFIRMED',confirmed_by=?,confirmed_at=? WHERE"
                    + " receipt_id=?";
    public static final String DELETE_STOCK_RECEIPTS_53 =
            "DELETE FROM stock_receipts WHERE receipt_id=?";
    public static final String SELECT_STOCK_COUNTS_54 =
            "SELECT"
                + " c.count_id,c.count_code,c.counted_at,c.status,l.count_line_id,l.batch_id,p.name,b.batch_code,l.system_qty,l.actual_qty"
                + ",l.actual_qty-l.system_qty AS difference,l.reason"
                + " FROM stock_counts c JOIN stock_count_lines l ON l.count_id=c.count_id JOIN"
                + " batches b ON b.batch_id=l.batch_id JOIN stock_receipt_lines rl ON"
                + " rl.receipt_line_id=b.receipt_line_id JOIN products p ON"
                + " p.product_id=rl.product_id ORDER BY c.count_id DESC";
    public static final String INSERT_STOCK_COUNTS_55 =
            "INSERT INTO stock_counts(count_code,created_by,counted_at,status) VALUES"
                    + " (?,?,?,'DRAFT')";
    public static final String INSERT_STOCK_COUNT_LINES_56 =
            "INSERT INTO stock_count_lines(count_id,batch_id,system_qty,actual_qty,reason) VALUES"
                    + " (?,?,?,?,?)";
    public static final String SELECT_STOCK_COUNT_LINES_57 =
            "SELECT batch_id FROM stock_count_lines WHERE count_id=?";
    public static final String UPDATE_STOCK_COUNT_LINES_58 =
            "UPDATE stock_count_lines SET actual_qty=?,reason=? WHERE count_id=?";
    public static final String SELECT_STOCK_COUNT_LINES_59 =
            "SELECT * FROM stock_count_lines WHERE count_id=? ORDER BY batch_id";
    public static final String UPDATE_STOCK_COUNTS_60 =
            "UPDATE stock_counts SET status='CONFIRMED',confirmed_by=?,confirmed_at=? WHERE"
                    + " count_id=?";
    public static final String DELETE_STOCK_COUNT_LINES_61 =
            "DELETE FROM stock_count_lines WHERE count_id=?";
    public static final String DELETE_STOCK_COUNTS_62 = "DELETE FROM stock_counts WHERE count_id=?";
    public static final String INSERT_STOCK_WRITEOFFS_63 =
            "INSERT INTO stock_writeoffs(batch_id,recorded_by,quantity,reason_type,note) VALUES"
                    + " (?,?,?,?,?)";
    public static final String UPDATE_BATCHES_64 =
            "UPDATE batches SET supplier_lot=?,manufactured_on=?,expires_on=? WHERE batch_id=?";
    public static final String SELECT_STOCK_MOVEMENTS_65 =
            "SELECT movement_id FROM stock_movements WHERE batch_id=?";
    public static final String SELECT_STOCK_COUNT_LINES_65B =
            "SELECT count_line_id FROM stock_count_lines WHERE batch_id=?";
    public static final String DELETE_BATCHES_66 = "DELETE FROM batches WHERE batch_id=?";
    public static final String SELECT_STOCK_MOVEMENTS_67 =
            "SELECT"
                + " m.movement_id,b.batch_code,p.name,m.movement_type,m.quantity_delta,m.occurred_at,u.full_name"
                + ",COALESCE(sr.receipt_code,iv.invoice_code,ir.return_code,sc.count_code,wo.note)"
                + " AS source"
                + " FROM stock_movements m JOIN batches b ON b.batch_id=m.batch_id JOIN"
                + " stock_receipt_lines l ON l.receipt_line_id=b.receipt_line_id JOIN products p ON"
                + " p.product_id=l.product_id JOIN users u ON u.user_id=m.performed_by LEFT JOIN"
                + " stock_receipt_lines rl ON rl.receipt_line_id=m.receipt_line_id LEFT JOIN"
                + " stock_receipts sr ON sr.receipt_id=rl.receipt_id LEFT JOIN sale_allocations sa"
                + " ON sa.sale_allocation_id=m.sale_allocation_id LEFT JOIN invoice_lines il ON"
                + " il.invoice_line_id=sa.invoice_line_id LEFT JOIN invoices iv ON"
                + " iv.invoice_id=il.invoice_id LEFT JOIN return_allocations ra ON"
                + " ra.return_allocation_id=m.return_allocation_id LEFT JOIN item_returns ir ON"
                + " ir.return_id=ra.return_id LEFT JOIN stock_count_lines cl ON"
                + " cl.count_line_id=m.count_line_id LEFT JOIN stock_counts sc ON"
                + " sc.count_id=cl.count_id LEFT JOIN stock_writeoffs wo ON"
                + " wo.writeoff_id=m.writeoff_id ORDER BY m.movement_id DESC";
    public static final String SELECT_STOCK_MOVEMENTS_68 =
            "SELECT COALESCE(SUM(quantity_delta),0) AS qty FROM stock_movements WHERE batch_id=?";
    public static final String SELECT_BATCHES_69 =
            "SELECT batch_id FROM batches WHERE batch_id=? FOR UPDATE";
    public static final String SELECT_BATCHES_70 =
            "SELECT b.*,l.product_id,u.quantity_type FROM batches b JOIN stock_receipt_lines l ON"
                    + " l.receipt_line_id=b.receipt_line_id JOIN products p ON"
                    + " p.product_id=l.product_id JOIN units u ON u.unit_id=p.unit_id WHERE"
                    + " b.batch_id=?";
    public static final String SELECT_PRODUCTS_71 =
            "SELECT product_id FROM products WHERE unit_id=?";
    public static final String SELECT_PRODUCTS_72 =
            "SELECT name,current_price FROM products WHERE product_id=? AND status='ACTIVE'";
    public static final String INSERT_PRICE_HISTORY_73 =
            "INSERT INTO price_history(product_id,changed_by,old_price,new_price,changed_at) VALUES"
                    + " (?,?,?,?,?)";
    public static final String DELETE_PROMOTION_PRODUCTS_74 =
            "DELETE FROM promotion_products WHERE promotion_id=?";
    public static final String INSERT_PROMOTION_PRODUCTS_75 =
            "INSERT INTO promotion_products VALUES (?,?)";
    public static final String SELECT_PROMOTION_PRODUCTS_76 =
            "SELECT product_id FROM promotion_products WHERE promotion_id=?";
    public static final String SELECT_PROMOTION_CHOICES =
            "SELECT p.product_id,p.name,p.product_code,p.barcode,p.current_price,c.name AS category"
                + " FROM products p JOIN categories c ON c.category_id=p.category_id"
                + " WHERE p.status='ACTIVE' ORDER BY p.name";
    public static final String UPDATE_USERS_77 =
            "UPDATE users SET password_hash=?,updated_at=? WHERE user_id=?";
    public static final String SELECT_LOGIN_EVENTS_78 =
            "SELECT event_id FROM login_events WHERE user_id=?";
    public static final String SELECT_PRODUCTS_79 =
            "SELECT product_id FROM products WHERE category_id=?";
    public static final String SELECT_STOCK_RECEIPTS_80 =
            "SELECT receipt_id FROM stock_receipts WHERE supplier_id=?";
    public static final String SELECT_PROMOTION_PRODUCTS_81 =
            "SELECT promotion_id FROM promotion_products WHERE product_id=?";
    public static final String SELECT_INVOICE_LINES_82 =
            "SELECT invoice_line_id FROM invoice_lines WHERE promotion_id=?";
    public static final String DELETE_PRICE_HISTORY_83 =
            "DELETE FROM price_history WHERE product_id=?";
    public static final String SELECT_PRODUCTS_84 =
            "SELECT current_price FROM products WHERE product_id=? FOR UPDATE";
    public static final String SELECT_PRICE_HISTORY_85 =
            "SELECT changed_at FROM price_history WHERE product_id=? ORDER BY changed_at DESC LIMIT"
                    + " 1";
    public static final String UPDATE_PRODUCTS_86 =
            "UPDATE products SET current_price=? WHERE product_id=?";
    public static final String SELECT_STOCK_RECEIPT_LINES_87 =
            "SELECT receipt_line_id FROM stock_receipt_lines WHERE product_id=?";
    public static final String SELECT_INVOICE_LINES_88 =
            "SELECT invoice_line_id FROM invoice_lines WHERE product_id=?";
    public static final String SELECT_USERS_89 =
            "SELECT u.role_id,r.role_code,u.status FROM users u JOIN roles r ON r.role_id=u.role_id"
                    + " WHERE u.user_id=?";
    public static final String SELECT_USERS_90 =
            "SELECT user_id FROM users u JOIN roles r ON r.role_id=u.role_id WHERE r.role_code='AD'"
                    + " AND u.status='ACTIVE' AND u.user_id<>?";

    public static final String SELECT_REVENUE_SALES =
            "SELECT i.sold_at AS moment,l.net_amount AS amount,l.product_id,p.category_id FROM"
                    + " invoice_lines l JOIN invoices i ON i.invoice_id=l.invoice_id JOIN products p"
                    + " ON p.product_id=l.product_id WHERE i.status='COMPLETED' AND i.sold_at>=?"
                    + " AND i.sold_at<?";
    public static final String SELECT_REVENUE_REFUNDS =
            "SELECT r.confirmed_at AS moment,r.refund_amount AS amount,l.product_id,p.category_id"
                    + " FROM item_returns r JOIN invoice_lines l ON"
                    + " l.invoice_line_id=r.invoice_line_id JOIN invoices i ON"
                    + " i.invoice_id=l.invoice_id JOIN products p ON p.product_id=l.product_id"
                    + " WHERE r.status='CONFIRMED' AND i.status='COMPLETED' AND r.confirmed_at>=?"
                    + " AND r.confirmed_at<?";
    public static final String SELECT_STOCK_LEVELS =
            "SELECT b.batch_id,p.product_id,p.category_id,p.unit_id,p.name,p.product_code"
                    + ",b.batch_code,c.name AS category,u.name AS unit,b.expires_on"
                    + ",COALESCE(SUM(m.quantity_delta),0) AS stock"
                    + ",CASE WHEN b.expires_on<CURRENT_DATE THEN 0"
                    + " ELSE COALESCE(SUM(m.quantity_delta),0) END AS sellable"
                    + " FROM batches b"
                    + " JOIN stock_receipt_lines l ON l.receipt_line_id=b.receipt_line_id"
                    + " JOIN products p ON p.product_id=l.product_id"
                    + " JOIN categories c ON c.category_id=p.category_id"
                    + " JOIN units u ON u.unit_id=p.unit_id"
                    + " LEFT JOIN stock_movements m ON m.batch_id=b.batch_id"
                    + " GROUP BY b.batch_id,p.product_id,p.category_id,p.unit_id,p.name"
                    + ",p.product_code,b.batch_code,c.name,u.name,b.expires_on"
                    + " ORDER BY p.name,b.batch_id";
    public static final String SELECT_ALL_PRICE_CHANGES =
            "SELECT h.product_id,p.product_code,p.name,h.changed_at,h.old_price,h.new_price"
                    + ",u.full_name FROM price_history h JOIN products p ON"
                    + " p.product_id=h.product_id JOIN users u ON u.user_id=h.changed_by WHERE"
                    + " h.changed_at<? ORDER BY p.name,h.product_id,h.changed_at"
                    + ",h.price_history_id";
    public static final String SELECT_PROMOTED_NAMES =
            "SELECT pp.promotion_id,p.product_code,p.name FROM promotion_products pp JOIN products p"
                    + " ON p.product_id=pp.product_id ORDER BY p.product_code";
    public static final String SELECT_PRODUCT_UNITS =
            "SELECT p.product_id,p.name,u.name AS unit FROM products p JOIN units u ON"
                    + " u.unit_id=p.unit_id";
}
