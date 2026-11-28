// ============================================================================
//  BouncingSquareObstacle.java  -  Bouncing Square
// ============================================================================
//  A square that bounces along the floor like a ball while it moves left.
//  It falls with gravity, hits the floor, and bounces back to the same height.
// ============================================================================

package darkmoon;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class BouncingSquareObstacle extends Obstacle {
    private static final double BALL_GRAVITY = 0.35;   // px per tick, per tick
    private final double size;
    private final double bounce_speed;   // upward speed right after each bounce
    private double y;                    // top of the square
    private double vy;                   // vertical speed (+ = down)

    public BouncingSquareObstacle(double x, double size, double bounce_height, double speed) {
        super(x, speed);
        this.size = size;
        // Physics: to rise h pixels with gravity g you need speed sqrt(2 g h).
        this.bounce_speed = Math.sqrt(2 * BALL_GRAVITY * bounce_height);
        this.y = Arena.floor - size - bounce_height;   // start at the top of a bounce
    }

    @Override
    protected void on_update(Player target) {
        vy += BALL_GRAVITY;
        y += vy;
        if (y + size >= Arena.floor) {   // hit the floor: bounce
            y = Arena.floor - size;
            vy = -bounce_speed;
        }
    }

    private Shape body() {
        Rectangle2D.Double sq = new Rectangle2D.Double(x, y, size, size);
        // Spins as it rolls.
        return AffineTransform.getRotateInstance(-age_seconds() * 4, x + size / 2, y + size / 2).createTransformedShape(sq);
    }

    @Override public double left() { return x - size * 0.25; }
    @Override public double right() { return x + size * 1.25; }

    @Override
    public List<Shape> lethal_shapes() { return List.of(body()); }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        fill_and_outline(g, body(), theme.obstacle_fill(stage), theme.obstacle_border(stage));
    }
}
