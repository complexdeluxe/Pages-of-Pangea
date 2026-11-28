// ============================================================================
//  ObstacleType.java  -  the list of every obstacle (from the planning doc)
// ============================================================================
//  This is an ENUM: a fixed list of named values. Think of it like a set of
//  constants that can't be misspelled: ObstacleType.UPPER_PILLAR. If you typo
//  it, the code won't compile, unlike a string "upper pilar" that silently fails.
//
//  Each value carries a display name (the text in parentheses goes to the
//  constructor at the bottom).
//
//  The code that actually BUILDS each obstacle is in ObstacleSpawner.build().
//  Not in this list on purpose:
//    * Floor/Ceiling Spikes: they don't scroll by, see Spikes.java
//    * Shadow Clone: only appears with the Shadow Game sub mode
//    * Twin Shaft: needs 2 player mode
// ============================================================================

package darkmoon;

public enum ObstacleType {
    // ---- pillars ----
    UPPER_PILLAR("Upper Pillar"),
    LOWER_PILLAR("Lower Pillar"),
    UPPER_REVOLVING_PILLAR("Upper Revolving Pillar"),
    LOWER_REVOLVING_PILLAR("Lower Revolving Pillar"),
    CRUSHER("Crusher"),
    // ---- gaps ----
    GAP("Gap"),
    RISING_GAP("Rising Gap"),
    FALLING_GAP("Falling Gap"),
    ZIGZAG_GAP("Zigzag Gap"),          // replaced the Tracking Gap
    PISTON_GAP("Piston Gap"),
    SHAFT("Shaft"),
    SPLIT_SHAFT("Split Shaft"),
    CLOSING_SHAFT("Closing Shaft"),
    // ---- floating things ----
    FLOATING_SQUARE("Floating Square"),
    FLOATING_STAR("Floating Star"),
    BOUNCING_SQUARE("Bouncing Square"),
    HOMING_STAR("Homing Star"),
    COMET("Comet"),
    SQUARE_REVOLUTION("Square Revolution"),
    STAR_REVOLUTION("Star Revolution"),
    SAW_BLADE("Saw Blade"),
    LASER("Laser"),
    // ---- things that don't kill ----
    CHAIN("Chain"),                    // floor OR ceiling
    CENTRAL_BOULDER("Central Boulder"),
    MOVING_BOULDER("Moving Boulder"),
    CRUMBLING_BOULDER("Crumbling Boulder"),
    INVERSE_FIELD("Inverse Field"),
    SLOW_FIELD("Slow Field"),
    SPEED_FIELD("Speed Field"),
    DARK_AURA("Dark Aura");

    /** The name shown to players. */
    public final String display_name;

    // An enum constructor: runs once for each value above.
    ObstacleType(String display_name) {
        this.display_name = display_name;
    }
}
