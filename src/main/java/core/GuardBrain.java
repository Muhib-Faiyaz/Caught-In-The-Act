package core;

import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.entity.component.Component;
import javafx.geometry.Point2D;

public class GuardBrain extends Component {

    WallMovement wallMovement;

    private enum State { IDLE, CHASE }
    private State state = State.IDLE;
    private final Entity target;

    public GuardBrain(Entity target, WallMovement wallMovement) {
         
        this.target = target;
        this.wallMovement=wallMovement;
        
        }

    @Override
    public void onUpdate(double tpf) {
        Point2D delta = target.getCenter().subtract(entity.getCenter());
        double distance = delta.magnitude();

        if (state == State.IDLE && distance < 180) state = State.CHASE;
        if (state == State.CHASE && distance > 230) state = State.IDLE;

        if (state == State.CHASE && distance > 1) {
            double step = Math.min(distance, 90 * Math.min(tpf, 0.05));
            Point2D movement = delta.normalize().multiply(step);

            wallMovement.move( entity, movement.getX(), movement.getY());
        }
    }
}