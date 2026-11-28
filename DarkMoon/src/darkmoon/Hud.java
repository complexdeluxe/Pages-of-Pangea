// ============================================================================
//  Hud.java  -  drawing text like CMU's Label (centered on x, y)
// ============================================================================
//  Java's g.drawString(text, x, y) puts the text's bottom-left corner at x, y.
//  CMU Labels are centered on their x, y. draw_text() does the CMU behaviour,
//  plus the optional outline ("border") that CMU labels can have.
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;              // line thickness for outlines
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;                    // any drawable outline (rect, star, letters...)
import java.awt.font.GlyphVector;         // the letter shapes of a piece of text
import java.awt.geom.AffineTransform;     // a move / rotate / scale operation
import java.awt.geom.Rectangle2D;

public final class Hud {

    /** Centered text with no outline. */
    public static void draw_text(Graphics2D g, String text, double center_x, double center_y,
                                 Font font, Color fill, double opacity) {
        draw_text(g, text, center_x, center_y, font, fill, null, opacity);
    }

    // Two methods with the same name but different inputs is allowed in Java
    // ("overloading"). Java picks the one whose inputs match the call.

    /** Centered text with an optional outline color (null = no outline). */
    public static void draw_text(Graphics2D g, String text, double center_x, double center_y,
                                 Font font, Color fill, Color border, double opacity) {
        if (opacity <= 0 || text.isEmpty()) return;
        // Turn the text into actual shapes so we can measure and outline them.
        GlyphVector glyphs = font.createGlyphVector(g.getFontRenderContext(), text);
        Rectangle2D bounds = glyphs.getVisualBounds();
        // Move the letters so their center lands on (center_x, center_y).
        AffineTransform move = AffineTransform.getTranslateInstance(
                center_x - bounds.getCenterX(), center_y - bounds.getCenterY());
        Shape letters = move.createTransformedShape(glyphs.getOutline());
        if (border != null) {
            g.setColor(Colors.with_opacity(border, opacity));
            g.setStroke(new BasicStroke(1.2f));   // "1.2f" = a float (smaller decimal type)
            g.draw(letters);                      // draw = outline only
        }
        g.setColor(Colors.with_opacity(fill, opacity));
        g.fill(letters);                          // fill = solid inside
    }

    /** Text whose LEFT edge starts at left_x (used for lists), centered up/down on center_y. */
    public static void draw_text_left(Graphics2D g, String text, double left_x, double center_y,
                                      Font font, Color fill, double opacity) {
        if (opacity <= 0 || text.isEmpty()) return;
        Rectangle2D bounds = font.createGlyphVector(g.getFontRenderContext(), text).getVisualBounds();
        // Same as draw_text, but we pass the center that puts the left edge at left_x.
        draw_text(g, text, left_x + bounds.getWidth() / 2, center_y, font, fill, null, opacity);
    }

    /** 125.7 seconds -> "2:05" */
    public static String format_time(double seconds) {
        int total = (int) seconds;
        // String.format works like Python's "%02d" % n  (pad to 2 digits with 0)
        return (total / 60) + ":" + String.format("%02d", total % 60);
    }

    private Hud() { }
}
