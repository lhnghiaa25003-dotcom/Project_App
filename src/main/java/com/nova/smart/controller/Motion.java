package com.nova.smart.controller;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Node;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

import java.util.List;
import java.util.function.DoubleFunction;

/** Short UI animations. Run with -Dnova.reduceMotion=true to turn all of them off. */
public final class Motion {
    private static final Interpolator OUT = Interpolator.SPLINE(.2, .8, .25, 1);

    private Motion() {}

    public static boolean enabled() {
        return !Boolean.getBoolean("nova.reduceMotion");
    }

    /** Fades a new page in while it rises a few pixels. */
    public static void enter(Node node, double delay) {
        if (!enabled()) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateY(16);
        Timeline motion =
                new Timeline(
                        new KeyFrame(
                                Duration.millis(260),
                                new KeyValue(node.opacityProperty(), 1, OUT),
                                new KeyValue(node.translateYProperty(), 0, OUT)));
        motion.setDelay(Duration.millis(delay));
        motion.play();
    }

    /** Buttons and tiles shrink slightly while pressed. */
    public static void press(ButtonBase button) {
        if (!enabled()) {
            return;
        }
        button.armedProperty()
                .addListener((o, before, armed) -> scale(button, armed ? .96 : 1, 110));
    }

    /** Raises a clickable tile while the pointer is over it. */
    public static void lift(Node node) {
        if (!enabled()) {
            return;
        }
        node.hoverProperty()
                .addListener(
                        (o, before, hover) ->
                                play(180, new KeyValue(node.translateYProperty(), hover ? -5 : 0, OUT)));
    }

    /** Runs a number from one value to another inside a label. */
    public static void count(Label label, double from, double to, DoubleFunction<String> format) {
        label.setText(format.apply(to));
        if (!enabled() || from == to) {
            return;
        }
        DoubleProperty value = new SimpleDoubleProperty(from);
        value.addListener((o, before, now) -> label.setText(format.apply(now.doubleValue())));
        Timeline motion = play(600, new KeyValue(value, to, OUT));
        motion.setOnFinished(e -> label.setText(format.apply(to)));
    }

    /** Slides the marker in the sidebar to the chosen item. */
    public static void slide(Node marker, double y) {
        if (enabled()) {
            play(240, new KeyValue(marker.layoutYProperty(), y, OUT));
        } else {
            marker.setLayoutY(y);
        }
    }

    /** Moves a node sideways, then runs the action. */
    static void shift(Node node, double x, Runnable after) {
        if (enabled()) {
            play(170, new KeyValue(node.translateXProperty(), x, OUT))
                    .setOnFinished(e -> after.run());
        } else {
            node.setTranslateX(x);
            after.run();
        }
    }

    public static void shake(Node node) {
        if (!enabled()) {
            return;
        }
        Timeline motion = new Timeline();
        double[] offsets = {-9, 8, -6, 4, 0};
        for (int i = 0; i < offsets.length; i++) {
            motion.getKeyFrames()
                    .add(
                            new KeyFrame(
                                    Duration.millis(60 * (i + 1)),
                                    new KeyValue(node.translateXProperty(), offsets[i])));
        }
        motion.play();
    }

    /** Bars grow from the axis; a line chart is revealed from left to right. */
    public static void drawChart(XYChart<String, Number> chart, boolean line) {
        if (!enabled()) {
            return;
        }
        if (line) {
            Node plot = chart.lookup(".plot-content");
            if (plot != null) {
                Rectangle clip = new Rectangle(0, -20, 0, 4000);
                plot.setClip(clip);
                Timeline motion = play(800, new KeyValue(clip.widthProperty(), 4000, Interpolator.EASE_IN));
                motion.setOnFinished(e -> plot.setClip(null));
            }
            return;
        }
        for (var series : chart.getData()) {
            int index = 0;
            for (var data : series.getData()) {
                Node bar = data.getNode();
                if (bar == null) {
                    continue;
                }
                Scale scale = new Scale(1, 0);
                bar.layoutBoundsProperty()
                        .addListener((o, before, now) -> scale.setPivotY(now.getMaxY()));
                scale.setPivotY(bar.getLayoutBounds().getMaxY());
                bar.getTransforms().add(scale);
                Timeline motion =
                        new Timeline(
                                new KeyFrame(
                                        Duration.millis(520),
                                        new KeyValue(scale.yProperty(), 1, OUT)));
                motion.setDelay(Duration.millis(60 * Math.min(index++, 10)));
                motion.play();
            }
        }
    }

    /** Endless animations stop once their screen is removed. */
    static void loop(Node owner, List<? extends Animation> animations) {
        if (!enabled()) {
            return;
        }
        owner.sceneProperty()
                .addListener(
                        (o, before, scene) ->
                                animations.forEach(
                                        scene == null ? Animation::stop : Animation::play));
    }

    static void scale(Node node, double size, double millis) {
        play(
                millis,
                new KeyValue(node.scaleXProperty(), size, OUT),
                new KeyValue(node.scaleYProperty(), size, OUT));
    }

    private static Timeline play(double millis, KeyValue... values) {
        Timeline motion = new Timeline(new KeyFrame(Duration.millis(millis), values));
        motion.play();
        return motion;
    }
}
