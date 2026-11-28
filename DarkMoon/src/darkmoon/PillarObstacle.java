// ============================================================================
//  PillarObstacle.java  -  Upper / Lower Pillar and the Revolving versions
// ============================================================================
//  A normal pillar is a rectangle hanging from the ceiling or standing on the
//  floor.
//
//  A REVOLVING pillar spins all the way around (angle counts 360 -> 0, as in
//  the doc) around the point where it meets the bar. It sticks out the SAME
//  length on both sides of that point, like a propeller: when one end swings
//  into the bar, the other end swings out, so it never just disappears.
// ============================================================================

package darkmoon;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.List;

// "extends Obstacle" = a PillarObstacle IS an Obstacle (inherits x, speed, update...).
public class PillarObstacle extends Obstacle {
    private final double width;
    private final double length;      // revolving: length of EACH end
    private final boolean from_ceiling;
    private final boolean revolving;
    private final double spin_degrees_per_second;
    private double angle = 360;       // revolving only: counts down to 0, then loops

    public PillarObstacle(double x, double width, double length, boolean from_ceiling,
                          boolean revolving, double spin_degrees_per_second, double speed) {
        super(x, speed);   // "super(...)" runs Obstacle's constructor first
        this.width = width;
        this.length = length;
        this.from_ceiling = from_ceiling;
        this.revolving = revolving;
        this.spin_degrees_per_second = spin_degrees_per_second;
    }

    @Override
    protected void on_update(Player target) {
        if (!revolving) return;
        angle -= spin_degrees_per_second / GamePanel.TICKS_PER_SECOND;
        if (angle < 0) angle += 360;
    }

    /** The point the revolving pillar spins around: where it meets the bar. */
    private double pivot_x() { return x + width / 2; }
    private double pivot_y() { return from_ceiling ? Arena.roof : Arena.floor; }

    private Shape shape() {
        if (!revolving) {
            // Hangs from above the screen down to roof + length (or up from the floor).
            if (from_ceiling) return new Rectangle2D.Double(x, -10, width, Arena.roof + 10 + (length - Arena.NORMAL_ROOF));
            double top = Arena.floor - (length - Arena.NORMAL_ROOF);
            return new Rectangle2D.Double(x, top, width, GamePanel.WORLD_SIZE + 10 - top);
        }
        // A bar 2 x length long, centered on the pivot, then rotated around it.
        // Math.toRadians: Java's rotation uses radians, not degrees.
        Rectangle2D.Double straight = new Rectangle2D.Double(x, pivot_y() - length, width, length * 2);
        AffineTransform spin = AffineTransform.getRotateInstance(Math.toRadians(angle), pivot_x(), pivot_y());
        return spin.createTransformedShape(straight);
    }

    @Override
    public double left() { return revolving ? pivot_x() - length : x; }

    @Override
    public double right() { return revolving ? pivot_x() + length : x + width; }

    @Override
    public List<Shape> lethal_shapes() { return List.of(shape()); }   // List.of = a fixed list

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        fill_and_outline(g, shape(), theme.obstacle_fill(stage), theme.obstacle_border(stage));
    }
}
