package com.nova.smart.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JDBC gateway. Values are always bound using prepared statements. */
public final class StoreDao {
    private final Connection connection;

    public StoreDao(Connection connection) {
        this.connection = connection;
    }

    public List<Map<String, Object>> list(String sql, Object... values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            try (ResultSet result = statement.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                while (result.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= result.getMetaData().getColumnCount(); i++) {
                        row.put(
                                result.getMetaData().getColumnLabel(i).toLowerCase(),
                                result.getObject(i));
                    }
                    rows.add(row);
                }
                return rows;
            }
        } catch (Exception error) {
            throw new IllegalStateException("Không thể đọc dữ liệu: " + error.getMessage(), error);
        }
    }

    public Map<String, Object> one(String sql, Object... values) {
        List<Map<String, Object>> rows = list(sql, values);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy bản ghi.");
        }
        return rows.getFirst();
    }

    public long insert(String sql, Object... values) {
        try (PreparedStatement statement =
                connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, values);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : 0;
            }
        } catch (Exception error) {
            throw new IllegalArgumentException(
                    "Không thể lưu. Kiểm tra mã trùng, dữ liệu và liên kết: " + error.getMessage(),
                    error);
        }
    }

    public void run(String sql, Object... values) {
        insert(sql, values);
    }

    private void bind(PreparedStatement statement, Object[] values) throws Exception {
        for (int i = 0; i < values.length; i++) {
            statement.setObject(i + 1, values[i]);
        }
    }

    public List<Map<String, Object>> listEntity(com.nova.smart.model.EntitySpec spec) {
        if (spec.table().equals("products")) {
            return list(
                    "SELECT p.*,c.name AS category,u.name AS unit FROM products p JOIN categories c"
                        + " ON c.category_id=p.category_id JOIN units u ON u.unit_id=p.unit_id"
                        + " ORDER BY p.product_id DESC");
        }
        if (spec.table().equals("users")) {
            return list(
                    "SELECT u.user_id,u.username,u.full_name,u.role_id,u.status,r.role_name AS role"
                        + " FROM users u JOIN roles r ON r.role_id=u.role_id ORDER BY u.user_id"
                        + " DESC");
        }
        String columns =
                spec.key()
                        + ","
                        + String.join(
                                ",",
                                spec.fields().stream()
                                        .map(com.nova.smart.model.EntitySpec.Field::name)
                                        .toList());
        return list(
                "SELECT "
                        + columns
                        + " FROM "
                        + spec.table()
                        + " ORDER BY "
                        + spec.key()
                        + " DESC");
    }

    public Map<String, Object> findEntity(
            com.nova.smart.model.EntitySpec spec, long id, boolean lock) {
        return one(
                "SELECT * FROM "
                        + spec.table()
                        + " WHERE "
                        + spec.key()
                        + "=?"
                        + (lock ? " FOR UPDATE" : ""),
                id);
    }

    public long insertEntity(com.nova.smart.model.EntitySpec spec, Map<String, Object> values) {
        return insert(
                "INSERT INTO "
                        + spec.table()
                        + " ("
                        + String.join(",", values.keySet())
                        + ") VALUES ("
                        + String.join(",", values.keySet().stream().map(k -> "?").toList())
                        + ")",
                values.values().toArray());
    }

    public void updateEntity(
            com.nova.smart.model.EntitySpec spec, long id, Map<String, Object> values) {
        var params = new ArrayList<Object>(values.values());
        params.add(id);
        run(
                "UPDATE "
                        + spec.table()
                        + " SET "
                        + String.join(",", values.keySet().stream().map(k -> k + "=?").toList())
                        + " WHERE "
                        + spec.key()
                        + "=?",
                params.toArray());
    }

    public void deleteEntity(com.nova.smart.model.EntitySpec spec, long id) {
        run("DELETE FROM " + spec.table() + " WHERE " + spec.key() + "=?", id);
    }

    public boolean hasReference(String table, String field, long id) {
        return !list("SELECT " + field + " FROM " + table + " WHERE " + field + "=?", id).isEmpty();
    }

    public void reference(String table, String key, Object id) {
        one(
                "SELECT "
                        + key
                        + " FROM "
                        + table
                        + " WHERE "
                        + key
                        + "=?"
                        + (table.equals("roles") ? "" : " AND status='ACTIVE'"),
                id);
    }

    public List<Map<String, Object>> options(String table) {
        String key =
                switch (table) {
                    case "categories" -> "category_id";
                    case "units" -> "unit_id";
                    case "roles" -> "role_id";
                    case "products" -> "product_id";
                    case "suppliers" -> "supplier_id";
                    default -> throw new IllegalArgumentException("Invalid table");
                };
        return list(
                "SELECT "
                        + key
                        + " AS id,"
                        + (table.equals("roles") ? "role_name" : "name")
                        + " AS name FROM "
                        + table
                        + (table.equals("roles") ? "" : " WHERE status='ACTIVE'")
                        + " ORDER BY "
                        + key);
    }

    public Map<String, Object> findDocument(String table, String key, long id) {
        return one("SELECT * FROM " + table + " WHERE " + key + "=? FOR UPDATE", id);
    }

    public void insertMovement(
            long batch,
            long user,
            String type,
            java.math.BigDecimal delta,
            String source,
            Object id) {
        run(
                "INSERT INTO stock_movements(batch_id,performed_by,movement_type,quantity_delta,"
                        + source
                        + ") VALUES (?,?,?,?,?)",
                batch,
                user,
                type,
                delta,
                id);
    }
}
