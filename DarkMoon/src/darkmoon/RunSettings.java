// ============================================================================
//  RunSettings.java  -  what the player picked in the menu
// ============================================================================
//  Holds the chosen difficulty and sub modes, and answers questions like:
//    * Which difficulty do we REALLY play? (Eternity + Infernal = Masochist)
//    * Which sub modes are on? (Infernal = all of them)
//    * Which high score does this run count toward?
// ============================================================================

package darkmoon;

import java.util.EnumSet;   // a Set made specially for enum values (fast + ordered)
import java.util.Set;

public final class RunSettings {
    public final Difficulty chosen_difficulty;
    private final EnumSet<SubMode> chosen_sub_modes;
    public final boolean infernal;
    /** Practice mode: you can't die, deaths are counted instead, nothing is saved. */
    public final boolean practice;

    public RunSettings(Difficulty chosen_difficulty, Set<SubMode> chosen_sub_modes, boolean infernal, boolean practice) {
        this.chosen_difficulty = chosen_difficulty;
        // EnumSet.noneOf = empty set; then copy the chosen ones in.
        this.chosen_sub_modes = EnumSet.noneOf(SubMode.class);
        this.chosen_sub_modes.addAll(chosen_sub_modes);
        this.infernal = infernal;
        this.practice = practice;
    }

    /** Scores and unlocks are only saved in real runs (not Practice, not Dev Mode). */
    public boolean saves_progress() { return !practice && !DevMode.is_active(); }

    /** The difficulty actually played: Eternity turns into Masochist with Infernal on. */
    public Difficulty difficulty() {
        if (infernal && chosen_difficulty == DifficultyList.ETERNITY) return DifficultyList.MASOCHIST;
        return chosen_difficulty;
    }

    /** Is this sub mode on? (Infernal = every sub mode is on.) */
    public boolean has_sub_mode(SubMode mode) {
        return infernal || chosen_sub_modes.contains(mode);
    }

    /** Every sub mode that's on, in list order. */
    public Set<SubMode> active_sub_modes() {
        if (infernal) return EnumSet.allOf(SubMode.class);
        return EnumSet.copyOf(chosen_sub_modes);
    }

    /**
     * Name of the high score this run counts toward, e.g. "hard", "hard+infernal",
     * "easy+chained+overdrive". Different combos never share a high score.
     */
    public String save_key() {
        // StringBuilder = an efficient way to glue strings together piece by piece.
        StringBuilder key = new StringBuilder(difficulty().id);
        if (infernal) {
            key.append("+infernal");
        } else {
            for (SubMode m : chosen_sub_modes) key.append('+').append(m.name().toLowerCase());
        }
        return key.toString();
    }

    /** The name shown on screen, e.g. "Hard  [Infernal]". */
    public String title() {
        String name = difficulty().display_name;
        if (infernal && difficulty() != DifficultyList.MASOCHIST) name += "  [Infernal]";
        else if (!infernal && !tier().isEmpty()) name += "  [" + tier() + "]";   // e.g. "Hard  [Expert+]"
        if (practice) name += "  (Practice)";
        return name;
    }

    /** How many sub modes are on (Infernal = all of them). */
    public int sub_mode_count() { return active_sub_modes().size(); }

    /** Is any "plus" (extra-hard) sub mode on? */
    public boolean has_plus_sub_mode() {
        for (SubMode m : active_sub_modes()) if (m.plus) return true;
        return false;
    }

    /**
     * The tier name for how many sub modes are on:
     *   5+ = "Expert", 10+ = "Master", 15+ = "Legendary", with a "+" if any
     *   plus sub mode is on. Infernal is its own thing. "" = no tier.
     */
    public String tier() {
        if (infernal) return "Infernal";
        int n = sub_mode_count();
        String name;
        if (n >= 15) name = "Legendary";
        else if (n >= 10) name = "Master";
        else if (n >= 5) name = "Expert";
        else return "";
        return has_plus_sub_mode() ? name + "+" : name;
    }

    /**
     * Score multiplier: +10% per sub mode, +20% per plus sub mode, all added
     * together (3 normal + 1 plus = 1 + 0.3 + 0.2 = x1.5). Infernal = x5.
     */
    public double score_multiplier() {
        if (infernal) return SubMode.INFERNAL_SCORE;
        double multiplier = 1;
        for (SubMode m : active_sub_modes()) {
            multiplier += m.plus ? SubMode.SCORE_PER_PLUS_SUB_MODE : SubMode.SCORE_PER_SUB_MODE;
        }
        return multiplier;
    }

    /** e.g. "Hard + Chained + Overdrive" (used for the high score line in the menu). */
    public String label_with_sub_modes() {
        if (infernal) return title().trim();
        StringBuilder text = new StringBuilder(difficulty().display_name);
        for (SubMode m : chosen_sub_modes) text.append(" + ").append(m.display_name);
        return text.toString();
    }
}
