package com.nova.smart;

import com.nova.smart.config.Database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Reproducibly exports fictional seed records as MySQL-compatible INSERT statements. */
@EnabledIfSystemProperty(named = "nova.export.sample", matches = "true")
class SampleSqlExportTest {
    @Test
    void exportSeedRecords() throws Exception {
        Database database =
                new Database(
                        "jdbc:h2:mem:export"
                                + UUID.randomUUID()
                                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        database.initialize();
        StringBuilder sql =
                new StringBuilder(
                        "-- Fictional demo only. Import AFTER 01_schema_mysql.sql into an EMPTY"
                                + " database.\n"
                                + "-- Demo passwords: Nova@12345 (BCrypt hashes only in INSERT"
                                + " statements).\n"
                                + "START TRANSACTION;\n");
        List<String> tables =
                List.of(
                        "roles",
                        "users",
                        "login_events",
                        "categories",
                        "units",
                        "products",
                        "price_history",
                        "suppliers",
                        "stock_receipts",
                        "stock_receipt_lines",
                        "batches",
                        "stock_counts",
                        "stock_count_lines",
                        "stock_writeoffs",
                        "promotions",
                        "promotion_products",
                        "invoices",
                        "invoice_lines",
                        "sale_allocations",
                        "item_returns",
                        "return_allocations",
                        "stock_movements");
        database.read(
                dao -> {
                    for (String table : tables) {
                        for (var row : dao.list("SELECT * FROM " + table)) {
                            sql.append("INSERT INTO ")
                                    .append(table)
                                    .append(" (")
                                    .append(String.join(",", row.keySet()))
                                    .append(") VALUES (")
                                    .append(
                                            String.join(
                                                    ",",
                                                    row.values().stream()
                                                            .map(
                                                                    value -> {
                                                                        if (value == null) {
                                                                            return "NULL";
                                                                        }
                                                                        if (value
                                                                                instanceof Number) {
                                                                            return value.toString();
                                                                        }
                                                                        return "'"
                                                                                + value.toString()
                                                                                        .replace(
                                                                                                "'",
                                                                                                "''")
                                                                                + "'";
                                                                    })
                                                            .toList()))
                                    .append(");\n");
                        }
                    }
                    return null;
                });
        sql.append("COMMIT;\n");
        Files.writeString(Path.of("database/02_sample_data_mysql.sql"), sql);
    }
}
