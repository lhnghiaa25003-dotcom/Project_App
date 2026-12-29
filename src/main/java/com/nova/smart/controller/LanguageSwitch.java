package com.nova.smart.controller;

import com.nova.smart.util.Lang;

import javafx.geometry.Pos;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/** Công tắc Tiếng Việt / English với ô sáng trượt sang ngôn ngữ đang dùng. */
public final class LanguageSwitch extends ToggleButton {
    private static final double HALF = 92;
    private final Region thumb = new Region();
    private Runnable changed = () -> {};

    public LanguageSwitch() {
        getStyleClass().add("language-switch");
        setAccessibleText("Ngôn ngữ / Language");
        thumb.getStyleClass().add("thumb");
        thumb.setMinSize(HALF, 28);
        thumb.setMaxSize(HALF, 28);
        StackPane track = new StackPane(thumb, new HBox(side("Tiếng Việt", "vi"), side("English", "en")));
        track.setAlignment(Pos.CENTER_LEFT);
        setGraphic(track);
        setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        setMaxWidth(Region.USE_PREF_SIZE);
        setSelected(Lang.english());
        thumb.setTranslateX(isSelected() ? HALF : 0);
        setOnAction(
                e -> {
                    setDisable(true);
                    Motion.shift(
                            thumb,
                            isSelected() ? HALF : 0,
                            () -> {
                                setDisable(false);
                                Lang.use(isSelected());
                                changed.run();
                            });
                });
    }

    public void onChanged(Runnable action) {
        changed = action;
    }

    private static Label side(String name, String style) {
        Label label = new Label(name);
        label.getStyleClass().add(style);
        label.setAlignment(Pos.CENTER);
        label.setMinSize(HALF, 28);
        label.setMaxSize(HALF, 28);
        return label;
    }
}
