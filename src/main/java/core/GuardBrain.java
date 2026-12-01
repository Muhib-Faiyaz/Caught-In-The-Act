package core;

import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.entity.component.Component;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Shape;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import static com.almasb.fxgl.dsl.FXGL.getGameWorld;

public class GuardBrain extends Component {
    private static final double BEAM_RANGE = 240;
    private static final double HALF_ANGLE = Math.toRadians(24);
    private static final double CORNER_OFFSET = 0.00001;
    private static final int BEAM_STEPS = 32;

    private static final double PATROL_SPEED = 95;
    private static final double CHASE_SPEED = 280;
    private static final double FALLBACK_LEG = 96;
    private static final double PATROL_STALL_TIME = 0.3;

    // CHANGE 1: Limit how far and how long the guard can chase.
    private static final double MAX_CHASE_DISTANCE = 600;
    private static final double MAX_CHASE_TIME = 4.0;

    private static final Point2D RIGHT = new Point2D(1, 0);
    private static final Point2D LEFT = new Point2D(-1, 0);
    private static final Point2D DOWN = new Point2D(0, 1);
    private static final Point2D UP = new Point2D(0, -1);

    // CHANGE 2: The guard finishes returning before it can start a new chase.
    private enum State { PATROL, CHASE, RETURN }

    private final Entity target;
    private final WallMovement movement;
    private final PatrolRoutes.Route tiledRoute;
    private final int worldWidth;
    private final int worldHeight;
    private final Polygon light = new Polygon();
    private final Polygon sensor = new Polygon();

    private List<Rectangle2D> walls;
    private List<Rectangle2D> movementWalls;
    private List<Point2D> patrolPoints;
    private double halfWidth;
    private double halfHeight;
    private int waypoint;
    private int patrolDirection = 1;
    private double facing;
    private double stalledFor;

    // CHANGE 2: Save the chase positions so the guard can retrace them.
    private State state = State.PATROL;
    private final ArrayDeque<Point2D> returnTrail = new ArrayDeque<>();
    private Point2D lastSeen;
    private double chaseTime;
    private double chaseDistance;
    private boolean wasInBeam;

    private Point2D previousPlayer;
    private Point2D lastBeamOrigin;
    private double lastBeamFacing;

    GuardBrain(Entity target, WallMovement movement, PatrolRoutes.Route route,
               int worldWidth, int worldHeight) {
        this.target = target;
        this.movement = movement;
        this.tiledRoute = route;
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
    }

    @Override
    public void onAdded() {
        walls = getGameWorld().getEntitiesByType(Kind.WALL).stream()
                .map(wall -> new Rectangle2D(
                        wall.getX(), wall.getY(),
                        wall.getInt("width"), wall.getInt("height")))
                .toList();

        halfWidth = entity.getInt("width") / 2.0;
        halfHeight = entity.getInt("height") / 2.0;

        // Account for the guard's body when choosing a fallback patrol.
        double padX = halfWidth - 0.01;
        double padY = halfHeight - 0.01;
        movementWalls = walls.stream()
                .map(wall -> new Rectangle2D(
                        wall.getMinX() - padX, wall.getMinY() - padY,
                        wall.getWidth() + 2 * padX, wall.getHeight() + 2 * padY))
                .toList();

        light.setFill(Color.rgb(255, 30, 40, 0.30));
        light.setMouseTransparent(true);
        light.setViewOrder(1);
        sensor.setFill(Color.RED);
        entity.getViewComponent().addChild(light);

        patrolPoints = tiledRoute.points();
        Point2D origin = entity.getCenter();

        if (patrolPoints.size() < 2) {
            startFallbackPatrol();
        } else if (origin.distance(patrolPoints.getFirst()) < 0.01) {
            waypoint = 1;
        }

        face(origin, patrolPoints.get(waypoint));
        updateBeam();
    }

    @Override
    public void onRemoved() {
        entity.getViewComponent().removeChild(light);
    }

    @Override
    public void onUpdate(double tpf) {
        double dt = Math.min(tpf, 0.05);
        if (dt <= 0) {
            return;
        }

        Point2D player = target.getCenter();
        updateBeam();
        boolean inBeam = crossedBeam(player);
        previousPlayer = player;

        // CHANGE 3: Start a chase only on a new beam crossing while patrolling.
        if (state == State.PATROL && inBeam && !wasInBeam) {
            state = State.CHASE;
            chaseTime = 0;
            chaseDistance = 0;
        }
        wasInBeam = inBeam;

        switch (state) {
            case PATROL -> patrol(dt);
            case CHASE -> {
                if (inBeam) {
                    lastSeen = player;
                }
                chase(dt);
            }
            case RETURN -> returnToPatrol();
        }

        updateBeam();
    }

