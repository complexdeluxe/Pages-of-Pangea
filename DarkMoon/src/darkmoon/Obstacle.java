// ============================================================================
//  Obstacle.java  -  the base class for everything that comes at you
// ============================================================================
//  This is an ABSTRACT class: a half-finished blueprint. It holds what every
//  obstacle shares (an x position, a speed, moving left each tick) and leaves
//  the rest (its shape, how it's drawn) to SUBCLASSES:
//
//      PillarObstacle         Upper/Lower Pillar, Revolving Pillars
//      CrusherObstacle        Crusher
//      GapObstacle            all Gaps and Shafts
//      FloatingShapeObstacle  Floating Square, Floating Star
//      BouncingSquareObstacle Bouncing Square
//      StarMissileObstacle    Homing Star, Comet, Starfall stars
//      RevolutionObstacle     Square/Star Revolution
//      SawBladeObstacle       Saw Blade
//      LaserObstacle          Laser
//      ChainObstacle          Chain              (doesn't kill: grabs you)
//      BoulderObstacle        all Boulders       (doesn't kill: solid)
//      FieldObstacle          Inverse/Slow/Speed Field, Dark Aura (don't kill)
//      ShadowCloneObstacle    Shadow Game's clone
//
//  Each subclass says "extends Obstacle" and fills in the "abstract" methods.
//  You can't do "new Obstacle(...)" directly, only "new GapObstacle(...)" etc.
//
//  TO ADD A NEW OBSTACLE: copy the simplest subclass (FloatingShapeObstacle),
//  change its shape and drawing, add a name to ObstacleType.java, and add a
//  "case" for it in ObstacleSpawner.build().
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.List;

public abstract class Obstacle {

    /** Left edge reference point. Subclasses build their shapes from this. */
    protected double x;
    /** Pixels moved left per CMU step (same unit as the original's obstacle.speed). */
    protected double speed;
    /** How many ticks this obstacle has existed (handy for spinning / bobbing). */
    protected long age_ticks;
    /**
     * Mirror sub mode: true = this one comes from the LEFT. It still thinks it
     * moves right-to-left like every other obstacle; GameScreen just draws it
     * flipped and flips the player before checking hits. (See GameScreen.)
     */
    boolean mirrored;

    // "protected" = this class and its subclasses can use it.
    protected Obstacle(double x, double speed) {
        this.x = x;
        this.speed = speed;
    }

    /**
     * Called once per tick. Moves left, then lets the subclass do its own thing
     * in on_update (spin, rise, chase the player...). "target" = the player.
     */
    public final void update(Player target) {
        x -= speed * GamePanel.STEP;
        age_ticks++;
        on_update(target);
    }

    /** Extra per-tick behaviour. Empty by default; subclasses override it if needed. */
    protected void on_update(Player target) { }

    /** Seconds since this obstacle was created. */
    protected double age_seconds() { return age_ticks / (double) GamePanel.TICKS_PER_SECOND; }

    /** The leftmost and rightmost x the obstacle covers. */
    public abstract double left();
    public abstract double right();

    /** Slide the whole obstacle so its left edge is at new_left (used by the spawner). */
    public void place_left_edge_at(double new_left) { x += new_left - left(); }

    /**
     * true = this obstacle picks its own starting spot (lasers, stars falling
     * from the sky), so the spawner doesn't line it up off the right edge.
     */
    public boolean self_positioned() { return false; }

    /** false = doesn't count toward "max obstacles on screen" (bonus chains, starfall...). */
    public boolean counts_toward_limit() { return true; }

    /** Once it's gone for good it gets removed. */
    public boolean is_finished() { return right() < -10; }

    /** The shapes that kill on contact. Empty list = harmless. */
    public abstract List<Shape> lethal_shapes();

    /**
     * The shapes you can SEE (used for spawn indicators and Blackout outlines).
     * Same as lethal_shapes unless a subclass says otherwise.
     */
    public List<Shape> visual_shapes() { return lethal_shapes(); }

    /**
     * What happens when the player is near/touching it. Returns true if the
     * player got hit. Default: hit if touching any lethal shape. Chains,
     * Boulders and Fields override this to do something else.
     */
    public boolean interact(Player player, GameEffects effects) {
        for (Shape s : lethal_shapes()) {
            if (s.intersects(player.bounds())) return true;
        }
        return false;
    }

    public abstract void draw(Graphics2D g, Theme theme, int stage);

    /** Blackout / Spotlight look: just the outlines of visual_shapes(). */
    public void draw_outline(Graphics2D g, Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(1f));
        for (Shape s : visual_shapes()) g.draw(s);
    }

    /** Fill a shape and outline it (like CMU's fill= and border=). */
    protected static void fill_and_outline(Graphics2D g, Shape shape, Color fill, Color border) {
        g.setColor(fill);
        g.fill(shape);
        g.setColor(border);
        g.setStroke(new BasicStroke(1f));
        g.draw(shape);
    }
}
