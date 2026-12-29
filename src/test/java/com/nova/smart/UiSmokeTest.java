package com.nova.smart;

import static org.junit.jupiter.api.Assertions.*;

import com.nova.smart.config.Database;
import com.nova.smart.controller.MainController;
import com.nova.smart.service.AuthService;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

/** Opt-in JavaFX component smoke test; requires a graphical desktop. */
@EnabledIfSystemProperty(named = "nova.ui.smoke", matches = "true")
class UiSmokeTest {
    @Test
    void buildsEveryRoleScreenAndCapturesLayouts() throws Exception {
        CompletableFuture<Void> completed = new CompletableFuture<>();
        // Ảnh được chụp ngay khi mở màn hình nên phải tắt chuyển động.
        System.setProperty("nova.reduceMotion", "true");
        System.setProperty("nova.lang", "vi");
        Platform.startup(() -> {});
        Platform.runLater(
                () -> {
                    try {
                        Database database =
                                new Database(
                                        "jdbc:h2:mem:ui;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
                        database.initialize();
                        FXMLLoader loader =
                                new FXMLLoader(App.class.getResource("/fxml/main_view.fxml"));
                        Parent view = loader.load();
                        MainController controller = loader.getController();
                        Stage stage = new Stage();
                        Scene scene = new Scene(view, 1440, 1000);
                        scene.getStylesheets()
                                .add(App.class.getResource("/css/main_style.css").toExternalForm());
                        stage.setScene(scene);
                        controller.initializeApplication(database, stage);
                        stage.show();
                        capture(view, "login");
                        var staff = new AuthService(database).login("sales", "Nova@12345");
                        var sales = new com.nova.smart.service.SalesService(database);
                        long invoice =
                                sales.checkout(
                                        staff,
                                        java.util.List.of(
                                                new com.nova.smart.model.CartItem(
                                                        1, new java.math.BigDecimal("3")),
                                                new com.nova.smart.model.CartItem(
                                                        3, new java.math.BigDecimal("4"))),
                                        "CASH",
                                        new java.math.BigDecimal("200000"));
                        sales.saveReturn(
                                staff,
                                null,
                                com.nova.smart.util.Rules.id(
                                        sales.invoiceLines(staff, invoice).getFirst(),
                                        "invoice_line_id"),
                                java.math.BigDecimal.ONE,
                                "Đổi ý",
                                "SELLABLE");
                        var cartField = MainController.class.getDeclaredField("cart");
                        cartField.setAccessible(true);
                        @SuppressWarnings("unchecked")
                        var cart =
                                (java.util.List<com.nova.smart.model.CartItem>)
                                        cartField.get(controller);
                        cart.add(
                                new com.nova.smart.model.CartItem(
                                        1, new java.math.BigDecimal("2")));
                        cart.add(new com.nova.smart.model.CartItem(3, java.math.BigDecimal.ONE));
                        var identity = MainController.class.getDeclaredField("session");
                        identity.setAccessible(true);
                        for (String[] scenario :
                                new String[][] {
                                    {"admin", "catalogPage", "products"},
                                    {"admin", "catalogPage", "users"},
                                    {"admin", "catalogPage", "categories"},
                                    {"admin", "catalogPage", "units"},
                                    {"admin", "reportPage", "price"},
                                    {"inventory", "inventoryPage"},
                                    {"inventory", "receiptPage"},
                                    {"inventory", "catalogPage", "suppliers"},
                                    {"inventory", "countPage"},
                                    {"inventory", "movementPage"},
                                    {"inventory", "reportPage", "damage"},
                                    {"inventory", "reportPage", "received"},
                                    {"inventory", "reportPage", "supplier"},
                                    {"inventory", "reportPage", "stock"},
                                    {"inventory", "reportPage", "expiry"},
                                    {"sales", "posPage"},
                                    {"sales", "invoicePage"},
                                    {"sales", "returnPage"},
                                    {"manager", "catalogPage", "promotions"},
                                    {"manager", "reportPage", "best"},
                                    {"manager", "reportPage", "revenue"}
                                }) {
                            identity.set(
                                    controller,
                                    new AuthService(database).login(scenario[0], "Nova@12345"));
                            var shell = MainController.class.getDeclaredMethod("shell");
                            shell.setAccessible(true);
                            shell.invoke(controller);
                            var method =
                                    scenario.length == 3
                                            ? MainController.class.getDeclaredMethod(
                                                    scenario[1], String.class)
                                            : MainController.class.getDeclaredMethod(scenario[1]);
                            method.setAccessible(true);
                            if (scenario.length == 3) {
                                method.invoke(controller, scenario[2]);
                            } else {
                                method.invoke(controller);
                            }
                            if (scenario[1].equals("reportPage")) {
                                javafx.scene.layout.VBox content =
                                        (javafx.scene.layout.VBox)
                                                ((javafx.scene.layout.BorderPane) view).getCenter();
                                javafx.scene.layout.FlowPane filters =
                                        (javafx.scene.layout.FlowPane) content.getChildren().get(2);
                                filters.applyCss();
                                for (var node : filters.lookupAll(".combo-box")) {
                                    if (node instanceof javafx.scene.control.ComboBox<?> combo
                                            && !scenario[2].equals("stock")
                                            && !scenario[2].equals("revenue")
                                            && combo.getItems().size() > 1) {
                                        combo.getSelectionModel().select(1);
                                    }
                                }
                                for (var node : filters.getChildren()) {
                                    if (node instanceof javafx.scene.control.Button button
                                            && button.getText().equals("Xem báo cáo")) {
                                        button.fire();
                                    }
                                }
                            }
                            capture(view, String.join("-", scenario));
                            assertFalse(view.getChildrenUnmodifiable().isEmpty());
                        }
                        stage.close();
                        completed.complete(null);
                    } catch (Throwable failure) {
                        completed.completeExceptionally(failure);
                    } finally {
                        Platform.exit();
                    }
                });
        completed.get(90, TimeUnit.SECONDS);
    }

    private void capture(Parent view, String name) throws Exception {
        view.applyCss();
        view.layout();
        WritableImage image = view.snapshot(null, null);
        BufferedImage png =
                new BufferedImage(
                        (int) image.getWidth(),
                        (int) image.getHeight(),
                        BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < png.getHeight(); y++) {
            for (int x = 0; x < png.getWidth(); x++) {
                png.setRGB(x, y, image.getPixelReader().getArgb(x, y));
            }
        }
        Path folder = Path.of(System.getProperty("nova.ui.output", "target/ui-smoke"));
        Files.createDirectories(folder);
        ImageIO.write(png, "png", folder.resolve(name + ".png").toFile());
    }
}
