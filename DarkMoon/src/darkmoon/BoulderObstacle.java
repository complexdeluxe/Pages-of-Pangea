// ============================================================================
//  BoulderObstacle.java  -  Central, Moving and Crumbling Boulder
// ============================================================================
//  A solid dim-gray block. It does NOT kill: you run into it, stand on it or
//  bonk your head on it, like a floor or wall. (But it can push you into
//  something that does kill, or off the side of the screen.)
//    CENTRAL     sits still in the middle
//    MOVING      drifts up and down, so your platform moves
//    CRUMBLING   once you stand on it, it shakes for 1 second and falls apart
// ============================================================================

package darkmoon;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

public class BoulderObstacle extends Obstacle {

    public enum Kind { CENTRAL, MOVING, CRUMBLING }

    private static final double CRUMBLE_SECONDS = 1.0;

    private final Kind kind;
    private final double width, height, base_center_y;
    private double crumble_ticks = -1;   // -1 = nobody has stood on it yet
    private boolean broken;

    public BoulderObstacle(Kind kind, double x, double width, double height, double center_y, double speed) {
        super(x, speed);
        this.kind = kind;
        this.width = width;
        this.height = height;
        this.base_center_y = center_y;
    }

    private double center_y() {
        if (kind == Kind.MOVING) return base_center_y + Math.sin(age_seconds() * 1.8) * 55;
        return base_center_y;
    }

    private boolean crumbling() { return crumble_ticks >= 0 && !broken; }

    private RoundRectangle2D.Double body() {
        double jitter = crumbling() ? Math.sin(crumble_ticks * 2.2) * 2 : 0;
        return new RoundRectangle2D.Double(x + jitter, center_y() - height / 2, width, height, 14, 14);
    }

    @Override
    protected void on_update(Player target) {
        if (crumbling()) {
            crumble_ticks++;
            if (crumble_ticks > CRUMBLE_SECONDS * GamePanel.TICKS_PER_SECOND) broken = true;
        }
    }

    @Override public double left() { return x; }
    @Override public double right() { return x + width; }

    @Override
    public List<Shape> lethal_shapes() { return List.of(); }

    @Override
    public List<Shape> visual_shapes() { return broken ? List.of() : List.of(body()); }

    @Override
    public boolean interact(Player player, GameEffects effects) {
        if (broken || !player.is_alive()) return false;
        boolean standing = player.push_out_of(body().getBounds2D());
        if (standing && kind == Kind.CRUMBLING && crumble_ticks < 0) crumble_ticks = 0;   // start crumbling
        return false;
    }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        if (broken) return;
        fill_and_outline(g, body(), theme.boulder_fill(), theme.boulder_border());
        if (kind == Kind.CRUMBLING) {
            // Cracks, so you can tell this one breaks.
            RoundRectangle2D.Double b = body();
            g.setColor(theme.boulder_border());
            int cx = (int) b.getCenterX(), cy = (int) b.getCenterY();
            g.drawLine(cx - 15, (int) b.y + 4, cx - 4, cy);
            g.drawLine(cx - 4, cy, cx + 6, cy - 6);
            g.drawLine(cx - 4, cy, cx + 2, (int) b.getMaxY() - 4);
        }
    }
}
