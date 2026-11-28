// ============================================================================
//  MenuScreen.java  -  the main menu
// ============================================================================
//  Pick a difficulty, Practice on/off, switch sub modes on/off, see your high
//  score, play. Works with the keyboard OR the mouse:
//
//      W / S  or  Up / Down      move up and down
//      A / D  or  Left / Right   change difficulty / move between the 2 columns
//      Space / Enter             toggle the thing you're on / start the game
//      Mouse                     hover to select, click to toggle or play
//                                (click the left/right half of Difficulty to go back/forward)
//      Esc                       quit the game
//
//  The row of buttons under Infernal picks sub modes for you at random:
//  Expert = 5, Master = 10, Legendary = 15. The "+" versions always include
//  at least one "plus" (extra-hard) sub mode. Clear turns them all off.
//
//  Eternity is locked until you clear Hard (Dev Mode unlocks it). With Infernal
//  on, Eternity becomes Masochist. Your picks are remembered while the game is
//  open (static fields).
//
//  DEV MODE: hold | and ~ together (Shift+\ and Shift+`) HERE in the menu and
//  type the code into the popup. It can't be turned on during a run.
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Area;              // lets us cut one shape out of another (the crescent moon)
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import javax.swing.JOptionPane;         // Swing's ready-made popup boxes
import javax.swing.SwingUtilities;

public class MenuScreen implements Screen {

    // "static" = shared by every MenuScreen, so your choices survive going
    // into a game and back.
    private static int selected_difficulty = 0;
    private static final EnumSet<SubMode> chosen_sub_modes = EnumSet.noneOf(SubMode.class);
    private static boolean infernal = false;
    private static boolean practice = false;
    private static int cursor = 0;
    private static boolean dialog_open = false;   // the dev mode popup is showing

    /** What kind of thing a menu item is. */
    private enum Kind { DIFFICULTY, PRACTICE, SUB_MODE, INFERNAL, PRESET, PLAY }

    /** The random-pick buttons: their label, how many sub modes, and whether it's a "+" one. */
    private static final String[] PRESET_NAMES = {"Expert", "Expert+", "Master", "Master+", "Legendary", "Legend.+", "Clear"};
    private static final int[] PRESET_COUNTS = {5, 5, 10, 10, 15, 15, 0};
    private static final boolean[] PRESET_PLUS = {false, true, false, true, false, true, false};

    /**
     * One clickable thing in the menu: what it is, and the box it's drawn in
     * (the same box is used for mouse clicks). A "record" is a tiny class
     * whose fields are set once in the constructor; Java writes the
     * constructor and the getters (kind(), box(), mode()) for us.
     */
    private record Item(Kind kind, Rectangle2D box, SubMode mode, int preset) {
        // A second, shorter constructor for items that aren't preset buttons.
        // "this(...)" calls the main constructor with preset = -1 (none).
        Item(Kind kind, Rectangle2D box, SubMode mode) { this(kind, box, mode, -1); }
    }

    private final GamePanel panel;
    private final Theme theme = new ClassicTheme();
    private final List<Difficulty> choices = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();
    private long ticks;
    private double last_mouse_x = -1, last_mouse_y = -1;
    private final Random rng = new Random();
    private String notice = "";
    private double notice_opacity = 0;

    // ---- layout (world units) ----
    private static final double GRID_TOP = 140, GRID_ROW = 14;

