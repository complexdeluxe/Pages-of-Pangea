// ============================================================================
//  Assets.java  -  finds files in the assets/ folder, picks the font
// ============================================================================

package darkmoon;

import java.awt.Font;
import java.awt.GraphicsEnvironment;   // info about this computer's screens & fonts
import java.io.File;                   // File = a path to a file or folder
import java.util.Arrays;

public final class Assets {

    // System.getProperty reads a setting passed with "java -Dname=value".
    // If none is given, use the folder "assets" next to where the game runs.
    private static final File ROOT = new File(System.getProperty("darkmoon.assets", "assets"));
    private static Font base_font;   // remembered after the first lookup

    /** assets/ + the given path, e.g. file("audio/Easy.mp3"). */
    public static File file(String relative_path) { return new File(ROOT, relative_path); }

    /**
     * The game font at a given size. The original used "Orbitron": if that font
     * is installed on this computer (or any .ttf is put in assets/fonts) we use
     * it, otherwise a plain sans-serif font.
     * style is Font.PLAIN, Font.BOLD, Font.ITALIC or Font.BOLD | Font.ITALIC.
     */
    public static synchronized Font font(int style, float size) {
        if (base_font == null) base_font = load_base_font();
        return base_font.deriveFont(style, size);   // same font, new style & size
    }

    private static Font load_base_font() {
        // listFiles with a filter: only files ending in .ttf.
        // "(dir, name) -> ..." is a lambda with two inputs.
        File[] ttfs = file("fonts").listFiles((dir, name) -> name.toLowerCase().endsWith(".ttf"));
        if (ttfs != null) {
            Arrays.sort(ttfs);
            // "for (File f : ttfs)" = Python's "for f in ttfs:"
            for (File f : ttfs) {
                // try/catch = Python's try/except. Font loading can fail with an
                // exception; if it does we just try the next file.
                try {
                    return Font.createFont(Font.TRUETYPE_FONT, f);
                } catch (Exception ignored) {
                    // try the next one
                }
            }
        }
        for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if (name.equalsIgnoreCase("Orbitron")) return new Font(name, Font.PLAIN, 12);
        }
        return new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    }

    private Assets() { }
}
