// ============================================================================
//  CrusherObstacle.java  -  Crusher
// ============================================================================
//  A short stub pokes out of the ceiling OR the floor. When it gets close, it
//  shakes for a moment (the warning), then SLAMS out to full length and stays.
// ============================================================================

package darkmoon;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class CrusherObstacle extends Obstacle {
    private static final double STUB = 18;            // how far it pokes out before slamming
    private static final double TRIGGER_X = 300;      // starts shaking when its left edge passes this
    private static final double SHAKE_SECONDS = 0.6;
    private static final double SLAM_SPEED = 30;      // px per tick (very fast)

    private final double width;
    private final boolean from_floor;   // true = comes up from the floor
    private final double full_length;   // how far from the roof/floor it reaches when out
    private double current;             // how far it reaches now
    private double shake_ticks = -1;    // -1 = not triggered yet

    public CrusherObstacle(double x, double width, double full_length, boolean from_floor, double speed) {
        super(x, speed);
        this.width = width;
        this.from_floor = from_floor;
        this.full_length = full_length;
        this.current = STUB;
    }

    @Override
    protected void on_update(Player target) {
        if (shake_ticks < 0 && x < TRIGGER_X) shake_ticks = 0;     // trigger
        if (shake_ticks >= 0) {
            shake_ticks++;
            if (shake_ticks > SHAKE_SECONDS * GamePanel.TICKS_PER_SECOND) {
                current = Math.min(full_length, current + SLAM_SPEED);
            }
        }
    }

    private boolean shaking() {
        return shake_ticks >= 0 && shake_ticks <= SHAKE_SECONDS * GamePanel.TICKS_PER_SECOND;
    }

    private Rectangle2D.Double body() {
        double jitter = shaking() ? Math.sin(shake_ticks * 2.5) * 2.5 : 0;   // side-to-side rattle
        return reaching(x + jitter, current);
    }

    /** The rectangle from the roof (or floor) reaching "length" pixels into the arena. */
    private Rectangle2D.Double reaching(double left, double length) {
        if (from_floor) {
            double top = Arena.floor - length;
            return new Rectangle2D.Double(left, top, width, GamePanel.WORLD_SIZE + 10 - top);
        }
        return new Rectangle2D.Double(left, -10, width, Arena.roof + 10 + length);
    }

    @Override public double left() { return x - 3; }
    @Override public double right() { return x + width + 3; }

    @Override
    public List<Shape> lethal_shapes() { return List.of(body()); }

    /** For the spawn warning, show where it WILL reach, not just the stub. */
    @Override
    public List<Shape> visual_shapes() {
        return List.of(reaching(x, full_length));
    }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        fill_and_outline(g, body(), theme.obstacle_fill(stage), theme.obstacle_border(stage));
        // Two little teeth on the bottom edge so it reads as a crusher.
        Rectangle2D.Double b = body();
        g.setColor(theme.obstacle_border(stage));
        // Little teeth on the end that hits you.
        double tip = from_floor ? b.getMinY() : b.getMaxY();
        double inward = from_floor ? 6 : -6;
        for (int i = 1; i <= 3; i++) {
            double tx = b.x + b.width * i / 4;
            g.drawLine((int) tx, (int) tip, (int) tx, (int) (tip + inward));
        }
    }
}
