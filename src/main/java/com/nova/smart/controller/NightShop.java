package com.nova.smart.controller;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.RotateTransition;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Login artwork: a small shop with its lights on under a bright nova star. */
public final class NightShop extends Pane {
    private static final Color AMBER = Color.web("#ffb82e");
    private static final double SHOP_WIDTH = 460;
    private static final double SHOP_HEIGHT = 250;

    private final List<Circle> stars = new ArrayList<>();
    private final List<double[]> places = new ArrayList<>();
    private final Rectangle clip = new Rectangle();
    private final Ellipse hill = new Ellipse();
    private final Group nova = new Group();
    private final Group shop = shop();

    public NightShop() {
        getStyleClass().add("night-shop");
        setMinSize(0, 0);
        setClip(clip);
        List<Animation> loops = new ArrayList<>();
        Random random = new Random(7);
        for (int i = 0; i < 90; i++) {
            Circle star = new Circle(.7 + random.nextDouble() * 1.4, Color.web("#dbe9ff"));
            star.setOpacity(.25 + random.nextDouble() * .6);
            places.add(new double[] {random.nextDouble(), Math.pow(random.nextDouble(), 1.3) * .74});
            stars.add(star);
            if (i % 4 == 0) {
                loops.add(pulse(star, .15, 1 + random.nextDouble() * 1.8));
            }
        }
        getChildren().addAll(stars);

        Circle glow = new Circle(150);
        glow.setFill(
                new RadialGradient(
                        0, 0, .5, .5, .5, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#ffd98a", .55)),
                        new Stop(.35, Color.web("#ffb82e", .16)),
                        new Stop(1, Color.TRANSPARENT)));
        SVGPath star = centered(150, AMBER);
        SVGPath rays = centered(98, Color.web("#fff4d6"));
        rays.setRotate(45);
        nova.getChildren().addAll(glow, rays, star);
        loops.add(pulse(glow, .55, 2.6));
        RotateTransition turn = new RotateTransition(Duration.seconds(40), rays);
        turn.setByAngle(360);
        turn.setInterpolator(Interpolator.LINEAR);
        turn.setCycleCount(Animation.INDEFINITE);
        loops.add(turn);

        hill.setFill(Color.web("#061a35"));
        getChildren().addAll(nova, hill, shop);
        Motion.loop(this, loops);
        if (Motion.enabled()) {
            burst();
        }
    }

    /** The star flares up once when the login screen opens. */
    private void burst() {
        nova.setScaleX(0);
        nova.setScaleY(0);
        Timeline open =
                new Timeline(
                        new KeyFrame(
                                Duration.millis(620),
                                new KeyValue(nova.scaleXProperty(), 1.18, Interpolator.EASE_OUT),
                                new KeyValue(nova.scaleYProperty(), 1.18, Interpolator.EASE_OUT)),
                        new KeyFrame(
                                Duration.millis(900),
                                new KeyValue(nova.scaleXProperty(), 1, Interpolator.EASE_BOTH),
                                new KeyValue(nova.scaleYProperty(), 1, Interpolator.EASE_BOTH)));
        open.setDelay(Duration.millis(180));
        open.play();
    }

    private static Timeline pulse(Node node, double low, double seconds) {
        Timeline pulse =
                new Timeline(
                        new KeyFrame(
                                Duration.seconds(seconds),
                                new KeyValue(node.opacityProperty(), low, Interpolator.EASE_BOTH)));
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        return pulse;
    }

    private static SVGPath centered(double size, Color color) {
        SVGPath star = Icons.star(size);
        star.setFill(color);
        star.setLayoutX(-12);
        star.setLayoutY(-12);
        return star;
    }

    private static Group shop() {
        Group shop = new Group();
        Color wall = Color.web("#12386b");
        Color light = Color.web("#ffd27a");
        Rectangle step = box(0, 248, SHOP_WIDTH, 10, Color.web("#2b4166"));
        Rectangle roof = box(18, 0, SHOP_WIDTH - 36, 62, Color.WHITE);
        roof.setArcWidth(16);
        roof.setArcHeight(16);
        String font =
                "-fx-font-family: 'Be Vietnam Pro'; -fx-font-weight: bold; -fx-font-size: 25px;";
        Text nova = new Text("NOVA ");
        nova.setStyle(font);
        nova.setFill(Color.web("#0d2846"));
        Text smart = new Text("Smart");
        smart.setStyle(font);
        smart.setFill(Color.web("#0164c9"));
        HBox sign = new HBox(10, Logo.mark(36), new HBox(nova, smart));
        sign.setAlignment(Pos.CENTER);
        sign.setPrefWidth(SHOP_WIDTH);
        sign.setLayoutY(9);
        shop.getChildren().addAll(step, box(28, 50, SHOP_WIDTH - 56, 200, wall), roof, sign);

        LinearGradient glow =
                new LinearGradient(
                        0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#ffe9bd")),
                        new Stop(1, light));
        for (double x : new double[] {48, 298}) {
            Rectangle window = box(x, 118, 114, 94, null);
            window.setFill(glow);
            window.setArcWidth(8);
            window.setArcHeight(8);
            shop.getChildren().add(window);
            Color[] goods = {
                Color.web("#1f6fe0"), Color.web("#e2574c"), Color.web("#2f9e6e"), Color.web("#f08a24")
            };
            for (int shelf = 0; shelf < 2; shelf++) {
                double bottom = 158 + shelf * 42;
                for (int i = 0; i < 6; i++) {
                    double height = 14 + (i * 7 + shelf * 5) % 13;
                    Rectangle item =
                            box(x + 9 + i * 16.5, bottom - height, 11.5, height, goods[(i + shelf) % 4]);
                    item.setArcWidth(4);
                    item.setArcHeight(4);
                    shop.getChildren().add(item);
                }
                shop.getChildren().add(box(x + 5, bottom, 104, 3, Color.web("#8a5a1a")));
            }
        }
        Rectangle door = box(188, 122, 84, 128, null);
        door.setFill(glow);
        Line split = new Line(230, 122, 230, 250);
        split.setStroke(wall);
        split.setStrokeWidth(3);
        shop.getChildren()
                .addAll(
                        door,
                        split,
                        box(221, 182, 4, 22, wall),
                        box(235, 182, 4, 22, wall));

        double stripe = (SHOP_WIDTH - 20) / 11;
        for (int i = 0; i < 11; i++) {
            Color color = i % 2 == 0 ? Color.web("#2f83f2") : Color.WHITE;
            double x = 10 + i * stripe;
            Arc edge = new Arc(x + stripe / 2, 96, stripe / 2, 13, 180, 180);
            edge.setType(ArcType.CHORD);
            edge.setFill(color);
            shop.getChildren().addAll(box(x, 62, stripe + .5, 35, color), edge);
        }
        return shop;
    }

    private static Rectangle box(double x, double y, double width, double height, Color color) {
        Rectangle box = new Rectangle(x, y, width, height);
        box.setFill(color);
        return box;
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        double height = getHeight();
        clip.setWidth(width);
        clip.setHeight(height);
        for (int i = 0; i < stars.size(); i++) {
            stars.get(i).setCenterX(places.get(i)[0] * width);
            stars.get(i).setCenterY(places.get(i)[1] * height);
        }
        nova.setLayoutX(width * .74);
        nova.setLayoutY(height * .3);
        hill.setCenterX(width / 2);
        hill.setCenterY(height + 120);
        hill.setRadiusX(width * .85);
        hill.setRadiusY(210);
        shop.setLayoutX((width - SHOP_WIDTH) / 2);
        shop.setLayoutY(height - 72 - SHOP_HEIGHT);
    }
}
