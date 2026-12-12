package com.nova.smart.config;

import com.nova.smart.dao.StoreDao;
import com.nova.smart.service.AuthService;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Fictional sample data for local demonstration only. */
final class DemoData {
    static void seed(StoreDao dao) {
        String hash = AuthService.hash("Nova@12345");
        for (String role : new String[] {"AD", "SP", "IM", "SM"}) {
            String name =
                    switch (role) {
                        case "AD" -> "admin";
                        case "SP" -> "sales";
                        case "IM" -> "inventory";
                        default -> "manager";
                    };
            dao.run(
                    "INSERT INTO users(role_id,username,full_name,password_hash,status,updated_at)"
                            + " VALUES ((SELECT role_id FROM roles WHERE"
                            + " role_code=?),?,?,?,'ACTIVE',?)",
                    role,
                    name,
                    "NOVA · " + name,
                    hash,
                    LocalDateTime.now());
        }
        dao.run(
                "INSERT INTO categories(category_code,name,status) VALUES ('FOOD','Thực"
                        + " phẩm','ACTIVE'),('DRINK','Đồ uống','ACTIVE'),('HOME','Chăm sóc gia"
                        + " đình','ACTIVE')");
        dao.run(
                "INSERT INTO units(unit_code,name,quantity_type,status) VALUES ('PCS','Cái /"
                        + " hộp','INTEGER','ACTIVE'),('KG','Kilôgam','DECIMAL','ACTIVE')");
        dao.run(
                "INSERT INTO suppliers(supplier_code,name,phone,email,address,status) VALUES"
                        + " ('NCC001','Nông sản Mekong','02923888888','demo@example.test','Cần"
                        + " Thơ','ACTIVE'),('NCC002','Phân phối NOVA','02923999999',NULL,'Cần"
                        + " Thơ','ACTIVE')");
        String[] names = {
            "Sữa tươi nguyên chất 1L",
            "Gạo thơm ST25",
            "Nước khoáng 500ml",
            "Mì ăn liền",
            "Dầu ăn 1L",
            "Táo đỏ",
            "Nước rửa chén 750ml",
            "Cà phê rang xay"
        };
        int[] prices = {35000, 32000, 6000, 4500, 48000, 59000, 39000, 65000};
        long receipt =
                dao.insert(
                        "INSERT INTO"
                            + " stock_receipts(receipt_code,supplier_id,created_by,receipt_date,status,confirmed_by,confirmed_at)"
                            + " VALUES ('PN-DEMO',1,3,?,'CONFIRMED',3,?)",
                        LocalDate.now(),
                        LocalDateTime.now());
        for (int i = 0; i < names.length; i++) {
            long product =
                    dao.insert(
                            "INSERT INTO"
                                + " products(category_id,unit_id,product_code,barcode,name,current_price,status)"
                                + " VALUES (?,?,?,?,?,?,'ACTIVE')",
                            i == 2 ? 2 : i == 6 ? 3 : 1,
                            (i == 1 || i == 5) ? 2 : 1,
                            String.format("SP%03d", i + 1),
                            "893000000" + (100 + i),
                            names[i],
                            prices[i]);
            dao.run(
                    "INSERT INTO"
                            + " price_history(product_id,changed_by,old_price,new_price,changed_at)"
                            + " VALUES (?,1,NULL,?,?)",
                    product,
                    prices[i],
                    LocalDateTime.now().minusDays(30));
            long line =
                    dao.insert(
                            "INSERT INTO"
                                + " stock_receipt_lines(receipt_id,product_id,planned_qty,delivered_qty,damaged_qty,accepted_qty,unit_cost,supplier_lot,manufactured_on,expires_on)"
                                + " VALUES (?,?,100,100,2,98,?,'DEMO',?,?)",
                            receipt,
                            product,
                            java.math.BigDecimal.valueOf(prices[i])
                                    .multiply(new java.math.BigDecimal("0.7")),
                            LocalDate.now().minusDays(10),
                            LocalDate.now().plusDays(i == 0 ? 7 : 90));
            long batch =
                    dao.insert(
                            "INSERT INTO"
                                + " batches(receipt_line_id,batch_code,supplier_lot,manufactured_on,expires_on)"
                                + " VALUES (?,?,'DEMO',?,?)",
                            line,
                            "LO-DEMO-" + (i + 1),
                            LocalDate.now().minusDays(10),
                            LocalDate.now().plusDays(i == 0 ? 7 : 90));
            dao.run(
                    "INSERT INTO"
                        + " stock_movements(batch_id,performed_by,movement_type,quantity_delta,receipt_line_id)"
                        + " VALUES (?,3,'RECEIPT',98,?)",
                    batch,
                    line);
        }
        long promo =
                dao.insert(
                        "INSERT INTO"
                            + " promotions(name,discount_type,discount_value,starts_at,ends_at,min_quantity,status,created_by)"
                            + " VALUES ('Ưu đãi khai trương','PERCENT',10,?,?,1,'ACTIVE',4)",
                        LocalDateTime.now().minusDays(1),
                        LocalDateTime.now().plusDays(30));
        dao.run("INSERT INTO promotion_products VALUES (?,1)", promo);
    }
}
