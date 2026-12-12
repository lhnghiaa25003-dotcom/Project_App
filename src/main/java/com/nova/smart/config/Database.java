package com.nova.smart.config;

import com.nova.smart.dao.StoreDao;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;
import java.util.function.Function;

/** Database configuration, schema initialization and atomic units of work. */
public final class Database {
    private final String url;
    private final String user;
    private final String password;
    private final boolean demo;

    public Database() {
        Path base = Path.of(System.getProperty("nova.home", ".")).toAbsolutePath().normalize();
        Properties properties = new Properties();
        try {
            if (Files.exists(base.resolve("db.properties"))) {
                try (var input = Files.newInputStream(base.resolve("db.properties"))) {
                    properties.load(input);
                }
            }
            Files.createDirectories(base.resolve("data"));
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
        url =
                System.getProperty(
                        "nova.jdbc.url",
                        properties.getProperty(
                                "jdbc.url",
                                "jdbc:h2:"
                                        + base.resolve("data/nova")
                                        + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE"));
        user = properties.getProperty("jdbc.user", "sa");
        password = properties.getProperty("jdbc.password", "");
        demo =
                Boolean.parseBoolean(
                        properties.getProperty(
                                "seed.demo", url.startsWith("jdbc:h2:") ? "true" : "false"));
    }

    public Database(String url) {
        this(url, true);
    }

    public Database(String url, boolean demo) {
        this.url = url;
        user = url.startsWith("jdbc:h2:") ? "sa" : "root";
        password = "";
        this.demo = demo;
    }

    public boolean isLocal() {
        return url.startsWith("jdbc:h2:");
    }

    public <T> T read(Function<StoreDao, T> work) {
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            return work.apply(new StoreDao(connection));
        } catch (RuntimeException error) {
            throw error;
        } catch (Exception error) {
            throw new IllegalStateException(
                    "Không kết nối được CSDL: " + error.getMessage(), error);
        }
    }

    public <T> T tx(Function<StoreDao, T> work) {
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            connection.setAutoCommit(false);
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            try {
                StoreDao dao = new StoreDao(connection);
                // A store-wide mutex gives deterministic lock ordering across desktop clients.
                dao.list("SELECT role_id FROM roles WHERE role_code='AD' FOR UPDATE");
                T result = work.apply(dao);
                connection.commit();
                return result;
            } catch (Throwable error) {
                connection.rollback();
                throw error;
            }
        } catch (RuntimeException error) {
            throw error;
        } catch (Exception error) {
            throw new IllegalStateException("Giao dịch đã hủy: " + error.getMessage(), error);
        }
    }

    public void initialize() {
        read(
                dao -> {
                    try {
                        dao.list("SELECT role_id FROM roles");
                    } catch (IllegalStateException absent) {
                        try (var input = Database.class.getResourceAsStream("/db/schema.sql")) {
                            String schema =
                                    new String(
                                            input.readAllBytes(),
                                            java.nio.charset.StandardCharsets.UTF_8);
                            for (String statement : schema.split(";")) {
                                if (!statement.isBlank()) {
                                    dao.run(statement);
                                }
                            }
                        } catch (Exception error) {
                            throw new IllegalStateException("Khởi tạo CSDL thất bại", error);
                        }
                    }
                    return null;
                });
        tx(
                dao -> {
                    if (dao.list("SELECT role_id FROM roles").isEmpty()) {
                        dao.run(
                                "INSERT INTO roles(role_code,role_name) VALUES ('AD','Quản trị"
                                        + " viên'),('SP','Nhân viên bán hàng'),('IM','Quản lý"
                                        + " kho'),('SM','Quản lý bán hàng')");
                    }
                    if (demo && dao.list("SELECT user_id FROM users").isEmpty()) {
                        DemoData.seed(dao);
                    }
                    return null;
                });
    }
}
