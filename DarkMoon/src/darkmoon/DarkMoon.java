// ============================================================================
//  DarkMoon.java  -  where the program starts
// ============================================================================
//
//  QUICK JAVA PRIMER (for someone coming from CMU Python)
//  -----------------------------------------------------
//  * Every Java file holds one public "class" with the SAME name as the file.
//    A class is a blueprint (like a Python class). This file = class DarkMoon.
//
//  * "package darkmoon;" says this file belongs to the folder/group "darkmoon".
//    All our files are in src/darkmoon/, so they can see each other freely.
//
//  * "import x.y.Z;" is like Python's "from x.y import Z". Java's built-in
//    library is split into packages:
//        java.awt     - older drawing toolkit: colors, fonts, shapes, keys
//        javax.swing  - the window toolkit built on top of awt (JFrame = a
//                       window, JPanel = a drawable area, Timer = repeat a task)
//    The "x" in javax just means "extension" - it ships with every JDK.
//
//  * Java is TYPED: every variable says what kind of thing it holds.
//        int score = 0;            (whole number)
//        double speed = 2.5;       (decimal number)
//        boolean alive = true;     (True/False, lowercase in Java)
//        String name = "Easy";     (text)
//    You can't later put a String into an int variable - the compiler stops you.
//
//  * Lines end with ; and blocks use { } instead of indentation.
//
//  * "public" = anyone can use it, "private" = only this class can use it.
//    "static" = belongs to the class itself, not to one object (like a plain
//    function in Python instead of a method).
//    "final" = can't be changed after it's set (a constant).
//
//  * Naming: I used snake_case for variables and methods (like your Python).
//    Class names stay in PascalCase (GamePanel, Player) because every Java
//    built-in class is named that way (JFrame, Color...), and it lets you tell
//    "this is a type" apart from "this is a variable" at a glance.
//    Constants (final values that never change) are UPPER_SNAKE_CASE.
//
//  * A handful of method names can NOT be snake_case: the ones Java itself calls
//    on our objects (paintComponent, keyPressed, main...). Java looks them up by
//    exact name, like CMU looks for onStep / onKeyPress.
//
//  HOW THE FILES FIT TOGETHER
//  --------------------------
//    DarkMoon        opens the window                         (this file)
//    GamePanel       the game loop: calls update + draw 60x a second
//    Screen          "a thing that can fill the window" (menu or game)
//    MenuScreen      main menu: pick difficulty + sub modes, see high scores
//    GameScreen      one run of the game (stages, spawning, death, victory)
//    RunSettings     what the player picked in the menu
//    Difficulty      one difficulty: song, stage times, DS windows, tuning
//    DifficultyList  ALL difficulties written out like the planning doc
//    StageInfo       one stage: start/end time + which obstacles can appear
//    DangerWindow    a "DS" (difficulty spike) time window
//    SubMode         the sub mode list (with descriptions and their numbers)
//    PlayerModifiers multipliers sub modes put on the player (jump, gravity...)
//    GameEffects     things an obstacle can ask the game to do (e.g. blackout)
//    Arena           where the roof and floor are (Shrinking Arena moves them)
//    DevMode         the developer code (menu only): unlock all, save nothing
//    ObstacleType    names of every obstacle in the planning doc
//    ObstacleSpawner builds obstacles for the current stage
//    Obstacle + its subclasses (PillarObstacle, GapObstacle, ...) - the hazards
//    Spikes          the spikes on the floor and roof
//    Player          the square you control
//    Theme / ClassicTheme  every color the game draws
//    Input, Controls, Audio, SaveData, Hud, Colors, Assets - helpers
// ============================================================================

package darkmoon;

import javax.swing.JFrame;          // JFrame = a desktop window with a title bar
import javax.swing.SwingUtilities;  // helpers for running code on Swing's thread

public final class DarkMoon {

    // "public static void main(String[] args)" is THE starting point of every
    // Java program. Java looks for exactly this name. (args = command line words,
    // we don't use them.) "void" means the method returns nothing.
    public static void main(String[] args) {

        // Swing is not thread-safe: all window work must happen on Swing's own
        // thread (the "Event Dispatch Thread"). invokeLater says "run this code
        // on that thread as soon as possible".
        //
        // "() -> { ... }" is a LAMBDA: a tiny unnamed function, exactly like
        // Python's lambda but allowed to have many lines.
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Dark Moon");   // "new" creates an object
            GamePanel panel = new GamePanel();

            // Closing the window ends the program.
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(panel);                // put our drawing area in the window
            if (is_web()) {
                // In the browser the "screen" is the web page: fill all of it,
                // with no title bar.
                frame.setUndecorated(true);
                frame.setBounds(new java.awt.Rectangle(java.awt.Toolkit.getDefaultToolkit().getScreenSize()));
            } else {
                frame.pack();                    // size the window to fit the panel
                frame.setLocationRelativeTo(null);  // null = center on the screen
            }
            frame.setVisible(true);          // windows start hidden; show it

            Audio.preload();                 // load death sounds in the background
            panel.set_screen(new MenuScreen(panel));   // start at the main menu
            panel.start();                   // start the 60 fps game loop
        });
    }

    /**
     * true when running in a web browser (see web/index.html, which passes
     * -Ddarkmoon.web=true). Boolean.getBoolean reads a "-D" setting.
     */
    public static boolean is_web() { return Boolean.getBoolean("darkmoon.web"); }

    // A "private constructor" means nobody can do "new DarkMoon()". This class
    // only exists to hold main().
    private DarkMoon() { }
}
