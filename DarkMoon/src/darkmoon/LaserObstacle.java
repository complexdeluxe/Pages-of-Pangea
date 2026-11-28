// ============================================================================
//  LaserObstacle.java  -  Laser
// ============================================================================
//  A thin line across the whole screen at some height. It blinks as a warning
//  for 1 second, then fires for a short moment (deadly), then disappears.
//  It doesn't scroll: it appears right where it will fire.
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class LaserObstacle extends Obstacle {
    private static final double WARN_SECONDS = 1.0;
    private static final double FIRE_SECONDS = 0.35;
    private static final double BEAM = 18;       // thickness when firing (was 10)
    private final double beam_y;

    public LaserObstacle(double beam_y) {
        super(0, 0);   // doesn't move
        this.beam_y = beam_y;
    }

    @Override public boolean self_positioned() { return true; }

    private boolean firing() { return age_seconds() >= WARN_SECONDS && age_seconds() < WARN_SECONDS + FIRE_SECONDS; }

    @Override public double left() { return 0; }
    @Override public double right() { return GamePanel.WORLD_SIZE; }
    @Override public boolean is_finished() { return age_seconds() >= WARN_SECONDS + FIRE_SECONDS; }

    private Rectangle2D.Double beam() {
        return new Rectangle2D.Double(-10, beam_y - BEAM / 2, GamePanel.WORLD_SIZE + 20, BEAM);
    }

    @Override
    public List<Shape> lethal_shapes() { return firing() ? List.of(beam()) : List.of(); }

    @Override
    public List<Shape> visual_shapes() { return List.of(beam()); }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        if (firing()) {
            // Glow, then the solid white core.
            g.setColor(Colors.with_opacity(theme.obstacle_border(stage), 35));
            g.fill(new Rectangle2D.Double(-10, beam_y - BEAM, GamePanel.WORLD_SIZE + 20, BEAM * 2));
            fill_and_outline(g, beam(), theme.obstacle_border(stage), theme.obstacle_fill(stage));
        } else if (age_ticks / 6 % 2 == 0) {   // blink: 5 times a second
            g.setColor(theme.obstacle_border(stage));
            g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[] {8f, 6f}, 0f));
            g.draw(new Line2D.Double(0, beam_y, GamePanel.WORLD_SIZE, beam_y));
        }
    }
}
