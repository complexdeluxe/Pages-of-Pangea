// ============================================================================
//  ClassicTheme.java  -  the look of the original Create Task
// ============================================================================
//  Uses the same stage_colors_1 / stage_colors_2 lists as APCreateTask.py.
//  Stages past 10 loop back to the start of the color list.
// ============================================================================

package darkmoon;

import java.awt.Color;
import java.awt.GradientPaint;        // a 2-color gradient
import java.awt.LinearGradientPaint;  // a gradient with many colors
import java.awt.Paint;

// "implements Theme" = this class fills in every method listed in Theme.java.
public class ClassicTheme implements Theme {

    private static final String[] STAGE_COLORS_1 = {"royalBlue", "lightCoral", "paleGreen", "darkCyan", "slateBlue",
        "deepPink", "mediumPurple", "darkRed", "cornSilk", "darkGreen"};
    private static final String[] STAGE_COLORS_2 = {"cadetBlue", "crimson", "khaki", "violet", "tomato", "peru",
        "lightSkyBlue", "bisque", "oldLace", "maroon"};

    // Made once and reused, instead of building a new gradient 60 times a second.
    private final Paint[] backgrounds = new Paint[STAGE_COLORS_1.length];

    public ClassicTheme() {
        for (int i = 0; i < backgrounds.length; i++) {
            // Same as CMU's gradient('black', c1, c2, 'black', start='top'):
            // 4 colors spread evenly from the top (y=0) to the bottom (y=400).
            backgrounds[i] = new LinearGradientPaint(0, 0, 0, GamePanel.WORLD_SIZE,
                    new float[] {0f, 1f / 3, 2f / 3, 1f},
                    new Color[] {Color.BLACK, Colors.get(STAGE_COLORS_1[i]), Colors.get(STAGE_COLORS_2[i]), Color.BLACK});
        }
    }

    /** Stage 1 -> color 0, ..., stage 10 -> color 9, stage 11 -> color 0 again. Stage 0 uses stage 1's. */
    private int color_index(int stage) {
        return (Math.max(stage, 1) - 1) % backgrounds.length;   // % = remainder, loops the list
    }

    @Override
    public Paint background(int stage, double progress) { return backgrounds[color_index(stage)]; }

    @Override public Color obstacle_fill(int stage) { return Color.BLACK; }
    @Override public Color obstacle_border(int stage) { return Color.WHITE; }
    @Override public Color boulder_fill() { return Colors.get("dimGray"); }
    @Override public Color boulder_border() { return Colors.get("gainsboro"); }
    @Override public Color chain_color() { return Colors.get("silver"); }
    @Override public Color spike_fill() { return Color.BLACK; }
    @Override public Color spike_border() { return Color.WHITE; }
    @Override public Color spike_warning() { return Color.WHITE; }
    @Override public Color inverse_field_color() { return Colors.get("orchid"); }
    @Override public Color slow_field_color() { return Colors.get("lightSkyBlue"); }
    @Override public Color speed_field_color() { return Colors.get("gold"); }
    @Override public Color dark_aura_color() { return new Color(20, 0, 30); }
    @Override public Color shadow_clone_color() { return new Color(25, 25, 35); }
    @Override public Color spawn_indicator() { return Colors.get("red"); }
    @Override public Color outline() { return Color.WHITE; }
    @Override public Color moon() { return Colors.get("lightCyan"); }
    @Override public Color bar_fill() { return Color.BLACK; }
    @Override public Color bar_border() { return Colors.get("dimGray"); }
    @Override public Color text() { return Color.WHITE; }
    @Override public Color hint_text() { return Color.WHITE; }

    @Override
    public Color player_fill(int player_index, PlayerLook look) {
        // A switch picks a branch by value (like a chain of if/elif).
        switch (look) {
            case JUMPING: return Colors.get("limeGreen");
            case FAST_FALL: return Colors.get("dimGray");
            case SLOWED: return Colors.get("silver");
            case DEAD: return Colors.get("salmon");
            default: return player_index == 0 ? Colors.get("skyBlue") : Colors.get("khaki");
            // "a ? b : c" = Python's "b if a else c"
        }
    }

    @Override
    public Color player_border(int player_index, PlayerLook look) {
        switch (look) {
            case JUMPING: return Colors.get("chartreuse");
            case FAST_FALL: return Colors.get("gainsboro");
            case SLOWED: return Colors.get("gray");
            case DEAD: return Colors.get("fireBrick");
            default: return player_index == 0 ? Colors.get("dodgerBlue") : Colors.get("darkGoldenrod");
        }
    }

    @Override public Color invincible_border() { return Colors.get("azure"); }

    @Override
    public Paint afterimage(boolean endgame, double x, double y, double size) {
        if (!endgame) return Color.BLACK;
        // The blue "endgame" trail: gradient('aquamarine', 'cyan') from the original.
        return new GradientPaint((float) x, (float) y, Colors.get("aquamarine"),
                (float) (x + size), (float) (y + size), Colors.get("cyan"));
    }

    @Override
    public Color stage_number_fill(int stage) { return stage >= 10 ? Color.BLACK : Color.WHITE; }

    @Override
    public Color stage_number_border(int stage) {
        if (stage >= 10) return Colors.get("limeGreen");
        if (stage >= 8) return Colors.get("lightCyan");
        if (stage >= 6) return Colors.get("gold");
        if (stage >= 4) return Colors.get("gainsboro");
        if (stage >= 2) return Colors.get("darkGoldenrod");
        return null;
    }

    @Override
    public float stage_number_size(int stage) {
        return 18 + (stage >= 6 ? 1 : 0) + (stage >= 8 ? 1 : 0) + (stage >= 10 ? 1 : 0);
    }
}