    private void chase(double dt) {
        // CHANGE 4: Limit each step to the remaining chase distance.
        double step = Math.min(CHASE_SPEED * dt, MAX_CHASE_DISTANCE - chaseDistance);
        Point2D before = new Point2D(entity.getX(), entity.getY());

        moveToward(lastSeen, step);

        double moved = before.distance(entity.getX(), entity.getY());
        chaseTime += dt;
        chaseDistance += moved;

        if (moved > 0) {
            returnTrail.push(before);
        }

        if (moved < 0.001
                || chaseDistance >= MAX_CHASE_DISTANCE - 0.001
                || chaseTime >= MAX_CHASE_TIME
                || entity.getCenter().distance(lastSeen) <= 1) {
            state = State.RETURN;
        }
    }

    private void returnToPatrol() {
        // CHANGE 5: Go back through the same positions, then resume the old waypoint.
        if (!returnTrail.isEmpty()) {
            Point2D current = new Point2D(entity.getX(), entity.getY());
            Point2D previous = returnTrail.pop();

            face(current, previous);
            entity.setPosition(previous.getX(), previous.getY());
        }

        if (returnTrail.isEmpty()) {
            state = State.PATROL;
        }
    }

    private void patrol(double dt) {
        Point2D before = entity.getCenter();
        Point2D destination = patrolPoints.get(waypoint);
        moveToward(destination, PATROL_SPEED * dt);
        Point2D after = entity.getCenter();

        if (after.distance(destination) <= 0.01) {
            stalledFor = 0;
            if (patrolPoints.size() > 1) {
                if (waypoint == 0) {
                    patrolDirection = 1;
                } else if (waypoint == patrolPoints.size() - 1) {
                    patrolDirection = -1;
                }

                waypoint += patrolDirection;
                face(after, patrolPoints.get(waypoint));
            }
        } else if (after.distance(destination) >= before.distance(destination) - 0.001) {
            stalledFor += dt;
            if (stalledFor >= PATROL_STALL_TIME) {
                startFallbackPatrol();
                face(after, patrolPoints.get(waypoint));
            }
        } else {
            stalledFor = 0;
        }
    }

    private void startFallbackPatrol() {
        Point2D origin = entity.getCenter();
        double left = availableTravel(origin, LEFT, origin.getX() - halfWidth);
        double right = availableTravel(origin, RIGHT, worldWidth - halfWidth - origin.getX());
        double up = availableTravel(origin, UP, origin.getY() - halfHeight);
        double down = availableTravel(origin, DOWN, worldHeight - halfHeight - origin.getY());

        Point2D first;
        Point2D second;
        if (left + right >= up + down) {
            first = origin.add(right, 0);
            second = origin.subtract(left, 0);
        } else {
            first = origin.add(0, down);
            second = origin.subtract(0, up);
        }

        patrolPoints = first.distance(second) <= 0.01
                ? List.of(origin) : List.of(first, second);
        waypoint = patrolPoints.size() == 2 && origin.distance(first) <= 0.01 ? 1 : 0;
        patrolDirection = 1;
        stalledFor = 0;
    }

    private double availableTravel(Point2D origin, Point2D direction, double roomEdge) {
        double distance = Math.min(FALLBACK_LEG, roomEdge);
        for (Rectangle2D wall : movementWalls) {
            distance = Math.min(distance, hitDistance(origin, direction, wall));
        }
        return Math.max(0, distance - 0.25);
    }

    private void moveToward(Point2D destination, double maxStep) {
        Point2D origin = entity.getCenter();
        Point2D delta = destination.subtract(origin);
        double distance = delta.magnitude();

        if (distance > 0.001) {
            face(origin, destination);
            Point2D step = delta.multiply(Math.min(maxStep, distance) / distance);
            movement.move(entity, step.getX(), step.getY());
        }
    }

    private void face(Point2D from, Point2D to) {
        Point2D delta = to.subtract(from);
        if (delta.magnitude() > 0.001) {
            facing = Math.atan2(delta.getY(), delta.getX());
        }
    }

