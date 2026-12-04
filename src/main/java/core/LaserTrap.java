package core;

import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.entity.component.Component;
import javafx.scene.shape.Rectangle;

import static com.almasb.fxgl.dsl.FXGL.*;

/** Blinks every 1.5s. Stepping on it while bright sets off the alarm: every guard chases. */
public class LaserTrap extends Component {
    private final Rectangle view;
    private double time, cooldown;

    LaserTrap(Rectangle view) {
        this.view = view;
    }

    @Override
    public void onUpdate(double tpf) {

        if (getb("finished")) return;

        time += tpf;
        cooldown -= tpf;
        boolean on = time % 3 >= 1.5;
        view.setOpacity(on ? 1 : 0.2);

        Entity player = getGameWorld().getEntitiesByType(Kind.PLAYER).get(0);
        if (on && cooldown <= 0 && entity.isColliding(player)) {
            getGameWorld().getEntitiesByType(Kind.GUARD)
                    .forEach(g -> g.getComponent(GuardBrain.class).alarm(player.getCenter()));
            
            Alarm.trigger();
            getNotificationService().pushNotification("ALARM!");
            cooldown = 3;
        }
    }
}