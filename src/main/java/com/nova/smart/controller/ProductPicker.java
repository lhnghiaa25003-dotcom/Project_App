package com.nova.smart.controller;

import com.nova.smart.util.Lang;

import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.text.Normalizer;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Chọn nhiều sản phẩm: tìm theo tên hoặc mã, lọc danh mục rồi chọn cả nhóm một lần. */
public final class ProductPicker extends VBox {
    /** Một dòng trong danh sách; giá đã được định dạng sẵn để hiển thị. */
    public record Item(
            long id, String name, String code, String barcode, String category, String price) {}

    private final List<Item> items;
    private final FilteredList<Item> shown;
    private final Set<Long> chosen = new LinkedHashSet<>();
    private final TextField search = new TextField();
    private final ComboBox<String> category = new ComboBox<>();
    private final CheckBox onlyChosen = new CheckBox(Lang.t("Chỉ xem món đã chọn"));
    private final Label summary = new Label();
    private final ListView<Item> list;

    public ProductPicker(List<Item> items, Collection<Long> picked) {
        this.items = items;
        shown = new FilteredList<>(FXCollections.observableArrayList(items));
        items.stream().map(Item::id).filter(picked::contains).forEach(chosen::add);
        list = new ListView<>(shown);
        getStyleClass().add("product-picker");

        search.setPromptText(Lang.t("Tìm theo tên, mã hoặc mã vạch…"));
        HBox.setHgrow(search, Priority.ALWAYS);
        String every = Lang.t("Tất cả danh mục");
        category.getItems().add(every);
        category.getItems().addAll(items.stream().map(Item::category).distinct().sorted().toList());
        category.setValue(every);
        category.setPrefWidth(200);
        search.textProperty().addListener((o, before, now) -> filter());
        category.setOnAction(e -> filter());
        onlyChosen.setOnAction(e -> filter());
        // Máy quét mã vạch gửi phím Enter: còn đúng một món thì chọn món đó, không lưu cả form.
        search.addEventFilter(
                KeyEvent.KEY_PRESSED,
                e -> {
                    if (e.getCode() == KeyCode.ENTER) {
                        e.consume();
                        if (shown.size() == 1) {
                            chosen.add(shown.getFirst().id());
                            search.selectAll();
                            refresh();
                        }
                    }
                });

        Button all = new Button();
        all.textProperty()
                .bind(
                        Bindings.createStringBinding(
                                () -> Lang.t("Chọn cả " + shown.size() + " món đang hiện"), shown));
        all.disableProperty().bind(Bindings.isEmpty(shown));
        all.getStyleClass().add("primary");
        all.setOnAction(
                e -> {
                    shown.forEach(item -> chosen.add(item.id()));
                    refresh();
                });
        Button none = new Button(Lang.t("Bỏ chọn món đang hiện"));
        none.disableProperty().bind(Bindings.isEmpty(shown));
        none.setOnAction(
                e -> {
                    shown.forEach(item -> chosen.remove(item.id()));
                    filter();
                });
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox actions = new HBox(10, all, none, gap, onlyChosen);
        actions.setAlignment(Pos.CENTER_LEFT);

        list.getStyleClass().add("picker-list");
        list.setCellFactory(view -> new Row());
        list.setPlaceholder(new Label(Lang.t("Không có món nào khớp.")));
        list.setOnKeyPressed(
                e -> {
                    Item item = list.getSelectionModel().getSelectedItem();
                    if (e.getCode() == KeyCode.SPACE && item != null) {
                        e.consume();
                        toggle(item);
                    }
                });
        VBox.setVgrow(list, Priority.ALWAYS);
        summary.getStyleClass().add("picker-summary");
        getChildren().addAll(new HBox(10, search, category), actions, list, summary);
        refresh();
    }

    public List<Long> chosen() {
        return List.copyOf(chosen);
    }

    private void filter() {
        String query = plain(search.getText().strip());
        boolean anyCategory = category.getSelectionModel().getSelectedIndex() <= 0;
        // Tách phần đã chọn ra bản sao để danh sách không nhảy khi đang bấm từng món.
        Set<Long> now = onlyChosen.isSelected() ? Set.copyOf(chosen) : null;
        shown.setPredicate(
                item ->
                        (anyCategory || item.category().equals(category.getValue()))
                                && (now == null || now.contains(item.id()))
                                && (plain(item.name()).contains(query)
                                        || plain(item.code()).contains(query)
                                        || item.barcode().contains(query)));
        refresh();
    }

    private void toggle(Item item) {
        if (!chosen.remove(item.id())) {
            chosen.add(item.id());
        }
        refresh();
    }

    private void refresh() {
        summary.setText(Lang.t("Đã chọn " + chosen.size() + " / " + items.size() + " sản phẩm"));
        list.refresh();
    }

    /** Bỏ dấu và chữ hoa để gõ "ca phe" vẫn ra "Cà phê". */
    private static String plain(String text) {
        return Normalizer.normalize(text.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd');
    }

    private final class Row extends ListCell<Item> {
        private final CheckBox box = new CheckBox();
        private final Label name = new Label();
        private final Label detail = new Label();
        private final Label price = new Label();
        private final HBox line;

        Row() {
            box.setMouseTransparent(true);
            box.setFocusTraversable(false);
            name.getStyleClass().add("picker-name");
            detail.getStyleClass().add("muted");
            price.setMinWidth(Region.USE_PREF_SIZE);
            VBox text = new VBox(1, name, detail);
            text.setMinWidth(0);
            HBox.setHgrow(text, Priority.ALWAYS);
            line = new HBox(12, box, text, price);
            line.setAlignment(Pos.CENTER_LEFT);
            setPrefWidth(0);
            setOnMouseClicked(
                    e -> {
                        if (getItem() != null) {
                            toggle(getItem());
                        }
                    });
        }

        @Override
        protected void updateItem(Item item, boolean empty) {
            super.updateItem(item, empty);
            setText(null);
            setGraphic(empty || item == null ? null : line);
            if (!empty && item != null) {
                box.setSelected(chosen.contains(item.id()));
                name.setText(item.name());
                detail.setText(item.code() + " · " + item.category());
                price.setText(item.price());
            }
        }
    }
}
