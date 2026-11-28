// ============================================================================
//  ChainObstacle.java  -  Chain (from the floor or the ceiling)
// ============================================================================
//  A chain anchored in the floor OR the ceiling, swaying side to side. It
//  doesn't kill. Touching it: for 1 second you're 50% slower at everything and
//  get dragged toward its anchor (see Player.grab_by_chain). Chain Gang makes
//  that twice as long and twice as strong. Each chain grabs only once.
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class ChainObstacle extends Obstacle {
    private static final double THICKNESS = 8;
    private final double height;
    private final boolean from_ceiling;
    private final boolean bonus;   // spawned by the Chained sub mode (doesn't block normal spawns)
    private boolean used;          // already grabbed someone
    private Player holding;        // who it's dragging right now (null = nobody)

    public ChainObstacle(double x, double height, boolean from_ceiling, boolean bonus, double speed) {
        super(x, speed);
        this.height = height;
        this.from_ceiling = from_ceiling;
        this.bonus = bonus;
    }

    @Override public boolean counts_toward_limit() { return !bonus; }

    private double anchor_x() { return x + THICKNESS / 2; }
    private double anchor_y() { return from_ceiling ? Arena.roof : Arena.floor; }
    /** +1 if the chain hangs DOWN from its anchor, -1 if it stands UP. */
    private int direction() { return from_ceiling ? 1 : -1; }

    /** Sways +-20 degrees around the anchor. */
    private double sway_degrees() { return Math.sin(age_seconds() * 2.5) * 20; }

    /** The chain as a thin rotated rectangle (used for touching). */
    private Shape body() {
        double top = from_ceiling ? anchor_y() : anchor_y() - height;
        Rectangle2D.Double straight = new Rectangle2D.Double(anchor_x() - THICKNESS / 2, top, THICKNESS, height);
        return AffineTransform.getRotateInstance(Math.toRadians(sway_degrees()), anchor_x(), anchor_y())
                .createTransformedShape(straight);
    }

    @Override public double left() { return x - height * 0.4; }
    @Override public double right() { return x + height * 0.4; }

    /** Chains never kill, so no lethal shapes. */
    @Override
    public List<Shape> lethal_shapes() { return List.of(); }

    @Override
    public List<Shape> visual_shapes() { return List.of(body()); }

    @Override
    public boolean interact(Player player, GameEffects effects) {
        double pull_y = anchor_y() + 10 * direction();
        if (holding == player && player.is_chained()) {
            player.set_drag_point(anchor_x(), pull_y);   // follow the anchor as it scrolls
            return false;
        }
        holding = null;
        if (!used && !player.is_chained() && player.is_alive() && body().intersects(player.bounds())) {
            used = true;
            holding = player;
            player.grab_by_chain(anchor_x(), pull_y, effects.chain_duration_multiplier(), effects.chain_drag_multiplier());
        }
        return false;
    }

    @Override
    public void draw(Graphics2D g0, Theme theme, int stage) {
        if (holding != null && holding.is_chained()) return;   // Player draws the taut chain
        Graphics2D g = (Graphics2D) g0.create();
        // Rotate the whole drawing around the anchor, then draw a straight chain.
        g.rotate(Math.toRadians(sway_degrees()), anchor_x(), anchor_y());
        g.setColor(used ? Colors.with_opacity(theme.chain_color(), 40) : theme.chain_color());
        g.setStroke(new BasicStroke(2f));
        double link = 10;
        int n = 0;
        // Links alternate between "face on" (wide oval) and "side on" (thin oval).
        for (double d = 0; d < height - link; d += link * 0.8, n++) {
            double w = (n % 2 == 0) ? THICKNESS : 3;
            double ly = from_ceiling ? anchor_y() + d : anchor_y() - d - link;
            g.draw(new Ellipse2D.Double(anchor_x() - w / 2, ly, w, link));
        }
        // A weight at the free end.
        double end_y = anchor_y() + height * direction();
        g.fillOval((int) (anchor_x() - 5), (int) (end_y - 5), 10, 10);
        g.dispose();
    }
}
