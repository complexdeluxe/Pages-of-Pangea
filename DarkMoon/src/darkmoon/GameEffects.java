// ============================================================================
//  GameEffects.java  -  things an obstacle can do to the whole game
// ============================================================================
//  Most obstacles only care about the player. A few need to affect the game:
//  a Dark Aura starts a blackout, chains need the Chain Gang numbers. Instead
//  of handing every obstacle the whole GameScreen, GameScreen implements this
//  small INTERFACE and passes itself in: obstacles only see these methods.
// ============================================================================

package darkmoon;

public interface GameEffects {
    /** Black the screen out (only outlines visible) for this many seconds. */
    void start_blackout(double seconds);

    /** How much longer chains hold you (Chain Gang = 2). */
    double chain_duration_multiplier();

    /** How much harder chains drag you (Chain Gang = 2). */
    double chain_drag_multiplier();
}
