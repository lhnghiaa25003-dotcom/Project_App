package com.nova.smart.controller;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

import java.util.Map;

/** Vector icons drawn on a 24 x 24 grid; colours come from CSS (.icon). */
public final class Icons {
    public static final String STAR =
            "M12 0C12.8 7.5 16.5 11.2 24 12C16.5 12.8 12.8 16.5 12 24C11.2 16.5 7.5 12.8 0 12"
                    + "C7.5 11.2 11.2 7.5 12 0Z";
    private static final Map<String, String> PATHS =
            Map.ofEntries(
                    Map.entry("home", "M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z"),
                    Map.entry(
                            "box",
                            "M20 2H4c-1 0-2 .9-2 2v3.01c0 .72.43 1.34 1 1.69V20c0 1.1 1.1 2 2 2h14c.9"
                                + " 0 2-.9 2-2V8.7c.57-.35 1-.97 1-1.69V4c0-1.1-1-2-2-2zm-5"
                                + " 12H9v-2h6v2zm5-7H4V4h16v3z"),
                    Map.entry(
                            "category",
                            "M12 2l-5.5 9h11L12 2zM17.5 13c-2.49 0-4.5 2.01-4.5 4.5s2.01 4.5 4.5 4.5"
                                    + " 4.5-2.01 4.5-4.5-2.01-4.5-4.5-4.5zM3 21.5h8v-8H3v8z"),
                    Map.entry(
                            "ruler",
                            "M21 6H3c-1.1 0-2 .9-2 2v8c0 1.1.9 2 2 2h18c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2zm0"
                                    + " 10H3V8h2v4h2V8h2v4h2V8h2v4h2V8h2v4h2V8h2v8z"),
                    Map.entry(
                            "people",
                            "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3"
                                + " 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3"
                                + " 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8"
                                + " 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97"
                                + " 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"),
                    Map.entry(
                            "trend",
                            "M16 6l2.29 2.29-4.88 4.88-4-4L2 16.59 3.41 18l6-6 4 4 6.3-6.29L22 12V6z"),
                    Map.entry(
                            "receipt",
                            "M18 17H6v-2h12v2zm0-4H6v-2h12v2zm0-4H6V7h12v2zM3 22l1.5-1.5L6 22l1.5-1.5L9"
                                    + " 22l1.5-1.5L12 22l1.5-1.5L15 22l1.5-1.5L18 22l1.5-1.5L21"
                                    + " 22V2l-1.5 1.5L18 2l-1.5 1.5L15 2l-1.5 1.5L12 2l-1.5 1.5L9 2 7.5"
                                    + " 3.5 6 2 4.5 3.5 3 2v20z"),
                    Map.entry(
                            "truck",
                            "M20 8h-3V4H3c-1.1 0-2 .9-2 2v11h2c0 1.66 1.34 3 3 3s3-1.34 3-3h6c0 1.66 1.34"
                                + " 3 3 3s3-1.34 3-3h2v-5l-3-4zM6 18.5c-.83 0-1.5-.67-1.5-1.5s.67-1.5"
                                + " 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zm13.5-9l1.96"
                                + " 2.5H17V9.5h2.5zm-1.5 9c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5"
                                + " 1.5.67 1.5 1.5-.67 1.5-1.5 1.5z"),
                    Map.entry(
                            "check",
                            "M19 3h-4.18C14.4 1.84 13.3 1 12 1c-1.3 0-2.4.84-2.82 2H5c-1.1 0-2 .9-2 2v14c0"
                                    + " 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zM10 17l-4-4"
                                    + " 1.41-1.41L10 14.17l6.59-6.59L18 9l-8 8z"),
                    Map.entry(
                            "history",
                            "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7"
                                    + " 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42C8.27 19.99"
                                    + " 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28"
                                    + " 2.54.72-1.21-3.5-2.08V8H12z"),
                    Map.entry(
                            "shield",
                            "M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4zm-2 16l-4-4"
                                    + " 1.41-1.41L10 14.17l6.59-6.59L18 9l-8 8z"),
                    Map.entry(
                            "list",
                            "M3 13h2v-2H3v2zm0 4h2v-2H3v2zm0-8h2V7H3v2zm4 4h14v-2H7v2zm0 4h14v-2H7v2zM7"
                                    + " 7v2h14V7H7z"),
                    Map.entry(
                            "calendar",
                            "M17 12h-5v5h5v-5zM16 1v2H8V1H6v2H5c-1.11 0-1.99.9-1.99 2L3 19c0 1.1.89 2 2"
                                    + " 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2h-1V1h-2zm3 18H5V8h14v11z"),
                    Map.entry(
                            "cart",
                            "M7 18c-1.1 0-1.99.9-1.99 2S5.9 22 7 22s2-.9 2-2-.9-2-2-2zM1 2v2h2l3.6"
                                    + " 7.59-1.35 2.45c-.16.28-.25.61-.25.96 0 1.1.9 2 2"
                                    + " 2h12v-2H7.42c-.14 0-.25-.11-.25-.25l.03-.12.9-1.63h7.45c.75 0"
                                    + " 1.41-.41 1.75-1.03L21 4.96 20 4H5.21l-.94-2H1zm16 16c-1.1"
                                    + " 0-1.99.9-1.99 2s.89 2 1.99 2 2-.9 2-2-.9-2-2-2z"),
                    Map.entry(
                            "undo",
                            "M12.5 8c-2.65 0-5.05.99-6.9 2.6L2 7v9h9l-3.62-3.62c1.39-1.16 3.16-1.88"
                                    + " 5.12-1.88 3.54 0 6.55 2.31 7.6 5.5l2.37-.78C21.08 11.03 17.15 8"
                                    + " 12.5 8z"),
                    Map.entry(
                            "tag",
                            "M21.41 11.58l-9-9C12.05 2.22 11.55 2 11 2H4c-1.1 0-2 .9-2 2v7c0 .55.22"
                                    + " 1.05.59 1.42l9 9c.36.36.86.58 1.41.58.55 0 1.05-.22"
                                    + " 1.41-.59l7-7c.37-.36.59-.86.59-1.41 0-.55-.23-1.06-.59-1.42zM5.5"
                                    + " 7C4.67 7 4 6.33 4 5.5S4.67 4 5.5 4 7 4.67 7 5.5 6.33 7 5.5 7z"),
                    Map.entry(
                            "star",
                            "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46"
                                    + " 4.73L5.82 21z"),
                    Map.entry(
                            "logout",
                            "M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2"
                                    + " .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"));

    private Icons() {}

    /** Icon inside a fixed square so labels next to it stay aligned. */
    public static Node of(String name, double size) {
        SVGPath path = new SVGPath();
        path.setContent(PATHS.get(name));
        path.getStyleClass().add("icon");
        path.setScaleX(size / 24);
        path.setScaleY(size / 24);
        StackPane box = new StackPane(new javafx.scene.Group(path));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        return box;
    }

    public static SVGPath star(double size) {
        SVGPath star = new SVGPath();
        star.setContent(STAR);
        star.getStyleClass().add("nova-star");
        star.setScaleX(size / 24);
        star.setScaleY(size / 24);
        return star;
    }
}
