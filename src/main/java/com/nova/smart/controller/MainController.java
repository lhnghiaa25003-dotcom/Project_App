package com.nova.smart.controller;

import static com.nova.smart.util.Rules.*;

import com.nova.smart.config.Database;
import com.nova.smart.model.CartItem;
import com.nova.smart.model.EntitySpec;
import com.nova.smart.model.Session;
import com.nova.smart.service.AuthService;
import com.nova.smart.service.CatalogService;
import com.nova.smart.service.InventoryService;
import com.nova.smart.service.ReportService;
import com.nova.smart.service.SalesService;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Desktop presentation: gathers input, invokes services and displays their results. */
public final class MainController {
    @FXML private BorderPane root;
    private Database database;
    private AuthService auth;
    private CatalogService catalog;
    private InventoryService inventory;
    private SalesService sales;
    private ReportService reports;
    private Stage stage;
    private Session session;
    private VBox navigation;
    private final List<CartItem> cart = new ArrayList<>();
    private final Map<String, String> labels = new LinkedHashMap<>();

    public void initializeApplication(Database database, Stage stage) {
        this.database = database;
        this.stage = stage;
        auth = new AuthService(database);
        catalog = new CatalogService(database);
        inventory = new InventoryService(database);
        sales = new SalesService(database);
        reports = new ReportService(database);
        String[][] translations = {
            {"product_id", "ID sản phẩm"},
            {"product_code", "Mã sản phẩm"},
            {"name", "Tên"},
            {"barcode", "Mã vạch"},
            {"current_price", "Giá bán"},
            {"available", "Có thể bán"},
            {"unit", "Đơn vị"},
            {"stock", "Tồn thực tế"},
            {"sellable", "Tồn bán được"},
            {"status", "Trạng thái"},
            {"quantity", "Số lượng"},
            {"unit_price", "Đơn giá"},
            {"discount_amount", "Giảm giá"},
            {"net_amount", "Thành tiền"},
            {"gross_amount", "Trước giảm"},
            {"invoice_code", "Mã hóa đơn"},
            {"sold_at", "Ngày bán"},
            {"net_total", "Tổng thanh toán"},
            {"subtotal", "Tạm tính"},
            {"discount_total", "Tổng giảm"},
            {"amount_received", "Tiền nhận"},
            {"change_amount", "Tiền thừa"},
            {"payment_method", "Thanh toán"},
            {"cashier", "Thu ngân"},
            {"batch_code", "Mã lô"},
            {"expires_on", "Hạn sử dụng"},
            {"manufactured_on", "Ngày sản xuất"},
            {"supplier_lot", "Lô nhà cung cấp"},
            {"category", "Danh mục"},
            {"quantity_type", "Kiểu số lượng"},
            {"receipt_code", "Mã phiếu nhập"},
            {"receipt_date", "Ngày nhập"},
            {"supplier", "Nhà cung cấp"},
            {"confirmed_at", "Ngày xác nhận"},
            {"return_code", "Mã phiếu trả"},
            {"reason", "Lý do"},
            {"condition_status", "Tình trạng"},
            {"refund_amount", "Hoàn tiền"},
            {"returnable", "Còn được trả"},
            {"planned_qty", "Dự kiến"},
            {"delivered_qty", "Đã giao"},
            {"damaged_qty", "Hỏng"},
            {"accepted_qty", "Nhận tốt"},
            {"unit_cost", "Giá nhập"},
            {"count_code", "Mã kiểm kê"},
            {"counted_at", "Ngày kiểm kê"},
            {"system_qty", "Tồn chụp"},
            {"actual_qty", "Đếm thực tế"},
            {"movement_type", "Loại biến động"},
            {"quantity_delta", "Thay đổi"},
            {"occurred_at", "Thời điểm"},
            {"full_name", "Họ tên"},
            {"username", "Đăng nhập"},
            {"role_id", "ID vai trò"},
            {"label", "Nhóm báo cáo"},
            {"value", "Giá trị"},
            {"assessment", "Đánh giá"},
            {"delivered", "Tổng giao"},
            {"damaged", "Tổng hỏng"},
            {"accepted", "Tổng nhận tốt"},
            {"purchase_value", "Giá trị nhập VND"},
            {"receipt_count", "Số phiếu"},
            {"condition", "Phân loại"},
            {"changed_at", "Hiệu lực từ"},
            {"old_price", "Giá cũ"},
            {"new_price", "Giá mới"}
        };
        for (var pair : translations) {
            labels.put(pair[0], pair[1]);
        }
        labels.put("role", "Vai trò");
        for (var spec : EntitySpec.all()) {
            for (var field : spec.fields()) {
                labels.putIfAbsent(field.name(), field.label());
            }
        }
        login();
    }

    private void login() {
        session = null;
        cart.clear();
        root.setLeft(null);
        root.setTop(null);
        root.setBottom(null);
        try {
            javafx.fxml.FXMLLoader loader =
                    new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/login_view.fxml"));
            root.setCenter(loader.load());
            LoginController controller = loader.getController();
            controller.configure(
                    auth,
                    database.isLocal(),
                    identity -> {
                        session = identity;
                        shell();
                    });
        } catch (java.io.IOException error) {
            throw new IllegalStateException(error);
        }
    }

    private void shell() {
        navigation = new VBox();
        navigation.getStyleClass().add("sidebar");
        navigation
                .getChildren()
                .addAll(label("NOVA Smart", "brand"), label("RETAIL WORKSPACE", "brand-sub"));
        nav("Tổng quan", this::home);
        switch (session.role()) {
            case "AD" -> {
                nav("Sản phẩm", () -> catalogPage("products"));
                nav("Danh mục", () -> catalogPage("categories"));
                nav("Đơn vị tính", () -> catalogPage("units"));
                nav("Tài khoản & phân quyền", () -> catalogPage("users"));
                nav("Biến động giá", () -> reportPage("price"));
            }
            case "IM" -> {
                nav("Tồn kho & lô hàng", this::inventoryPage);
                nav("Phiếu nhập hàng", this::receiptPage);
                nav("Nhà cung cấp", () -> catalogPage("suppliers"));
                nav("Kiểm kê kho", this::countPage);
                nav("Lịch sử biến động", this::movementPage);
                nav("Chất lượng nhà cung cấp", () -> reportPage("damage"));
                nav("Nhập hàng theo lô", () -> reportPage("received"));
                nav("Lịch sử nhận hàng", () -> reportPage("supplier"));
                nav("Cảnh báo hạn dùng", () -> reportPage("expiry"));
            }
            case "SP" -> {
                nav("Bán hàng tại quầy", this::posPage);
                nav("Hóa đơn", this::invoicePage);
                nav("Trả hàng & hoàn tiền", this::returnPage);
            }
            case "SM" -> {
                nav("Chương trình khuyến mãi", () -> catalogPage("promotions"));
                nav("Sản phẩm bán chạy", () -> reportPage("best"));
            }
            default -> throw new IllegalStateException("Vai trò không hợp lệ.");
        }
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        navigation.getChildren().add(spacer);
        Label identity = label(session.fullName() + "\n" + roleName(), "brand-sub");
        identity.setWrapText(true);
        navigation.getChildren().addAll(identity, button("Đăng xuất", "", this::login));
        root.setLeft(
                new ScrollPane(navigation) {
                    {
                        setFitToWidth(true);
                        setFitToHeight(true);
                        setHbarPolicy(ScrollBarPolicy.NEVER);
                        setStyle("-fx-background-color: #0d2b50;");
                    }
                });
        root.setBottom(
                label(
                        database.isLocal()
                                ? "  CSDL cục bộ · Dữ liệu được lưu trong thư mục data/"
                                : "  MySQL · Dữ liệu cửa hàng",
                        "muted"));
        home();
    }

