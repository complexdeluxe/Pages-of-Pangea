// ============================================================================
//  GamePanel.java  -  the game loop (CMU's hidden "run onStep 30x a second")
// ============================================================================
//  CMU ran onStep for you automatically. In Java we build that ourselves:
//    1. A Swing Timer wakes us up very often.
//    2. We measure how much real time passed and run update() once for every
//       1/60th of a second that passed ("fixed time step"). That way the game
//       runs at the same speed on a fast or slow computer.
//    3. Then we ask Swing to repaint, which calls paintComponent(), which asks
//       the current Screen to render().
//
//  All game numbers are in "world units": a 400 x 400 square, same as your
//  CMU canvas. paintComponent stretches that square to fit the window.
// ============================================================================

package darkmoon;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;          // quality settings (smooth edges)
import java.awt.Toolkit;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;      // "I want to hear about mouse events" (only the ones I pick)
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.AffineTransform;
import javax.swing.JPanel;               // JPanel = a blank area you can draw on
import javax.swing.Timer;                // Swing's repeating timer

// "extends JPanel" = INHERITANCE: GamePanel IS a JPanel (gets all its abilities)
// plus whatever we add. Same as Python's "class GamePanel(JPanel):".
public final class GamePanel extends JPanel {

    /** The CMU canvas was 400 x 400; every position in the game uses this size. */
    public static final int WORLD_SIZE = 400;

    /** Logic updates per second. */
    public static final int TICKS_PER_SECOND = 60;

    /**
     * The CMU game ran onStep 30 times a second, and all the original numbers
     * (gravity 4, jump 70/6, obstacle speeds...) are "per CMU step". We run 60
     * ticks a second, so each tick is half a CMU step. Multiply any "per step"
     * number by STEP to get "per tick". This keeps the original feel exactly.
     */
    public static final double STEP = 30.0 / TICKS_PER_SECOND;

    // 1 second = 1,000,000,000 nanoseconds. "L" makes it a long (big integer).
    private static final long TICK_NANOS = 1_000_000_000L / TICKS_PER_SECOND;

    private final Input input = new Input();
    private final Timer timer;
    private Screen screen;           // whatever is showing now (menu or game)
    private long last_time;
    private long time_owed;          // real time we still need to "spend" on ticks

    public GamePanel() {
        setPreferredSize(new Dimension(800, 800));   // starting window size
        setBackground(Color.BLACK);
        setFocusable(true);                  // a panel must have focus to get keys
        setFocusTraversalKeysEnabled(false); // let Tab etc. reach us as normal keys
        addKeyListener(input);               // send key events to our Input object

        // If you click another window, forget held keys (avoids "stuck" keys).
        // "new FocusAdapter() { ... }" creates a one-off unnamed class right here
        // that overrides one method. It's called an anonymous class.
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) { input.clear(); }
        });

        // Mouse: turn window pixels into 0-400 world units, then tell Input.
        // MouseAdapter has empty versions of every mouse method, so we only
        // override the ones we need. (Their names are Swing's, so camelCase.)
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();   // clicking the window gives it the keyboard too
                if (e.getButton() != MouseEvent.BUTTON1) return;   // left button only
                Point2D p = to_world(e.getX(), e.getY());
                input.mouse_clicked(p.getX(), p.getY());
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Point2D p = to_world(e.getX(), e.getY());
                input.mouse_moved(p.getX(), p.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) { input.mouse_moved(-1, -1); }
        };
        addMouseListener(mouse);         // clicks, enter/exit
        addMouseMotionListener(mouse);   // movement

        // Timer(1 ms, what_to_do). "e -> loop()" is a lambda that ignores its input.
        timer = new Timer(1, e -> loop());
        timer.setCoalesce(true);   // if we fall behind, merge missed wake-ups
    }

    public void start() {
        requestFocusInWindow();
        reset_clock();
        timer.start();
    }

    /** Call after anything that freezes the game (like a dialog) so it doesn't jump ahead. */
    public void reset_clock() {
        last_time = System.nanoTime();
        time_owed = 0;
    }

    /** Switch to another screen (menu -> game, game -> menu). */
    public void set_screen(Screen next) {
        if (screen != null) screen.on_hide();
        screen = next;
        input.clear();
        if (screen != null) screen.on_show();
        reset_clock();
    }

    private void loop() {
        long now = System.nanoTime();
        time_owed += now - last_time;
        last_time = now;
        // If the computer froze for a while, don't try to catch up hundreds of ticks.
        if (time_owed > TICK_NANOS * 15) time_owed = TICK_NANOS * 15;

        boolean ticked = false;
        while (time_owed >= TICK_NANOS) {
            Screen current = screen;
            if (current != null) current.update(input);
            input.end_tick();
            time_owed -= TICK_NANOS;
            ticked = true;
        }
        if (ticked) {
            repaint();                          // ask Swing to call paintComponent soon
            Toolkit.getDefaultToolkit().sync(); // smoother animation on Linux
        }
    }

    /** The same "fit the 400x400 world in the window" math that paintComponent uses. */
    private AffineTransform world_transform() {
        double scale = Math.min(getWidth(), getHeight()) / (double) WORLD_SIZE;
        double offset_x = (getWidth() - WORLD_SIZE * scale) / 2;
        double offset_y = (getHeight() - WORLD_SIZE * scale) / 2;
        AffineTransform t = new AffineTransform();
        t.translate(offset_x, offset_y);
        t.scale(scale, scale);
        return t;
    }

    /** Window pixel -> world units: run the transform backwards (undo the offset, undo the scale). */
    private Point2D to_world(int px, int py) {
        AffineTransform t = world_transform();
        double scale = t.getScaleX();
        return new Point2D.Double((px - t.getTranslateX()) / scale, (py - t.getTranslateY()) / scale);
    }

    // Swing calls paintComponent whenever the panel needs drawing. The name is
    // fixed by Swing (we're overriding JPanel's version), so it stays camelCase.
    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);   // "super" = run JPanel's own version first (clears it)

        // Graphics is the old drawing API; Graphics2D has more features. The
        // object is really a Graphics2D, so we CAST it: "(Graphics2D) g0".
        // .create() makes a copy so our settings don't leak out.
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        // Fit the 400x400 world into the window, centered, keeping it square.
        g.transform(world_transform());                      // from now on, draw in 0-400 units
        g.clipRect(0, 0, WORLD_SIZE, WORLD_SIZE);   // nothing draws outside the square

        if (screen != null) screen.render(g);
        g.dispose();                          // free the copy
    }
}
