// ============================================================================
//  Arena.java  -  where the roof and floor are right now
// ============================================================================
//  Normally the playable area is between y = 30 (bottom of the top bar) and
//  y = 370 (top of the bottom bar), like the original. The Shrinking Arena sub
//  mode moves both bars inward as the stages go by, so everything that needs
//  to know "where is the floor?" asks Arena instead of writing 370.
//
//  These are "static" variables: there is only ONE arena, shared by every
//  class. GameScreen updates them every tick. (Shared global values like this
//  are fine for a small game, but in a big program you'd pass them around.)
// ============================================================================

package darkmoon;

public final class Arena {
    public static final double NORMAL_ROOF = 30;
    public static final double NORMAL_FLOOR = 370;

    /** Bottom edge of the top bar. */
    public static double roof = NORMAL_ROOF;
    /** Top edge of the bottom bar. */
    public static double floor = NORMAL_FLOOR;

    public static double height() { return floor - roof; }
    public static double middle() { return (roof + floor) / 2; }

    /** Back to normal (called when a new run starts). */
    public static void reset() {
        roof = NORMAL_ROOF;
        floor = NORMAL_FLOOR;
    }

    private Arena() { }
}
