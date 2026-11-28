// ============================================================================
//  GapObstacle.java  -  every Gap and Shaft
// ============================================================================
//  Two pillars (one from the top, one from the bottom) with an opening between
//  them. How the opening behaves depends on the Kind:
//      STILL     stays put                                   (Gap, Shaft)
//      RISING    starts low, slowly moves up to a set height
//      FALLING   starts high, slowly moves down to a set height
//      ZIGZAG    weaves up and down as it travels
//      PISTON    the two halves open and close on a beat
//      CLOSING   slowly closes (but never all the way)       (Closing Shaft)
//  A Shaft is just a much wider Gap. A Split Shaft also has a block in the
//  middle of the opening, so you have to pick: above it or below it.
// ============================================================================

package darkmoon;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

public class GapObstacle extends Obstacle {

    /** An enum declared inside the class: GapObstacle.Kind.RISING etc. */
    public enum Kind { STILL, RISING, FALLING, ZIGZAG, PISTON, CLOSING }

    private final Kind kind;
    private final double width;
    private final double base_gap;
    private final double drift_per_second;   // RISING / FALLING / CLOSING speed (px/s)
    private final boolean center_block;      // Split Shaft
    private double gap_size;
    private double gap_center_y;
    private final double target_y;           // where rising/falling gaps stop

    public GapObstacle(double x, double width, double gap_size, Kind kind,
                       double drift_per_second, boolean center_block, double speed) {
        super(x, speed);
        this.kind = kind;
        this.width = width;
        this.base_gap = gap_size;
        this.gap_size = gap_size;
        this.drift_per_second = drift_per_second;
        this.center_block = center_block;
        // A "switch expression": picks a value based on kind.
        this.gap_center_y = switch (kind) {
            case RISING -> lowest_center();
            case FALLING -> highest_center();
            default -> Arena.middle();
        };
        this.target_y = switch (kind) {
            case RISING -> Arena.middle() - (Arena.middle() - highest_center()) * 0.5;
            case FALLING -> Arena.middle() + (lowest_center() - Arena.middle()) * 0.5;
            default -> Arena.middle();
        };
    }

    // The opening must stay between the bars, with a little margin.
    private double highest_center() { return Arena.roof + gap_size / 2 + 8; }
    private double lowest_center() { return Arena.floor - gap_size / 2 - 8; }

    @Override
    protected void on_update(Player target) {
        double per_tick = drift_per_second / GamePanel.TICKS_PER_SECOND;
        double t = age_seconds();
        switch (kind) {
            case RISING, FALLING -> {
                double diff = target_y - gap_center_y;
                gap_center_y += Math.max(-per_tick, Math.min(per_tick, diff));   // move at most per_tick
            }
            case ZIGZAG -> {
                // A sine wave: smoothly up and down, about one full weave every 2.2 s.
                double amplitude = Math.max(0, (Arena.height() - gap_size) / 2 - 15);
                gap_center_y = Arena.middle() + Math.sin(t * 2.85) * Math.min(70, amplitude);
            }
            case PISTON -> {
                // |sin| bounces 0 -> 1 -> 0 twice a second: the halves slam shut-ish and open.
                double open = Math.abs(Math.sin(t * Math.PI));
                gap_size = Math.max(Player.SIZE * 2.2, base_gap * (0.35 + 0.65 * open));
            }
            case CLOSING -> {
                // Shrinks slowly; never smaller than 3 player-heights.
                // A Split Shaft needs room for the middle block plus a lane on each side.
                double smallest = center_block ? Player.SIZE * 5.5 : Player.SIZE * 3;
                gap_size = Math.max(smallest, gap_size - per_tick);
            }
            default -> { }
        }
        gap_center_y = Math.max(highest_center(), Math.min(lowest_center(), gap_center_y));
    }

    private Rectangle2D.Double top_part() {
        return new Rectangle2D.Double(x, -10, width, gap_center_y - gap_size / 2 + 10);
    }

    private Rectangle2D.Double bottom_part() {
        double top = gap_center_y + gap_size / 2;
        return new Rectangle2D.Double(x, top, width, GamePanel.WORLD_SIZE + 10 - top);
    }

    /** Split Shaft's block: a square in the middle of the opening, halfway along. */
    private Rectangle2D.Double middle_block() {
        double size = Math.min(40, gap_size - Player.SIZE * 3.5);
        return new Rectangle2D.Double(x + width / 2 - size / 2, gap_center_y - size / 2, size, size);
    }

    @Override public double left() { return x; }
    @Override public double right() { return x + width; }

    @Override
    public List<Shape> lethal_shapes() {
        List<Shape> list = new ArrayList<>(List.of(top_part(), bottom_part()));
        if (center_block) list.add(middle_block());
        return list;
    }

    @Override
    public void draw(Graphics2D g, Theme theme, int stage) {
        for (Shape s : lethal_shapes()) fill_and_outline(g, s, theme.obstacle_fill(stage), theme.obstacle_border(stage));
    }
}
