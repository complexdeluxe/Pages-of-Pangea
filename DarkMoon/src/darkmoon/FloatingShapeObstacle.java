// ============================================================================
//  FloatingShapeObstacle.java  -  Floating Square / Floating Star
// ============================================================================
//  A single square or star at some height that kills on contact. It bobs up
//  and down a little and spins slowly so it reads as "floating".
//  The simplest obstacle: a good one to copy when making a new obstacle.
// ============================================================================

package darkmoon;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;           // a shape made of connected points (for the star)
import java.awt.geom.Rectangle2D;
import java.util.List;

public class FloatingShapeObstacle extends Obstacle {
    private final double base_y;      // center height before bobbing
    private final double size;        // square: side length, star: outer radius * 2
    private final boolean is_star;
    private final double bob_phase;   // so not every shape bobs in sync

    public FloatingShapeObstacle(double x, double center_y, double size, boolean is_star, double speed) {
        super(x, speed);
        this.base_y = center_y;
        this.size = size;
        this.is_star = is_star;
        this.bob_phase = Math.random() * Math.PI * 2;   // Math.random() = random.random()
    }

    private double center_x() { return x + size / 2; }

    private double center_y() {
        // Math.sin wave: moves 10 px up and down about once a second.
        return base_y + Math.sin(age_seconds() * 4 + bob_phase) * 10;
    }

    private double spin_degrees() { return age_seconds() * (is_star ? 120 : 45); }

    private Shape shape() {
        if (is_star) return star(center_x(), center_y(), size / 2, spin_degrees());
        Rectangle2D.Double square = new Rectangle2D.Double(center_x() - size / 2, center_y() - size / 2, size, size);
        return AffineTransform.getRotateInstance(Math.toRadians(spin_degrees()), center_x(), center_y())
                .createTransformedShape(square);
    }

    /**
     * A 5-pointed star centered on (cx, cy). Points alternate between the outer
     * radius and an inner radius, going around the circle.
     * "static" = doesn't need an object, so RevolutionObstacle can use it too.
     */
    public static Shape star(double cx, double cy, double radius, double rotation_degrees) {
        Path2D.Double path = new Path2D.Double();
        double inner = radius * 0.45;
        for (int i = 0; i < 10; i++) {
            double r = (i % 2 == 0) ? radius : inner;
            double a = Math.toRadians(rotation_degrees - 90 + i * 36);
            double px = cx + Math.cos(a) * r;
            double py = cy + Math.sin(a) * r;
            if (i == 0) path.moveTo(px, py);   // first point: pick up the pen here
            else path.lineTo(px, py);          // then draw a line to each next point
        }
        path.closePath();
        return path;
    }

    // A rotated square sticks out a bit past "size", so pad left/right.
    @Override public double left() { return x - size * 0.25; }
    @Override public double right() { return x + size * 1.25; }

    @Override
    public List<Shape> lethal_shapes() { return List.of(shape()); }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        fill_and_outline(g, shape(), theme.obstacle_fill(stage), theme.obstacle_border(stage));
    }
}
