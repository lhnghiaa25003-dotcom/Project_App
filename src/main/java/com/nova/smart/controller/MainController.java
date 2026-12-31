package com.nova.smart.controller;

import static com.nova.smart.util.Rules.check;
import static com.nova.smart.util.Rules.decimal;
import static com.nova.smart.util.Rules.id;
import static com.nova.smart.util.Rules.text;

import com.nova.smart.config.Database;
import com.nova.smart.model.CartItem;
import com.nova.smart.model.EntitySpec;
import com.nova.smart.model.Session;
import com.nova.smart.service.AuthService;
import com.nova.smart.service.CatalogService;
import com.nova.smart.service.InventoryService;
import com.nova.smart.service.ReportService;
import com.nova.smart.service.SalesService;
import com.nova.smart.util.ChartLabels;
import com.nova.smart.util.Lang;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableCell;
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
import java.time.format.DateTimeFormatter;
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
    private Region marker;
    private double lastTotal;
    private final List<Button> functions = new ArrayList<>();
    private final List<CartItem> cart = new ArrayList<>();
    private final Map<String, String> labels = new LinkedHashMap<>();

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter MOMENT_SECONDS =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final java.util.Set<String> MONEY =
            java.util.Set.of(
                    "current_price", "unit_price", "discount_amount", "net_amount", "gross_amount",
                    "net_total", "subtotal", "discount_total", "amount_received", "change_amount",
                    "refund_amount", "unit_cost", "purchase_value", "old_price", "new_price",
                    "sales", "refunds", "net_revenue");
    private static final String[] RECEIPT_COLUMNS = {
        "name", "batch_code", "unit", "delivered_qty", "damaged_qty", "accepted_qty", "unit_cost"
    };
    private static final java.util.Set<String> BADGES =
            java.util.Set.of(
                    "status", "condition_status", "movement_type", "assessment", "condition",
                    "batch_status");

    /** Tên hiển thị của các mã lưu trong CSDL; dữ liệu lưu và xuất CSV vẫn giữ mã gốc. */
    private static final Map<String, String> CODES =
            Map.ofEntries(
                    Map.entry("ACTIVE", "Hoạt động"),
                    Map.entry("INACTIVE", "Đã ngừng"),
                    Map.entry("LOCKED", "Đã khóa"),
                    Map.entry("DRAFT", "Nháp"),
                    Map.entry("CONFIRMED", "Đã xác nhận"),
                    Map.entry("COMPLETED", "Hoàn tất"),
                    Map.entry("CANCELLED", "Đã hủy"),
                    Map.entry("SELLABLE", "Bán được"),
                    Map.entry("DAMAGED", "Hư hỏng"),
                    Map.entry("BROKEN", "Vỡ"),
                    Map.entry("EXPIRED", "Hết hạn"),
                    Map.entry("EMPTY", "Hết hàng"),
                    Map.entry("CASH", "Tiền mặt"),
                    Map.entry("CARD", "Thẻ"),
                    Map.entry("RECEIPT", "Nhập kho"),
                    Map.entry("SALE", "Bán hàng"),
                    Map.entry("RETURN", "Khách trả"),
                    Map.entry("ADJUST", "Kiểm kê"),
                    Map.entry("DAMAGE", "Hàng hỏng"),
                    Map.entry("CANCEL", "Hủy hóa đơn"),
                    Map.entry("INTEGER", "Số nguyên"),
                    Map.entry("DECIMAL", "Số lẻ"),
                    Map.entry("PERCENT", "Phần trăm"),
                    Map.entry("FIXED", "Số tiền"),
                    Map.entry("DAY", "Ngày"),
                    Map.entry("WEEK", "Tuần"),
                    Map.entry("MONTH", "Tháng"));
    private static final java.util.Set<String> CODED =
            java.util.Set.of(
                    "status", "condition_status", "movement_type", "payment_method",
                    "quantity_type", "discount_type", "batch_status");

    public void initializeApplication(Database database, Stage stage) {
        this.database = database;
        this.stage = stage;
        useFont(root);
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
            {"available", "Số lượng bán được"},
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
            {"new_price", "Giá mới"},
            {"difference", "Chênh lệch"},
            {"source", "Chứng từ nguồn"},
            {"interval", "Khoảng hạn"},
            {"batch_status", "Tình trạng lô"},
            {"promotion_code", "Mã chương trình"},
            {"products", "Sản phẩm áp dụng"},
            {"sales", "Tiền bán hoàn tất"},
            {"refunds", "Tiền hoàn xác nhận"},
            {"net_revenue", "Doanh thu thuần"}
        };
        for (var pair : translations) {
            labels.put(pair[0], pair[1]);
        }
        labels.put("role", "Vai trò");
        labels.put("created_at", "Ngày tạo");
        labels.put("updated_at", "Cập nhật");
        for (var spec : EntitySpec.all()) {
            for (var field : spec.fields()) {
                labels.putIfAbsent(field.name(), field.label());
            }
        }
        login();
    }

    private String columnName(String key) {
        return Lang.field(labels.getOrDefault(key, key));
    }

    private void login() {
        session = null;
        nameWindow();
        cart.clear();
        lastTotal = 0;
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
                    this::nameWindow,
                    identity -> {
                        session = identity;
                        shell();
                    });
        } catch (java.io.IOException error) {
            throw new IllegalStateException(error);
        }
    }

    private void nameWindow() {
        stage.setTitle(Lang.t("NOVA Smart — Quản lý bán hàng & kho"));
    }

    /** Dựng lại menu bằng ngôn ngữ mới rồi mở lại đúng mục đang xem; giỏ hàng giữ nguyên. */
    private void changeLanguage() {
        int open = 0;
        for (int i = 0; i < functions.size(); i++) {
            if (functions.get(i).getStyleClass().contains("active")) {
                open = i;
            }
        }
        nameWindow();
        shell();
        if (open > 0) {
            functions.get(open).fire();
        }
    }

    private void shell() {
        navigation = new VBox();
        navigation.getStyleClass().add("sidebar");
        marker = new Region();
        marker.getStyleClass().add("nav-marker");
        marker.setManaged(false);
        functions.clear();
        Label brand = label("NOVA Smart", "brand");
        brand.setGraphic(Logo.badge(40));
        navigation.getChildren().addAll(marker, brand, label("KHÔNG GIAN BÁN HÀNG", "brand-sub"));
        nav("Tổng quan", "home", this::home);
        switch (session.role()) {
            case "AD" -> {
                nav("Sản phẩm", "box", () -> catalogPage("products"));
                nav("Danh mục", "category", () -> catalogPage("categories"));
                nav("Đơn vị tính", "ruler", () -> catalogPage("units"));
                nav("Tài khoản & phân quyền", "people", () -> catalogPage("users"));
                nav("Lịch sử giá bán", "trend", () -> reportPage("price"));
            }
            case "IM" -> {
                nav("Tồn kho & lô hàng", "box", this::inventoryPage);
                nav("Phiếu nhập hàng", "receipt", this::receiptPage);
                nav("Nhà cung cấp", "truck", () -> catalogPage("suppliers"));
                nav("Kiểm kê kho", "check", this::countPage);
                nav("Lịch sử biến động", "history", this::movementPage);
                nav("Chất lượng nhà cung cấp", "shield", () -> reportPage("damage"));
                nav("Nhận hàng theo lô", "list", () -> reportPage("received"));
                nav("Lịch sử nhận hàng", "history", () -> reportPage("supplier"));
                nav("Mức tồn kho", "trend", () -> reportPage("stock"));
                nav("Cảnh báo hạn dùng", "calendar", () -> reportPage("expiry"));
            }
            case "SP" -> {
                nav("Bán hàng tại quầy", "cart", this::posPage);
                nav("Hóa đơn bán hàng", "receipt", this::invoicePage);
                nav("Trả hàng & hoàn tiền", "undo", this::returnPage);
            }
            case "SM" -> {
                nav("Chương trình khuyến mãi", "tag", () -> catalogPage("promotions"));
                nav("Sản phẩm bán chạy", "star", () -> reportPage("best"));
                nav("Doanh thu thuần", "trend", () -> reportPage("revenue"));
            }
            default -> throw new IllegalStateException("Vai trò không hợp lệ.");
        }
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        navigation.getChildren().add(spacer);
        Label identity = label(session.fullName() + "\n" + Lang.t(roleName()), "user-details");
        identity.setWrapText(true);
        Button logout = button("Đăng xuất", "", this::login);
        logout.setGraphic(Icons.of("logout", 18));
        LanguageSwitch language = new LanguageSwitch();
        language.onChanged(this::changeLanguage);
        VBox.setMargin(language, new Insets(0, 0, 8, 4));
        navigation.getChildren().addAll(language, identity, logout);
        root.setLeft(
                new ScrollPane(navigation) {
                    {
                        setFitToWidth(true);
                        setFitToHeight(true);
                        setHbarPolicy(ScrollBarPolicy.NEVER);
                        getStyleClass().add("sidebar-scroll");
                    }
                });
        root.setBottom(
                label(
                        database.isLocal()
                                ? "  CSDL cục bộ · Dữ liệu được lưu trong thư mục data/"
                                : "  MySQL · Dữ liệu cửa hàng",
                        "status-bar"));
        ((Label) root.getBottom()).setMaxWidth(Double.MAX_VALUE);
        activate(functions.getFirst());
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

    private void nav(String title, String icon, Runnable action) {
        Button item = new Button(Lang.t(title));
        item.setGraphic(Icons.of(icon, 18));
        item.setOnAction(
                e -> {
                    activate(item);
                    safe(action);
                });
        item.setUserData(icon);
        Motion.press(item);
        // Vạch vàng bám theo mục đang mở, kể cả khi cửa sổ đổi kích thước.
        item.layoutYProperty()
                .addListener(
                        (o, before, now) -> {
                            if (item.getStyleClass().contains("active")) {
                                placeMarker(item, false);
                            }
                        });
        functions.add(item);
        navigation.getChildren().add(item);
    }

    private void activate(Button item) {
        for (Button other : functions) {
            other.getStyleClass().remove("active");
        }
        item.getStyleClass().add("active");
        placeMarker(item, true);
    }

    private void placeMarker(Button item, boolean slide) {
        double height = item.getHeight();
        if (height == 0) {
            return;
        }
        marker.resizeRelocate(0, marker.getLayoutY(), 4, height - 14);
        if (slide) {
            Motion.slide(marker, item.getLayoutY() + 7);
        } else {
            marker.setLayoutY(item.getLayoutY() + 7);
        }
    }

    private VBox page(String title, String description) {
        try {
            var loader =
                    new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/workspace_view.fxml"));
            VBox page = loader.load();
            ((Label) loader.getNamespace().get("lblTitle")).setText(Lang.t(title));
            Label note = (Label) loader.getNamespace().get("lblDescription");
            note.setText(Lang.t(description));
            note.setMinHeight(Region.USE_PREF_SIZE);
            root.setCenter(page);
            // Mở màn hình từ một nút khác (ví dụ sau khi thanh toán) thì menu cũng sáng theo.
            functions.stream()
                    .filter(item -> item.getText().equals(Lang.t(title)))
                    .filter(item -> !item.getStyleClass().contains("active"))
                    .findFirst()
                    .ifPresent(this::activate);
            Motion.enter(page, 0);
            return page;
        } catch (java.io.IOException error) {
            throw new IllegalStateException(error);
        }
    }

    /** Trang chủ theo Form 5: lời chào, dòng thông tin, hai thẻ chức năng và khung hướng dẫn. */
    private void home() {
        String[] text = overview();
        VBox page = page(text[0], text[1]);
        Label welcome = label("Chào mừng, " + session.fullName(), "section");
        Label information =
                label(
                        "Không gian làm việc · " + roleName() + " · " + LocalDate.now().format(DAY),
                        "muted");
        List<Button> menu = functions.subList(1, functions.size());
        int border =
                switch (session.role()) {
                    case "AD" -> 4;
                    case "IM" -> 5;
                    default -> 1;
                };
        HBox cards =
                new HBox(
                        18,
                        card(text[2], text[3], menu.subList(0, border)),
                        card(text[4], text[5], menu.subList(border, menu.size())));
        Label guidance =
                label(
                        "Chọn chức năng ở thanh bên để bắt đầu. Phiếu nhập chỉ thay đổi tồn kho sau"
                            + " khi xác nhận. Dữ liệu có lịch sử được giữ lại; khóa tài khoản hoặc"
                            + " ngừng danh mục khi cần.",
                        "tip");
        guidance.setWrapText(true);
        guidance.setMaxWidth(Double.MAX_VALUE);
        guidance.setMinHeight(Region.USE_PREF_SIZE);
        HBox numbers = numbers();
        VBox content = new VBox(18, new VBox(4, welcome, information), cards, numbers, guidance);
        content.getStyleClass().add("home");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("home-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        page.getChildren().add(scroll);
        Motion.enter(cards, 80);
        Motion.enter(numbers, 160);
        Motion.enter(guidance, 240);
    }

    /** Thẻ chức năng: tên, mô tả và lối tắt tới các màn hình thuộc nhóm đó. */
    private VBox card(String title, String description, List<Button> screens) {
        Label heading = label(title, "section");
        heading.setGraphic(badge((String) screens.getFirst().getUserData()));
        heading.setGraphicTextGap(14);
        Label body = label(description, "muted");
        body.setWrapText(true);
        body.setMinHeight(Region.USE_PREF_SIZE);
        FlowPane links = new FlowPane(8, 8);
        for (Button screen : screens) {
            Button link = new Button(screen.getText());
            link.getStyleClass().add("chip");
            link.setGraphic(Icons.of((String) screen.getUserData(), 16));
            link.setOnAction(event -> screen.fire());
            Motion.press(link);
            links.getChildren().add(link);
        }
        VBox card = new VBox(12, heading, body, links);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPrefWidth(200);
        HBox.setHgrow(card, Priority.ALWAYS);
        Motion.lift(card);
        return card;
    }

    /** Dải số liệu thật trong ngày của vai trò đang đăng nhập. */
    private HBox numbers() {
        HBox strip = new HBox(18);
        String[] tones = {"tone-blue", "tone-amber", "tone-green"};
        for (Metric metric : metrics()) {
            Label value = label("", "stat-value");
            Motion.count(
                    value,
                    0,
                    metric.value,
                    number -> money(BigDecimal.valueOf(Math.round(number))) + metric.unit);
            HBox stat =
                    new HBox(16, badge(metric.icon), new VBox(2, value, label(metric.title, "stat-title")));
            stat.getStyleClass()
                    .addAll("card", "stat", tones[strip.getChildren().size() % tones.length]);
            stat.setMaxWidth(Double.MAX_VALUE);
            stat.setPrefWidth(200);
            HBox.setHgrow(stat, Priority.ALWAYS);
            strip.getChildren().add(stat);
        }
        return strip;
    }

    /** Tiêu đề, mô tả rồi tên và nội dung của hai thẻ, đúng Form 5 cho từng vai trò. */
    private String[] overview() {
        return switch (session.role()) {
            case "AD" ->
                    new String[] {
                        "Tổng quan quản trị viên",
                        "Quản trị dữ liệu (sản phẩm, danh mục, đơn vị, tài khoản) và giá bán theo thời"
                            + " điểm (theo dõi lịch sử giá, giữ nguyên giá trên hóa đơn đã xuất).",
                        "Quản trị dữ liệu",
                        "Sản phẩm, danh mục, đơn vị tính và tài khoản.",
                        "Giá bán theo thời điểm",
                        "Lưu lịch sử giá và giữ nguyên giá trên hóa đơn."
                    };
            case "SP" ->
                    new String[] {
                        "Tổng quan nhân viên bán hàng",
                        "Bán hàng (tra mã vạch, khuyến mãi, thanh toán) và chăm sóc sau bán (tra hóa"
                            + " đơn, hủy hợp lệ, hoàn tiền).",
                        "Bán hàng tại quầy",
                        "Tìm mã vạch, áp dụng khuyến mãi và nhận thanh toán.",
                        "Chăm sóc sau bán",
                        "Tra hóa đơn, hủy đơn hợp lệ và hoàn tiền."
                    };
            case "IM" ->
                    new String[] {
                        "Tổng quan kho",
                        "Theo dõi tồn kho, phiếu nhập, chất lượng nhà cung cấp, kiểm kê, hàng hỏng và"
                            + " hạn dùng.",
                        "Kiểm soát tồn theo lô",
                        "Nhập kho, kiểm kê, hàng hỏng và hạn dùng.",
                        "Báo cáo kho",
                        "Chất lượng, nhập theo lô, lịch sử nhận hàng, mức tồn và hạn dùng."
                    };
            default ->
                    new String[] {
                        "Tổng quan quản lý bán hàng",
                        "Quản lý khuyến mãi sản phẩm, xem số bán ròng và doanh thu thuần theo kỳ.",
                        "Khuyến mãi",
                        "Giảm theo phần trăm hoặc số tiền cố định.",
                        "Báo cáo bán hàng",
                        "Xếp hạng sản phẩm và doanh thu thuần."
                    };
        };
    }

    private static void widths(TableColumn<?, ?> column, double min, double pref) {
        column.setMinWidth(min);
        column.setPrefWidth(pref);
    }

    /** Đưa các cột nêu trong Form 5 lên trước, đúng thứ tự; những cột còn lại đứng sau. */
    private static void arrange(TableView<Map<String, Object>> table, String... keys) {
        List<String> order = List.of(keys);
        table.getColumns()
                .sort(
                        java.util.Comparator.comparingInt(
                                c ->
                                        order.contains(c.getUserData())
                                                ? order.indexOf(c.getUserData())
                                                : order.size()));
    }

    private static void rename(TableView<Map<String, Object>> table, String key, String title) {
        table.getColumns().stream()
                .filter(c -> key.equals(c.getUserData()))
                .forEach(c -> c.setText(Lang.field(title)));
    }

    private record Metric(String icon, String title, double value, String unit) {}

    private Node badge(String icon) {
        javafx.scene.layout.StackPane badge =
                new javafx.scene.layout.StackPane(Icons.of(icon, 24));
        badge.getStyleClass().add("icon-badge");
        badge.setMinSize(50, 50);
        badge.setMaxSize(50, 50);
        return badge;
    }

    /** Số liệu tổng quan, lấy từ chính các danh sách mà vai trò này được xem. */
    private List<Metric> metrics() {
        LocalDate today = LocalDate.now();
        return switch (session.role()) {
            case "AD" ->
                    List.of(
                            new Metric("box", "Sản phẩm", catalog.list(session, "products").size(), ""),
                            new Metric(
                                    "category",
                                    "Danh mục",
                                    catalog.list(session, "categories").size(),
                                    ""),
                            new Metric(
                                    "people", "Tài khoản", catalog.list(session, "users").size(), ""));
            case "IM" -> {
                var stocked =
                        inventory.inventory(session).stream()
                                .filter(r -> decimal(r.get("stock")).signum() > 0)
                                .toList();
                long expiring =
                        stocked.stream()
                                .map(r -> date(r.get("expires_on")))
                                .filter(d -> d != null && !d.isAfter(today.plusDays(30)))
                                .count();
                long drafts =
                        inventory.receipts(session).stream()
                                .filter(r -> text(r, "status").equals("DRAFT"))
                                .count();
                yield List.of(
                        new Metric("box", "Lô còn hàng", stocked.size(), ""),
                        new Metric("calendar", "Lô hết hạn hoặc sắp hết hạn", expiring, ""),
                        new Metric("receipt", "Phiếu nhập đang nháp", drafts, ""));
            }
            case "SP" -> {
                var sold =
                        sales.invoices(session).stream()
                                .filter(
                                        r ->
                                                text(r, "status").equals("COMPLETED")
                                                        && today.equals(date(r.get("sold_at"))))
                                .toList();
                double revenue =
                        sold.stream().mapToDouble(r -> decimal(r.get("net_total")).doubleValue()).sum();
                long drafts =
                        sales.returns(session).stream()
                                .filter(r -> text(r, "status").equals("DRAFT"))
                                .count();
                yield List.of(
                        new Metric("receipt", "Hóa đơn hôm nay", sold.size(), ""),
                        new Metric("trend", "Tiền bán (chưa trừ hàng trả)", revenue, " VND"),
                        new Metric("undo", "Phiếu trả chờ xác nhận", drafts, ""));
            }
            default -> {
                var promotions = catalog.list(session, "promotions");
                var active =
                        promotions.stream().filter(r -> text(r, "status").equals("ACTIVE")).toList();
                LocalDateTime now = LocalDateTime.now();
                long running =
                        active.stream()
                                .filter(
                                        r ->
                                                !moment(r.get("starts_at")).isAfter(now)
                                                        && !moment(r.get("ends_at")).isBefore(now))
                                .count();
                long coming =
                        active.stream().filter(r -> moment(r.get("starts_at")).isAfter(now)).count();
                yield List.of(
                        new Metric("tag", "Khuyến mãi đang chạy", running, ""),
                        new Metric("calendar", "Sắp bắt đầu", coming, ""),
                        new Metric("list", "Tất cả chương trình", promotions.size(), ""));
            }
        };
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
                TableColumn<Map<String, Object>, Object> column =
                        new TableColumn<>(columnName(key));
                column.setUserData(key);
                column.setCellValueFactory(
                        cell -> new ReadOnlyObjectWrapper<>(cell.getValue().get(key)));
                column.setCellFactory(c -> new ValueCell(key));
                if (rows.stream().anyMatch(r -> r.get(key) instanceof Number)) {
                    column.getStyleClass().add("number");
                }
                column.setPrefWidth(
                        key.equals("name") || key.equals("label")
                                ? 205
                                : key.equals("product_code") || key.equals("unit")
                                        ? 125
                                        : key.contains("code")
                                        ? 185
                                        : key.contains("qty")
                                                        || key.equals("quantity")
                                                        || key.equals("stock")
                                                        || key.equals("sellable")
                                                ? 125
                                                : key.endsWith("_at")
                                                        ? 165
                                                        : key.equals("purchase_value") ? 170 : 145);
                table.getColumns().add(column);
            }
        }
        table.setItems(FXCollections.observableArrayList(rows));
        VBox.setVgrow(table, Priority.ALWAYS);
        return table;
    }

    /** Ô bảng: tiền có dấu chấm ngăn cách, ngày theo kiểu Việt Nam, trạng thái có màu. */
    private final class ValueCell extends TableCell<Map<String, Object>, Object> {
        private final String key;

        ValueCell(String key) {
            this.key = key;
        }

        @Override
        protected void updateItem(Object value, boolean empty) {
            super.updateItem(value, empty);
            setText(null);
            setGraphic(null);
            if (empty || value == null) {
                return;
            }
            String shown = display(key, value);
            if (BADGES.contains(key)) {
                Label pill = label(shown, "pill");
                pill.getStyleClass().add(tone(value.toString()));
                setGraphic(pill);
            } else {
                setText(shown);
            }
        }
    }

    private String tone(String code) {
        return switch (code) {
            case "ACTIVE", "CONFIRMED", "COMPLETED", "SELLABLE", "RECEIPT", "RETURN" -> "good";
            case "DRAFT", "ADJUST", "SẮP HẾT HẠN" -> "wait";
            case "LOCKED", "CANCELLED", "DAMAGED", "EXPIRED", "DAMAGE", "ĐÃ HẾT HẠN" -> "bad";
            default ->
                    code.startsWith("KHÔNG") || code.startsWith("CHƯA ĐẠT")
                            ? "bad"
                            : code.startsWith("ĐẠT") ? "good" : "plain";
        };
    }

    private String display(String key, Object value) {
        if (value == null) {
            return "";
        }
        if (CODED.contains(key)) {
            return Lang.t(CODES.getOrDefault(value.toString(), value.toString()));
        }
        if (key.equals("value")) {
            return money(decimal(value));
        }
        if (key.equals("label") && value.toString().matches("\\d{4}-\\d\\d-\\d\\d[T ]\\d\\d:.*")) {
            return moment(value).format(MOMENT);
        }
        if (BADGES.contains(key) || key.equals("role") || key.equals("label")) {
            return Lang.t(value.toString());
        }
        if (MONEY.contains(key)) {
            return money(decimal(value));
        }
        if (key.equals("interval")) {
            return Lang.t(value.equals("EXPIRED") ? "Hết hạn" : value + " ngày");
        }
        try {
            if (key.endsWith("_at")) {
                return moment(value).format(MOMENT);
            }
            if (key.endsWith("_on") || key.endsWith("_date")) {
                return date(value).format(DAY);
            }
        } catch (java.time.DateTimeException unreadable) {
            return format(value);
        }
        return format(value);
    }

    private String money(BigDecimal value) {
        var symbols = java.text.DecimalFormatSymbols.getInstance(java.util.Locale.ROOT);
        symbols.setGroupingSeparator(Lang.english() ? ',' : '.');
        symbols.setDecimalSeparator(Lang.english() ? '.' : ',');
        return new java.text.DecimalFormat("#,##0.###", symbols).format(value);
    }

    private LocalDateTime moment(Object value) {
        return LocalDateTime.parse(value.toString().replace(' ', 'T'));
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

    private FlowPane search(TableView<Map<String, Object>> table, List<Map<String, Object>> rows) {
        TextField search = new TextField();
        search.setPromptText(Lang.t("Tìm theo mã, tên, ngày, trạng thái…"));
        search.setPrefWidth(205);
        ComboBox<String> field = new ComboBox<>();
        field.getItems().add("Tất cả trường");
        if (!rows.isEmpty()) {
            field.getItems().addAll(rows.getFirst().keySet());
        }
        javafx.util.StringConverter<String> fieldNames =
                new javafx.util.StringConverter<>() {
                    public String toString(String value) {
                        return value == null ? "" : columnName(value);
                    }

                    public String fromString(String value) {
                        return value;
                    }
                };
        field.setConverter(fieldNames);
        field.setValue("Tất cả trường");
        field.setPrefWidth(130);
        ComboBox<String> exact = new ComboBox<>();
        exact.getItems().add("Tất cả giá trị");
        exact.setConverter(
                new javafx.util.StringConverter<>() {
                    public String toString(String value) {
                        return value == null
                                ? ""
                                : value.equals("Tất cả giá trị")
                                        ? Lang.t(value)
                                        : display(field.getValue(), value);
                    }

                    public String fromString(String value) {
                        return value;
                    }
                });
        exact.setValue("Tất cả giá trị");
        exact.setPrefWidth(140);
        DatePicker from = new DatePicker();
        from.setPromptText(Lang.t("Từ ngày"));
        from.setPrefWidth(130);
        DatePicker to = new DatePicker();
        to.setPromptText(Lang.t("Đến ngày"));
        to.setPrefWidth(130);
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
        dateField.setPrefWidth(165);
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
                                                                r.entrySet().stream()
                                                                        .anyMatch(
                                                                                v ->
                                                                                        found(
                                                                                                v.getKey(),
                                                                                                v.getValue(),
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
                                                            matches &=
                                                                    inRange(
                                                                            r.get(dateField.getValue()),
                                                                            from.getValue(),
                                                                            to.getValue());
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
        FlowPane controls = new FlowPane(8, 8, search, field, exact);
        if (!dateField.getItems().isEmpty()) {
            controls.getChildren().addAll(dateField, from, to);
        }
        return controls;
    }

    private boolean inRange(Object value, LocalDate first, LocalDate last) {
        LocalDate day = date(value);
        return day != null
                && (first == null || !day.isBefore(first))
                && (last == null || !day.isAfter(last));
    }

    /** Tìm được theo cả mã gốc lẫn chữ đang hiện trong bảng. */
    private boolean found(String key, Object value, String query) {
        return value != null
                && (value.toString().toLowerCase().contains(query)
                        || display(key, value).toLowerCase().contains(query));
    }

    private Map<String, Object> selected(TableView<Map<String, Object>> table) {
        var row = table.getSelectionModel().getSelectedItem();
        check(row != null, "Chọn một dòng dữ liệu trước.");
        return row;
    }

    private void catalogPage(String name) {
        var spec = EntitySpec.get(name);
        var rows = catalog.list(session, name);
        VBox page = page(catalogTitle(spec), catalogNote(name));
        var table = table(rows);
        arrange(table, catalogColumns(name));
        FlowPane actions =
                new FlowPane(
                        10,
                        10,
                        button("+ Thêm", "primary", () -> editMaster(spec, null)),
                        button("Sửa", "", () -> editMaster(spec, selected(table))));
        actions.getChildren().add(name.equals("users") ? toggleButton(table) : deleteButton(spec, table));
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
                                        form.password("again", "Nhập lại mật khẩu mới");
                                        form.show(
                                                values -> {
                                                    check(
                                                            text(values, "password")
                                                                    .equals(text(values, "again")),
                                                            "Hai lần nhập mật khẩu không khớp.");
                                                    catalog.resetPassword(
                                                            session,
                                                            id(row, "user_id"),
                                                            text(values, "password"));
                                                    info("Đã đặt lại mật khẩu.");
                                                });
                                    }));
        }
        page.getChildren().addAll(search(table, rows), actions, table);
        if (!name.equals("suppliers")) {
            page.getChildren().add(footer(button("Xuất CSV", "", () -> export(table.getItems()))));
        }
    }

    private Button deleteButton(EntitySpec spec, TableView<Map<String, Object>> table) {
        return button(
                "Xóa / ngừng",
                "danger",
                () -> {
                    var row = selected(table);
                    if (confirm("Xóa bản ghi chưa dùng hoặc ngừng hoạt động bản ghi có lịch sử?")) {
                        catalog.delete(session, spec.table(), id(row, spec.key()));
                        catalogPage(spec.table());
                    }
                });
    }

    private Button toggleButton(TableView<Map<String, Object>> table) {
        return button(
                "Kích hoạt / khóa",
                "danger",
                () -> {
                    var row = selected(table);
                    boolean isActive = text(row, "status").equals("ACTIVE");
                    if (confirm(isActive ? "Khóa tài khoản này?" : "Kích hoạt lại tài khoản này?")) {
                        catalog.toggleAccount(session, id(row, "user_id"));
                        catalogPage("users");
                    }
                });
    }

    private String catalogTitle(EntitySpec spec) {
        return switch (spec.table()) {
            case "users" -> "Tài khoản & phân quyền";
            case "promotions" -> "Chương trình khuyến mãi";
            default -> spec.title();
        };
    }

    private String catalogNote(String name) {
        return switch (name) {
            case "products" ->
                    "Thêm, sửa và tìm sản phẩm. Mã sản phẩm và mã vạch không được trùng. Sản phẩm đã có"
                        + " giao dịch thì ngừng bán chứ không xóa. Đặt thời điểm hiệu lực cho từng giá;"
                        + " app lưu giá cũ, giá mới, người đổi và thời gian.";
            case "categories" ->
                    "Quản lý danh mục như thực phẩm, đồ uống, đồ gia dụng. Danh mục đang có sản phẩm thì"
                        + " ngừng hoạt động.";
            case "units" ->
                    "Quản lý đơn vị tính và kiểu số lượng. Số nguyên dùng cho cái, hộp; số lẻ dùng cho"
                        + " kilôgam.";
            case "users" ->
                    "Mỗi tài khoản có một vai trò: quản trị viên, quản lý bán hàng, nhân viên bán hàng"
                        + " hoặc quản lý kho. Khóa tài khoản thay vì xóa. Không khóa được quản trị viên"
                        + " hoạt động cuối cùng.";
            case "suppliers" ->
                    "Thêm, sửa và tìm nhà cung cấp. Nhà cung cấp đã có phiếu nhập thì ngừng hoạt động và"
                        + " không chọn được cho phiếu mới. Xem lịch sử nhận hàng theo kỳ.";
            default ->
                    "Quản lý khuyến mãi theo sản phẩm, thời gian và số lượng tối thiểu. Khuyến mãi đã có"
                        + " trên hóa đơn thì ngừng hoạt động. Thay đổi chỉ áp dụng cho lần bán mới.";
        };
    }

    /** Thứ tự cột của từng danh sách trong Form 5. */
    private String[] catalogColumns(String name) {
        return switch (name) {
            case "products" ->
                    new String[] {
                        "name", "product_code", "current_price", "unit", "barcode", "status"
                    };
            case "categories" -> new String[] {"name", "category_code", "status"};
            case "units" -> new String[] {"name", "unit_code", "quantity_type", "status"};
            case "users" -> new String[] {"username", "full_name", "status", "role"};
            case "suppliers" ->
                    new String[] {"name", "supplier_code", "phone", "email", "address", "status"};
            default ->
                    new String[] {
                        "name", "discount_type", "discount_value", "starts_at", "ends_at",
                        "min_quantity", "status", "promotion_code", "products"
                    };
        };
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
                case "ref" -> {
                    form.reference(field.name(), field.label(), field.source(), value, false);
                    if (old != null) {
                        String shown = field.name().replace("_id", "");
                        form.keepReference(field.name(), value, text(old, shown));
                    }
                }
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
        List<Long> promoted = new ArrayList<>();
        if (spec.table().equals("promotions")) {
            var choices =
                    catalog.promotionChoices(session).stream()
                            .map(
                                    p ->
                                            new ProductPicker.Item(
                                                    id(p, "product_id"),
                                                    text(p, "name"),
                                                    text(p, "product_code"),
                                                    text(p, "barcode"),
                                                    text(p, "category"),
                                                    display("current_price", p.get("current_price"))
                                                            + " VND"))
                            .toList();
            if (old != null) {
                var before = catalog.promotionProducts(session, id(old, spec.key()));
                choices.stream()
                        .map(ProductPicker.Item::id)
                        .filter(before::contains)
                        .forEach(promoted::add);
            }
            Label chosen = label(promotedText(choices, promoted), "");
            chosen.setWrapText(true);
            Button choose =
                    button(
                            "Chọn sản phẩm…",
                            "",
                            () -> {
                                pickProducts(choices, promoted);
                                chosen.setText(promotedText(choices, promoted));
                            });
            form.addNode("Áp dụng cho sản phẩm", new VBox(8, chosen, choose));
        }
        form.show(
                values -> {
                    catalog.save(
                            session,
                            spec.table(),
                            old == null ? null : id(old, spec.key()),
                            values,
                            text(values, "password"),
                            List.copyOf(promoted));
                    catalogPage(spec.table());
                });
    }

    /** Ví dụ: "3 sản phẩm: Cà phê, Mì ăn liền, Táo đỏ". */
    private String promotedText(List<ProductPicker.Item> choices, List<Long> promoted) {
        if (promoted.isEmpty()) {
            return Lang.t("Chưa chọn sản phẩm nào");
        }
        var chosen = new java.util.HashSet<>(promoted);
        String names =
                choices.stream()
                        .filter(c -> chosen.contains(c.id()))
                        .limit(3)
                        .map(ProductPicker.Item::name)
                        .collect(java.util.stream.Collectors.joining(", "));
        return Lang.t(promoted.size() + " sản phẩm:")
                + " "
                + names
                + (promoted.size() > 3 ? "…" : "");
    }

    private void pickProducts(List<ProductPicker.Item> choices, List<Long> promoted) {
        ProductPicker picker = new ProductPicker(choices, promoted);
        picker.setPrefSize(720, 500);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(Lang.t("Chọn sản phẩm khuyến mãi"));
        dress(dialog);
        dialog.getDialogPane().setContent(picker);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        nameButton(dialog.getDialogPane(), ButtonType.OK, "Xong");
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            promoted.clear();
            promoted.addAll(picker.chosen());
        }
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
                        "Sản phẩm, giá, số lượng bán được và đơn vị ở bên trái; giỏ hàng và tổng tiền ở"
                            + " bên phải. Quét mã vạch vào ô tìm kiếm. Giá, khuyến mãi, tồn kho và hạn"
                            + " dùng được kiểm tra lại khi thanh toán.");
        var products = sales.products(session);
        var productTable = table(products);
        var cartTable = table(cart.isEmpty() ? List.of() : sales.quote(session, cart));
        productTable
                .getColumns()
                .removeIf(
                        c ->
                                !List.of("name", "current_price", "available", "unit")
                                        .contains(c.getUserData()));
        for (var column : productTable.getColumns()) {
            switch ((String) column.getUserData()) {
                case "name" -> column.setPrefWidth(125);
                case "available" -> column.setPrefWidth(138);
                case "unit" -> column.setPrefWidth(78);
                default -> column.setPrefWidth(100);
            }
        }
        cartTable
                .getColumns()
                .removeIf(
                        c ->
                                !List.of(
                                                "name",
                                                "quantity",
                                                "unit_price",
                                                "discount_amount",
                                                "net_amount")
                                        .contains(c.getUserData()));
        for (var column : cartTable.getColumns()) {
            switch ((String) column.getUserData()) {
                case "name" -> widths(column, 90, 112);
                case "net_amount" -> widths(column, 72, 84);
                default -> widths(column, 70, 78);
            }
        }
        VBox left =
                new VBox(
                        12,
                        search(productTable, products),
                        productTable,
                        button(
                                "Thêm sản phẩm đã chọn →",
                                "primary",
                                () -> quantityDialog(productTable, false)));
        VBox right = new VBox(12, label("Giỏ hàng", "section"), cartTable);
        left.getStyleClass().add("pos-panel");
        right.getStyleClass().add("pos-panel");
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
                                    input.setHeaderText(Lang.t("Số lượng mới"));
                                    dress(input);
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
        Label amount = label("", "total-due");
        amount.setWrapText(true);
        amount.setMinHeight(Region.USE_PREF_SIZE);
        Motion.count(
                amount,
                lastTotal,
                total.doubleValue(),
                n ->
                        Lang.t("Cần thanh toán")
                                + ": "
                                + money(BigDecimal.valueOf(Math.round(n)))
                                + " VND");
        lastTotal = total.doubleValue();
        Button pay = button("Thanh toán & xuất hóa đơn", "primary", () -> payment(total));
        right.getChildren().addAll(cartActions, amount, footer(pay));
        SplitPane split = new SplitPane(left, right);
        split.setDividerPositions(0.51);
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
        input.setHeaderText(Lang.t("Số lượng · " + product.get("name")));
        dress(input);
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
        form.addNode("Cần thanh toán", label(money(total) + " VND", "metric"));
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
                        "Tìm, xem và in lại hóa đơn với giá và giảm giá gốc. Chỉ hủy được hóa đơn chưa có phiếu"
                            + " trả đã xác nhận; hóa đơn vẫn được giữ và tồn kho được hoàn một lần.");
        var table = table(rows);
        arrange(table, "invoice_code", "sold_at", "net_total", "payment_method", "status");
        page.getChildren()
                .addAll(
                        search(table, rows),
                        new FlowPane(
                                10,
                                10,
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
                                                })),
                        table,
                        footer(button("Xuất CSV", "", () -> export(table.getItems()))));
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
        dialog.setTitle(Lang.t("Hóa đơn " + invoice.get("invoice_code")));
        Label heading = label("NOVA Smart · " + invoice.get("invoice_code"), "header");
        heading.setGraphic(Logo.mark(42));
        heading.setGraphicTextGap(14);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        VBox content =
                new VBox(
                        14,
                        heading,
                        new Label(
                                display("sold_at", invoice.get("sold_at"))
                                        + " · "
                                        + display("status", invoice.get("status"))
                                        + " · "
                                        + display("payment_method", invoice.get("payment_method"))),
                        table,
                        label(
                                "Tổng: "
                                        + display("net_total", invoice.get("net_total"))
                                        + " VND · Nhận: "
                                        + display("amount_received", invoice.get("amount_received"))
                                        + " · Thừa: "
                                        + display("change_amount", invoice.get("change_amount")),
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
        dress(dialog);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private void returnPage() {
        var rows = sales.returns(session);
        VBox page =
                page(
                        "Trả hàng & hoàn tiền",
                        "Lập phiếu trả cho một dòng hóa đơn. Phiếu nháp chưa đổi tiền và tồn kho. Khi xác nhận,"
                            + " hoàn theo đơn giá đã giảm; chỉ hàng nguyên vẹn còn hạn được nhập lại kho.");
        var table = table(rows);
        arrange(
                table, "return_code", "invoice_code", "name", "quantity", "status", "refund_amount");
        rename(table, "name", "Sản phẩm");
        page.getChildren()
                .addAll(
                        search(table, rows),
                        new FlowPane(
                                10,
                                10,
                                        button(
                                                "Sửa nháp",
                                                "primary",
                                                () -> returnDialog(selected(table), null)),
                                        button(
                                                "Xác nhận hoàn tiền",
                                                "",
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
                                                })),
                        table,
                        footer(button("Xuất CSV", "", () -> export(table.getItems()))));
    }

    private void returnDialog(Map<String, Object> slip, Map<String, Object> line) {
        long lineId = slip == null ? id(line, "invoice_line_id") : id(slip, "invoice_line_id");
        var eligible = sales.returnEligibility(session, lineId);
        Form form = new Form("Phiếu trả một dòng hóa đơn");
        form.addNode("Còn được trả", label(money(decimal(eligible.get("returnable"))), ""));
        form.addNode(
                "Đơn giá hoàn", label(money(decimal(eligible.get("unit_refund"))) + " VND", ""));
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
                        "Ghi số giao và số hỏng từng dòng. Số nhận tốt bằng số giao trừ số hỏng. Chỉ phiếu đã xác"
                            + " nhận mới tạo lô và cộng tồn kho; phiếu nháp không đổi tồn kho.");
        var table = table(rows);
        arrange(table, "receipt_code", "supplier", "receipt_date", "status", "confirmed_at");
        page.getChildren()
                .addAll(
                        search(table, rows),
                        new FlowPane(
                                10,
                                10,
                                        button("+ Tạo phiếu", "primary", () -> receiptDialog(null)),
                                        button(
                                                "Xem / Sửa",
                                                "",
                                                () -> receiptDialog(selected(table))),
                                        button(
                                                "Xác nhận nhập kho",
                                                "",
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
                                                })),
                        table,
                        footer(button("Xuất CSV", "", () -> export(table.getItems()))));
    }

    /** Cột hẹp lại để số giao, số hỏng và số nhận tốt hiện ngay, không phải cuộn ngang. */
    private static void narrow(TableView<Map<String, Object>> table) {
        for (var column : table.getColumns()) {
            String key = column.getUserData().toString();
            column.setPrefWidth(
                    key.equals("name") ? 180 : key.equals("batch_code") ? 115 : 92);
        }
    }

    /** Phiếu đã xác nhận chỉ xem: sản phẩm, lô, giá nhập, số giao, số hỏng và số nhận tốt. */
    private void showReceipt(Map<String, Object> receipt) {
        var rows = inventory.receiptLines(session, id(receipt, "receipt_id"));
        rows.forEach(row -> row.remove("planned_qty"));
        var table = table(rows);
        arrange(table, RECEIPT_COLUMNS);
        rename(table, "name", "Sản phẩm");
        table.setPrefSize(640, 280);
        narrow(table);
        Form form = new Form("Phiếu nhập " + receipt.get("receipt_code"));
        form.addNode("Nhà cung cấp", label(text(receipt, "supplier"), ""));
        form.addNode(
                "Ngày nhập", label(display("receipt_date", receipt.get("receipt_date")), ""));
        form.addNode("Trạng thái", label("Đã xác nhận, chỉ xem", ""));
        form.addNode("Chi tiết hàng nhập", table);
        form.widen();
        form.view();
    }

    private void receiptDialog(Map<String, Object> receipt) {
        if (receipt != null && !text(receipt, "status").equals("DRAFT")) {
            showReceipt(receipt);
            return;
        }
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
        table.setPrefSize(640, 250);
        arrange(table, RECEIPT_COLUMNS);
        narrow(table);
        form.addNode("Chi tiết hàng nhập", table);
        form.widen();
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
        form.show(
                v -> {
                    check(v.get("supplier") != null, "Chọn nhà cung cấp.");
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
        var products = catalog.productUnits(session);
        int i = 0;
        for (var line : lines) {
            var product = products.get(line.productId());
            var row = new LinkedHashMap<String, Object>();
            row.put("index", i++);
            row.put("product_id", line.productId());
            row.put("name", product.get("name"));
            row.put("unit", product.get("unit"));
            row.put("delivered_qty", line.delivered());
            row.put("damaged_qty", line.damaged());
            row.put("accepted_qty", line.delivered().subtract(line.damaged()));
            row.put("unit_cost", line.cost());
            row.put("supplier_lot", line.lot());
            row.put("manufactured_on", line.manufactured());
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
        form.text("delivered", "Số thực giao", old == null ? "1" : format(old.delivered()));
        form.text("damaged", "Số hỏng", old == null ? "0" : format(old.damaged()));
        form.text("cost", "Đơn giá nhập (VND)", old == null ? "0" : format(old.cost()));
        form.text("lot", "Lô nhà cung cấp", old == null ? "" : old.lot());
        form.date("made", "Ngày sản xuất (tùy chọn)", old == null ? null : old.manufactured());
        form.date("expiry", "Hạn dùng (tùy chọn)", old == null ? null : old.expires());
        form.show(
                v -> {
                    check(v.get("product") != null, "Chọn sản phẩm.");
                    var line =
                            new InventoryService.ReceiptLine(
                                    Long.parseLong(text(v, "product")),
                                    decimal(v.get("delivered")),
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
        arrange(fresh, RECEIPT_COLUMNS);
        narrow(fresh);
        target.getColumns().setAll(fresh.getColumns());
        target.setItems(fresh.getItems());
    }

    private void inventoryPage() {
        var rows = inventory.inventory(session);
        VBox page =
                page(
                        "Tồn kho & lô hàng",
                        "Tồn theo lô lấy từ sổ biến động. Tồn bán được không tính hàng hết hạn. Kiểm kê lô, ghi"
                            + " nhận hàng hỏng hoặc hết hạn, sửa thông tin lô hoặc xóa lô chưa dùng.");
        var table = table(rows);
        arrange(
                table, "name", "product_code", "batch_code", "unit", "stock", "sellable", "expires_on",
                "batch_status");
        page.getChildren()
                .addAll(
                        search(table, rows),
                        new FlowPane(
                                10,
                                10,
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
                                                    var batch = selected(table);
                                                    if (confirm(
                                                            "Xóa lô "
                                                                    + batch.get("batch_code")
                                                                    + "? Chỉ xóa được lô chưa có"
                                                                    + " giao dịch.")) {
                                                        inventory.deleteBatch(
                                                                session, id(batch, "batch_id"));
                                                        inventoryPage();
                                                        info("Đã xóa lô chưa dùng.");
                                                    }
                                                })),
                        table,
                        footer(button("Xuất CSV", "", () -> export(table.getItems()))));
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
                    if (!confirm("Ghi giảm tồn kho của lô này?")) {
                        form.keepsOpen = true;
                        return;
                    }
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
                        "Phiếu tạo từ màn hình tồn kho sẽ ghi lại số tồn lúc đó. Nếu tồn đã đổi thì phải đếm lại."
                            + " Chênh lệch bằng số đếm trừ số ghi sổ, chỉ ghi nhận khi xác nhận.");
        var table = table(rows);
        arrange(table, "count_code", "name", "batch_code", "system_qty", "actual_qty", "difference", "status");
        page.getChildren()
                .addAll(
                        search(table, rows),
                        new FlowPane(
                                10,
                                10,
                                        button(
                                                "Sửa nháp",
                                                "primary",
                                                () -> countDialog(selected(table), null)),
                                        button(
                                                "Xác nhận điều chỉnh",
                                                "",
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
                                                })),
                        table);
    }

    private void countDialog(Map<String, Object> count, Map<String, Object> batch) {
        Form form = new Form("Phiếu kiểm kê");
        Object recorded = count == null ? batch.get("stock") : count.get("system_qty");
        form.addNode("Lô", label(text(count == null ? batch : count, "batch_code"), ""));
        form.addNode("Tồn ghi sổ", label(money(decimal(recorded)), ""));
        form.text(
                "actual",
                "Số đếm thực tế",
                count == null ? "" : format(count.get("actual_qty")));
        TextField actual = (TextField) form.controls.get("actual");
        actual.setPromptText(Lang.t("Để trống nếu chưa đếm"));
        Label difference = label("", "");
        Runnable compare =
                () ->
                        difference.setText(
                                actual.getText().matches("\\d+(\\.\\d+)?")
                                        ? money(decimal(actual.getText()).subtract(decimal(recorded)))
                                        : "");
        actual.textProperty().addListener((source, before, now) -> compare.run());
        compare.run();
        form.addNode("Chênh lệch", difference);
        form.text("reason", "Lý do chênh lệch", count == null ? "" : text(count, "reason"));
        form.show(
                v -> {
                    inventory.saveCount(
                            session,
                            count == null ? null : id(count, "count_id"),
                            id(count == null ? batch : count, "batch_id"),
                            text(v, "actual").isBlank() ? null : decimal(text(v, "actual").trim()),
                            text(v, "reason"));
                    countPage();
                });
    }

    private void movementPage() {
        var rows = inventory.movements(session);
        VBox page =
                page(
                        "Lịch sử biến động",
                        "Sổ chỉ đọc, chỉ thêm dòng mới. Mỗi dòng ghi chứng từ nguồn, số lượng thay đổi, thời"
                            + " gian và người thực hiện để đối chiếu tồn kho.");
        var table = table(rows);
        arrange(
                table,
                "name",
                "batch_code",
                "movement_type",
                "quantity_delta",
                "occurred_at",
                "full_name",
                "source");
        page.getChildren()
                .addAll(
                        search(table, rows),
                        table,
                        footer(button("Xuất CSV", "", () -> export(table.getItems()))));
    }

    private void reportPage(String kind) {
        reportPage(kind, null);
    }

    private void reportPage(String kind, Long chosenSupplier) {
        VBox page = page(reportTitle(kind), reportNote(kind));
        ReportForm form = new ReportForm(kind, chosenSupplier);
        VBox results = new VBox(12);
        VBox.setVgrow(results, Priority.ALWAYS);
        form.filters
                .getChildren()
                .add(button("Xem báo cáo", "primary", () -> showReport(kind, form, results)));
        page.getChildren().addAll(form.filters, results);
    }

    private void showReport(String kind, ReportForm form, VBox results) {
        var rows = form.run();
        var table = table(rows);
        arrange(table, "label", "name", "value", "assessment", "receipt_count", "receipt_code");
        rename(
                table,
                "value",
                switch (kind) {
                    case "damage" -> "Tỷ lệ hỏng (%)";
                    case "best" -> "Số bán ròng";
                    case "price" -> "Giá bán";
                    case "supplier" -> "Giá trị nhập VND";
                    default -> "Giá trị";
                });
        table.setPrefHeight(200);
        table.setMinHeight(95);
        Label title = label(chartTitle(kind), "section");
        if (form.uses("unit") && refId(form.cboUnit) != null) {
            title.setText(title.getText() + " · " + form.cboUnit.getValue().name());
        }
        var chart = chart(kind, rows);
        Node panel = panel(title, chart);
        if (kind.equals("supplier")) {
            var counts =
                    ReportCharts.bars(
                            points(rows, rowLabels(rows, 1), "receipt_count"), null, this::money);
            HBox both = new HBox(12, panel(label("Số phiếu nhập", "section"), counts), panel);
            both.getChildren().forEach(side -> HBox.setHgrow(side, Priority.ALWAYS));
            both.getChildren().forEach(side -> ((Region) side).setPrefWidth(400));
            panel = both;
            Motion.drawChart(counts, false);
        }
        results.getChildren().setAll(panel);
        if (kind.equals("price") && ReportCharts.hidesLines(priceLines(rows))) {
            results.getChildren()
                    .add(
                            label(
                                    "Biểu đồ vẽ 8 sản phẩm đổi giá nhiều nhất; bảng có đủ mọi sản phẩm.",
                                    "muted"));
        }
        if (kind.equals("supplier")) {
            BigDecimal value = sum(rows, "purchase_value");
            results.getChildren()
                    .add(
                            label(
                                    Lang.t("Phiếu đã xác nhận")
                                            + ": "
                                            + money(sum(rows, "receipt_count"))
                                            + " · "
                                            + Lang.t("Tổng giá trị nhập")
                                            + ": "
                                            + money(value)
                                            + " VND",
                                    "total-due"));
        }
        if (kind.equals("revenue")) {
            rename(table, "label", "Kỳ");
            BigDecimal total = sum(rows, "net_revenue");
            results.getChildren()
                    .add(
                            label(
                                    Lang.t("Tổng doanh thu thuần") + ": " + money(total) + " VND",
                                    "total-due"));
        }
        results.getChildren().add(table);
        // Form 5.25 và 5.26 không có nút xuất CSV; các báo cáo khác chỉ hiện nút khi có dữ liệu.
        if (!rows.isEmpty() && !List.of("stock", "revenue").contains(kind)) {
            results.getChildren().add(footer(button("Xuất CSV", "", () -> export(rows))));
        }
        VBox.setVgrow(table, Priority.ALWAYS);
        Motion.drawChart(chart, kind.equals("price"));
    }

    private static BigDecimal sum(List<Map<String, Object>> rows, String key) {
        return rows.stream().map(r -> decimal(r.get(key))).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static VBox panel(Label title, javafx.scene.chart.XYChart<String, Number> chart) {
        VBox panel = new VBox(6, title, ReportCharts.scrollable(chart));
        panel.getStyleClass().add("card");
        return panel;
    }

    /** Mỗi sản phẩm một đường giá riêng; khóa trong là thời điểm hiệu lực. */
    private Map<String, Map<String, BigDecimal>> priceLines(List<Map<String, Object>> rows) {
        Map<String, Map<String, BigDecimal>> lines = new LinkedHashMap<>();
        for (var row : rows) {
            lines.computeIfAbsent(
                            row.get("name") + " (" + row.get("product_code") + ")",
                            key -> new LinkedHashMap<>())
                    .put(
                            moment(row.get("label"))
                                    .truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
                                    .toString(),
                            decimal(row.get("value")));
        }
        return lines;
    }

    private javafx.scene.chart.XYChart<String, Number> chart(
            String kind, List<Map<String, Object>> rows) {
        return switch (kind) {
            case "price" -> {
                var lines = priceLines(rows);
                yield lines.size() > 1
                        ? ReportCharts.lines(
                                lines,
                                at -> moment(at).format(MOMENT_SECONDS).replace(" ", "\n"),
                                this::money)
                        : ReportCharts.line(points(rows, priceLabels(rows), "value"), this::money);
            }
            case "stock" -> {
                Map<Long, String> names = productLabels(rows);
                yield ReportCharts.pairs(
                        columnName("stock"),
                        totals(rows, row -> names.get(id(row, "product_id")), "stock"),
                        columnName("sellable"),
                        totals(rows, row -> names.get(id(row, "product_id")), "sellable"),
                        this::money);
            }
            case "expiry" -> {
                var ordered = new ArrayList<>(rows);
                ordered.sort(java.util.Comparator.comparing(row -> expiryOrder(text(row, "interval"))));
                yield ReportCharts.bars(
                        totals(
                                ordered,
                                row -> display("interval", row.get("interval")) + "\n" + row.get("unit"),
                                "value"),
                        Lang.t("Hết hạn"),
                        this::money);
            }
            case "revenue" ->
                    ReportCharts.bars(
                            totals(rows, row -> text(row, "label"), "net_revenue"), null, this::money);
            case "best" -> ReportCharts.bars(points(rows, rowLabels(rows, 0), "value"), null, this::money);
            // Nhãn ghép bằng " / " được xuống dòng để đứng vừa dưới cột.
            case "received" -> ReportCharts.bars(points(rows, rowLabels(rows, 2), "value"), null, this::money);
            default -> ReportCharts.bars(points(rows, rowLabels(rows, 1), "value"), null, this::money);
        };
    }

    private static String wrap(String label, int breaks) {
        return breaks == 0 ? label : wrap(label.replaceFirst(" / ", "\n"), breaks - 1);
    }

    /** Mỗi dòng báo cáo là một điểm riêng trên biểu đồ, không cộng dồn. */
    private static Map<String, BigDecimal> points(
            List<Map<String, Object>> rows, List<String> labels, String valueKey) {
        Map<String, BigDecimal> points = new LinkedHashMap<>();
        List<String> names = ChartLabels.unique(labels);
        for (int i = 0; i < rows.size(); i++) {
            points.put(names.get(i), decimal(rows.get(i).get(valueKey)));
        }
        return points;
    }

    private List<String> rowLabels(List<Map<String, Object>> rows, int breaks) {
        return rows.stream().map(row -> wrap(display("label", row.get("label")), breaks)).toList();
    }

    /** Thời điểm đổi giá tới phút; nếu có hai lần đổi trong cùng một phút thì hiện thêm giây. */
    private List<String> priceLabels(List<Map<String, Object>> rows) {
        List<String> minutes = rowLabels(rows, 0);
        if (minutes.stream().distinct().count() == minutes.size()) {
            return minutes;
        }
        return rows.stream().map(row -> moment(row.get("label")).format(MOMENT_SECONDS)).toList();
    }

    /** Tên và đơn vị của từng sản phẩm; hai sản phẩm trùng tên vẫn có nhãn riêng. */
    private static Map<Long, String> productLabels(List<Map<String, Object>> rows) {
        Map<Long, String> labels = new LinkedHashMap<>();
        for (var row : rows) {
            String label = row.get("name") + "\n" + row.get("unit");
            long productId = id(row, "product_id");
            if (!labels.containsKey(productId) && labels.containsValue(label)) {
                label = row.get("name") + " (" + row.get("product_code") + ")\n" + row.get("unit");
            }
            labels.putIfAbsent(productId, label);
        }
        return labels;
    }

    /** Cộng các lô cùng sản phẩm hoặc cùng khoảng hạn dùng; đơn vị khác nhau không bị gộp. */
    private static Map<String, BigDecimal> totals(
            List<Map<String, Object>> rows,
            java.util.function.Function<Map<String, Object>, String> label,
            String valueKey) {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (var row : rows) {
            totals.merge(label.apply(row), decimal(row.get(valueKey)), BigDecimal::add);
        }
        return totals;
    }

    private static int expiryOrder(String interval) {
        return interval.equals("EXPIRED")
                ? Integer.MAX_VALUE
                : Integer.parseInt(interval.substring(0, interval.indexOf('-')));
    }

    private String reportTitle(String kind) {
        return switch (kind) {
            case "price" -> "Lịch sử giá bán";
            case "best" -> "Sản phẩm bán chạy";
            case "damage" -> "Chất lượng nhà cung cấp";
            case "received" -> "Nhận hàng theo lô";
            case "supplier" -> "Lịch sử nhận hàng";
            case "stock" -> "Mức tồn kho";
            case "revenue" -> "Doanh thu thuần";
            default -> "Cảnh báo hạn dùng";
        };
    }

    private String reportNote(String kind) {
        return switch (kind) {
            case "price" ->
                    "Hiện giá đầu kỳ (nếu có) và từng lần đổi giá theo thời điểm hiệu lực. Mỗi sản phẩm"
                        + " là một đường giá riêng.";
            case "best" ->
                    "Xếp hạng sản phẩm theo số bán hoàn tất trừ hàng trả đã xác nhận trong kỳ. Không tính"
                        + " hóa đơn đã hủy; chỉ so sánh các sản phẩm cùng đơn vị.";
            case "damage" ->
                    "Với từng nhà cung cấp và đơn vị, tỷ lệ hỏng = số hỏng / số giao đã kiểm × 100%. Đạt"
                        + " khi từ 5% trở xuống, trên 5% là không đạt, chưa kiểm hàng thì ghi \"Chưa đánh"
                        + " giá\".";
            case "received" ->
                    "Số lượng nhận tốt theo lô và theo kỳ, lấy từ phiếu nhập đã xác nhận. Không tính phiếu"
                        + " nháp và hàng hỏng. Các đơn vị được tách riêng.";
            case "supplier" ->
                    "Phiếu nhập đã xác nhận theo nhà cung cấp và kỳ: ngày nhập, số nhận tốt, số phiếu và"
                        + " giá trị nhập (số nhận tốt × giá nhập).";
            case "stock" ->
                    "So sánh tồn thực tế với tồn bán được theo sản phẩm và lô. Hàng hết hạn không được"
                        + " bán.";
            case "revenue" ->
                    "Tiền bán hoàn tất trừ tiền hoàn đã xác nhận, gộp theo kỳ. Không tính hóa đơn đã hủy;"
                        + " biểu đồ khớp với bảng chi tiết.";
            default ->
                    "Các lô còn hàng sẽ hết hạn từ ngày tham chiếu đến ngày cuối của khoảng đã chọn. Hàng"
                        + " đã hết hạn được tách riêng; không tính lô không có hạn dùng.";
        };
    }

    private String chartTitle(String kind) {
        return switch (kind) {
            case "price" -> "Giá hiệu lực · VND";
            case "best" -> "Số bán ròng";
            case "damage" -> "Tỷ lệ hỏng · %";
            case "received" -> "Số lượng nhận tốt";
            case "supplier" -> "Giá trị nhập · VND";
            case "stock" -> "Tồn kho";
            case "revenue" -> "Doanh thu thuần · VND";
            default -> "Hàng sắp hết hạn";
        };
    }

    /** Bộ lọc của tám báo cáo: các ô trong Form 5, cộng ô Lô và Đơn vị mà Form 2A yêu cầu. */
    private final class ReportForm {
        private final String kind;
        private final FlowPane filters = new FlowPane(16, 10);
        private final DatePicker dtpFrom = new DatePicker(LocalDate.now().minusDays(30));
        private final DatePicker dtpTo = new DatePicker(LocalDate.now());
        private final ComboBox<Ref> cboProduct = referenceBox("products", null, true);
        private final ComboBox<Ref> cboUnit;
        private final ComboBox<Ref> cboSupplier;
        private final ComboBox<Ref> cboCategory;
        private final ComboBox<Ref> cboBatch = new ComboBox<>();
        private final ComboBox<String> cboInterval = codeBox(new String[] {"DAY", "WEEK", "MONTH"});
        private final TextField txtDays = new TextField("30");
        private final TextField txtTop = new TextField("10");

        ReportForm(String kind, Long chosenSupplier) {
            this.kind = kind;
            // Bán chạy chỉ so sánh trong một đơn vị nên không có lựa chọn "Tất cả".
            cboUnit = referenceBox("units", null, !kind.equals("best"));
            cboSupplier =
                    uses("supplier")
                            ? referenceBox("suppliers", chosenSupplier, true)
                            : new ComboBox<>();
            cboCategory =
                    uses("category") ? referenceBox("categories", null, true) : new ComboBox<>();
            cboInterval.setValue("DAY");
            txtDays.setPrefWidth(65);
            txtTop.setPrefWidth(65);
            dtpFrom.setPrefWidth(145);
            dtpTo.setPrefWidth(145);
            filters.getStyleClass().add("filters");
            if (uses("batch")) {
                fillBatches();
            }
            if (kind.equals("expiry")) {
                followReferenceDate();
            }
            for (String name : names()) {
                switch (name) {
                    case "from" -> add(kind.equals("expiry") ? "Ngày tham chiếu" : "Từ", dtpFrom);
                    case "to" -> add("Đến", dtpTo);
                    case "product" -> add("Sản phẩm", cboProduct);
                    case "supplier" -> add("Nhà cung cấp", cboSupplier);
                    case "unit" -> add("Đơn vị", cboUnit);
                    case "category" -> add("Danh mục", cboCategory);
                    case "batch" -> add("Lô", cboBatch);
                    case "interval" -> add("Gộp theo", cboInterval);
                    case "days" -> add("Số ngày tới", txtDays);
                    default -> add("Top", txtTop);
                }
            }
        }

        /** Các ô lọc theo đúng thứ tự trong Form 5. */
        private List<String> names() {
            return switch (kind) {
                case "price" -> List.of("from", "to", "product");
                case "best" -> List.of("from", "to", "product", "unit", "category", "top");
                case "stock" -> List.of("product", "category", "batch", "unit");
                case "revenue" -> List.of("from", "to", "product", "category", "interval");
                case "expiry" -> List.of("from", "to", "product", "days", "unit");
                case "received" ->
                        List.of("from", "to", "product", "supplier", "unit", "batch");
                default -> List.of("from", "to", "product", "supplier", "unit");
            };
        }

        private boolean uses(String name) {
            return names().contains(name);
        }

        private void add(String title, Node control) {
            HBox pair = new HBox(8, caption(title), control);
            pair.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            filters.getChildren().add(pair);
        }

        private void fillBatches() {
            cboBatch.setPrefWidth(190);
            cboBatch.getItems().add(new Ref(0, Lang.t("Tất cả")));
            for (var row : inventory.inventory(session)) {
                cboBatch.getItems().add(new Ref(id(row, "batch_id"), text(row, "batch_code")));
            }
            cboBatch.setValue(cboBatch.getItems().getFirst());
        }

        /** Ô "Đến" chỉ hiển thị ngày cuối, tính từ ngày tham chiếu và số ngày. */
        private void followReferenceDate() {
            dtpFrom.setValue(LocalDate.now());
            dtpTo.setDisable(true);
            Runnable update =
                    () -> {
                        boolean isReady =
                                dtpFrom.getValue() != null && txtDays.getText().matches("\\d{1,5}");
                        dtpTo.setValue(
                                isReady
                                        ? dtpFrom.getValue()
                                                .plusDays(Integer.parseInt(txtDays.getText()))
                                        : null);
                    };
            dtpFrom.valueProperty().addListener((source, before, now) -> update.run());
            txtDays.textProperty().addListener((source, before, now) -> update.run());
            update.run();
        }

        private int wholeNumber(TextField field) {
            check(
                    field.getText().trim().matches("\\d{1,5}"),
                    "Số ngày và Top phải là số nguyên không âm.");
            return Integer.parseInt(field.getText().trim());
        }

        private List<Map<String, Object>> run() {
            return switch (kind) {
                case "stock" ->
                        reports.stockLevels(
                                session,
                                new ReportService.StockFilter(
                                        refId(cboProduct),
                                        refId(cboCategory),
                                        refId(cboBatch),
                                        refId(cboUnit)));
                case "price" ->
                        reports.priceHistory(
                                session, dtpFrom.getValue(), dtpTo.getValue(), refId(cboProduct));
                case "revenue" ->
                        reports.netRevenue(
                                session,
                                new ReportService.RevenueFilter(
                                        dtpFrom.getValue(),
                                        dtpTo.getValue(),
                                        refId(cboProduct),
                                        refId(cboCategory),
                                        cboInterval.getValue()));
                default -> {
                    int days = wholeNumber(txtDays);
                    yield reports.report(
                            session,
                            kind,
                            new ReportService.Filter(
                                    dtpFrom.getValue(),
                                    dtpTo.getValue(),
                                    refId(cboProduct),
                                    refId(cboSupplier),
                                    refId(cboUnit),
                                    refId(cboCategory),
                                    days,
                                    wholeNumber(txtTop),
                                    refId(cboBatch)));
                }
            };
        }
    }

    private ComboBox<String> codeBox(String[] codes) {
        ComboBox<String> box = new ComboBox<>(FXCollections.observableArrayList(codes));
        box.setConverter(
                new javafx.util.StringConverter<>() {
                    @Override
                    public String toString(String code) {
                        return code == null ? "" : Lang.t(CODES.getOrDefault(code, code));
                    }

                    @Override
                    public String fromString(String code) {
                        return code;
                    }
                });
        return box;
    }

    private Long refId(ComboBox<Ref> box) {
        return box.getValue() == null || box.getValue().id == 0 ? null : box.getValue().id;
    }

    private ComboBox<Ref> referenceBox(String table, Object value, boolean optional) {
        ComboBox<Ref> box = new ComboBox<>();
        box.setPrefWidth(190);
        if (optional) {
            box.getItems().add(new Ref(0, Lang.t("Tất cả")));
        }
        for (var row : catalog.options(session, table)) {
            String name = text(row, "name");
            box.getItems().add(new Ref(id(row, "id"), table.equals("roles") ? Lang.t(name) : name));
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
        private boolean keepsOpen;

        Form(String title) {
            try {
                grid = javafx.fxml.FXMLLoader.load(getClass().getResource("/fxml/form_view.fxml"));
            } catch (java.io.IOException error) {
                throw new IllegalStateException(error);
            }

            dialog.initOwner(stage);
            dialog.setTitle(Lang.t(title));
            dress(dialog);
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
            Label name = caption(label);
            name.setMinWidth(Region.USE_PREF_SIZE);
            grid.add(name, 0, row);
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
            box.setConverter(
                    new javafx.util.StringConverter<>() {
                        public String toString(String code) {
                            return code == null ? "" : Lang.t(CODES.getOrDefault(code, code));
                        }

                        public String fromString(String code) {
                            return code;
                        }
                    });
            box.setValue(value == null ? choices[0] : value);
            controls.put(key, box);
            addNode(title, box);
        }

        void reference(String key, String title, String table, Object value, boolean optional) {
            var box = referenceBox(table, value, optional);
            controls.put(key, box);
            addNode(title, box);
        }

        /** Danh mục hoặc đơn vị đã ngừng không còn trong danh sách nhưng bản ghi cũ vẫn được giữ. */
        @SuppressWarnings("unchecked")
        void keepReference(String key, Object value, String name) {
            var box = (ComboBox<Ref>) controls.get(key);
            if (value != null && box.getValue() == null) {
                box.getItems().add(new Ref(Long.parseLong(value.toString()), name));
                box.setValue(box.getItems().getLast());
            }
        }

        /** Nới rộng hộp thoại có bảng nhiều cột. */
        void widen() {
            ((ScrollPane) dialog.getDialogPane().getContent()).setPrefViewportWidth(900);
        }

        /** Chỉ xem: bỏ nút Lưu, còn nút Đóng. */
        void view() {
            dialog.getDialogPane().getButtonTypes().setAll(ButtonType.CLOSE);
            nameButton(dialog.getDialogPane(), ButtonType.CLOSE, "Đóng");
            dialog.showAndWait();
        }

        void date(String key, String title, LocalDate value) {
            DatePicker picker = new DatePicker(value);
            controls.put(key, picker);
            addNode(title, picker);
        }

        void show(Consumer<Map<String, Object>> save) {
            Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
            ok.setText(Lang.t("Lưu"));
            ok.getStyleClass().add("primary");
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
                            keepsOpen = false;
                            save.accept(values);
                            if (!keepsOpen) {
                                dialog.close();
                            }
                        } catch (Exception failure) {
                            error(failure);
                        }
                    });
            dialog.showAndWait();
        }
    }

    private void reason(String title, Consumer<String> work) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setHeaderText(Lang.t(title));
        dress(dialog);
        dialog.showAndWait().ifPresent(v -> safe(() -> work.accept(v)));
    }

    /** Nút lệnh cuối trang nằm bên phải, theo chuẩn giao diện Form 4. */
    private HBox footer(Node... nodes) {
        HBox footer = new HBox(10, nodes);
        footer.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        return footer;
    }

    private Button button(String text, String style, Runnable action) {
        Button button = new Button(Lang.t(text));
        if (!style.isEmpty()) {
            button.getStyleClass().add(style);
        }
        button.setOnAction(e -> safe(action));
        Motion.press(button);
        return button;
    }

    private Label caption(String text) {
        Label caption = new Label(Lang.field(text));
        caption.getStyleClass().add("caption");
        return caption;
    }

    private Label label(String text, String style) {
        Label label = new Label(Lang.t(text));
        if (!style.isEmpty()) {
            label.getStyleClass().add(style);
        }
        return label;
    }

    /** Form 4 quy định Segoe UI; máy không có sẵn phông này (macOS, Linux) thì dùng phông kèm theo. */
    private static void useFont(Node view) {
        if (!javafx.scene.text.Font.getFamilies().contains("Segoe UI")) {
            view.setStyle("-fx-font-family: 'Be Vietnam Pro';");
        }
    }

    /** Hộp thoại dùng chung giao diện với cửa sổ chính và mở ra nhẹ nhàng. */
    private void dress(Dialog<?> dialog) {
        if (dialog.getOwner() == null) {
            dialog.initOwner(stage);
        }
        var pane = dialog.getDialogPane();
        String style = getClass().getResource("/css/main_style.css").toExternalForm();
        if (!pane.getStylesheets().contains(style)) {
            pane.getStylesheets().add(style);
        }
        useFont(pane);
        if (dialog.getTitle() == null || dialog instanceof Alert) {
            dialog.setTitle("NOVA Smart");
        }
        dialog.setOnShowing(
                e -> {
                    nameButton(pane, ButtonType.CANCEL, "Hủy");
                    nameButton(pane, ButtonType.CLOSE, "Đóng");
                    nameButton(pane, ButtonType.YES, "Có");
                    nameButton(pane, ButtonType.NO, "Không");
                    if (pane.getContent() != null) {
                        Motion.enter(pane.getContent(), 0);
                    }
                });
    }

    private void nameButton(
            javafx.scene.control.DialogPane pane, ButtonType type, String text) {
        if (pane.lookupButton(type) instanceof Button button) {
            button.setText(Lang.t(text));
        }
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
        dress(alert);
        alert.setHeaderText(Lang.t("Không thể thực hiện"));
        alert.setContentText(Lang.t(explain(failure)));
        alert.showAndWait();
    }

    private static String explain(Exception failure) {
        if (failure instanceof NumberFormatException) {
            return "Hãy nhập số hợp lệ.";
        }
        if (failure instanceof java.time.format.DateTimeParseException) {
            return "Ngày giờ phải theo dạng yyyy-MM-dd HH:mm.";
        }
        return failure.getMessage() == null ? failure.toString() : failure.getMessage();
    }

    private void info(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, Lang.t(message), ButtonType.OK);
        dress(alert);
        alert.setHeaderText("NOVA Smart");
        alert.showAndWait();
    }

    private boolean confirm(String message) {
        Alert alert =
                new Alert(
                        Alert.AlertType.CONFIRMATION,
                        Lang.t(message),
                        ButtonType.YES,
                        ButtonType.NO);
        dress(alert);
        alert.setHeaderText(Lang.t("Xác nhận thao tác"));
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
                                    boolean isNumber = v instanceof Number;
                                    if (!isNumber
                                            && (s.startsWith("=")
                                            || s.startsWith("+")
                                            || s.startsWith("-")
                                            || s.startsWith("@"))) {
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
        StringBuilder text = new StringBuilder(Lang.t(title) + "\nNOVA Retail Store\n\n");
        for (var entry : header.entrySet()) {
            String key = entry.getKey();
            if (entry.getValue() != null && !key.endsWith("_id") && !key.endsWith("_by")) {
                text.append(columnName(key))
                        .append(": ")
                        .append(display(key, entry.getValue()))
                        .append('\n');
            }
        }
        text.append(Lang.t("\nCHI TIẾT\n"));
        for (var row : rows) {
            text.append(row.getOrDefault("name", ""));
            for (String[] part :
                    new String[][] {
                        {" | SL ", "quantity"},
                        {" | Đơn giá ", "unit_price"},
                        {" | Giảm ", "discount_amount"},
                        {" | Thành tiền ", "net_amount"},
                        {" | Hoàn tiền ", "refund_amount"}
                    }) {
                if (row.get(part[1]) != null) {
                    text.append(Lang.t(part[0])).append(display(part[1], row.get(part[1])));
                }
            }
            text.append('\n');
        }
        String[] lines = text.toString().split("\n");
        int perPage = Math.max(10, (int) (height / 22) - 7);
        boolean ok = true;
        for (int offset = 0; offset < lines.length; offset += perPage) {
            VBox paper = new VBox(5);
            paper.setPadding(new Insets(12));
            paper.setPrefWidth(width);
            if (offset == 0) {
                paper.getChildren().add(Logo.full(130));
            }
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
