package com.nova.smart.model;

import java.util.List;

/** Whitelisted editable master-data fields. */
public record EntitySpec(String table, String key, String title, String role, List<Field> fields) {
    public record Field(String name, String label, String kind, String source) {}

    private static Field f(String name, String label, String kind, String source) {
        return new Field(name, label, kind, source);
    }

    public static List<EntitySpec> all() {
        return List.of(
                new EntitySpec(
                        "users",
                        "user_id",
                        "Tài khoản",
                        "AD",
                        List.of(
                                f("username", "Tên đăng nhập", "text", ""),
                                f("full_name", "Họ tên", "text", ""),
                                f("role_id", "Vai trò", "ref", "roles"),
                                f("status", "Trạng thái", "choice", "ACTIVE,LOCKED"))),
                new EntitySpec(
                        "categories",
                        "category_id",
                        "Danh mục",
                        "AD",
                        List.of(
                                f("category_code", "Mã danh mục", "text", ""),
                                f("name", "Tên danh mục", "text", ""),
                                f("status", "Trạng thái", "choice", "ACTIVE,INACTIVE"))),
                new EntitySpec(
                        "units",
                        "unit_id",
                        "Đơn vị tính",
                        "AD",
                        List.of(
                                f("unit_code", "Mã đơn vị", "text", ""),
                                f("name", "Tên đơn vị", "text", ""),
                                f("quantity_type", "Kiểu số lượng", "choice", "INTEGER,DECIMAL"),
                                f("status", "Trạng thái", "choice", "ACTIVE,INACTIVE"))),
                new EntitySpec(
                        "products",
                        "product_id",
                        "Sản phẩm",
                        "AD",
                        List.of(
                                f("product_code", "Mã sản phẩm", "text", ""),
                                f("barcode", "Mã vạch (không bắt buộc)", "optional", ""),
                                f("name", "Tên sản phẩm", "text", ""),
                                f("category_id", "Danh mục", "ref", "categories"),
                                f("unit_id", "Đơn vị tính", "ref", "units"),
                                f("current_price", "Giá hiện tại (VND)", "money", ""),
                                f("status", "Trạng thái", "choice", "ACTIVE,INACTIVE"))),
                new EntitySpec(
                        "suppliers",
                        "supplier_id",
                        "Nhà cung cấp",
                        "IM",
                        List.of(
                                f("supplier_code", "Mã nhà cung cấp", "text", ""),
                                f("name", "Tên nhà cung cấp", "text", ""),
                                f("phone", "Điện thoại", "text", ""),
                                f("email", "Email (không bắt buộc)", "optional", ""),
                                f("address", "Địa chỉ", "text", ""),
                                f("status", "Trạng thái", "choice", "ACTIVE,INACTIVE"))),
                new EntitySpec(
                        "promotions",
                        "promotion_id",
                        "Khuyến mãi",
                        "SM",
                        List.of(
                                f("name", "Tên chương trình", "text", ""),
                                f("discount_type", "Kiểu giảm", "choice", "PERCENT,FIXED"),
                                f("discount_value", "Mức giảm (% hoặc VND)", "decimal", ""),
                                f("starts_at", "Bắt đầu (yyyy-MM-dd HH:mm)", "datetime", ""),
                                f("ends_at", "Kết thúc (yyyy-MM-dd HH:mm)", "datetime", ""),
                                f("min_quantity", "Số lượng tối thiểu", "decimal", ""),
                                f("status", "Trạng thái", "choice", "ACTIVE,INACTIVE"))));
    }

    public static EntitySpec get(String table) {
        return all().stream().filter(s -> s.table.equals(table)).findFirst().orElseThrow();
    }
}
