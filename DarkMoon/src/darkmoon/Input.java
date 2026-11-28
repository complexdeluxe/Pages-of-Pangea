// ============================================================================
//  Input.java  -  keeps track of which keys are down
// ============================================================================
//  CMU gave you onKeyPress (fires once per tap) and onKeyHold (fires while a key
//  is down). Swing instead tells us "key went down" / "key went up". This class
//  turns that into the CMU style:
//      is_held(key)     -> is the key down right now?        (onKeyHold)
//      was_pressed(key) -> did it go down since the last tick? (onKeyPress)
//
//  Keys are identified by number "key codes", e.g. KeyEvent.VK_A for the A key,
//  KeyEvent.VK_SPACE for space. (VK = "virtual key".)
//
//  It also remembers the mouse (for clicking in the menu). GamePanel converts
//  the mouse position from window pixels into 0-400 world units first, so
//  screens never have to care how big the window is.
// ============================================================================

package darkmoon;

import java.awt.event.KeyEvent;     // describes one key event (which key, etc.)
import java.awt.event.KeyListener;  // interface: "I want to hear about key events"
import java.util.HashSet;           // a Set = Python's set()
import java.util.Set;

// "implements KeyListener" = this class promises to have keyPressed,
// keyReleased and keyTyped, so Swing can call them. Those three names are
// Java's, so they stay camelCase.
public final class Input implements KeyListener {

    // Set<Integer> = "a set that holds whole numbers" (the <...> part says what
    // goes inside, called a "generic"). Integer is int's object version; Java
    // collections can only hold objects, so int is auto-wrapped into Integer.
    private final Set<Integer> held = new HashSet<>();
    private final Set<Integer> pressed = new HashSet<>();

    // ---- mouse (in world units, 0..400) ----
    private double mouse_x = -1, mouse_y = -1;   // where the mouse is now (-1 = outside)
    private boolean clicked;                      // was the left button clicked this tick?
    private double click_x, click_y;              // where that click happened

    // "synchronized" = only one thread may run this at a time. Key events arrive
    // on Swing's thread; marking these methods synchronized keeps the sets safe.
    public synchronized boolean is_held(int key_code) { return held.contains(key_code); }

    public synchronized boolean was_pressed(int key_code) { return pressed.contains(key_code); }

    /** Did the player left-click since the last tick? */
    public synchronized boolean was_clicked() { return clicked; }

    public synchronized double click_x() { return click_x; }
    public synchronized double click_y() { return click_y; }
    public synchronized double mouse_x() { return mouse_x; }
    public synchronized double mouse_y() { return mouse_y; }

    /** GamePanel calls this when the mouse moves (already in world units). */
    synchronized void mouse_moved(double x, double y) {
        mouse_x = x;
        mouse_y = y;
    }

    /** GamePanel calls this on a left click (already in world units). */
    synchronized void mouse_clicked(double x, double y) {
        clicked = true;
        click_x = x;
        click_y = y;
        mouse_moved(x, y);
    }

    /** Called by GamePanel after every tick: a "press" only counts for one tick. */
    synchronized void end_tick() {
        pressed.clear();
        clicked = false;
    }

    /** Forget everything (used when the window loses focus or screens change). */
    synchronized void clear() {
        held.clear();
        pressed.clear();
        clicked = false;
    }

    // @Override tells the compiler "this method fills in one from the interface".
    // If you misspell the name, the compiler catches it.
    @Override
    public synchronized void keyPressed(KeyEvent e) {
        // Holding a key makes the OS repeat "pressed" events. held.add() returns
        // false if the key was already in the set, so repeats are ignored.
        if (held.add(e.getKeyCode())) {
            pressed.add(e.getKeyCode());
        }
    }

    @Override
    public synchronized void keyReleased(KeyEvent e) { held.remove(e.getKeyCode()); }

    @Override
    public void keyTyped(KeyEvent e) { }   // not needed, but the interface requires it
}
