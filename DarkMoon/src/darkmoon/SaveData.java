// ============================================================================
//  SaveData.java  -  high scores and unlocks, saved to a file
// ============================================================================
//  Saved in save/darkmoon.properties (a plain text file you can open). Looks like:
//      best.hard=1520
//      best.hard+infernal=310
//      cleared.hard=true
//  "Properties" is Java's built-in class for simple key=value files.
//
//  Each difficulty + sub mode combination has its own high score, so Infernal
//  runs never mix with normal runs. "cleared.hard=true" unlocks Eternity.
// ============================================================================

package darkmoon;

import java.io.File;
import java.io.FileInputStream;    // reads bytes from a file
import java.io.FileOutputStream;   // writes bytes to a file
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

public final class SaveData {
    // The save folder. Normally "save" next to the game; the web version
    // passes -Ddarkmoon.save=/files/darkmoon so it's kept in the browser's storage.
    private static final File FILE = new File(System.getProperty("darkmoon.save", "save"), "darkmoon.properties");
    private static Properties props;   // loaded the first time it's needed

    private static Properties props() {
        if (props == null) {
            props = new Properties();
            if (FILE.isFile()) {
                // "try ( ... )" is like Python's "with open(...) as f:" - the
                // file is closed automatically at the end of the block.
                try (InputStream in = new FileInputStream(FILE)) {
                    props.load(in);
                } catch (Exception e) {
                    // System.err.println = print() to the error output.
                    System.err.println("[Dark Moon] Couldn't read save: " + e.getMessage());
                }
            }
        }
        return props;
    }

    public static int best_score(String key) {
        try {
            return Integer.parseInt(props().getProperty("best." + key, "0"));
        } catch (NumberFormatException e) {   // someone typed text into the file
            return 0;
        }
    }

    /** Records the score. Returns true if it's a new best. */
    public static boolean submit_score(String key, int score) {
        if (score <= best_score(key)) return false;
        props().setProperty("best." + key, Integer.toString(score));
        save();
        return true;
    }

    public static void mark_cleared(String difficulty_id) {
        props().setProperty("cleared." + difficulty_id, "true");
        save();
    }

    public static boolean is_cleared(String difficulty_id) {
        return Boolean.parseBoolean(props().getProperty("cleared." + difficulty_id, "false"));
    }

    private static void save() {
        try {
            FILE.getParentFile().mkdirs();   // create the save/ folder if needed
            try (OutputStream out = new FileOutputStream(FILE)) {
                props().store(out, "Dark Moon save data");
            }
        } catch (Exception e) {
            System.err.println("[Dark Moon] Couldn't write save: " + e.getMessage());
        }
    }

    private SaveData() { }
}
