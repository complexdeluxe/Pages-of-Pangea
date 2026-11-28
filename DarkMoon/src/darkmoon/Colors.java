// ============================================================================
//  Colors.java  -  CMU-style color names ("royalBlue", "salmon", ...)
// ============================================================================
//  Java's Color class only knows a few names (Color.BLACK, Color.WHITE...).
//  CMU let you write any CSS color name, so this file is a little lookup
//  table: Colors.get("royalBlue") gives back a java.awt.Color.
// ============================================================================

package darkmoon;

import java.awt.Color;
import java.util.HashMap;   // HashMap = Python's dict
import java.util.Map;

public final class Colors {

    // Map<String, Color> = a dict whose keys are Strings and values are Colors.
    private static final Map<String, Color> COLORS = new HashMap<>();

    // A "static block" runs once, the first time the class is used.
    // It fills the dictionary from this flat list of name, hex, name, hex...
    static {
        String[] table = {
            "royalblue", "4169E1", "lightcoral", "F08080", "palegreen", "98FB98",
            "darkcyan", "008B8B", "slateblue", "6A5ACD", "deeppink", "FF1493",
            "mediumpurple", "9370DB", "darkred", "8B0000", "cornsilk", "FFF8DC",
            "darkgreen", "006400", "cadetblue", "5F9EA0", "crimson", "DC143C",
            "khaki", "F0E68C", "violet", "EE82EE", "tomato", "FF6347",
            "peru", "CD853F", "lightskyblue", "87CEFA", "bisque", "FFE4C4",
            "oldlace", "FDF5E6", "maroon", "800000", "skyblue", "87CEEB",
            "dodgerblue", "1E90FF", "dimgray", "696969", "white", "FFFFFF",
            "black", "000000", "salmon", "FA8072", "firebrick", "B22222",
            "gainsboro", "DCDCDC", "limegreen", "32CD32", "chartreuse", "7FFF00",
            "azure", "F0FFFF", "darkgoldenrod", "B8860B", "gold", "FFD700",
            "lightcyan", "E0FFFF", "aquamarine", "7FFFD4", "cyan", "00FFFF",
            "gray", "808080", "silver", "C0C0C0", "orangered", "FF4500",
            "saddlebrown", "8B4513", "sienna", "A0522D", "indigo", "4B0082",
            "orchid", "DA70D6", "red", "FF0000", "orange", "FFA500"
        };
        // A classic for loop: for (start; keep going while; step) { ... }
        // Same as Python's: for i in range(0, len(table), 2):
        for (int i = 0; i < table.length; i += 2) {
            // Integer.parseInt("4169E1", 16) reads the text as a base-16 number.
            COLORS.put(table[i], new Color(Integer.parseInt(table[i + 1], 16)));
        }
    }

    /** Look up a color by name (any capitalization), e.g. Colors.get("royalBlue"). */
    public static Color get(String name) {
        Color c = COLORS.get(name.toLowerCase());
        if (c == null) {
            // "throw" = Python's "raise". The game stops with this message,
            // which helps you catch typos in color names right away.
            throw new IllegalArgumentException("Unknown color: " + name);
        }
        return c;
    }

    /**
     * The same color with CMU-style opacity (0 = invisible, 100 = solid).
     * Java colors store opacity as "alpha" from 0 to 255 instead.
     */
    public static Color with_opacity(Color c, double opacity) {
        // Math.max / Math.min clamp the value between 0 and 100.
        // "(int)" is a CAST: it converts the decimal to a whole number.
        int alpha = (int) Math.round(Math.max(0, Math.min(100, opacity)) * 2.55);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha * c.getAlpha() / 255);
    }

    private Colors() { }
}
