// ============================================================================
//  Player.java  -  the square you control
// ============================================================================
//  Movement is the same as the original Create Task (numbers are "per CMU step",
//  multiplied by GamePanel.STEP to get "per tick"):
//    * hold left/right: move (stage + 5) px a step
//    * jump: hop 10 px, then rise until 70 px above where you jumped.
//      You can jump again in the air as often as you like.
//    * hold fast fall: gravity doubles (4 -> 8) and cancels a jump
//    * dash: teleport 85 px the way you last moved, with a short burst of
//      invincibility ("i-frames") and a trail of afterimages
//
//  On top of that:
//    * PlayerModifiers (from sub modes + Dark Moon) scale gravity, jump, dash...
//    * gravity_dir: 1 = normal, -1 = upside down
//    * fields (Inverse / Slow / Speed / Dark Aura) set flags on the player
//      while you're inside them; update() reads them on the next tick
//    * chains: 50% slower + dragged toward the chain for 1 second
//    * push_out_of(): boulders are solid
//    * a short position history, so a Shadow Clone can copy you 2 s later
// ============================================================================

package darkmoon;

import java.awt.AlphaComposite;          // controls see-through drawing
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;        // a rectangle with decimal x, y, width, height
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class Player {
    // ---- constants from the original game ----
    public static final double SIZE = 20;
    public static final double JUMP_HEIGHT = 70;
    public static final double DASH_LENGTH = 85;
    public static final double GRAVITY = 4;
    public static final int DASH_IFRAMES = 10;            // CMU steps (1/3 second)
    public static final int ENDGAME_EXTRA_IFRAMES = 5;    // "app.og_iframes += 5"

    // ---- newer constants ----
    public static final double CHAIN_SLOW = 0.5;          // 50% slower
    public static final double CHAIN_SECONDS = 1.0;       // how long a chain holds you
    public static final double CHAIN_DRAG_SPEED = 3;      // px per CMU step toward the anchor
    public static final double SLOW_FIELD = 0.5;
    public static final double SPEED_FIELD = 1.5;
    /** How many ticks of past positions we remember (for the Shadow Clone). */
    public static final int HISTORY_TICKS = GamePanel.TICKS_PER_SECOND * 3;

    public final int index;          // 0 = player one, 1 = player two
    public final Controls controls;

    // Package-private fields (no public/private word): any class in the
    // "darkmoon" package can read/write them. GameScreen uses a few of these.
    double x, y;                     // top-left corner
    boolean alive = true;
    boolean jumping;
    double jump_dest;
    boolean moving_left, moving_right;   // the last direction moved (dash uses it)
    boolean fast_falling;
    boolean endgame;                 // last 2 stages: longer i-frames + blue trail
    boolean ghost;                   // Practice mode: can't die (deaths are counted instead)
    boolean survived;                // made it to the end (keeps normal colors)
    double opacity = 100;

    /** Current gravity: 1 = normal, -1 = upside down. */
    int gravity_dir = 1;
    // Flags set by fields during the tick; read (and cleared) by the next update().
    boolean in_inverse_field, in_slow_field, in_speed_field, touched_dark_aura;
    private boolean was_in_slow, was_in_speed;

    /** True for the one tick right after a dash (GameScreen reacts to it). */
    boolean dashed_this_tick;

    private double i_frame_ticks;    // > 0 means invincible
    private double slow_ticks;       // > 0 means a chain has you
    private double drag_x, drag_y;   // where the chain is pulling you
    private double drag_speed;
    private double dash_cooldown_ticks;

    // Position history: a "ring buffer" = an array we keep writing around in a circle.
    private final double[] history_x = new double[HISTORY_TICKS];
    private final double[] history_y = new double[HISTORY_TICKS];
    private int history_next = 0;
    private int history_count = 0;

    private final List<Afterimage> afterimages = new ArrayList<>();
    private static final Random RNG = new Random();

    public Player(int index, Controls controls, double start_x, double start_y) {
        this.index = index;
        this.controls = controls;
        this.x = start_x;
        this.y = start_y;
    }

    public boolean is_alive() { return alive; }
    public boolean is_invincible() { return i_frame_ticks > 0; }
    public boolean is_chained() { return slow_ticks > 0; }
    public double center_x() { return x + SIZE / 2; }
    public double center_y() { return y + SIZE / 2; }
    public double dash_cooldown_left() { return dash_cooldown_ticks / GamePanel.TICKS_PER_SECOND; }

    /** The player's hitbox. */
    public Rectangle2D.Double bounds() { return new Rectangle2D.Double(x, y, SIZE, SIZE); }

    /**
     * Where the player was "ticks_ago" ticks ago (top-left x, y), or null if we
     * don't remember that far back. Returns a 2-item array {x, y}.
     */
    public double[] position_ticks_ago(int ticks_ago) {
        if (ticks_ago >= history_count) return null;
        int i = (history_next - 1 - ticks_ago + HISTORY_TICKS * 2) % HISTORY_TICKS;
        return new double[] {history_x[i], history_y[i]};
    }

    /**
     * One tick of input + physics. Mirrors onKeyPress + onKeyHold + the player
     * part of onStep from the original.
     */
    public void update(Input input, int stage, PlayerModifiers mods) {
        update_afterimages();
        dashed_this_tick = false;
        if (!alive) return;

        double step = GamePanel.STEP;
        double roof = Arena.roof;
        double floor = Arena.floor;

        // ---- read the field flags from last tick, then clear them ----
        gravity_dir = mods.base_gravity_dir * (in_inverse_field ? -1 : 1);
        was_in_slow = in_slow_field;
        was_in_speed = in_speed_field;
        in_inverse_field = false;
        in_slow_field = false;
        in_speed_field = false;

        // How fast everything is for you right now (chains/fields).
        double pace = 1.0;
        if (is_chained() || was_in_slow) pace *= CHAIN_SLOW;
        if (was_in_speed) pace *= SPEED_FIELD;

        // ---------- onKeyPress ----------
        if (input.was_pressed(controls.jump)) {
            y -= 10 * gravity_dir;                       // the little hop
            jumping = true;
            jump_dest = center_y() - JUMP_HEIGHT * mods.jump_height * Math.min(1, pace) * gravity_dir;
        }
        if (input.was_pressed(controls.dash) && dash_cooldown_ticks <= 0) {
            double length = DASH_LENGTH * mods.dash_length * Math.min(1, pace);
            if (moving_right) dash(length, mods);
            else if (moving_left) dash(-length, mods);
        }
        if (dash_cooldown_ticks > 0) dash_cooldown_ticks--;

        // ---------- onKeyHold ----------
        double speed = (stage + 5) * pace;               // player.movement_speed = app.stage + 5
        boolean left = input.is_held(controls.left);
        boolean right = input.is_held(controls.right);
        if (left) {
            x -= speed * step;
            moving_left = true;
            moving_right = false;
        }
        if (right) {
            x += speed * step;
            moving_right = true;
            moving_left = false;
        }
        if (left && right) {        // both held: stand still, no dash direction
            moving_left = false;
            moving_right = false;
        }
        fast_falling = input.is_held(controls.fast_fall);
        double gravity = GRAVITY * mods.gravity;
        if (fast_falling) {
            gravity += GRAVITY * mods.gravity * mods.fast_fall;   // normally doubles it
            jumping = false;
        }

        // ---------- wind ----------
        x += mods.wind * step;

        // ---------- onStep: ceiling, gravity, jump ----------
        // "ground" is where gravity pulls you, "sky" is the other bar.
        double ground_y = gravity_dir == 1 ? floor - SIZE : roof;
        double sky_y = gravity_dir == 1 ? roof : floor - SIZE;

        if ((gravity_dir == 1 && y < sky_y) || (gravity_dir == -1 && y > sky_y)) {
            y = sky_y;               // bonked the far bar: the jump ends
            jumping = false;
        }
        if (gravity_dir == 1 && y < ground_y) y = Math.min(ground_y, y + gravity * step);
        if (gravity_dir == -1 && y > ground_y) y = Math.max(ground_y, y - gravity * step);

        // Rising: move JUMP_HEIGHT/6 per step until we pass jump_dest.
        if (jumping) {
            boolean still_rising = gravity_dir == 1 ? center_y() >= jump_dest : center_y() <= jump_dest;
            if (still_rising) y -= JUMP_HEIGHT / 6 * step * Math.max(0.5, Math.min(1.5, pace)) * gravity_dir;
            else jumping = false;
        }

        // ---------- chain drag ----------
        if (slow_ticks > 0) {
            slow_ticks--;
            double dx = drag_x - center_x();
            double dy = drag_y - center_y();
            double dist = Math.hypot(dx, dy);           // sqrt(dx*dx + dy*dy)
            double pull = drag_speed * step;
            if (dist > pull) {
                x += dx / dist * pull;
                y += dy / dist * pull;
            }
        }
        y = Math.max(roof, Math.min(floor - SIZE, y));   // never inside the bars

        if (i_frame_ticks > 0) i_frame_ticks--;
        record_history();
    }

    private void record_history() {
        history_x[history_next] = x;
        history_y[history_next] = y;
        history_next = (history_next + 1) % HISTORY_TICKS;
        history_count = Math.min(HISTORY_TICKS, history_count + 1);
    }

    private void dash(double length, PlayerModifiers mods) {
        x += length;
        dashed_this_tick = true;
        dash_cooldown_ticks = mods.dash_cooldown * GamePanel.TICKS_PER_SECOND;
        // 6 afterimages spread back along the dash, each more see-through.
        for (int i = 0; i < 6; i++) {
            double size = SIZE / 1.5;
            double ax = x - (length / 6) * i;
            double ay = center_y() - size / 2;
            double angle = endgame ? RNG.nextInt(361) : 0;   // spinning trail in the endgame
            afterimages.add(new Afterimage(ax, ay, size, 90 - 10 * i, angle, endgame));
        }
        // Like the original: a dash only starts i-frames if they aren't running.
        if (i_frame_ticks <= 0) {
            int steps = DASH_IFRAMES + (endgame ? ENDGAME_EXTRA_IFRAMES : 0);
            i_frame_ticks = steps * mods.i_frames / GamePanel.STEP;   // CMU steps -> ticks
        }
    }

    /** A chain grabbed us: slow down and get dragged toward (anchor_x, anchor_y). */
    public void grab_by_chain(double anchor_x, double anchor_y, double duration_multiplier, double drag_multiplier) {
        slow_ticks = CHAIN_SECONDS * duration_multiplier * GamePanel.TICKS_PER_SECOND;
        drag_speed = CHAIN_DRAG_SPEED * drag_multiplier;
        drag_x = anchor_x;
        drag_y = anchor_y;
        jumping = false;
    }

    /** The chain moved: keep pulling toward its new position. */
    public void set_drag_point(double anchor_x, double anchor_y) {
        drag_x = anchor_x;
        drag_y = anchor_y;
    }

    /**
     * Flip the player left <-> right across the screen (Mirror sub mode).
     * GameScreen calls this before AND after a mirrored obstacle checks the
     * player: flipping twice puts everything back where it was.
     */
    void mirror() {
        x = GamePanel.WORLD_SIZE - x - SIZE;
        drag_x = GamePanel.WORLD_SIZE - drag_x;   // a chain's pull point flips too
    }

    /**
     * Push the player out of a solid rectangle (a boulder) by the shortest way.
     * Returns true if we ended up STANDING on it (pushed against gravity).
     */
    public boolean push_out_of(Rectangle2D solid) {
        Rectangle2D.Double me = bounds();
        if (!me.intersects(solid)) return false;
        // How far we'd have to move each way to get out:
        double push_left = me.getMaxX() - solid.getMinX();
        double push_right = solid.getMaxX() - me.getMinX();
        double push_up = me.getMaxY() - solid.getMinY();
        double push_down = solid.getMaxY() - me.getMinY();
        if (Math.min(push_left, push_right) < Math.min(push_up, push_down)) {
            x += push_left < push_right ? -push_left : push_right;
            return false;
        }
        boolean going_up = push_up < push_down;
        y += going_up ? -push_up : push_down;
        // Pushed toward the sky = we're standing on it. Pushed toward the ground = bonk.
        boolean standing = (gravity_dir == 1 && going_up) || (gravity_dir == -1 && !going_up);
        if (!standing) jumping = false;
        return standing;
    }

    void die() {
        alive = false;
        jumping = false;
        fast_falling = false;
        slow_ticks = 0;
    }

    private void update_afterimages() {
        // An Iterator lets us remove items from a list WHILE looping over it.
        for (Iterator<Afterimage> it = afterimages.iterator(); it.hasNext(); ) {
            Afterimage a = it.next();
            a.opacity -= 10 * GamePanel.STEP;
            if (a.opacity <= 0) it.remove();
        }
    }

    public Theme.PlayerLook look() {
        if (!alive) return survived ? Theme.PlayerLook.NORMAL : Theme.PlayerLook.DEAD;
        if (is_chained() || was_in_slow) return Theme.PlayerLook.SLOWED;
        if (fast_falling) return Theme.PlayerLook.FAST_FALL;
        if (jumping) return Theme.PlayerLook.JUMPING;
        return Theme.PlayerLook.NORMAL;
    }

    /** Normal drawing. */
    public void draw(Graphics2D g0, Theme theme) {
        for (Afterimage a : afterimages) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setComposite(AlphaComposite.SrcOver.derive((float) (a.opacity / 100)));   // see-through
            if (a.angle != 0) {
                g.transform(AffineTransform.getRotateInstance(Math.toRadians(a.angle),
                        a.x + a.size / 2, a.y + a.size / 2));
            }
            g.setPaint(theme.afterimage(a.endgame, a.x, a.y, a.size));
            g.fill(new Rectangle2D.Double(a.x, a.y, a.size, a.size));
            g.dispose();
        }
        if (opacity <= 0) return;

        Graphics2D g = (Graphics2D) g0.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float) Math.min(1, opacity / 100)));

        // taut chain while being dragged
        if (alive && is_chained()) {
            g.setColor(theme.chain_color());
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {4f, 3f}, 0f));
            g.draw(new Line2D.Double(drag_x, drag_y, center_x(), center_y()));
        }

        Theme.PlayerLook look = look();
        g.setColor(theme.player_fill(index, look));
        g.fill(bounds());
        g.setStroke(new BasicStroke(2f));
        g.setColor(alive && is_invincible() ? theme.invincible_border() : theme.player_border(index, look));
        g.draw(new Rectangle2D.Double(x + 1, y + 1, SIZE - 2, SIZE - 2));
        // A little arrow when gravity is flipped, so you know why you're falling up.
        if (alive && gravity_dir == -1) {
            g.setColor(theme.inverse_field_color());
            Path2D.Double arrow = new Path2D.Double();
            arrow.moveTo(center_x() - 5, center_y() + 3);
            arrow.lineTo(center_x(), center_y() - 4);
            arrow.lineTo(center_x() + 5, center_y() + 3);
            g.draw(arrow);
        }
        g.dispose();
    }

    /** Blackout / Spotlight drawing: just an outline of the square. */
    public void draw_outline(Graphics2D g, Color color) {
        if (opacity <= 0) return;
        g.setColor(Colors.with_opacity(color, opacity));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(bounds());
    }

    /** One fading square of the dash trail. A small class only Player uses. */
    private static final class Afterimage {
        final double x, y, size, angle;
        final boolean endgame;
        double opacity;

        Afterimage(double x, double y, double size, double opacity, double angle, boolean endgame) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.opacity = opacity;
            this.angle = angle;
            this.endgame = endgame;
        }
    }
}
