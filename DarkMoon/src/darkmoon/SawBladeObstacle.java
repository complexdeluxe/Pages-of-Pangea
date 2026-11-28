// ============================================================================
//  SawBladeObstacle.java  -  Saw Blade
// ============================================================================
//  A spinning toothed circle rolling along the floor, half sunk into it.
// ============================================================================

package darkmoon;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;

public class SawBladeObstacle extends Obstacle {
    private static final int TEETH = 12;
    private final double radius;

    public SawBladeObstacle(double x, double radius, double speed) {
        super(x, speed);
        this.radius = radius;
    }

    private double center_x() { return x + radius; }
    private double center_y() { return Arena.floor - radius * 0.35; }   // mostly above the floor

    /** A circle with triangle teeth around it, rotated by how long it's been rolling. */
    private Shape blade() {
        Path2D.Double path = new Path2D.Double();
        double spin = -age_seconds() * 8;   // radians: fast spin
        for (int i = 0; i < TEETH * 2; i++) {
            double r = (i % 2 == 0) ? radius : radius * 0.8;   // tip, valley, tip, valley...
            double a = spin + i * Math.PI / TEETH;
            double px = center_x() + Math.cos(a) * r;
            double py = center_y() + Math.sin(a) * r;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.closePath();
        return path;
    }

    @Override public double left() { return x; }
    @Override public double right() { return x + radius * 2; }

    @Override
    public List<Shape> lethal_shapes() { return List.of(blade()); }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        fill_and_outline(g, blade(), theme.obstacle_fill(stage), theme.obstacle_border(stage));
        // A little hub in the middle
        double hub = radius * 0.25;
        g.setColor(theme.obstacle_border(stage));
        g.draw(new Ellipse2D.Double(center_x() - hub, center_y() - hub, hub * 2, hub * 2));
    }
}
