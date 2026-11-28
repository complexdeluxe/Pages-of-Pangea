// ============================================================================
//  RevolutionObstacle.java  -  Square Revolution / Star Revolution
// ============================================================================
//  A wheel of 4 to 6 squares or stars spinning around a center point while the
//  whole wheel rolls past. Slip through the gaps between them, or go above or
//  below the whole wheel.
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

public class RevolutionObstacle extends Obstacle {
    private final double center_y;
    private final double radius;
    private final int count;               // how many squares/stars on the wheel (4-6)
    private final double item_size;
    private final boolean stars;
    private final double spin_degrees_per_second;

    public RevolutionObstacle(double x, double center_y, double radius, int count, double item_size,
                              boolean stars, double spin_degrees_per_second, double speed) {
        super(x, speed);
        this.center_y = center_y;
        this.radius = radius;
        this.count = count;
        this.item_size = item_size;
        this.stars = stars;
        this.spin_degrees_per_second = spin_degrees_per_second;
    }

    private double center_x() { return x + radius + item_size; }

    /** Builds every square/star at its current spot on the wheel. */
    private List<Shape> items() {
        List<Shape> list = new ArrayList<>();
        // Negative spin = counter-clockwise, which looks like rolling to the left.
        double wheel_angle = -age_seconds() * spin_degrees_per_second;
        for (int i = 0; i < count; i++) {
            double a = Math.toRadians(wheel_angle + i * 360.0 / count);
            double ix = center_x() + Math.cos(a) * radius;
            double iy = center_y + Math.sin(a) * radius;
            if (stars) {
                list.add(FloatingShapeObstacle.star(ix, iy, item_size / 2, wheel_angle * 2));
            } else {
                Rectangle2D.Double sq = new Rectangle2D.Double(ix - item_size / 2, iy - item_size / 2, item_size, item_size);
                list.add(AffineTransform.getRotateInstance(a, ix, iy).createTransformedShape(sq));
            }
        }
        return list;
    }

    @Override public double left() { return x; }
    @Override public double right() { return x + 2 * (radius + item_size); }

    @Override
    public List<Shape> lethal_shapes() { return items(); }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        // Faint rim so it reads as one wheel (harmless, just decoration).
        g.setColor(Colors.with_opacity(theme.obstacle_border(stage), 25));
        g.setStroke(new BasicStroke(1f));
        g.draw(new Ellipse2D.Double(center_x() - radius, center_y - radius, radius * 2, radius * 2));
        for (Shape s : items()) {
            fill_and_outline(g, s, theme.obstacle_fill(stage), theme.obstacle_border(stage));
        }
    }
}
