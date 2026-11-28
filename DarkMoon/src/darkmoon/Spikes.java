// ============================================================================
//  Spikes.java  -  the spikes that come out of the floor AND the roof
// ============================================================================
//  Two rows of spikes, one on the floor and one on the roof (so you can't
//  just hide on the ceiling). They come up during DS windows.
//
//    * 1 second before a DS window both bars flash as a warning.
//    * Bed of Spikes: they're always up. During a DS window they grow even
//      taller and close in on you, then sink back down when it ends.
//    * Hardcore Stages: during a DS window both rows move in waves, each in
//      its own rhythm, so they're hard to predict.
//
//  They take a quarter second to slide in or out.
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

public class Spikes {
    public static final double HEIGHT = 14;          // normal spike height
    public static final double CLOSE_IN = 26;        // extra height when Bed of Spikes + DS
    private static final double SPIKE_WIDTH = 14;
    private static final double WARNING_SECONDS = 1.0;
    private static final double SLIDE_SECONDS = 0.25;

    private double level;        // 0 = hidden, 1 = normal height
    private double close_level;  // 0 = normal, 1 = closed in all the way
    private double wave_level;   // 0 = still, 1 = full waves (Hardcore Stages)
    private boolean warning;
    private long ticks;

    /**
     * Called every tick.
     * up:          should the spikes be out?
     * close_in:    should they grow taller (Bed of Spikes during a DS)?
     * waves:       should they move in waves (Hardcore Stages during a DS)?
     * seconds_until_ds: time until the next DS window starts, or -1 (for the warning)
     */
    public void update(boolean up, boolean close_in, boolean waves, double seconds_until_ds) {
        ticks++;
        double change = 1.0 / (SLIDE_SECONDS * GamePanel.TICKS_PER_SECOND);
        level = approach(level, up ? 1 : 0, change);
        close_level = approach(close_level, close_in ? 1 : 0, change * 0.5);   // closes in a bit slower
        wave_level = approach(wave_level, waves ? 1 : 0, change * 0.5);
        warning = seconds_until_ds >= 0 && seconds_until_ds <= WARNING_SECONDS;
    }

    /** Move value toward target by at most step. */
    private static double approach(double value, double target, double step) {
        if (value < target) return Math.min(target, value + step);
        return Math.max(target, value - step);
    }

    private double seconds() { return ticks / (double) GamePanel.TICKS_PER_SECOND; }

    /** How tall the floor (bottom = true) or roof spikes are right now. */
    public double height(boolean bottom) {
        double t = seconds();
        // Two sine waves added together look much less predictable than one.
        double wave = bottom
                ? 10 * Math.sin(t * 3.1) + 6 * Math.sin(t * 5.3 + 1.0)
                : 10 * Math.sin(t * 2.3 + 2.0) + 6 * Math.sin(t * 6.1 + 0.4);
        double h = HEIGHT * level + CLOSE_IN * close_level * level + wave * wave_level * level;
        return Math.max(0, h);
    }

    /** Spikes only kill once they're mostly out. */
    public boolean is_dangerous() { return level > 0.5; }

    /** The deadly strip along the floor or roof (the tips are thin, so a bit forgiving). */
    public Rectangle2D.Double danger_zone(boolean bottom) {
        double h = height(bottom) * 0.85;
        if (bottom) return new Rectangle2D.Double(-10, Arena.floor - h, GamePanel.WORLD_SIZE + 20, h);
        return new Rectangle2D.Double(-10, Arena.roof, GamePanel.WORLD_SIZE + 20, h);
    }

    /** Draw before the bars, so the hidden part of the spikes is behind them. */
    public void draw(Graphics2D g, Theme theme, boolean outline_only) {
        if (warning && (ticks / 6) % 2 == 0) {   // blink 5 times a second
            g.setColor(Colors.with_opacity(theme.spike_warning(), 60));
            g.fill(new Rectangle2D.Double(0, Arena.floor - 4, GamePanel.WORLD_SIZE, 4));
            g.fill(new Rectangle2D.Double(0, Arena.roof, GamePanel.WORLD_SIZE, 4));
        }
        if (level <= 0) return;
        draw_row(g, theme, true, outline_only);
        draw_row(g, theme, false, outline_only);
    }

    private void draw_row(Graphics2D g, Theme theme, boolean bottom, boolean outline_only) {
        double h = height(bottom);
        double base = bottom ? Arena.floor : Arena.roof;
        double tip = bottom ? base - h : base + h;
        Path2D.Double spikes = new Path2D.Double();
        for (double sx = 0; sx < GamePanel.WORLD_SIZE; sx += SPIKE_WIDTH) {
            spikes.moveTo(sx, base);
            spikes.lineTo(sx + SPIKE_WIDTH / 2, tip);
            spikes.lineTo(sx + SPIKE_WIDTH, base);
            spikes.closePath();
        }
        Color border = theme.spike_border();
        if (!outline_only) {
            g.setColor(theme.spike_fill());
            g.fill(spikes);
        }
        g.setColor(border);
        g.setStroke(new BasicStroke(1f));
        g.draw(spikes);
    }
}
