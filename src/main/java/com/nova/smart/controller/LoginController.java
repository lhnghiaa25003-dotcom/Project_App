package com.nova.smart.controller;

import com.nova.smart.model.Session;
import com.nova.smart.service.AuthService;
import com.nova.smart.util.Lang;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/** FXML login and first-account setup screen. */
public final class LoginController {
    @FXML private TextField txtUsername;
    @FXML private TextField txtFullName;
    @FXML private PasswordField pwdPassword;
    @FXML private Label lblError;
    @FXML private Label lblDemo;
    @FXML private Label lblFullName;
    @FXML private Label lblSubtitle;
    @FXML private Button btnLogin;
    @FXML private VBox panel;
    @FXML private Parent view;
    @FXML private LanguageSwitch language;
    private AuthService auth;
    private Consumer<Session> onLogin;
    private boolean bootstrap;

    public void configure(
            AuthService auth, boolean local, Runnable onLanguage, Consumer<Session> onLogin) {
        this.auth = auth;
        this.onLogin = onLogin;
        Motion.enter(panel, 120);
        Motion.press(btnLogin);
        bootstrap = !auth.hasAccounts();
        txtFullName.setVisible(bootstrap);
        txtFullName.setManaged(bootstrap);
        lblFullName.setVisible(bootstrap);
        lblFullName.setManaged(bootstrap);
        lblDemo.setVisible(local);
        lblDemo.setManaged(local);
        if (bootstrap) {
            lblSubtitle.setText("Thiết lập tài khoản quản trị đầu tiên");
            btnLogin.setText("Tạo quản trị viên & đăng nhập");
        }
        Lang.apply(view);
        language.onChanged(
                () -> {
                    Lang.apply(view);
                    onLanguage.run();
                });
    }

    @FXML
    private void handleLogin() {
        try {
            if (bootstrap) {
                auth.createInitialAdmin(
                        txtUsername.getText(), txtFullName.getText(), pwdPassword.getText());
                bootstrap = false;
            }
            Session session = auth.login(txtUsername.getText().trim(), pwdPassword.getText());
            pwdPassword.clear();
            onLogin.accept(session);
        } catch (Exception error) {
            lblError.getProperties().put("vi", error.getMessage());
            Lang.apply(lblError);
            Motion.shake(panel);
            pwdPassword.clear();
        }
    }
}
