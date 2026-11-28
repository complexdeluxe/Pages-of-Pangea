// ============================================================================
//  DevMode.java  -  the developer switch (the old secret code)
// ============================================================================
//  In the MAIN MENU, hold | and ~ (Shift + \ and Shift + `) and type the code
//  into the popup. Dev mode then:
//    * unlocks everything (Eternity, Masochist, anything added later)
//    * saves NO high scores and NO unlocks while it's on
//  It lasts until you close the game. It can't be turned on during a run.
// ============================================================================

package darkmoon;

public final class DevMode {
    /** The secret code typed into the popup. */
    static final String CODE = "The Author of the Continental Page";

    private static boolean active = false;

    public static boolean is_active() { return active; }

    /** Returns true if the code was right (and turns dev mode on). */
    public static boolean try_activate(String typed) {
        if (CODE.equals(typed)) active = true;
        return active;
    }

    private DevMode() { }
}
