// ============================================================================
//  Controls.java  -  one player's key bindings
// ============================================================================
//  Player one uses the original keys. Player two's set is ready for when 2
//  player mode is added: each Player object gets its own Controls.
// ============================================================================

package darkmoon;

import java.awt.event.KeyEvent;

public final class Controls {
    // "public final" fields: anyone can read them, nobody can change them.
    public final int left, right, jump, fast_fall, dash;

    // Text versions for the on-screen hints ("A", "Space"...).
    public final String left_name, right_name, jump_name, fast_fall_name, dash_name;

    // A CONSTRUCTOR: the code that runs on "new Controls(...)". It has the same
    // name as the class and no return type. Same job as Python's __init__.
    // "this.left" = the field, "left" = the parameter (Python: self.left = left).
    public Controls(int left, int right, int jump, int fast_fall, int dash) {
        this.left = left;
        this.right = right;
        this.jump = jump;
        this.fast_fall = fast_fall;
        this.dash = dash;
        this.left_name = KeyEvent.getKeyText(left);       // e.g. 65 -> "A"
        this.right_name = KeyEvent.getKeyText(right);
        this.jump_name = KeyEvent.getKeyText(jump);
        this.fast_fall_name = KeyEvent.getKeyText(fast_fall);
        this.dash_name = KeyEvent.getKeyText(dash);
    }

    /** The original controls: A / D move, Space jump, S fast fall, W dash. */
    public static Controls player_one() {
        return new Controls(KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_SPACE, KeyEvent.VK_S, KeyEvent.VK_W);
    }

    /** For 2 player mode later: arrow keys, Up jumps, Down fast falls, Shift dashes. */
    public static Controls player_two() {
        return new Controls(KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_SHIFT);
    }
}
