package com.nova.smart.controller;

import com.nova.smart.util.ChartLabels;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Biểu đồ của các báo cáo, vẽ theo mẫu trong Form 5: cột xanh dương và xanh lá, có ghi giá trị. */
final class ReportCharts {
    private static final int MAX_VALUE_LABELS = 14;
    private static final int MAX_LINES = 8;
    private static final double LINE_POINT_WIDTH = 90;
    private static final double BAR_WIDTH = 64;
    private static final double CATEGORY_WIDTH = 150;

    private ReportCharts() {}

    /** Đường giá theo thời điểm. */
    static XYChart<String, Number> line(
            Map<String, BigDecimal> values, Function<BigDecimal, String> format) {
        LineChart<String, Number> chart =
                new LineChart<>(new CategoryAxis(), axis(List.of(values), false));
        prepare(chart);
        chart.getData().add(series("", values));
        showValues(chart, format);
        return chart;
    }

    static boolean hidesLines(Map<String, ?> lines) {
        return lines.size() > MAX_LINES;
    }

    /** Mỗi sản phẩm một đường giá, các thời điểm xếp theo thứ tự thời gian trên cùng một trục. */
    static XYChart<String, Number> lines(
            Map<String, Map<String, BigDecimal>> lines,
            Function<String, String> momentName,
            Function<BigDecimal, String> format) {
        List<Map.Entry<String, Map<String, BigDecimal>>> shown =
                lines.entrySet().stream()
                        .sorted(Comparator.comparingInt(line -> -line.getValue().size()))
                        .limit(MAX_LINES)
                        .toList();
        List<String> moments =
                shown.stream()
                        .flatMap(line -> line.getValue().keySet().stream())
                        .distinct()
                        .sorted(Comparator.comparing(LocalDateTime::parse))
                        .toList();
        List<String> names = ChartLabels.unique(moments.stream().map(momentName).toList());
        CategoryAxis axis = new CategoryAxis(FXCollections.observableArrayList(names));
        LineChart<String, Number> chart =
                new LineChart<>(axis, axis(shown.stream().map(Map.Entry::getValue).toList(), false));
        prepare(chart);
        chart.setLegendVisible(true);
        for (var line : shown) {
            Map<String, BigDecimal> points = new LinkedHashMap<>();
            line.getValue().forEach((at, price) -> points.put(names.get(moments.indexOf(at)), price));
            chart.getData().add(series(line.getKey(), points));
        }
        chart.setMinWidth(LINE_POINT_WIDTH * names.size());
        showValues(chart, format);
        return chart;
    }

    /** Mỗi nhãn một cột; cột có nhãn bắt đầu bằng expiredLabel dùng màu nâu. */
    static XYChart<String, Number> bars(
            Map<String, BigDecimal> values, String expiredLabel, Function<BigDecimal, String> format) {
        BarChart<String, Number> chart =
                new BarChart<>(new CategoryAxis(), axis(List.of(values), true));
        prepare(chart);
        chart.getData().add(series("", values));
        int position = 0;
        for (var point : chart.getData().getFirst().getData()) {
            boolean isExpired = expiredLabel != null && point.getXValue().startsWith(expiredLabel);
            if (isExpired) {
                point.getNode().getStyleClass().add("bar-brown");
            } else if (position % 2 == 1) {
                point.getNode().getStyleClass().add("bar-green");
            }
            position++;
        }
        fitBars(chart, values.size());
        showValues(chart, format);
        return chart;
    }

    /** Hai cột cạnh nhau cho mỗi nhãn, có chú thích. */
    static XYChart<String, Number> pairs(
            String firstName,
            Map<String, BigDecimal> first,
            String secondName,
            Map<String, BigDecimal> second,
            Function<BigDecimal, String> format) {
        BarChart<String, Number> chart =
                new BarChart<>(new CategoryAxis(), axis(List.of(first, second), true));
        prepare(chart);
        chart.setLegendVisible(true);
        chart.setBarGap(6);
        chart.getData().add(series(firstName, first));
        chart.getData().add(series(secondName, second));
        fitBars(chart, first.size() * 2);
        showValues(chart, format);
        return chart;
    }

    private static void prepare(XYChart<String, Number> chart) {
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setMinHeight(150);
        chart.setPrefHeight(270);
    }