    public MenuScreen(GamePanel panel) {
        this.panel = panel;
        for (Difficulty d : DifficultyList.ALL) {
            if (!d.hidden) choices.add(d);   // Masochist is hidden (it's Eternity + Infernal)
        }
        // Build the items top to bottom. Their boxes decide where they're drawn.
        items.add(new Item(Kind.DIFFICULTY, new Rectangle2D.Double(60, 92, 280, 18), null));
        items.add(new Item(Kind.PRACTICE, new Rectangle2D.Double(60, 114, 280, 18), null));
        SubMode[] modes = SubMode.values();
        int rows = (modes.length + 1) / 2;   // 2 columns, rounded up
        for (int i = 0; i < modes.length; i++) {
            int column = i / rows, row = i % rows;   // fill the left column first, then the right
            double x = column == 0 ? 22 : 202;
            items.add(new Item(Kind.SUB_MODE, new Rectangle2D.Double(x, GRID_TOP + row * GRID_ROW, 176, GRID_ROW - 1), modes[i]));
        }
        double after_grid = GRID_TOP + rows * GRID_ROW + 4;
        items.add(new Item(Kind.INFERNAL, new Rectangle2D.Double(60, after_grid, 280, 16), null));
        // The random-pick buttons, side by side.
        double button_w = 376.0 / PRESET_NAMES.length;
        for (int i = 0; i < PRESET_NAMES.length; i++) {
            items.add(new Item(Kind.PRESET, new Rectangle2D.Double(12 + i * button_w + 1, after_grid + 19, button_w - 2, 14), null, i));
        }
        items.add(new Item(Kind.PLAY, new Rectangle2D.Double(140, after_grid + 36, 120, 18), null));
        if (cursor >= items.size()) cursor = 0;
    }

    private Difficulty chosen() { return choices.get(selected_difficulty); }

    private RunSettings settings() { return new RunSettings(chosen(), chosen_sub_modes, infernal, practice); }

    private boolean is_unlocked(Difficulty d) {
        return DevMode.is_active() || d.unlock_requires == null || SaveData.is_cleared(d.unlock_requires);
    }

    // ------------------------------------------------------------------ update

    @Override
    public void update(Input in) {
        ticks++;
        notice_opacity = Math.max(0, notice_opacity - 0.6);
        if (dialog_open) return;   // the popup has the keyboard right now

        // ---- keyboard ----
        if (in.was_pressed(KeyEvent.VK_W) || in.was_pressed(KeyEvent.VK_UP)) move_vertically(-1);
        if (in.was_pressed(KeyEvent.VK_S) || in.was_pressed(KeyEvent.VK_DOWN)) move_vertically(1);
        boolean left = in.was_pressed(KeyEvent.VK_A) || in.was_pressed(KeyEvent.VK_LEFT);
        boolean right = in.was_pressed(KeyEvent.VK_D) || in.was_pressed(KeyEvent.VK_RIGHT);
        Item current = items.get(cursor);
        if (current.kind() == Kind.DIFFICULTY) {
            if (left) change_difficulty(-1);
            if (right) change_difficulty(1);
        } else if (current.kind() == Kind.SUB_MODE && (left || right)) {
            move_sideways(left ? -1 : 1);
        }
        if (in.was_pressed(KeyEvent.VK_SPACE) || in.was_pressed(KeyEvent.VK_ENTER)) activate(items.get(cursor), 0);

        // ---- mouse ----
        // Hovering selects, but only when the mouse actually moved, so it
        // doesn't fight with the keyboard.
        if (in.mouse_x() != last_mouse_x || in.mouse_y() != last_mouse_y) {
            last_mouse_x = in.mouse_x();
            last_mouse_y = in.mouse_y();
            int hovered = item_at(last_mouse_x, last_mouse_y);
            if (hovered >= 0) cursor = hovered;
        }
        if (in.was_clicked()) {
            int clicked = item_at(in.click_x(), in.click_y());
            if (clicked >= 0) {
                cursor = clicked;
                Item item = items.get(clicked);
                // For Difficulty: clicking the left half goes back, the right half goes forward.
                int side = in.click_x() < item.box().getCenterX() ? -1 : 1;
                activate(item, side);
            }
        }

        // ---- dev mode: hold | and ~ at the same time ----
        if (!DevMode.is_active() && in.is_held(KeyEvent.VK_BACK_SLASH) && in.is_held(KeyEvent.VK_BACK_QUOTE)) {
            ask_for_dev_code();
        }

        // Esc quits the program (not in a web browser: there you just close the tab).
        if (in.was_pressed(KeyEvent.VK_ESCAPE) && !DarkMoon.is_web()) System.exit(0);
    }

