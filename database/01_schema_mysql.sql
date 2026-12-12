-- MySQL 8.0.16+; run in a new EMPTY nova_smart database.
CREATE TABLE roles (
    role_id BIGINT AUTO_INCREMENT NOT NULL,
    role_code VARCHAR(10) NOT NULL UNIQUE,
    role_name VARCHAR(80) NOT NULL,
    PRIMARY KEY (role_id)
);

CREATE TABLE users (
    user_id BIGINT AUTO_INCREMENT NOT NULL,
    role_id BIGINT NOT NULL,
    FOREIGN KEY (role_id) REFERENCES roles(role_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    username VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    status VARCHAR(10) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL,
    PRIMARY KEY (user_id),
    CHECK (status IN ('ACTIVE','LOCKED'))
);

CREATE TABLE login_events (
    event_id BIGINT AUTO_INCREMENT NOT NULL,
    user_id BIGINT,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    attempted_username VARCHAR(50) NOT NULL,
    result VARCHAR(10) NOT NULL,
    occurred_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (event_id),
    CHECK (result IN ('SUCCESS','FAILED'))
);

CREATE TABLE categories (
    category_id BIGINT AUTO_INCREMENT NOT NULL,
    category_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    status VARCHAR(10) NOT NULL,
    PRIMARY KEY (category_id),
    CHECK (status IN ('ACTIVE','INACTIVE'))
);

CREATE TABLE units (
    unit_id BIGINT AUTO_INCREMENT NOT NULL,
    unit_code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(60) NOT NULL,
    quantity_type VARCHAR(12) NOT NULL,
    status VARCHAR(10) NOT NULL,
    PRIMARY KEY (unit_id),
    CHECK (quantity_type IN ('INTEGER','DECIMAL')),
    CHECK (status IN ('ACTIVE','INACTIVE'))
);

CREATE TABLE products (
    product_id BIGINT AUTO_INCREMENT NOT NULL,
    category_id BIGINT NOT NULL,
    FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    unit_id BIGINT NOT NULL,
    FOREIGN KEY (unit_id) REFERENCES units(unit_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    product_code VARCHAR(30) NOT NULL UNIQUE,
    barcode VARCHAR(50) UNIQUE,
    name VARCHAR(150) NOT NULL,
    current_price DECIMAL(18,0) NOT NULL,
    status VARCHAR(10) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (product_id),
    CHECK (status IN ('ACTIVE','INACTIVE')),
    CHECK (current_price >= 0)
);

CREATE TABLE price_history (
    price_history_id BIGINT AUTO_INCREMENT NOT NULL,
    product_id BIGINT NOT NULL,
    FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    changed_by BIGINT NOT NULL,
    FOREIGN KEY (changed_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    old_price DECIMAL(18,0),
    new_price DECIMAL(18,0) NOT NULL,
    changed_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (price_history_id),
    CHECK (old_price >= 0),
    CHECK (new_price >= 0)
);

CREATE TABLE suppliers (
    supplier_id BIGINT AUTO_INCREMENT NOT NULL,
    supplier_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(120),
    address VARCHAR(255) NOT NULL,
    status VARCHAR(10) NOT NULL,
    PRIMARY KEY (supplier_id),
    CHECK (status IN ('ACTIVE','INACTIVE'))
);

CREATE TABLE stock_receipts (
    receipt_id BIGINT AUTO_INCREMENT NOT NULL,
    receipt_code VARCHAR(30) NOT NULL UNIQUE,
    supplier_id BIGINT NOT NULL,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    created_by BIGINT NOT NULL,
    FOREIGN KEY (created_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    receipt_date DATE NOT NULL,
    status VARCHAR(12) NOT NULL,
    confirmed_by BIGINT,
    FOREIGN KEY (confirmed_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    confirmed_at TIMESTAMP(3),
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (receipt_id),
    CHECK (status IN ('DRAFT','CONFIRMED'))
);

CREATE TABLE stock_receipt_lines (
    receipt_line_id BIGINT AUTO_INCREMENT NOT NULL,
    receipt_id BIGINT NOT NULL,
    FOREIGN KEY (receipt_id) REFERENCES stock_receipts(receipt_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    product_id BIGINT NOT NULL,
    FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    planned_qty DECIMAL(18,3) NOT NULL,
    accepted_qty DECIMAL(18,3),
    unit_cost DECIMAL(18,0) NOT NULL,
    supplier_lot VARCHAR(50),
    manufactured_on DATE,
    expires_on DATE,
    delivered_qty DECIMAL(18,3) NOT NULL DEFAULT 0,
    damaged_qty DECIMAL(18,3) NOT NULL DEFAULT 0,
    PRIMARY KEY (receipt_line_id),
    CHECK (delivered_qty >= 0),
    CHECK (damaged_qty >= 0 AND damaged_qty <= delivered_qty),
    CHECK (accepted_qty IS NULL OR accepted_qty = delivered_qty-damaged_qty),
    CHECK (expires_on IS NULL OR manufactured_on IS NULL OR expires_on >= manufactured_on),
    CHECK (planned_qty > 0),
    CHECK (accepted_qty >= 0),
    CHECK (unit_cost >= 0)
);

CREATE TABLE batches (
    batch_id BIGINT AUTO_INCREMENT NOT NULL,
    receipt_line_id BIGINT NOT NULL UNIQUE,
    FOREIGN KEY (receipt_line_id) REFERENCES stock_receipt_lines(receipt_line_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    batch_code VARCHAR(40) NOT NULL UNIQUE,
    supplier_lot VARCHAR(50),
    manufactured_on DATE,
    expires_on DATE,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (batch_id),
    CHECK (expires_on IS NULL OR manufactured_on IS NULL OR expires_on >= manufactured_on)
);

CREATE TABLE stock_counts (
    count_id BIGINT AUTO_INCREMENT NOT NULL,
    count_code VARCHAR(30) NOT NULL UNIQUE,
    created_by BIGINT NOT NULL,
    FOREIGN KEY (created_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    counted_at TIMESTAMP(3) NOT NULL,
    status VARCHAR(12) NOT NULL,
    confirmed_by BIGINT,
    FOREIGN KEY (confirmed_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    confirmed_at TIMESTAMP(3),
    PRIMARY KEY (count_id),
    CHECK (status IN ('DRAFT','CONFIRMED'))
);

CREATE TABLE stock_count_lines (
    count_line_id BIGINT AUTO_INCREMENT NOT NULL,
    count_id BIGINT NOT NULL,
    FOREIGN KEY (count_id) REFERENCES stock_counts(count_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    batch_id BIGINT NOT NULL,
    FOREIGN KEY (batch_id) REFERENCES batches(batch_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    system_qty DECIMAL(18,3) NOT NULL,
    actual_qty DECIMAL(18,3),
    reason VARCHAR(255),
    PRIMARY KEY (count_line_id),
    UNIQUE (count_id,batch_id),
    CHECK (system_qty >= 0),
    CHECK (actual_qty >= 0)
);

CREATE TABLE stock_writeoffs (
    writeoff_id BIGINT AUTO_INCREMENT NOT NULL,
    batch_id BIGINT NOT NULL,
    FOREIGN KEY (batch_id) REFERENCES batches(batch_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    recorded_by BIGINT NOT NULL,
    FOREIGN KEY (recorded_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    quantity DECIMAL(18,3) NOT NULL,
    reason_type VARCHAR(12) NOT NULL,
    note VARCHAR(255),
    recorded_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (writeoff_id),
    CHECK (reason_type IN ('DAMAGED','BROKEN','EXPIRED')),
    CHECK (quantity > 0)
);

CREATE TABLE promotions (
    promotion_id BIGINT AUTO_INCREMENT NOT NULL,
    name VARCHAR(150) NOT NULL,
    discount_type VARCHAR(10) NOT NULL,
    discount_value DECIMAL(18,2) NOT NULL,
    starts_at TIMESTAMP(3) NOT NULL,
    ends_at TIMESTAMP(3) NOT NULL,
    min_quantity DECIMAL(18,3) NOT NULL DEFAULT 1,
    status VARCHAR(10) NOT NULL,
    created_by BIGINT NOT NULL,
    FOREIGN KEY (created_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    PRIMARY KEY (promotion_id),
    CHECK (discount_type IN ('PERCENT','FIXED')),
    CHECK (discount_type <> 'PERCENT' OR discount_value <= 100),
    CHECK (ends_at >= starts_at),
    CHECK (status IN ('ACTIVE','INACTIVE')),
    CHECK (discount_value > 0),
    CHECK (min_quantity > 0)
);

CREATE TABLE promotion_products (
    promotion_id BIGINT NOT NULL,
    FOREIGN KEY (promotion_id) REFERENCES promotions(promotion_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    product_id BIGINT NOT NULL,
    FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    PRIMARY KEY (promotion_id,product_id)
);

CREATE TABLE invoices (
    invoice_id BIGINT AUTO_INCREMENT NOT NULL,
    invoice_code VARCHAR(30) NOT NULL UNIQUE,
    cashier_id BIGINT NOT NULL,
    FOREIGN KEY (cashier_id) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    sold_at TIMESTAMP(3) NOT NULL,
    status VARCHAR(12) NOT NULL,
    payment_method VARCHAR(10) NOT NULL,
    subtotal DECIMAL(18,0) NOT NULL,
    discount_total DECIMAL(18,0) NOT NULL,
    net_total DECIMAL(18,0) NOT NULL,
    amount_received DECIMAL(18,0) NOT NULL,
    change_amount DECIMAL(18,0) NOT NULL,
    cancelled_at TIMESTAMP(3),
    cancelled_by BIGINT,
    FOREIGN KEY (cancelled_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    cancel_reason VARCHAR(255),
    PRIMARY KEY (invoice_id),
    CHECK (status IN ('COMPLETED','CANCELLED')),
    CHECK (payment_method IN ('CASH','CARD')),
    CHECK (net_total = subtotal-discount_total),
    CHECK (amount_received = net_total+change_amount),
    CHECK (payment_method <> 'CARD' OR change_amount=0),
    CHECK (subtotal >= 0),
    CHECK (discount_total >= 0),
    CHECK (net_total >= 0),
    CHECK (amount_received >= 0),
    CHECK (change_amount >= 0)
);

CREATE TABLE invoice_lines (
    invoice_line_id BIGINT AUTO_INCREMENT NOT NULL,
    invoice_id BIGINT NOT NULL,
    FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    product_id BIGINT NOT NULL,
    FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    promotion_id BIGINT,
    FOREIGN KEY (promotion_id) REFERENCES promotions(promotion_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    quantity DECIMAL(18,3) NOT NULL,
    unit_price DECIMAL(18,0) NOT NULL,
    gross_amount DECIMAL(18,0) NOT NULL,
    discount_amount DECIMAL(18,0) NOT NULL,
    net_amount DECIMAL(18,0) NOT NULL,
    PRIMARY KEY (invoice_line_id),
    CHECK (net_amount=gross_amount-discount_amount),
    CHECK (quantity > 0),
    CHECK (unit_price >= 0),
    CHECK (gross_amount >= 0),
    CHECK (discount_amount >= 0),
    CHECK (net_amount >= 0)
);

CREATE TABLE sale_allocations (
    sale_allocation_id BIGINT AUTO_INCREMENT NOT NULL,
    invoice_line_id BIGINT NOT NULL,
    FOREIGN KEY (invoice_line_id) REFERENCES invoice_lines(invoice_line_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    batch_id BIGINT NOT NULL,
    FOREIGN KEY (batch_id) REFERENCES batches(batch_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    quantity DECIMAL(18,3) NOT NULL,
    PRIMARY KEY (sale_allocation_id),
    UNIQUE (invoice_line_id,batch_id),
    CHECK (quantity > 0)
);

CREATE TABLE item_returns (
    return_id BIGINT AUTO_INCREMENT NOT NULL,
    return_code VARCHAR(30) NOT NULL UNIQUE,
    invoice_line_id BIGINT NOT NULL,
    FOREIGN KEY (invoice_line_id) REFERENCES invoice_lines(invoice_line_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    created_by BIGINT NOT NULL,
    FOREIGN KEY (created_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    quantity DECIMAL(18,3) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    status VARCHAR(12) NOT NULL,
    refund_amount DECIMAL(18,0),
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    confirmed_by BIGINT,
    FOREIGN KEY (confirmed_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    confirmed_at TIMESTAMP(3),
    condition_status VARCHAR(12) NOT NULL DEFAULT 'SELLABLE',
    PRIMARY KEY (return_id),
    CHECK (status IN ('DRAFT','CONFIRMED')),
    CHECK (condition_status IN ('SELLABLE','DAMAGED','EXPIRED')),
    CHECK (quantity > 0),
    CHECK (refund_amount >= 0)
);

CREATE TABLE return_allocations (
    return_allocation_id BIGINT AUTO_INCREMENT NOT NULL,
    return_id BIGINT NOT NULL,
    FOREIGN KEY (return_id) REFERENCES item_returns(return_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    sale_allocation_id BIGINT NOT NULL,
    FOREIGN KEY (sale_allocation_id) REFERENCES sale_allocations(sale_allocation_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    quantity DECIMAL(18,3) NOT NULL,
    condition_status VARCHAR(12) NOT NULL,
    PRIMARY KEY (return_allocation_id),
    UNIQUE (return_id,sale_allocation_id,condition_status),
    CHECK (condition_status IN ('SELLABLE','DAMAGED','EXPIRED')),
    CHECK (quantity > 0)
);

CREATE TABLE stock_movements (
    movement_id BIGINT AUTO_INCREMENT NOT NULL,
    batch_id BIGINT NOT NULL,
    FOREIGN KEY (batch_id) REFERENCES batches(batch_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    performed_by BIGINT NOT NULL,
    FOREIGN KEY (performed_by) REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    movement_type VARCHAR(12) NOT NULL,
    quantity_delta DECIMAL(18,3) NOT NULL,
    receipt_line_id BIGINT,
    FOREIGN KEY (receipt_line_id) REFERENCES stock_receipt_lines(receipt_line_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    sale_allocation_id BIGINT,
    FOREIGN KEY (sale_allocation_id) REFERENCES sale_allocations(sale_allocation_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    return_allocation_id BIGINT,
    FOREIGN KEY (return_allocation_id) REFERENCES return_allocations(return_allocation_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    count_line_id BIGINT,
    FOREIGN KEY (count_line_id) REFERENCES stock_count_lines(count_line_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    writeoff_id BIGINT,
    FOREIGN KEY (writeoff_id) REFERENCES stock_writeoffs(writeoff_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    occurred_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (movement_id),
    UNIQUE (movement_type,receipt_line_id),
    UNIQUE (movement_type,sale_allocation_id),
    UNIQUE (movement_type,return_allocation_id),
    UNIQUE (movement_type,count_line_id),
    UNIQUE (movement_type,writeoff_id),
    CHECK (movement_type IN ('RECEIPT','SALE','RETURN','ADJUST','DAMAGE','CANCEL')),
    CHECK (quantity_delta <> 0),
    CHECK ((CASE WHEN receipt_line_id IS NULL THEN 0 ELSE 1 END + CASE WHEN sale_allocation_id IS NULL THEN 0 ELSE 1 END + CASE WHEN return_allocation_id IS NULL THEN 0 ELSE 1 END + CASE WHEN count_line_id IS NULL THEN 0 ELSE 1 END + CASE WHEN writeoff_id IS NULL THEN 0 ELSE 1 END) = 1),
    CHECK ((movement_type='RECEIPT' AND receipt_line_id IS NOT NULL AND quantity_delta>0) OR (movement_type IN ('SALE','CANCEL') AND sale_allocation_id IS NOT NULL AND ((movement_type='SALE' AND quantity_delta<0) OR (movement_type='CANCEL' AND quantity_delta>0))) OR (movement_type='RETURN' AND return_allocation_id IS NOT NULL AND quantity_delta>0) OR (movement_type='ADJUST' AND count_line_id IS NOT NULL) OR (movement_type='DAMAGE' AND writeoff_id IS NOT NULL AND quantity_delta<0)),
    CHECK (quantity_delta <> 0)
);