    private static XYChart.Series<String, Number> series(
            String name, Map<String, BigDecimal> values) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(name);
        values.forEach((label, value) -> series.getData().add(new XYChart.Data<>(label, value)));
        return series;
    }

    /** Trục chừa chỗ phía trên để số ghi trên cột không bị cắt. */
    private static NumberAxis axis(List<Map<String, BigDecimal>> groups, boolean fromZero) {
        double lowest = fromZero ? 0 : Double.MAX_VALUE;
        double highest = fromZero ? 0 : -Double.MAX_VALUE;
        for (var group : groups) {
            for (BigDecimal value : group.values()) {
                lowest = Math.min(lowest, value.doubleValue());
                highest = Math.max(highest, value.doubleValue());
            }
        }
        if (lowest > highest || (lowest == 0 && highest == 0)) {
            return new NumberAxis(0, 5, 1);
        }
        double range = highest == lowest ? Math.abs(highest) : highest - lowest;
        double step = niceStep(range / 4);
        double bottom = fromZero && lowest == 0 ? 0 : Math.floor(lowest / step - .3) * step;
        double top = Math.ceil(highest / step + .3) * step;
        return new NumberAxis(!fromZero ? Math.max(0, bottom) : bottom, top, step);
    }

    private static double niceStep(double rough) {
        double power = Math.pow(10, Math.floor(Math.log10(rough)));
        for (double factor : new double[] {1, 2, 5}) {
            if (rough <= factor * power) {
                return factor * power;
            }
        }
        return 10 * power;
    }

    /** Ít cột thì chừa khoảng trống thay vì kéo một cột rộng hết khung. */
    private static void fitBars(BarChart<String, Number> chart, int bars) {
        int categories = Math.max(1, chart.getData().getFirst().getData().size());
        double groupWidth = BAR_WIDTH * Math.max(1, bars) / categories;
        chart.setMinWidth(CATEGORY_WIDTH * categories);
        chart.getXAxis()
                .widthProperty()
                .addListener(
                        (source, before, width) ->
                                chart.setCategoryGap(
                                        Math.max(12, width.doubleValue() / categories - groupWidth)));
    }

    /** Nhiều cột thì cuộn ngang, nhờ vậy nhãn dưới trục không phải xoay dọc và che mất cột. */
    static ScrollPane scrollable(XYChart<String, Number> chart) {
        ScrollPane scroll = new ScrollPane(chart);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(165);
        scroll.setPrefHeight(290);
        scroll.getStyleClass().add("chart-scroll");
        return scroll;
    }

    private static void showValues(
            XYChart<String, Number> chart, Function<BigDecimal, String> format) {
        ((NumberAxis) chart.getYAxis())
                .setTickLabelFormatter(
                        new StringConverter<>() {
                            @Override
                            public String toString(Number value) {
                                return format.apply(BigDecimal.valueOf(value.doubleValue()));
                            }

                            @Override
                            public Number fromString(String text) {
                                return new BigDecimal(text);
                            }
                        });
        if (chart instanceof LineChart && chart.getData().size() > 1) {
            // Nhiều đường thì chữ đè lên nhau, nên giá hiện khi rê chuột vào từng điểm.
            for (var series : chart.getData()) {
                for (var point : series.getData()) {
                    BigDecimal price = new BigDecimal(point.getYValue().toString());
                    Tooltip.install(
                            point.getNode(),
                            new Tooltip(
                                    series.getName()
                                            + "\n"
                                            + point.getXValue().replace("\n", " ")
                                            + ": "
                                            + format.apply(price)));
                }
            }
            return;
        }
        int points = chart.getData().stream().mapToInt(series -> series.getData().size()).sum();
        if (points > MAX_VALUE_LABELS) {
            return;
        }
        for (var series : chart.getData()) {
            for (var point : series.getData()) {
                Node node = point.getNode();
                if (node instanceof StackPane bar) {
                    BigDecimal amount = new BigDecimal(point.getYValue().toString());
                    Label value = new Label(format.apply(amount));
                    value.getStyleClass().add("chart-value");
                    value.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
                    value.setTranslateY(-22);
                    value.translateXProperty().bind(value.widthProperty().divide(-2));
                    // Khung kích thước 0 để chữ không làm giãn cột hoặc chấm trên đường giá.
                    Pane anchor = new Pane(value);
                    anchor.setMinSize(0, 0);
                    anchor.setPrefSize(0, 0);
                    anchor.setMaxSize(0, 0);
                    StackPane.setAlignment(anchor, Pos.TOP_CENTER);
                    bar.getChildren().add(anchor);
                }
            }
        }
    }
}
