// ============================================================================
//  Theme.java  -  every color the game uses, in one place
// ============================================================================
//  An INTERFACE (see Screen.java for what that means). The game never writes a
//  color directly; it always asks the theme: theme.obstacle_fill(stage) etc.
//  So when you do the "themes" extra credit (forest for Easy, day -> night...),
//  you write a new class "ForestTheme implements Theme" and nothing else changes.
//
//  Many methods get the stage number and/or "progress" (0.0 at the start of the
//  song, 1.0 at the end) so a theme can change over the run.
// ============================================================================

package darkmoon;

import java.awt.Color;
import java.awt.Paint;   // Paint = a Color OR a gradient (anything you can fill with)

public interface Theme {

    /** What the player is doing, which decides its colors. Enum = fixed list of values. */
    enum PlayerLook { NORMAL, JUMPING, FAST_FALL, SLOWED, DEAD }

    Paint background(int stage, double progress);

    Color obstacle_fill(int stage);
    Color obstacle_border(int stage);

    Color boulder_fill();            // Boulders (a different color on purpose)
    Color boulder_border();
    Color chain_color();             // chain links
    Color spike_fill();              // floor / roof spikes
    Color spike_border();
    Color spike_warning();           // flashing color before spikes come up
    Color inverse_field_color();     // field glows
    Color slow_field_color();
    Color speed_field_color();
    Color dark_aura_color();
    Color shadow_clone_color();      // Shadow Game's clone
    Color spawn_indicator();         // the red hue showing where an obstacle will come in
    Color outline();                 // Blackout / Spotlight outlines
    Color moon();                    // Dark Moon's moon

    Color bar_fill();                // top and bottom UI bars
    Color bar_border();
    Color text();
    Color hint_text();

    Color player_fill(int player_index, PlayerLook look);
    Color player_border(int player_index, PlayerLook look);
    Color invincible_border();

    /** Dash trail. "endgame" = the last 2 stages ("The End draws near..."). */
    Paint afterimage(boolean endgame, double x, double y, double size);

    // The stage number in the bottom bar
    Color stage_number_fill(int stage);
    Color stage_number_border(int stage);   // null = no outline
    float stage_number_size(int stage);
}
