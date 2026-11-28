// ============================================================================
//  FieldObstacle.java  -  Inverse Field, Slow Field, Speed Field, Dark Aura
// ============================================================================
//  Areas you pass THROUGH. None of them kill. While you're inside:
//    INVERSE    gravity and jump flip (fall up, jump down)
//    SLOW       you're 50% slower (like a chain, without the drag)
//    SPEED      you're 50% faster
//    DARK_AURA  (a small dark cloud) touching it blacks the screen out for a bit
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;     // a gradient that fades out in a circle
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class FieldObstacle extends Obstacle {

    public enum Kind { INVERSE, SLOW, SPEED, DARK_AURA }

    public static final double AURA_BLACKOUT_SECONDS = 2.5;

    private final Kind kind;
    private final double width;
    private final double aura_y;        // Dark Aura only: center height
    private boolean aura_used;

    /**
     * Fields don't count toward the obstacle cap: they have their own cap
     * (1 field per 3 obstacles) and can overlap other obstacles.
     */
    @Override public boolean counts_toward_limit() { return false; }

    /** Is this one a field? (Used by the spawner to give fields their own cap.) */
    public static boolean is_field(ObstacleType type) {
        return type == ObstacleType.INVERSE_FIELD || type == ObstacleType.SLOW_FIELD
                || type == ObstacleType.SPEED_FIELD || type == ObstacleType.DARK_AURA;
    }

    public FieldObstacle(Kind kind, double x, double width, double aura_y, double speed) {
        super(x, speed);
        this.kind = kind;
        this.width = width;
        this.aura_y = aura_y;
    }

    private Shape area() {
        if (kind == Kind.DARK_AURA) return new Ellipse2D.Double(x, aura_y - width / 2, width, width);
        return new Rectangle2D.Double(x, Arena.roof, width, Arena.height());
    }

    @Override public double left() { return x; }
    @Override public double right() { return x + width; }

    @Override
    public List<Shape> lethal_shapes() { return List.of(); }

    @Override
    public List<Shape> visual_shapes() { return List.of(area()); }

    @Override
    public boolean interact(Player player, GameEffects effects) {
        boolean inside = kind == Kind.DARK_AURA
                ? area().intersects(player.bounds())
                : area().contains(player.center_x(), player.center_y());
        if (!inside) return false;
        switch (kind) {
            case INVERSE -> player.in_inverse_field = true;
            case SLOW -> player.in_slow_field = true;
            case SPEED -> player.in_speed_field = true;
            case DARK_AURA -> {
                if (!aura_used) {
                    aura_used = true;
                    effects.start_blackout(AURA_BLACKOUT_SECONDS);
                }
            }
        }
        return false;
    }

    private Color color(Theme theme) {
        return switch (kind) {
            case INVERSE -> theme.inverse_field_color();
            case SLOW -> theme.slow_field_color();
            case SPEED -> theme.speed_field_color();
            case DARK_AURA -> theme.dark_aura_color();
        };
    }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        Color c = color(theme);
        if (kind == Kind.DARK_AURA) {
            if (aura_used) return;
            // A dark cloud: solid in the middle, fading out at the edge, pulsing.
            double r = width / 2 * (1 + Math.sin(age_seconds() * 6) * 0.06);
            float cx = (float) (x + width / 2), cy = (float) aura_y;
            g.setPaint(new RadialGradientPaint(cx, cy, (float) r, new float[] {0f, 0.6f, 1f},
                    new Color[] {Colors.with_opacity(c, 95), Colors.with_opacity(c, 70), Colors.with_opacity(c, 0)}));
            g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
            return;
        }
        double pulse = 20 + Math.sin(age_seconds() * 5) * 8;    // gently pulsing glow
        g.setColor(Colors.with_opacity(c, pulse));
        g.fill(area());
        g.setColor(Colors.with_opacity(c, 80));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[] {6f, 4f}, 0f));
        g.draw(area());
        // Little symbols down the middle so it's clear what it does.
        g.setColor(Colors.with_opacity(c, 75));
        g.setStroke(new BasicStroke(1.5f));
        double cx = x + width / 2;
        for (int i = 1; i <= 4; i++) {
            double y = Arena.roof + i * Arena.height() / 5;
            Path2D.Double mark = new Path2D.Double();
            switch (kind) {
                case INVERSE -> {   // alternating up / down arrows
                    double d = (i % 2 == 0) ? 6 : -6;
                    mark.moveTo(cx - 7, y - d);
                    mark.lineTo(cx, y + d);
                    mark.lineTo(cx + 7, y - d);
                }
                case SLOW -> {      // "<<" pointing backwards
                    for (int k = 0; k < 2; k++) {
                        mark.moveTo(cx + 2 + k * 7, y - 6);
                        mark.lineTo(cx - 4 + k * 7, y);
                        mark.lineTo(cx + 2 + k * 7, y + 6);
                    }
                }
                default -> {        // ">>" pointing forwards
                    for (int k = 0; k < 2; k++) {
                        mark.moveTo(cx - 6 + k * 7, y - 6);
                        mark.lineTo(cx + k * 7, y);
                        mark.lineTo(cx - 6 + k * 7, y + 6);
                    }
                }
            }
            g.draw(mark);
        }
    }
}
