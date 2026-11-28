// ============================================================================
//  ShadowCloneObstacle.java  -  Shadow Game's clone
// ============================================================================
//  Only with the Shadow Game sub mode. Every dash summons a dark copy of you
//  that replays where YOU were 2 seconds ago, for 5 seconds. Touching it kills.
//  It fades in over the first half second (harmless while fading in).
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class ShadowCloneObstacle extends Obstacle {
    public static final double DELAY_SECONDS = 2.0;
    public static final double LIFE_SECONDS = SubMode.SHADOW_CLONE_SECONDS;   // 3 s
    private static final double FADE_IN_SECONDS = 0.5;

    private final Player owner;
    private double cx, cy;            // top-left of the clone right now
    private boolean has_position;

    public ShadowCloneObstacle(Player owner) {
        super(0, 0);
        this.owner = owner;
    }

    @Override public boolean self_positioned() { return true; }
    @Override public boolean counts_toward_limit() { return false; }

    @Override
    protected void on_update(Player target) {
        double[] p = owner.position_ticks_ago((int) (DELAY_SECONDS * GamePanel.TICKS_PER_SECOND));
        if (p != null) {
            cx = p[0];
            cy = p[1];
            has_position = true;
        }
    }

    private boolean solid() { return has_position && age_seconds() > FADE_IN_SECONDS; }

    private Rectangle2D.Double body() { return new Rectangle2D.Double(cx, cy, Player.SIZE, Player.SIZE); }

    @Override public double left() { return cx; }
    @Override public double right() { return cx + Player.SIZE; }
    @Override public boolean is_finished() { return age_seconds() > LIFE_SECONDS; }

    @Override
    public List<Shape> lethal_shapes() { return solid() ? List.of(body()) : List.of(); }

    @Override
    public List<Shape> visual_shapes() { return has_position ? List.of(body()) : List.of(); }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        if (!has_position) return;
        double fade_in = Math.min(1, age_seconds() / FADE_IN_SECONDS);
        double fade_out = Math.min(1, (LIFE_SECONDS - age_seconds()) / 0.5);
        double opacity = 85 * Math.min(fade_in, fade_out);
        Color dark = theme.shadow_clone_color();
        g.setColor(Colors.with_opacity(dark, opacity));
        g.fill(body());
        g.setColor(Colors.with_opacity(Color.WHITE, opacity * 0.6));
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[] {3f, 2f}, 0f));
        g.draw(body());
    }
}