    private String roleName() {
        return switch (session.role()) {
            case "AD" -> "Quản trị viên";
            case "IM" -> "Quản lý kho";
            case "SP" -> "Nhân viên bán hàng";
            default -> "Quản lý bán hàng";
        };
    }

    private void nav(String title, Runnable action) {
        navigation
                .getChildren()
                .add(
                        button(
                                title,
                                "",
                                () -> {
                                    for (Node n : navigation.getChildren()) {
                                        n.getStyleClass().remove("active");
                                    }
                                    safe(action);
                                }));
    }

    private VBox page(String title, String description) {
        try {
            var loader =
                    new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/workspace_view.fxml"));
            VBox page = loader.load();
            ((Label) loader.getNamespace().get("lblTitle")).setText(title);
            ((Label) loader.getNamespace().get("lblDescription")).setText(description);
            root.setCenter(page);
            return page;
        } catch (java.io.IOException error) {
            throw new IllegalStateException(error);
        }
    }

    private void home() {
        VBox page =
                page(
                        "Xin chào, " + session.fullName(),
                        "Không gian làm việc · " + roleName() + " · " + LocalDate.now());
        HBox cards = new HBox(18);
        String[][] entries =
                switch (session.role()) {
                    case "AD" ->
                            new String[][] {
                                {"Quản trị dữ liệu", "Sản phẩm, danh mục, đơn vị, tài khoản"},
                                {"Giá bán theo thời điểm", "Lưu lịch sử và giữ nguyên giá hóa đơn"}
                            };
                    case "IM" ->
                            new String[][] {
                                {
                                    "Kiểm soát tồn theo lô",
                                    "Nhập kho, kiểm kê, hàng hỏng và hạn dùng"
                                },
                                {"Bốn báo cáo kho", "Chất lượng, nhận hàng và cảnh báo hết hạn"}
                            };
                    case "SP" ->
                            new String[][] {
                                {"Bán hàng tại quầy", "Tìm mã vạch, áp dụng ưu đãi và thanh toán"},
                                {"Chăm sóc sau bán", "Tra hóa đơn, hủy hợp lệ và hoàn tiền"}
                            };
                    default ->
                            new String[][] {
                                {"Chương trình khuyến mãi", "Giảm theo phần trăm hoặc số tiền"},
                                {"Theo dõi bán chạy", "Số bán ròng sau trả hàng theo đơn vị"}
                            };
                };
        for (var entry : entries) {
            VBox card = new VBox(12, label(entry[0], "header"), label(entry[1], "muted"));
            card.getStyleClass().add("card");
            HBox.setHgrow(card, Priority.ALWAYS);
            cards.getChildren().add(card);
        }
        Label tip =
                new Label(
                        "Chọn chức năng ở thanh bên để bắt đầu.\n\n"
                            + "Phiếu nháp chưa thay đổi tồn kho. Xác nhận phiếu hoặc hoàn tất thanh"
                            + " toán để ghi nhận giao dịch.\n"
                            + "Dữ liệu có lịch sử được giữ lại; tài khoản hoặc danh mục sẽ được"
                            + " khóa/ngừng hoạt động khi cần.");
        tip.setWrapText(true);
        tip.getStyleClass().add("card");
        page.getChildren().addAll(cards, tip);
    }

    private TableView<Map<String, Object>> table(List<Map<String, Object>> rows) {
        TableView<Map<String, Object>> table = new TableView<>();
        table.setPlaceholder(label("Chưa có dữ liệu phù hợp", "muted"));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        if (!rows.isEmpty()) {
            var keys = new ArrayList<>(rows.getFirst().keySet());
            List<String> priority =
                    List.of(
                            "name",
                            "product_code",
                            "batch_code",
                            "quantity",
                            "current_price",
                            "available",
                            "unit",
                            "stock",
                            "sellable",
                            "expires_on");
            keys.sort(
                    java.util.Comparator.comparingInt(
                            k -> priority.contains(k) ? priority.indexOf(k) : 100));
            for (String key : keys) {
                if (key.endsWith("_id")
                        || key.equals("index")
                        || List.of(
                                        "password_hash",
                                        "promotion_id",
                                        "created_by",
                                        "confirmed_by",
                                        "cancelled_by",
                                        "cashier_id",
                                        "supplier_id",
                                        "receipt_line_id")
                                .contains(key)) {
                    continue;
                }
                TableColumn<Map<String, Object>, String> column =
                        new TableColumn<>(labels.getOrDefault(key, key));
                column.setCellValueFactory(
                        cell -> new ReadOnlyStringWrapper(format(cell.getValue().get(key))));
                column.setPrefWidth(
                        key.equals("name") || key.equals("label")
                                ? 205
                                : key.contains("code")
                                        ? 185
                                        : key.contains("qty")
                                                        || key.equals("quantity")
                                                        || key.equals("stock")
                                                        || key.equals("sellable")
                                                ? 100
                                                : 140);
                table.getColumns().add(column);
            }
        }
        table.setItems(FXCollections.observableArrayList(rows));
        VBox.setVgrow(table, Priority.ALWAYS);
        return table;
    }

