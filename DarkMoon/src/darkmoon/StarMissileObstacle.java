// ============================================================================
//  StarMissileObstacle.java  -  Homing Star, Comet, Starfall stars
// ============================================================================
//  A star that flies on its own path instead of just scrolling left:
//    HOMING   usually falls in from the sky (sometimes from the right). For
//             2 seconds after it enters the screen it steers toward you,
//             then flies straight and leaves. Leaves a trail so you can tell.
//    COMET    shoots in fast from the right in a straight line, with a long
//             trail. The red spawn warning shows its height before it arrives.
//    FALLING  (Starfall sub mode) drops from the sky and falls off the bottom.
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.util.ArrayDeque;           // a list that's fast to add/remove at both ends
import java.util.List;

public class StarMissileObstacle extends Obstacle {

    public enum Kind { HOMING, COMET, FALLING }

    private static final double HOMING_SECONDS = 2.0;
    private static final double TURN_RATE = 2.6;        // radians per second it can turn

    private final Kind kind;
    private final double radius;
    private double y;
    private double vx, vy;                 // velocity in px per tick
    private double homing_ticks_left;
    private boolean entered;               // has it come onto the screen yet?
    private final int trail_length;
    private final ArrayDeque<double[]> trail = new ArrayDeque<>();

    /**
     * start_x, start_y = where it begins (off screen).
     * speed_px_per_tick = how fast it flies. dir_x, dir_y = which way it starts.
     */
    public StarMissileObstacle(Kind kind, double start_x, double start_y, double radius,
                               double speed_px_per_tick, double dir_x, double dir_y) {
        super(start_x, 0);   // speed 0: we move it ourselves in on_update
        this.kind = kind;
        this.y = start_y;
        this.radius = radius;
        double len = Math.hypot(dir_x, dir_y);
        this.vx = dir_x / len * speed_px_per_tick;
        this.vy = dir_y / len * speed_px_per_tick;
        this.homing_ticks_left = kind == Kind.HOMING ? HOMING_SECONDS * GamePanel.TICKS_PER_SECOND : 0;
        this.trail_length = switch (kind) {
            case COMET -> 28;
            case HOMING -> 14;
            default -> 6;
        };
    }

    @Override public boolean self_positioned() { return true; }

    /** Starfall stars are extra: they don't block normal spawns. */
    @Override public boolean counts_toward_limit() { return kind != Kind.FALLING; }

    @Override
    protected void on_update(Player target) {
        if (!entered && x < GamePanel.WORLD_SIZE && y > Arena.roof) entered = true;
        if (entered && homing_ticks_left > 0 && target != null && target.is_alive()) {
            homing_ticks_left--;
            // Turn the velocity a little toward the player each tick.
            double speed = Math.hypot(vx, vy);
            double current = Math.atan2(vy, vx);                       // angle we're flying
            double wanted = Math.atan2(target.center_y() - y, target.center_x() - x);
            double diff = Math.atan2(Math.sin(wanted - current), Math.cos(wanted - current));   // -PI..PI
            double max_turn = TURN_RATE / GamePanel.TICKS_PER_SECOND;
            double angle = current + Math.max(-max_turn, Math.min(max_turn, diff));
            vx = Math.cos(angle) * speed;
            vy = Math.sin(angle) * speed;
        }
        trail.addFirst(new double[] {x, y});
        while (trail.size() > trail_length) trail.removeLast();
        x += vx;
        y += vy;
    }

    @Override public double left() { return x - radius; }
    @Override public double right() { return x + radius; }

    @Override
    public boolean is_finished() {
        return x < -40 || y > GamePanel.WORLD_SIZE + 40 || (entered && (y < -40 || x > GamePanel.WORLD_SIZE + 60));
    }

    @Override
    public List<Shape> lethal_shapes() {
        return List.of(FloatingShapeObstacle.star(x, y, radius, age_seconds() * 300));
    }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        // The trail: a line of fading segments behind the star.
        double[] previous = null;
        int i = 0;
        for (double[] p : trail) {
            if (previous != null) {
                double fade = 1.0 - i / (double) trail_length;
                g.setColor(Colors.with_opacity(theme.obstacle_border(stage), 70 * fade));
                g.setStroke(new BasicStroke((float) (radius * 0.9 * fade + 1), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(previous[0], previous[1], p[0], p[1]));
            }
            previous = p;
            i++;
        }
        fill_and_outline(g, lethal_shapes().get(0), theme.obstacle_fill(stage), theme.obstacle_border(stage));
    }
}
