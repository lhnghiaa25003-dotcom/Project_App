package com.nova.smart.service;

import static com.nova.smart.util.Rules.check;
import static com.nova.smart.util.Rules.id;
import static com.nova.smart.util.Rules.required;
import static com.nova.smart.util.Rules.text;

import com.nova.smart.config.Database;
import com.nova.smart.dao.Sql;
import com.nova.smart.dao.StoreDao;
import com.nova.smart.model.Session;

import org.mindrot.jbcrypt.BCrypt;

import java.util.Arrays;
import java.util.Map;

/** Authentication and authorization, checked at each service boundary. */
public final class AuthService {
    private final Database database;

    public AuthService(Database database) {
        this.database = database;
    }

    public boolean hasAccounts() {
        return database.read(dao -> !dao.list(Sql.SELECT_USERS_34).isEmpty());
    }

    public void createInitialAdmin(String username, String fullName, String password) {
        required(username, "tên đăng nhập");
        required(fullName, "họ tên");
        String hash = hash(password);
        database.tx(
                dao -> {
                    check(
                            dao.list(Sql.SELECT_USERS_34).isEmpty(),
                            "Hệ thống đã có tài khoản. Hãy đăng nhập.");
                    dao.run(
                            Sql.INSERT_USERS_35,
                            username.trim(),
                            fullName.trim(),
                            hash,
                            java.time.LocalDateTime.now());
                    return null;
                });
    }

    public Session login(String username, String password) {
        Session session =
                database.tx(
                        dao -> {
                            var rows = dao.list(Sql.SELECT_USERS_36, username);
                            Map<String, Object> row = rows.isEmpty() ? null : rows.getFirst();
                            boolean valid =
                                    row != null
                                            && "ACTIVE".equals(row.get("status"))
                                            && Arrays.asList("AD", "SP", "IM", "SM")
                                                    .contains(text(row, "role_code"))
                                            && BCrypt.checkpw(password, text(row, "password_hash"));
                            dao.run(
                                    Sql.INSERT_LOGIN_EVENTS_37,
                                    row == null ? null : row.get("user_id"),
                                    username,
                                    valid ? "SUCCESS" : "FAILED");
                            return valid
                                    ? new Session(
                                            id(row, "user_id"),
                                            username,
                                            text(row, "full_name"),
                                            text(row, "role_code"))
                                    : null;
                        });
        check(session != null, "Tên đăng nhập hoặc mật khẩu sai, hoặc tài khoản đã bị khóa.");
        return session;
    }

    public static void require(StoreDao dao, Session session, String... roles) {
        check(session != null, "Bạn cần đăng nhập.");
        Map<String, Object> row = dao.one(Sql.SELECT_USERS_38, session.userId());
        check(
                "ACTIVE".equals(row.get("status")) && session.role().equals(row.get("role_code")),
                "Phiên đăng nhập đã thay đổi. Hãy đăng nhập lại.");
        check(
                Arrays.asList(roles).contains(session.role()),
                "Vai trò của bạn không có quyền thực hiện chức năng này.");
    }

    public static String hash(String password) {
        check(
                password != null
                        && password.length() >= 8
                        && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
                "Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte.");
        return BCrypt.hashpw(password, BCrypt.gensalt(10));
    }
}