    private String format(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof BigDecimal number) {
            return number.stripTrailingZeros().toPlainString();
        }
        return value.toString();
    }

    private VBox search(TableView<Map<String, Object>> table, List<Map<String, Object>> rows) {
        TextField search = new TextField();
        search.setPromptText("Tìm theo mã, tên, ngày, trạng thái…");
        search.setPrefWidth(330);
        ComboBox<String> field = new ComboBox<>();
        field.getItems().add("Tất cả trường");
        if (!rows.isEmpty()) {
            field.getItems().addAll(rows.getFirst().keySet());
        }
        javafx.util.StringConverter<String> fieldNames =
                new javafx.util.StringConverter<>() {
                    public String toString(String value) {
                        return value == null ? "" : labels.getOrDefault(value, value);
                    }

                    public String fromString(String value) {
                        return value;
                    }
                };
        field.setConverter(fieldNames);
        field.setValue("Tất cả trường");
        field.setPrefWidth(150);
        ComboBox<String> exact = new ComboBox<>();
        exact.getItems().add("Tất cả giá trị");
        exact.setValue("Tất cả giá trị");
        exact.setPrefWidth(170);
        DatePicker from = new DatePicker();
        from.setPromptText("Từ ngày");
        from.setPrefWidth(145);
        DatePicker to = new DatePicker();
        to.setPromptText("Đến ngày");
        to.setPrefWidth(145);
        ComboBox<String> dateField = new ComboBox<>();
        if (!rows.isEmpty()) {
            for (String key : rows.getFirst().keySet()) {
                if (key.endsWith("_at") || key.endsWith("_date") || key.endsWith("_on")) {
                    dateField.getItems().add(key);
                }
            }
        }
        if (!dateField.getItems().isEmpty()) {
            dateField.setValue(dateField.getItems().getFirst());
        }
        dateField.setPrefWidth(150);
        dateField.setConverter(fieldNames);
        Runnable apply =
                () -> {
                    String q = search.getText().toLowerCase().trim();
                    table.setItems(
                            FXCollections.observableArrayList(
                                    rows.stream()
                                            .filter(
                                                    r -> {
                                                        boolean matches =
                                                                r.values().stream()
                                                                        .anyMatch(
                                                                                v ->
                                                                                        v != null
                                                                                                && v.toString()
                                                                                                        .toLowerCase()
                                                                                                        .contains(
                                                                                                                q));
                                                        if (!field.getValue()
                                                                        .equals("Tất cả trường")
                                                                && exact.getValue() != null
                                                                && !exact.getValue()
                                                                        .equals("Tất cả giá trị")) {
                                                            matches &=
                                                                    format(r.get(field.getValue()))
                                                                            .equals(
                                                                                    exact
                                                                                            .getValue());
                                                        }
                                                        if (dateField.getValue() != null
                                                                && (from.getValue() != null
                                                                        || to.getValue() != null)) {
                                                            LocalDate day =
                                                                    date(
                                                                            r.get(
                                                                                    dateField
                                                                                            .getValue()));
                                                            matches &=
                                                                    day != null
                                                                            && (from.getValue()
                                                                                            == null
                                                                                    || !day
                                                                                            .isBefore(
                                                                                                    from
                                                                                                            .getValue()))
                                                                            && (to.getValue()
                                                                                            == null
                                                                                    || !day.isAfter(
                                                                                            to
                                                                                                    .getValue()));
                                                        }
                                                        return matches;
                                                    })
                                            .toList()));
                };
        field.setOnAction(
                e -> {
                    exact.getItems().setAll("Tất cả giá trị");
                    if (!field.getValue().equals("Tất cả trường")) {
                        exact.getItems()
                                .addAll(
                                        rows.stream()
                                                .map(r -> format(r.get(field.getValue())))
                                                .distinct()
                                                .sorted()
                                                .toList());
                    }
                    exact.setValue("Tất cả giá trị");
                    apply.run();
                });
        exact.setOnAction(e -> apply.run());
        dateField.setOnAction(e -> apply.run());
        from.setOnAction(e -> apply.run());
        to.setOnAction(e -> apply.run());
        search.textProperty().addListener((o, a, b) -> apply.run());
        VBox controls = new VBox(8, search, new HBox(8, field, exact));
        if (!dateField.getItems().isEmpty()) {
            controls.getChildren().add(new HBox(8, dateField, from, to));
        }
        return controls;
    }

    private Map<String, Object> selected(TableView<Map<String, Object>> table) {
        var row = table.getSelectionModel().getSelectedItem();
        check(row != null, "Chọn một dòng dữ liệu trước.");
        return row;
    }

    private void catalogPage(String name) {
        var spec = EntitySpec.get(name);
        var rows = catalog.list(session, name);
        VBox page =
                page(
                        spec.title(),
                        "Thêm, sửa và tra cứu. Bản ghi có lịch sử sẽ được ngừng hoạt động khi"
                                + " xóa.");
        var table = table(rows);
        HBox actions =
                new HBox(
                        10,
                        search(table, rows),
                        button("+ Thêm", "primary", () -> editMaster(spec, null)),
                        button("Sửa", "", () -> editMaster(spec, selected(table))),
                        button(
                                "Xóa / ngừng",
                                "danger",
                                () -> {
                                    var row = selected(table);
                                    if (confirm(
                                            "Xóa bản ghi chưa dùng hoặc ngừng hoạt động bản ghi có"
                                                    + " lịch sử?")) {
                                        catalog.delete(session, name, id(row, spec.key()));
                                        catalogPage(name);
                                    }
                                }));
        if (name.equals("suppliers")) {
            actions.getChildren()
                    .add(
                            button(
                                    "Lịch sử nhập",
                                    "",
                                    () -> {
                                        reportPage("supplier", id(selected(table), "supplier_id"));
                                    }));
        }
        if (name.equals("products")) {
            actions.getChildren()
                    .add(button("Đặt giá & hiệu lực", "", () -> priceDialog(selected(table))));
        }
        if (name.equals("users")) {
            actions.getChildren()
                    .add(
                            button(
                                    "Đặt lại mật khẩu",
                                    "",
                                    () -> {
                                        var row = selected(table);
                                        Form form = new Form("Đặt lại mật khẩu");
                                        form.password("password", "Mật khẩu mới");
                                        form.show(
                                                values -> {
                                                    catalog.resetPassword(
                                                            session,
                                                            id(row, "user_id"),
                                                            text(values, "password"));
                                                    info("Đã đặt lại mật khẩu.");
                                                });
                                    }));
        }
        page.getChildren()
                .addAll(
                        wrap(actions),
                        table,
                        button("Xuất CSV", "", () -> export(table.getItems())));
    }

    private void editMaster(EntitySpec spec, Map<String, Object> old) {
        Form form = new Form((old == null ? "Thêm " : "Sửa ") + spec.title());
        for (var field : spec.fields()) {
            Object value = old == null ? null : old.get(field.name());
            switch (field.kind()) {
                case "choice" ->
                        form.choice(
                                field.name(),
                                field.label(),
                                field.source().split(","),
                                value == null ? null : value.toString());
                case "ref" ->
                        form.reference(field.name(), field.label(), field.source(), value, false);
                default ->
                        form.text(
                                field.name(),
                                field.label(),
                                value == null
                                        ? (field.kind().equals("datetime")
                                                ? LocalDateTime.now()
                                                        .withSecond(0)
                                                        .withNano(0)
                                                        .toString()
                                                : field.kind().equals("money")
                                                        ? "0"
                                                        : field.name().equals("min_quantity")
                                                                ? "1"
                                                                : "")
                                        : format(value));
            }
        }
        if (spec.table().equals("users")) {
            form.password(
                    "password",
                    old == null ? "Mật khẩu khởi tạo" : "Mật khẩu mới (để trống để giữ)");
        }
        List<CheckBox> productBoxes = new ArrayList<>();
        if (spec.table().equals("promotions")) {
            List<Long> picked =
                    old == null
                            ? List.of()
                            : catalog.promotionProducts(session, id(old, spec.key()));
            VBox products = new VBox(6);
            for (var product : catalog.options(session, "products")) {
                CheckBox box = new CheckBox(text(product, "name"));
                box.setUserData(id(product, "id"));
                box.setSelected(picked.contains(id(product, "id")));
                productBoxes.add(box);
                products.getChildren().add(box);
            }
            form.addNode("Áp dụng cho sản phẩm", products);
        }
        form.show(
                values -> {
                    catalog.save(
                            session,
                            spec.table(),
                            old == null ? null : id(old, spec.key()),
                            values,
                            text(values, "password"),
                            productBoxes.stream()
                                    .filter(CheckBox::isSelected)
                                    .map(b -> (Long) b.getUserData())
                                    .toList());
                    catalogPage(spec.table());
                });
    }

    private void priceDialog(Map<String, Object> product) {
        Form form = new Form("Giá bán · " + product.get("name"));
        form.text("price", "Giá mới (VND)", format(product.get("current_price")));
        form.text(
                "at",
                "Hiệu lực từ (yyyy-MM-dd HH:mm)",
                LocalDateTime.now().withSecond(0).withNano(0).toString());
        form.show(
                v -> {
                    catalog.changePrice(
                            session,
                            id(product, "product_id"),
                            decimal(v.get("price")),
                            LocalDateTime.parse(text(v, "at").replace(' ', 'T')));
                    catalogPage("products");
                });
    }

    private void posPage() {
        VBox page =
                page(
                        "Bán hàng tại quầy",
                        "Giá và ưu đãi được kiểm tra lại khi thanh toán. Quét mã vạch vào ô tìm"
                                + " kiếm.");
        var products = sales.products(session);
        var productTable = table(products);
        var cartTable = table(cart.isEmpty() ? List.of() : sales.quote(session, cart));
        productTable
                .getColumns()
                .removeIf(
                        c ->
                                !List.of("Tên", "Giá bán", "Có thể bán", "Đơn vị")
                                        .contains(c.getText()));
        productTable
                .getColumns()
                .forEach(c -> c.setPrefWidth(c.getText().equals("Tên") ? 210 : 105));
        cartTable
                .getColumns()
                .removeIf(
                        c ->
                                !List.of("Tên", "Số lượng", "Đơn giá", "Giảm giá", "Thành tiền")
                                        .contains(c.getText()));
        cartTable.getColumns().forEach(c -> c.setPrefWidth(c.getText().equals("Tên") ? 175 : 100));
        VBox left =
                new VBox(
                        12,
                        search(productTable, products),
                        productTable,
                        button(
                                "Thêm sản phẩm đã chọn →",
                                "primary",
                                () -> quantityDialog(productTable, false)));
        VBox right = new VBox(12, label("Giỏ hàng", "header"), cartTable);
        VBox.setVgrow(cartTable, Priority.ALWAYS);
        HBox cartActions =
                new HBox(
                        8,
                        button(
                                "Đổi số lượng",
                                "",
                                () -> {
                                    var item = selected(cartTable);
                                    TextInputDialog input =
                                            new TextInputDialog(format(item.get("quantity")));
                                    input.setHeaderText("Số lượng mới");
                                    input.showAndWait()
                                            .ifPresent(
                                                    q ->
                                                            safe(
                                                                    () -> {
                                                                        var next =
                                                                                new ArrayList<>(
                                                                                        cart);
                                                                        next.removeIf(
                                                                                c ->
                                                                                        c
                                                                                                        .productId()
                                                                                                == id(
                                                                                                        item,
                                                                                                        "product_id"));
                                                                        next.add(
                                                                                new CartItem(
                                                                                        id(
                                                                                                item,
                                                                                                "product_id"),
                                                                                        decimal(
                                                                                                q)));
                                                                        sales.quote(session, next);
                                                                        cart.clear();
                                                                        cart.addAll(next);
                                                                        posPage();
                                                                    }));
                                }),
                        button(
                                "Bỏ dòng",
                                "danger",
                                () -> {
                                    var item = selected(cartTable);
                                    cart.removeIf(c -> c.productId() == id(item, "product_id"));
                                    posPage();
                                }),
                        button(
                                "Xóa giỏ",
                                "",
                                () -> {
                                    cart.clear();
                                    posPage();
                                }));
        BigDecimal total =
                cartTable.getItems().stream()
                        .map(r -> decimal(r.get("net_amount")))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        right.getChildren()
                .addAll(
                        cartActions,
                        label("Thanh toán: " + format(total) + " VND", "metric"),
                        button("Thanh toán & xuất hóa đơn", "primary", () -> payment(total)));
        SplitPane split = new SplitPane(left, right);
        split.setDividerPositions(0.5);
        VBox.setVgrow(split, Priority.ALWAYS);
        page.getChildren().add(split);
        productTable.setOnMouseClicked(
                e -> {
                    if (e.getClickCount() == 2) {
                        safe(() -> quantityDialog(productTable, false));
                    }
                });
    }

    private void quantityDialog(TableView<Map<String, Object>> products, boolean ignored) {
        var product = selected(products);
        TextInputDialog input = new TextInputDialog("1");
        input.setHeaderText("Số lượng · " + product.get("name"));
        input.showAndWait()
                .ifPresent(
                        q ->
                                safe(
                                        () -> {
                                            var next = new ArrayList<>(cart);
                                            next.add(
                                                    new CartItem(
                                                            id(product, "product_id"), decimal(q)));
                                            var quote = sales.quote(session, next);
                                            cart.clear();
                                            for (var line : quote) {
                                                cart.add(
                                                        new CartItem(
                                                                id(line, "product_id"),
                                                                decimal(line.get("quantity"))));
                                            }
                                            posPage();
                                        }));
    }

    private void payment(BigDecimal total) {
        check(!cart.isEmpty(), "Giỏ hàng đang trống.");
        Form form = new Form("Thanh toán hóa đơn");
        form.choice("method", "Phương thức", new String[] {"CASH", "CARD"}, "CASH");
        form.text("received", "Tiền nhận (VND)", format(total));
        form.addNode("Cần thanh toán", label(format(total) + " VND", "metric"));
        form.show(
                v -> {
                    long invoice =
                            sales.checkout(
                                    session,
                                    List.copyOf(cart),
                                    text(v, "method"),
                                    decimal(v.get("received")));
                    cart.clear();
                    invoicePage();
                    showInvoice(invoice);
                });
    }

    private void invoicePage() {
        var rows = sales.invoices(session);
        VBox page =
                page(
                        "Hóa đơn bán hàng",
                        "Tra cứu hóa đơn, in bản lưu hoặc hủy hóa đơn chưa có trả hàng xác nhận.");
        var table = table(rows);
        page.getChildren()
                .addAll(
                        wrap(
                                new HBox(
                                        10,
                                        search(table, rows),
                                        button(
                                                "Xem / In / Trả hàng",
                                                "primary",
                                                () ->
                                                        showInvoice(
                                                                id(selected(table), "invoice_id"))),
                                        button(
                                                "Hủy hóa đơn",
                                                "danger",
                                                () -> {
                                                    long invoice =
                                                            id(selected(table), "invoice_id");
                                                    reason(
                                                            "Lý do hủy hóa đơn",
                                                            r -> {
                                                                if (confirm(
                                                                        "Hủy hóa đơn và hoàn lại"
                                                                            + " tồn kho đúng một"
                                                                            + " lần?")) {
                                                                    sales.cancel(
                                                                            session, invoice, r);
                                                                    invoicePage();
                                                                }
                                                            });
                                                }))),
                        table,
                        button("Xuất CSV", "", () -> export(table.getItems())));
    }

    private void showInvoice(long invoiceId) {
        var invoice =
                sales.invoices(session).stream()
                        .filter(r -> id(r, "invoice_id") == invoiceId)
                        .findFirst()
                        .orElseThrow();
        var lines = sales.invoiceLines(session, invoiceId);
        var table = table(lines);
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle("Hóa đơn " + invoice.get("invoice_code"));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        VBox content =
                new VBox(
                        14,
                        label("NOVA Smart · " + invoice.get("invoice_code"), "header"),
                        new Label(
                                invoice.get("sold_at")
                                        + " · "
                                        + invoice.get("status")
                                        + " · "
                                        + invoice.get("payment_method")),
                        table,
                        label(
                                "Tổng: "
                                        + format(invoice.get("net_total"))
                                        + " VND · Nhận: "
                                        + format(invoice.get("amount_received"))
                                        + " · Thừa: "
                                        + format(invoice.get("change_amount")),
                                "metric"),
                        new HBox(
                                10,
                                button(
                                        "In hóa đơn",
                                        "primary",
                                        () ->
                                                print(
                                                        "HÓA ĐƠN · " + invoice.get("invoice_code"),
                                                        invoice,
                                                        lines)),
                                button(
                                        "Tạo phiếu trả dòng đã chọn",
                                        "",
                                        () -> returnDialog(null, selected(table)))));
        content.setPrefSize(960, 520);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private void returnPage() {
        var rows = sales.returns(session);
        VBox page =
                page(
                        "Trả hàng & hoàn tiền",
                        "Tạo phiếu trả từ một dòng trên hóa đơn. Chỉ hàng tốt còn hạn được nhập lại"
                                + " kho.");
        var table = table(rows);
        page.getChildren()
                .addAll(
                        wrap(
                                new HBox(
                                        10,
                                        search(table, rows),
                                        button(
                                                "Sửa nháp",
                                                "",
                                                () -> returnDialog(selected(table), null)),
                                        button(
                                                "Xác nhận hoàn tiền",
                                                "primary",
                                                () -> {
                                                    var slip = selected(table);
                                                    if (confirm(
                                                            "Xác nhận trả hàng và ghi nhận hoàn"
                                                                    + " tiền?")) {
                                                        var refund =
                                                                sales.confirmReturn(
                                                                        session,
                                                                        id(slip, "return_id"));
                                                        info(
                                                                "Đã ghi nhận hoàn tiền "
                                                                        + format(refund)
                                                                        + " VND.");
                                                        returnPage();
                                                    }
                                                }),
                                        button(
                                                "Xóa nháp",
                                                "danger",
                                                () -> {
                                                    if (confirm("Xóa phiếu trả nháp?")) {
                                                        sales.deleteReturn(
                                                                session,
                                                                id(selected(table), "return_id"));
                                                        returnPage();
                                                    }
                                                }),
                                        button(
                                                "In phiếu",
                                                "",
                                                () -> {
                                                    var slip = selected(table);
                                                    print("PHIẾU TRẢ HÀNG", slip, List.of(slip));
                                                }))),
                        table,
                        button("Xuất CSV", "", () -> export(table.getItems())));
    }

    private void returnDialog(Map<String, Object> slip, Map<String, Object> line) {
        Form form = new Form("Phiếu trả một dòng hóa đơn");
        long lineId = slip == null ? id(line, "invoice_line_id") : id(slip, "invoice_line_id");
        form.text("quantity", "Số lượng trả", slip == null ? "1" : format(slip.get("quantity")));
        form.text("reason", "Lý do", slip == null ? "" : text(slip, "reason"));
        form.choice(
                "condition",
                "Tình trạng",
                new String[] {"SELLABLE", "DAMAGED", "EXPIRED"},
                slip == null ? "SELLABLE" : text(slip, "condition_status"));
        form.show(
                v -> {
                    sales.saveReturn(
                            session,
                            slip == null ? null : id(slip, "return_id"),
                            lineId,
                            decimal(v.get("quantity")),
                            text(v, "reason"),
                            text(v, "condition"));
                    info("Đã lưu phiếu trả nháp. Chưa hoàn tiền hoặc thay đổi tồn kho.");
                    if (slip != null) {
                        returnPage();
                    }
                });
    }

    private void receiptPage() {
        var rows = inventory.receipts(session);
        VBox page =
                page(
                        "Phiếu nhập hàng",
                        "Ghi số giao và số hỏng từng dòng. Chỉ số nhận tốt được nhập kho khi xác"
                                + " nhận.");
        var table = table(rows);
        page.getChildren()
                .addAll(
                        wrap(
                                new HBox(
                                        10,
                                        search(table, rows),
                                        button("+ Tạo phiếu", "primary", () -> receiptDialog(null)),
                                        button(
                                                "Xem / Sửa",
                                                "",
                                                () -> receiptDialog(selected(table))),
                                        button(
                                                "Xác nhận nhập kho",
                                                "primary",
                                                () -> {
                                                    if (confirm(
                                                            "Xác nhận phiếu nhập và ghi nhận tồn"
                                                                    + " kho?")) {
                                                        inventory.confirmReceipt(
                                                                session,
                                                                id(selected(table), "receipt_id"));
                                                        receiptPage();
                                                    }
                                                }),
                                        button(
                                                "Xóa nháp",
                                                "danger",
                                                () -> {
                                                    if (confirm("Xóa phiếu nhập nháp?")) {
                                                        inventory.deleteReceipt(
                                                                session,
                                                                id(selected(table), "receipt_id"));
                                                        receiptPage();
                                                    }
                                                }))),
                        table,
                        button("Xuất CSV", "", () -> export(table.getItems())));
    }

    private void receiptDialog(Map<String, Object> receipt) {
        List<InventoryService.ReceiptLine> lines = new ArrayList<>();
        if (receipt != null) {
            for (var line : inventory.receiptLines(session, id(receipt, "receipt_id"))) {
                lines.add(
                        new InventoryService.ReceiptLine(
                                id(line, "product_id"),
                                decimal(line.get("planned_qty")),
                                decimal(line.get("delivered_qty")),
                                decimal(line.get("damaged_qty")),
                                decimal(line.get("unit_cost")),
                                text(line, "supplier_lot"),
                                date(line.get("manufactured_on")),
                                date(line.get("expires_on"))));
            }
        }
        Form form =
                new Form(
                        receipt == null
                                ? "Tạo phiếu nhập"
                                : "Phiếu nhập " + receipt.get("receipt_code"));
        form.reference(
                "supplier",
                "Nhà cung cấp",
                "suppliers",
                receipt == null ? null : receipt.get("supplier_id"),
                false);
        form.date(
                "date",
                "Ngày nhập",
                receipt == null ? LocalDate.now() : date(receipt.get("receipt_date")));
        var table = table(receiptRows(lines));
        table.setPrefHeight(250);
        form.addNode("Chi tiết hàng nhập", table);
        form.addNode(
                "Thao tác dòng",
                new HBox(
                        8,
                        button("+ Dòng hàng", "", () -> receiptLineDialog(lines, null, table)),
                        button(
                                "Sửa dòng",
                                "",
                                () -> {
                                    var row = selected(table);
                                    receiptLineDialog(
                                            lines, ((Number) row.get("index")).intValue(), table);
                                }),
                        button(
                                "Bỏ dòng",
                                "danger",
                                () -> {
                                    int index = ((Number) selected(table).get("index")).intValue();
                                    lines.remove(index);
                                    replaceTable(table, receiptRows(lines));
                                })));
        if (receipt != null && !text(receipt, "status").equals("DRAFT")) {
            form.addNode(
                    "Trạng thái", new Label("Đã xác nhận — dữ liệu chỉ đọc; lưu sẽ bị từ chối."));
        }
        form.show(
                v -> {
                    inventory.saveReceipt(
                            session,
                            receipt == null ? null : id(receipt, "receipt_id"),
                            Long.parseLong(text(v, "supplier")),
                            (LocalDate) v.get("date"),
                            lines);
                    receiptPage();
                });
    }

    private List<Map<String, Object>> receiptRows(List<InventoryService.ReceiptLine> lines) {
        List<Map<String, Object>> rows = new ArrayList<>();
        int i = 0;
        for (var line : lines) {
            var row = new LinkedHashMap<String, Object>();
            row.put("index", i++);
            row.put("product_id", line.productId());
            row.put("planned_qty", line.planned());
            row.put("delivered_qty", line.delivered());
            row.put("damaged_qty", line.damaged());
            row.put("unit_cost", line.cost());
            row.put("supplier_lot", line.lot());
            row.put("expires_on", line.expires());
            rows.add(row);
        }
        return rows;
    }

    private void receiptLineDialog(
            List<InventoryService.ReceiptLine> lines,
            Integer index,
            TableView<Map<String, Object>> table) {
        var old = index == null ? null : lines.get(index);
        Form form = new Form("Dòng hàng nhập");
        form.reference(
                "product", "Sản phẩm", "products", old == null ? null : old.productId(), false);
        form.text("planned", "Số lượng dự kiến", old == null ? "1" : format(old.planned()));
        form.text("delivered", "Số thực giao", old == null ? "1" : format(old.delivered()));
        form.text("damaged", "Số hỏng", old == null ? "0" : format(old.damaged()));
        form.text("cost", "Đơn giá nhập (VND)", old == null ? "0" : format(old.cost()));
        form.text("lot", "Lô nhà cung cấp", old == null ? "" : old.lot());
        form.date("made", "Ngày sản xuất (tùy chọn)", old == null ? null : old.manufactured());
        form.date("expiry", "Hạn dùng (tùy chọn)", old == null ? null : old.expires());
        form.show(
                v -> {
                    var line =
                            new InventoryService.ReceiptLine(
                                    Long.parseLong(text(v, "product")),
                                    decimal(v.get("planned")),
                                    decimal(v.get("delivered")),
                                    decimal(v.get("damaged")),
                                    decimal(v.get("cost")),
                                    text(v, "lot"),
                                    (LocalDate) v.get("made"),
                                    (LocalDate) v.get("expiry"));
                    if (index == null) {
                        lines.add(line);
                    } else {
                        lines.set(index, line);
                    }
                    replaceTable(table, receiptRows(lines));
                });
    }

    private void replaceTable(
            TableView<Map<String, Object>> target, List<Map<String, Object>> rows) {
        var fresh = table(rows);
        target.getColumns().setAll(fresh.getColumns());
        target.setItems(fresh.getItems());
    }

    private void inventoryPage() {
        var rows = inventory.inventory(session);
        VBox page =
                page(
                        "Tồn kho & lô hàng",
                        "Tồn kho được tính từ sổ biến động. Hàng hết hạn không được tính vào tồn"
                                + " bán được.");
        var table = table(rows);
        page.getChildren()
                .addAll(
                        wrap(
                                new HBox(
                                        10,
                                        search(table, rows),
                                        button(
                                                "Kiểm kê lô",
                                                "primary",
                                                () -> countDialog(null, selected(table))),
                                        button(
                                                "Hỏng / hết hạn",
                                                "danger",
                                                () -> writeoffDialog(selected(table))),
                                        button(
                                                "Sửa thông tin lô",
                                                "",
                                                () -> batchDialog(selected(table))),
                                        button(
                                                "Xóa lô chưa dùng",
                                                "",
                                                () -> {
                                                    if (confirm("Xóa lô chưa có giao dịch?")) {
                                                        inventory.deleteBatch(
                                                                session,
                                                                id(selected(table), "batch_id"));
                                                        inventoryPage();
                                                    }
                                                }))),
                        table,
                        button("Xuất CSV", "", () -> export(table.getItems())));
    }

    private void batchDialog(Map<String, Object> batch) {
        Form form = new Form("Thông tin lô " + batch.get("batch_code"));
        form.text("lot", "Lô nhà cung cấp", text(batch, "supplier_lot"));
        form.date("made", "Ngày sản xuất", date(batch.get("manufactured_on")));
        form.date("expiry", "Hạn dùng", date(batch.get("expires_on")));
        form.show(
                v -> {
                    inventory.editBatch(
                            session,
                            id(batch, "batch_id"),
                            text(v, "lot"),
                            (LocalDate) v.get("made"),
                            (LocalDate) v.get("expiry"));
                    inventoryPage();
                });
    }

    private void writeoffDialog(Map<String, Object> batch) {
        Form form = new Form("Xử lý hàng · " + batch.get("batch_code"));
        form.text("quantity", "Số lượng xử lý", "1");
        form.choice(
                "reason", "Phân loại", new String[] {"DAMAGED", "BROKEN", "EXPIRED"}, "DAMAGED");
        form.text("note", "Lý do chi tiết", "");
        form.show(
                v -> {
                    inventory.writeoff(
                            session,
                            id(batch, "batch_id"),
                            decimal(v.get("quantity")),
                            text(v, "reason"),
                            text(v, "note"));
                    inventoryPage();
                });
    }

    private void countPage() {
        var rows = inventory.counts(session);
        VBox page =
                page(
                        "Kiểm kê kho",
                        "Tạo phiếu từ màn hình tồn kho. Phiếu lưu ảnh chụp tồn tại lúc tạo; nếu tồn"
                                + " đã đổi, phải kiểm đếm lại.");
        var table = table(rows);
        page.getChildren()
                .addAll(
                        wrap(
                                new HBox(
                                        10,
                                        search(table, rows),
                                        button(
                                                "Sửa nháp",
                                                "",
                                                () -> countDialog(selected(table), null)),
                                        button(
                                                "Xác nhận chênh lệch",
                                                "primary",
                                                () -> {
                                                    if (confirm(
                                                            "Xác nhận điều chỉnh tồn kho theo kết"
                                                                    + " quả kiểm kê?")) {
                                                        inventory.confirmCount(
                                                                session,
                                                                id(selected(table), "count_id"));
                                                        countPage();
                                                    }
                                                }),
                                        button(
                                                "Xóa nháp",
                                                "danger",
                                                () -> {
                                                    if (confirm("Xóa phiếu kiểm kê nháp?")) {
                                                        inventory.deleteCount(
                                                                session,
                                                                id(selected(table), "count_id"));
                                                        countPage();
                                                    }
                                                }))),
                        table);
    }

    private void countDialog(Map<String, Object> count, Map<String, Object> batch) {
        Form form = new Form("Phiếu kiểm kê");
        form.text(
                "actual",
                "Số đếm thực tế",
                count == null ? format(batch.get("stock")) : format(count.get("actual_qty")));
        form.text("reason", "Lý do chênh lệch", count == null ? "" : text(count, "reason"));
        form.show(
                v -> {
                    inventory.saveCount(
                            session,
                            count == null ? null : id(count, "count_id"),
                            id(count == null ? batch : count, "batch_id"),
                            decimal(v.get("actual")),
                            text(v, "reason"));
                    countPage();
                });
    }

    private void movementPage() {
        var rows = inventory.movements(session);
        VBox page =
                page(
                        "Lịch sử biến động tồn kho",
                        "Sổ phát sinh chỉ thêm mới, lưu nguồn phiếu và người thực hiện.");
        var table = table(rows);
        page.getChildren()
                .addAll(
                        search(table, rows),
                        table,
                        button("Xuất CSV", "", () -> export(table.getItems())));
    }

    private void reportPage(String kind) {
        reportPage(kind, null);
    }

    private void reportPage(String kind, Long chosenSupplier) {
        String title =
                switch (kind) {
                    case "price" -> "Biến động giá sản phẩm";
                    case "best" -> "Sản phẩm bán chạy";
                    case "damage" -> "Chất lượng nhà cung cấp";
                    case "received" -> "Nhận hàng theo lô";
                    case "supplier" -> "Lịch sử nhận hàng";
                    default -> "Cảnh báo hạn dùng";
                };
        VBox page =
                page(
                        title,
                        kind.equals("damage")
                                ? "Tỷ lệ hỏng = số hỏng / số giao đã kiểm × 100%. Đạt khi ≤ 5%. Các"
                                        + " đơn vị được tách riêng."
                                : kind.equals("best")
                                        ? "Số bán ròng: bán hoàn tất trong kỳ trừ trả xác nhận"
                                                + " trong kỳ. Chọn đơn vị để so sánh."
                                        : "Báo cáo lấy từ dữ liệu đã xác nhận. Có thể lọc và xuất"
                                                + " CSV.");
        DatePicker from = new DatePicker(LocalDate.now().minusDays(30));
        DatePicker to = new DatePicker(LocalDate.now());
        ComboBox<Ref> product = referenceBox("products", null, true);
        ComboBox<Ref> supplier =
                List.of("damage", "supplier", "received").contains(kind)
                        ? referenceBox("suppliers", chosenSupplier, true)
                        : new ComboBox<>();
        ComboBox<Ref> unit = referenceBox("units", null, true);
        ComboBox<Ref> category =
                kind.equals("best") ? referenceBox("categories", null, true) : new ComboBox<>();
        TextField days = new TextField("30");
        days.setPrefWidth(65);
        TextField top = new TextField("10");
        top.setPrefWidth(65);
        FlowPane filters =
                new FlowPane(
                        10,
                        10,
                        new Label(kind.equals("expiry") ? "Ngày tham chiếu" : "Từ"),
                        from,
                        new Label("Đến"),
                        to,
                        new Label("Sản phẩm"),
                        product);
        if (List.of("damage", "supplier", "received").contains(kind)) {
            filters.getChildren().addAll(new Label("NCC"), supplier, new Label("Đơn vị"), unit);
        }
        if (kind.equals("best")) {
            filters.getChildren()
                    .addAll(
                            new Label("Đơn vị"),
                            unit,
                            new Label("Danh mục"),
                            category,
                            new Label("Top"),
                            top);
        }
        if (kind.equals("expiry")) {
            from.setValue(LocalDate.now());
            filters.getChildren().addAll(new Label("Trong số ngày"), days);
        }
        VBox results = new VBox(12);
        VBox.setVgrow(results, Priority.ALWAYS);
        Button view =
                button(
                        "Xem báo cáo",
                        "primary",
                        () -> {
                            var filter =
                                    new ReportService.Filter(
                                            from.getValue(),
                                            to.getValue(),
                                            refId(product),
                                            refId(supplier),
                                            refId(unit),
                                            refId(category),
                                            Integer.parseInt(days.getText()),
                                            Integer.parseInt(top.getText()));
                            var rows = reports.report(session, kind, filter);
                            var table = table(rows);
                            table.setPrefHeight(220);
                            XYChart<String, Number> chart =
                                    kind.equals("price")
                                            ? new LineChart<>(new CategoryAxis(), new NumberAxis())
                                            : new BarChart<>(new CategoryAxis(), new NumberAxis());
                            chart.setLegendVisible(false);
                            chart.setAnimated(false);
                            chart.setMinHeight(220);
                            chart.setPrefHeight(280);
                            XYChart.Series<String, Number> series = new XYChart.Series<>();
                            for (var row : rows) {
                                series.getData()
                                        .add(
                                                new XYChart.Data<>(
                                                        text(row, "label"),
                                                        decimal(row.get("value"))));
                            }
                            chart.getData().add(series);
                            results.getChildren()
                                    .setAll(
                                            chart,
                                            table,
                                            button("Xuất CSV", "", () -> export(rows)));
                            VBox.setVgrow(table, Priority.ALWAYS);
                        });
        filters.getChildren().add(view);
        page.getChildren().addAll(filters, results);
    }

    private Long refId(ComboBox<Ref> box) {
        return box.getValue() == null || box.getValue().id == 0 ? null : box.getValue().id;
    }

    private ComboBox<Ref> referenceBox(String table, Object value, boolean optional) {
        ComboBox<Ref> box = new ComboBox<>();
        box.setPrefWidth(190);
        if (optional) {
            box.getItems().add(new Ref(0, "Tất cả / chọn"));
        }
        for (var row : catalog.options(session, table)) {
            box.getItems().add(new Ref(id(row, "id"), text(row, "name")));
        }
        if (value != null) {
            long id = Long.parseLong(value.toString());
            box.getItems().stream().filter(r -> r.id == id).findFirst().ifPresent(box::setValue);
        } else if (!box.getItems().isEmpty()) {
            box.setValue(box.getItems().getFirst());
        }
        return box;
    }

    private record Ref(long id, String name) {
        @Override
        public String toString() {
            return name + (id == 0 ? "" : " (#" + id + ")");
        }
    }

    private final class Form {
        private final Dialog<Void> dialog = new Dialog<>();
        private final GridPane grid;
        private final Map<String, Node> controls = new LinkedHashMap<>();
        private int row = 0;

        Form(String title) {
            try {
                grid = javafx.fxml.FXMLLoader.load(getClass().getResource("/fxml/form_view.fxml"));
            } catch (java.io.IOException error) {
                throw new IllegalStateException(error);
            }

            dialog.initOwner(stage);
            dialog.setTitle(title);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            grid.setHgap(16);
            grid.setVgap(12);
            grid.setPadding(new Insets(18));
            ScrollPane scroll = new ScrollPane(grid);
            scroll.setFitToWidth(true);
            scroll.setPrefViewportWidth(660);
            scroll.setMaxHeight(610);
            dialog.getDialogPane().setContent(scroll);
        }

        void addNode(String label, Node node) {
            grid.add(new Label(label), 0, row);
            grid.add(node, 1, row++);
            GridPane.setHgrow(node, Priority.ALWAYS);
        }

        void text(String key, String title, String value) {
            TextField field = new TextField(value);
            controls.put(key, field);
            addNode(title, field);
        }

        void password(String key, String title) {
            PasswordField field = new PasswordField();
            controls.put(key, field);
            addNode(title, field);
        }

        void choice(String key, String title, String[] choices, String value) {
            ComboBox<String> box = new ComboBox<>(FXCollections.observableArrayList(choices));
            box.setValue(value == null ? choices[0] : value);
            controls.put(key, box);
            addNode(title, box);
        }

        void reference(String key, String title, String table, Object value, boolean optional) {
            var box = referenceBox(table, value, optional);
            controls.put(key, box);
            addNode(title, box);
        }

        void date(String key, String title, LocalDate value) {
            DatePicker picker = new DatePicker(value);
            controls.put(key, picker);
            addNode(title, picker);
        }

        void show(Consumer<Map<String, Object>> save) {
            Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
            ok.setText("Lưu");
            ok.addEventFilter(
                    javafx.event.ActionEvent.ACTION,
                    event -> {
                        event.consume();
                        try {
                            Map<String, Object> values = new LinkedHashMap<>();
                            for (var control : controls.entrySet()) {
                                Node node = control.getValue();
                                Object value =
                                        node instanceof TextField field
                                                ? field.getText()
                                                : node instanceof DatePicker picker
                                                        ? picker.getValue()
                                                        : ((ComboBox<?>) node).getValue();
                                if (value instanceof Ref ref) {
                                    value = ref.id;
                                }
                                values.put(control.getKey(), value);
                            }
                            save.accept(values);
                            dialog.close();
                        } catch (Exception failure) {
                            error(failure);
                        }
                    });
            dialog.showAndWait();
        }
    }

    private void reason(String title, Consumer<String> work) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setHeaderText(title);
        dialog.showAndWait().ifPresent(v -> safe(() -> work.accept(v)));
    }

    private FlowPane wrap(HBox box) {
        FlowPane flow = new FlowPane(10, 10);
        var nodes = new ArrayList<>(box.getChildren());
        box.getChildren().clear();
        flow.getChildren().addAll(nodes);
        return flow;
    }

    private Button button(String text, String style, Runnable action) {
        Button button = new Button(text);
        if (!style.isEmpty()) {
            button.getStyleClass().add(style);
        }
        button.setOnAction(e -> safe(action));
        return button;
    }

    private Label label(String text, String style) {
        Label label = new Label(text);
        if (!style.isEmpty()) {
            label.getStyleClass().add(style);
        }
        return label;
    }

    private void safe(Runnable action) {
        try {
            action.run();
        } catch (Exception failure) {
            error(failure);
        }
    }

    private void error(Exception failure) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setHeaderText("Không thể thực hiện");
        alert.setContentText(
                failure.getMessage() == null ? failure.toString() : failure.getMessage());
        alert.showAndWait();
    }

    private void info(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.initOwner(stage);
        alert.setHeaderText("NOVA Smart");
        alert.showAndWait();
    }

    private boolean confirm(String message) {
        Alert alert =
                new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.initOwner(stage);
        alert.setHeaderText("Xác nhận thao tác");
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private LocalDate date(Object value) {
        return value == null ? null : LocalDate.parse(value.toString().substring(0, 10));
    }

    private void export(List<Map<String, Object>> rows) {
        check(!rows.isEmpty(), "Không có dữ liệu để xuất.");
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName("nova-" + LocalDate.now() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV UTF-8", "*.csv"));
        var file = chooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }
        StringBuilder output = new StringBuilder("\ufeff");
        output.append(csv(new ArrayList<>(rows.getFirst().keySet()))).append('\n');
        for (var row : rows) {
            output.append(csv(new ArrayList<>(row.values()))).append('\n');
        }
        try {
            Files.writeString(file.toPath(), output, StandardCharsets.UTF_8);
            info("Đã xuất báo cáo.");
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private String csv(List<?> values) {
        return String.join(
                ",",
                values.stream()
                        .map(
                                v -> {
                                    String s = format(v);
                                    if (s.startsWith("=")
                                            || s.startsWith("+")
                                            || s.startsWith("-")
                                            || s.startsWith("@")) {
                                        s = "'" + s;
                                    }
                                    return "\"" + s.replace("\"", "\"\"") + "\"";
                                })
                        .toList());
    }

    private void print(String title, Map<String, Object> header, List<Map<String, Object>> rows) {
        PrinterJob job = PrinterJob.createPrinterJob();
        check(job != null, "Không tìm thấy máy in. Hãy cài máy in hoặc máy in PDF.");
        if (!job.showPrintDialog(stage)) {
            return;
        }
        double width = job.getJobSettings().getPageLayout().getPrintableWidth();
        double height = job.getJobSettings().getPageLayout().getPrintableHeight();
        StringBuilder text = new StringBuilder(title + "\nNOVA Retail Store\n\n");
        for (var entry : header.entrySet()) {
            if (!entry.getKey().endsWith("_id")) {
                text.append(labels.getOrDefault(entry.getKey(), entry.getKey()))
                        .append(": ")
                        .append(format(entry.getValue()))
                        .append('\n');
            }
        }
        text.append("\nCHI TIẾT\n");
        for (var row : rows) {
            text.append(row.getOrDefault("name", ""))
                    .append(" | SL ")
                    .append(format(row.get("quantity")))
                    .append(" | Đơn giá ")
                    .append(format(row.get("unit_price")))
                    .append(" | Giảm ")
                    .append(format(row.get("discount_amount")))
                    .append(" | Thành tiền ")
                    .append(format(row.get("net_amount")))
                    .append('\n');
        }
        String[] lines = text.toString().split("\n");
        int perPage = Math.max(10, (int) (height / 22) - 3);
        boolean ok = true;
        for (int offset = 0; offset < lines.length; offset += perPage) {
            VBox paper = new VBox(5);
            paper.setPadding(new Insets(12));
            paper.setPrefWidth(width);
            for (int i = offset; i < Math.min(lines.length, offset + perPage); i++) {
                Label line = new Label(lines[i]);
                line.setWrapText(true);
                line.setMaxWidth(width - 24);
                paper.getChildren().add(line);
            }
            ok &= job.printPage(paper);
            if (!ok) {
                break;
            }
        }
        if (ok) {
            job.endJob();
        } else {
            job.cancelJob();
            throw new IllegalStateException("In không thành công.");
        }
    }
}
