// ============================================================================
//  Screen.java  -  "anything that can fill the window"
// ============================================================================
//  This is an INTERFACE. An interface is a list of methods WITHOUT their code:
//  a promise. Any class that says "implements Screen" must write these methods.
//
//  Why? GamePanel doesn't care whether it's showing the menu or the game. It
//  just calls update() and render() on "the current Screen". MenuScreen and
//  GameScreen both implement Screen, so GamePanel can hold either one.
//  (Python does this with "duck typing"; Java wants it written down.)
// ============================================================================

package darkmoon;

import java.awt.Graphics2D;   // Graphics2D = the "pen" you draw with (shapes, text)

public interface Screen {

    /** Called 60 times a second (GamePanel.TICKS_PER_SECOND). Like CMU's onStep. */
    void update(Input input);

    /**
     * Draw everything. Coordinates are always 0-400 on both axes (the same
     * 400x400 canvas as CMU); GamePanel stretches it to fit the window.
     */
    void render(Graphics2D g);

    /** Called once when this screen becomes the active one. "default" = optional. */
    default void on_show() { }

    /** Called once when another screen replaces this one (stop the music here). */
    default void on_hide() { }
}