    /** The item under a point, or -1 if none. */
    private int item_at(double x, double y) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).box().contains(x, y)) return i;
        }
        return -1;
    }

    /**
     * Up/down: go to the nearest row above/below, then pick the item in that
     * row closest to us left-to-right (so the 2 columns work naturally).
     */
    private void move_vertically(int dir) {
        Rectangle2D here = items.get(cursor).box();
        int best = -1;
        double best_dy = Double.MAX_VALUE, best_dx = Double.MAX_VALUE;
        for (int i = 0; i < items.size(); i++) {
            Rectangle2D b = items.get(i).box();
            double dy = (b.getCenterY() - here.getCenterY()) * dir;   // > 0 = in the direction we're going
            if (dy < 1) continue;
            double dx = Math.abs(b.getCenterX() - here.getCenterX());
            if (dy < best_dy - 1 || (Math.abs(dy - best_dy) <= 1 && dx < best_dx)) {
                best = i;
                best_dy = dy;
                best_dx = dx;
            }
        }
        if (best >= 0) cursor = best;
        else move_wrap(dir);
    }

    /** Off the top -> go to the bottom (Play); off the bottom -> go to the top. */
    private void move_wrap(int dir) { cursor = dir > 0 ? 0 : items.size() - 1; }

    /** Left/right inside the sub mode grid: jump to the other column, same row. */
    private void move_sideways(int dir) {
        Rectangle2D here = items.get(cursor).box();
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            Rectangle2D b = it.box();
            if (it.kind() == Kind.SUB_MODE && Math.abs(b.getCenterY() - here.getCenterY()) < 1
                    && (b.getCenterX() - here.getCenterX()) * dir > 0) {
                cursor = i;
                return;
            }
        }
    }

    private void change_difficulty(int dir) {
        selected_difficulty = (selected_difficulty + choices.size() + dir) % choices.size();
    }

    /** Space/Enter/click on an item. side = -1/+1 for a mouse click's half, 0 for the keyboard. */
    private void activate(Item item, int side) {
        switch (item.kind()) {
            case DIFFICULTY -> {
                if (side != 0) change_difficulty(side);
                else start_game();
            }
            case PRACTICE -> practice = !practice;
            case SUB_MODE -> {
                if (infernal) return;   // Infernal already turns them all on
                if (chosen_sub_modes.contains(item.mode())) chosen_sub_modes.remove(item.mode());
                else chosen_sub_modes.add(item.mode());
            }
            case INFERNAL -> infernal = !infernal;
            case PRESET -> pick_random(PRESET_COUNTS[item.preset()], PRESET_PLUS[item.preset()]);
            case PLAY -> start_game();
        }
    }

    /**
     * Turns on "count" random sub modes (and turns Infernal off).
     * plus = false: only normal sub modes, so you get exactly Expert/Master/Legendary.
     * plus = true:  at least one plus sub mode, so you get the "+" tier.
     * Heavy and Featherweight are never picked together (they'd cancel out).
     */
    private void pick_random(int count, boolean plus) {
        infernal = false;
        chosen_sub_modes.clear();
        List<SubMode> normal = new ArrayList<>();
        List<SubMode> pluses = new ArrayList<>();
        for (SubMode m : SubMode.values()) {
            if (m.plus) pluses.add(m);
            else normal.add(m);
        }
        // Collections.shuffle = random.shuffle(list) in Python.
        Collections.shuffle(normal, rng);
        Collections.shuffle(pluses, rng);
        List<SubMode> candidates = new ArrayList<>();
        if (plus) {
            chosen_sub_modes.add(pluses.remove(0));   // guarantee one plus sub mode
            candidates.addAll(pluses);
        }
        candidates.addAll(normal);
        Collections.shuffle(candidates, rng);
        for (SubMode m : candidates) {
            if (chosen_sub_modes.size() >= count) break;
            boolean clashes = (m == SubMode.HEAVY && chosen_sub_modes.contains(SubMode.FEATHERWEIGHT))
                    || (m == SubMode.FEATHERWEIGHT && chosen_sub_modes.contains(SubMode.HEAVY));
            if (!clashes) chosen_sub_modes.add(m);
        }
        if (count > 0) show_notice(settings().tier() + ": " + chosen_sub_modes.size() + " random sub modes");
    }

    private void start_game() {
        if (is_unlocked(chosen())) panel.set_screen(new GameScreen(panel, settings()));
    }

    /**
     * Shows a popup asking for the dev code.
     * SwingUtilities.invokeLater(...) = "run this a moment from now, on Swing's
     * thread". JOptionPane blocks until you press OK, so we don't do it right
     * in the middle of a game tick.
     */
    private void ask_for_dev_code() {
        dialog_open = true;
        SwingUtilities.invokeLater(() -> {
            // showInputDialog = a box with a text field. It returns what was
            // typed, or null if you pressed Cancel.
            String typed = JOptionPane.showInputDialog(panel, "Enter the code:", "Dark Moon", JOptionPane.PLAIN_MESSAGE);
            if (typed != null) {
                if (DevMode.try_activate(typed.trim())) show_notice("DEV MODE ON: everything unlocked, nothing saved");
                else show_notice("Wrong code.");
            }
            dialog_open = false;
            panel.reset_clock();   // the popup froze time; don't let the game jump ahead
            panel.requestFocusInWindow();
        });
    }

    private void show_notice(String text) {
        notice = text;
        notice_opacity = 100;
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(Graphics2D g) {
        g.setPaint(theme.background(1, 0));
        g.fillRect(0, 0, 400, 400);
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRect(0, 0, 400, 400);

        draw_moon(g, 120, 50);
        Color text = theme.text();
        Hud.draw_text(g, "DARK MOON", 215, 52, Assets.font(Font.BOLD, 30), text, 100);
        if (DevMode.is_active()) {
            Hud.draw_text(g, "DEV MODE", 355, 14, Assets.font(Font.BOLD, 10), Colors.get("salmon"), 100);
        }

        RunSettings s = settings();
        // Tier + score bonus under the title (hidden while a notice is showing there).
        if (notice_opacity <= 0) {
            String tier = s.tier();
            String line = (tier.isEmpty() ? "" : tier + "   ") + String.format("Score x%.1f", s.score_multiplier());
            Color tier_color = infernal ? Colors.get("tomato") : Colors.get("gold");
            Hud.draw_text(g, line, 200, 80, Assets.font(Font.PLAIN, 10), tier_color, 90);
        }
        for (int i = 0; i < items.size(); i++) draw_item(g, items.get(i), i == cursor, s);

        // ---- info box at the bottom ----
        double box_top = items.get(items.size() - 1).box().getMaxY() + 6;
        Rectangle2D box = new Rectangle2D.Double(12, box_top, 376, 396 - box_top);
        g.setColor(new Color(0, 0, 0, 170));
        g.fill(box);
        g.setColor(Colors.get("dimGray"));
        g.setStroke(new BasicStroke(1f));
        g.draw(box);
        Font small = Assets.font(Font.PLAIN, 9);
        Hud.draw_text(g, describe_cursor(), 200, box_top + 9, small, text, 90);
        String best;
        if (practice) best = "Practice: you can't die, nothing is saved";
        else if (DevMode.is_active()) best = "Dev mode: nothing is saved";
        else best = "Best (" + s.label_with_sub_modes() + "): " + SaveData.best_score(s.save_key());
        Hud.draw_text(g, shorten(best, 70), 200, box_top + 20, Assets.font(Font.PLAIN, 10), Colors.get("gold"), 100);
        Hud.draw_text(g, "W/S A/D move   Space toggle   Enter play   Mouse: click   Esc quit",
                200, box_top + 31, Assets.font(Font.PLAIN, 7), text, 60);

        if (notice_opacity > 0) {
            Hud.draw_text(g, notice, 200, 80, Assets.font(Font.PLAIN, 10), Colors.get("salmon"), notice_opacity);
        }
    }

    private void draw_item(Graphics2D g, Item item, boolean selected, RunSettings s) {
        Rectangle2D b = item.box();
        Color color = selected ? Colors.get("gold") : theme.text();
        if (selected) {
            g.setColor(new Color(255, 255, 255, 28));
            g.fill(b);
        }
        double y = b.getCenterY();
        Font font = Assets.font(Font.PLAIN, 11);
        switch (item.kind()) {
            case DIFFICULTY -> {
                String name = is_unlocked(chosen()) ? s.difficulty().display_name : "Locked";
                Hud.draw_text(g, "Difficulty", b.getX() + 60, y, font, color, 100);
                Hud.draw_text(g, "<  " + name + "  >", b.getX() + 205, y, font, color, 100);
            }
            case PRACTICE -> {
                Hud.draw_text(g, "Practice (can't die)", b.getX() + 60, y, font, color, 100);
                Hud.draw_text(g, practice ? "[ ON ]" : "[ off ]", b.getX() + 205, y, font, color, 100);
            }
            case SUB_MODE -> {
                boolean on = infernal || chosen_sub_modes.contains(item.mode());
                Font sub = Assets.font(Font.PLAIN, 9);
                // A small check box, then the name.
                Rectangle2D check = new Rectangle2D.Double(b.getX() + 4, y - 4, 8, 8);
                g.setStroke(new BasicStroke(1f));
                g.setColor(color);
                g.draw(check);
                if (on) g.fill(new Rectangle2D.Double(b.getX() + 6, y - 2, 4, 4));
                Color name_color = on ? color : Colors.with_opacity(color, 70);
                // Infernal makes some sub modes stronger: show those in red.
                if (infernal && item.mode().has_infernal_buff()) name_color = Colors.get("tomato");
                Hud.draw_text_left(g, item.mode().display_name, b.getX() + 17, y, sub, name_color, 100);
            }
            case INFERNAL -> {
                Hud.draw_text(g, "Infernal (all sub modes)", b.getX() + 60, y, font, color, 100);
                Hud.draw_text(g, infernal ? "[ ON ]" : "[ off ]", b.getX() + 205, y, font, color, 100);
            }
            case PRESET -> {
                g.setStroke(new BasicStroke(1f));
                g.setColor(Colors.with_opacity(color, 60));
                g.draw(b);
                Color label = PRESET_PLUS[item.preset()] ? Colors.get("salmon") : color;
                Hud.draw_text(g, PRESET_NAMES[item.preset()], b.getCenterX(), y, Assets.font(Font.PLAIN, 8), label, 100);
            }
            case PLAY -> Hud.draw_text(g, is_unlocked(chosen()) ? "PLAY" : "LOCKED", b.getCenterX(), y,
                    Assets.font(Font.PLAIN, 16), color, 100);
        }
    }

    /** The help text for whatever the cursor is on. */
    private String describe_cursor() {
        Item item = items.get(cursor);
        return switch (item.kind()) {
            case DIFFICULTY, PLAY -> {
                Difficulty d = settings().difficulty();
                if (!is_unlocked(chosen())) yield "Clear Hard to unlock " + chosen().display_name + ".";
                String info = d.max_stage() + " stages, " + Hud.format_time(d.victory_seconds) + " long.";
                if (d == DifficultyList.MASOCHIST) info = "The original. " + info;
                else if (d == DifficultyList.ETERNITY) info += " Turn on Infernal for Masochist...";
                yield info;
            }
            case PRACTICE -> "Touching things counts a death instead of ending the run. No scores saved.";
            case INFERNAL -> "Every sub mode at once, score x5. Red sub modes get stronger.";
            case PRESET -> PRESET_COUNTS[item.preset()] == 0 ? "Turn every sub mode off."
                    : "Turn on " + PRESET_COUNTS[item.preset()] + " random sub modes"
                      + (PRESET_PLUS[item.preset()] ? ", including at least one + sub mode." : " (no + sub modes).");
            case SUB_MODE -> {
                SubMode m = item.mode();
                String text = infernal && m.has_infernal_buff() ? m.infernal_description : m.description;
                yield shorten((m.plus ? "[+] " : "") + text, 95);
            }
        };
    }

    /** Cuts text that's too long and adds "...". */
    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    /** A crescent moon: a circle with a slightly shifted circle cut out of it. */
    private void draw_moon(Graphics2D g, double cx, double cy) {
        double r = 20;
        Area moon = new Area(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        double shift = 9 + Math.sin(ticks / 60.0) * 2;   // the shadow drifts a little
        moon.subtract(new Area(new Ellipse2D.Double(cx - r + shift, cy - r - 3, r * 2, r * 2)));
        g.setColor(Colors.get("lightCyan"));
        g.fill(moon);
    }
}
