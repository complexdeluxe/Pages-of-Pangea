// ============================================================================
//  PlayerModifiers.java  -  everything that changes how the player moves
// ============================================================================
//  Sub modes and the Dark Moon phases change the player's numbers (gravity,
//  jump height, dash length...). GameScreen works out the final multipliers
//  every tick and hands them to Player.update() in one of these objects, so
//  Player doesn't need to know about sub modes at all.
//
//  1.0 = normal. 0.5 = half. 2.0 = double.
// ============================================================================

package darkmoon;

public final class PlayerModifiers {
    public double gravity = 1.0;
    public double jump_height = 1.0;
    public double dash_length = 1.0;
    public double i_frames = 1.0;
    public double fast_fall = 1.0;          // how much EXTRA gravity fast fall adds
    public double chain_duration = 1.0;
    public double chain_drag = 1.0;
    /** 1 = normal gravity, -1 = upside down (before Inverse Fields flip it again). */
    public int base_gravity_dir = 1;
    /** Wind: pixels pushed per CMU step (negative = left). */
    public double wind = 0;
    /** Seconds between dashes (Dash Tax). 0 = no cooldown. */
    public double dash_cooldown = 0;
}