    private boolean crossedBeam(Point2D player) {
        Polygon area = tiledRoute.detectThroughWalls() ? sensor : light;
        Point2D local = player.subtract(entity.getX(), entity.getY());

        if (area.contains(local)) {
            return true;
        }
        if (previousPlayer == null || previousPlayer.equals(player)) {
            return false;
        }

        // Check the path between frames in case the player crosses in one update.
        Point2D previous = previousPlayer.subtract(entity.getX(), entity.getY());
        Line crossing = new Line(previous.getX(), previous.getY(), local.getX(), local.getY());
        crossing.setStroke(Color.BLACK);
        crossing.setStrokeWidth(0.01);
        return !Shape.intersect(area, crossing).getBoundsInLocal().isEmpty();
    }

    private void updateBeam() {
        Point2D origin = entity.getCenter();
        if (origin.equals(lastBeamOrigin) && facing == lastBeamFacing) {
            return;
        }

        lastBeamOrigin = origin;
        lastBeamFacing = facing;

        Point2D localOrigin = origin.subtract(entity.getX(), entity.getY());
        List<Double> angles = new ArrayList<>();

        for (int i = 0; i <= BEAM_STEPS; i++) {
            angles.add(-HALF_ANGLE + 2 * HALF_ANGLE * i / BEAM_STEPS);
        }

        List<Rectangle2D> nearbyWalls = walls.stream()
                .filter(wall -> wall.getMinX() <= origin.getX() + BEAM_RANGE
                        && wall.getMaxX() >= origin.getX() - BEAM_RANGE
                        && wall.getMinY() <= origin.getY() + BEAM_RANGE
                        && wall.getMaxY() >= origin.getY() - BEAM_RANGE)
                .toList();

        // Cast extra rays at wall corners so side walls cast shadows.
        for (Rectangle2D wall : nearbyWalls) {
            addCornerAngles(angles, origin, wall.getMinX(), wall.getMinY());
            addCornerAngles(angles, origin, wall.getMinX(), wall.getMaxY());
            addCornerAngles(angles, origin, wall.getMaxX(), wall.getMinY());
            addCornerAngles(angles, origin, wall.getMaxX(), wall.getMaxY());
        }

        angles.sort(Double::compareTo);

        List<Double> visible = new ArrayList<>();
        List<Double> full = new ArrayList<>();
        addPoint(visible, localOrigin);
        addPoint(full, localOrigin);

        for (double offset : angles) {
            double angle = facing + offset;
            Point2D ray = new Point2D(Math.cos(angle), Math.sin(angle));
            double distance = BEAM_RANGE;

            for (Rectangle2D wall : nearbyWalls) {
                distance = Math.min(distance, hitDistance(origin, ray, wall));
            }

            addPoint(visible, localOrigin.add(ray.multiply(distance)));
            if (tiledRoute.detectThroughWalls()) {
                addPoint(full, localOrigin.add(ray.multiply(BEAM_RANGE)));
            }
        }

        light.getPoints().setAll(visible);
        if (tiledRoute.detectThroughWalls()) {
            sensor.getPoints().setAll(full);
        }
    }

    private void addCornerAngles(List<Double> angles, Point2D origin, double x, double y) {
        double angle = Math.atan2(y - origin.getY(), x - origin.getX()) - facing;
        double offset = Math.atan2(Math.sin(angle), Math.cos(angle));

        if (Math.abs(offset) <= HALF_ANGLE) {
            angles.add(Math.max(-HALF_ANGLE, offset - CORNER_OFFSET));
            angles.add(offset);
            angles.add(Math.min(HALF_ANGLE, offset + CORNER_OFFSET));
        }
    }

    private static void addPoint(List<Double> points, Point2D point) {
        points.add(point.getX());
        points.add(point.getY());
    }

    private static double hitDistance(Point2D origin, Point2D ray, Rectangle2D wall) {
        double near = 0;
        double far = Double.POSITIVE_INFINITY;

        if (Math.abs(ray.getX()) < 1e-12) {
            if (origin.getX() < wall.getMinX() || origin.getX() > wall.getMaxX()) {
                return Double.POSITIVE_INFINITY;
            }
        } else {
            double a = (wall.getMinX() - origin.getX()) / ray.getX();
            double b = (wall.getMaxX() - origin.getX()) / ray.getX();
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
        }

        if (Math.abs(ray.getY()) < 1e-12) {
            if (origin.getY() < wall.getMinY() || origin.getY() > wall.getMaxY()) {
                return Double.POSITIVE_INFINITY;
            }
        } else {
            double a = (wall.getMinY() - origin.getY()) / ray.getY();
            double b = (wall.getMaxY() - origin.getY()) / ray.getY();
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
        }

        return near <= far ? near : Double.POSITIVE_INFINITY;
    }
}