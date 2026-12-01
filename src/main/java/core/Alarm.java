package core;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import static com.almasb.fxgl.dsl.FXGL.addUINode;
import static com.almasb.fxgl.dsl.FXGL.getAppHeight;
import static com.almasb.fxgl.dsl.FXGL.getAppWidth;
import static com.almasb.fxgl.dsl.FXGL.play;
import static com.almasb.fxgl.dsl.FXGL.removeUINode;
import static com.almasb.fxgl.dsl.FXGL.runOnce;

/** Room-wide alarm. While it is on, every GuardBrain chases the player from any distance. */
final class Alarm {
    static final double DURATION = 7;

    private static boolean on;

    private Alarm() { }

    static boolean isOn() {
        return on;
    }

    static void trigger() {
        if (on) {
            return;
        }
        on = true;
        play("alarm.wav");   // put a ~7s clip at assets/sounds/alarm.wav

        Rectangle tint = new Rectangle(getAppWidth(), getAppHeight(), Color.RED);
        tint.setMouseTransparent(true);
        FadeTransition pulse = new FadeTransition(Duration.seconds(0.4), tint);
        pulse.setFromValue(0.10);
        pulse.setToValue(0.30);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.play();
        addUINode(tint);

        runOnce(() -> {
            on = false;
            pulse.stop();
            removeUINode(tint);
        }, Duration.seconds(DURATION));
    }
}