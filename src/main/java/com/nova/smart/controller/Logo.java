package com.nova.smart.controller;

import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** Logo của cửa hàng. Thay ảnh trong resources/images là đổi được toàn bộ app. */
public final class Logo {
    private Logo() {}

    /** Biểu tượng chữ N, không kèm tên. */
    public static ImageView mark(double width) {
        return view("nova-mark", width);
    }

    /** Biểu tượng kèm chữ NOVA Smart. */
    public static ImageView full(double width) {
        return view("nova-logo", width);
    }

    /** Biểu tượng trên nền trắng, dùng ở chỗ nền tối. */
    public static Node badge(double size) {
        StackPane badge = new StackPane(mark(size * .68));
        badge.getStyleClass().add("logo-badge");
        badge.setMinSize(size, size);
        badge.setMaxSize(size, size);
        return badge;
    }

    public static void window(Stage stage) {
        String icon = Logo.class.getResource("/images/nova-icon.png").toExternalForm();
        for (int size : new int[] {16, 32, 48, 256}) {
            stage.getIcons().add(new Image(icon, size, size, true, true));
        }
    }

    private static ImageView view(String name, double width) {
        // Nạp gấp ba kích thước hiển thị để nét trên màn hình phóng to 150% - 200%.
        String url = Logo.class.getResource("/images/" + name + ".png").toExternalForm();
        ImageView view = new ImageView(new Image(url, width * 3, 0, true, true));
        view.setFitWidth(width);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        return view;
    }
}
