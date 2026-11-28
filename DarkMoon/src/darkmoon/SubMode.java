// ============================================================================
//  SubMode.java  -  little challenges you can switch on in the menu
// ============================================================================
//  Turning on INFERNAL in the menu turns on EVERY sub mode at once and saves to
//  its own high score (see RunSettings). Infernal + Eternity = Masochist.
//  (Heavy and Featherweight cancel each other out under Infernal.)
//
//  TIERS: 5+ sub modes on = EXPERT, 10+ = MASTER, 15+ = LEGENDARY. If any
//  "plus" sub mode is on (the extra-hard ones) the tier gets a "+" (Expert+).
//  See RunSettings.tier().
//
//  SCORE: every sub mode adds +10% score, a plus sub mode adds +20%.
//  Infernal ignores all that and gives x5. See RunSettings.score_multiplier().
//
//  INFERNAL BUFFS: some sub modes get nastier under Infernal. They have an
//  infernal_description, and the menu draws them in red while Infernal is on.
//
//  TO ADD A NEW SUB MODE:
//    1. Add a line below:  NAME("Shown name", is_plus, "Description", infernal_description_or_null),
//    2. Make the game react to it: search the code for "has_sub_mode(" to see
//       how the others do it (mostly GameScreen.java and ObstacleSpawner.java).
//  The menu picks up the new entry automatically.
// ============================================================================

package darkmoon;

public enum SubMode {
    // NAME(shown name, plus?, description, what changes under Infernal (null = nothing))
    SPIKE_FLOOR("Bed of Spikes", false, "Spikes stay up on the floor and roof. DS windows push them further in.", null),
    CHAINED("Chained", false, "Chains spawn every few seconds, from the floor and the roof.", null),
    OVERDRIVE("Overdrive", true, "Every obstacle moves 25% faster.", null),
    UPSIDE_DOWN("Upside Down", false, "Gravity is flipped for the whole run.", null),
    GRAVITY_FLICKER("Gravity Flicker", false, "Gravity flips every few seconds (with a warning).", null),
    HEAVY("Heavy", false, "Gravity 50% stronger, shorter jumps.", null),
    FEATHERWEIGHT("Featherweight", false, "Gravity 50% weaker, floaty jumps.", null),
    DASH_TAX("Dash Tax", false, "Each dash costs 25 score and has a 1.5 second cooldown.",
            "INFERNAL: each dash costs 75 score and has a 2 second cooldown."),
    GLASS_CANNON("Glass Cannon", false, "Dash invincibility is 25% shorter.", null),
    CHAIN_GANG("Chain Gang", true, "Chains hold you 50% longer and drag 50% harder.", null),
    WIND("Wind", false, "Every 10 s, a 50% chance of a 5 second gust pushing you left or right.",
            "INFERNAL: every 10 s there is ALWAYS a gust."),
    BLACKOUT("Blackout", false, "Now and then the screen goes dark: only faint outlines (50%).",
            "INFERNAL: outlines are only 10% visible in the dark."),
    SPOTLIGHT("Spotlight", false, "Only a circle around you is lit. Outside it, faint outlines (50%).",
            "INFERNAL: outside the light, outlines are only 10% visible."),
    MIRROR("Mirror", false, "Obstacles can come from the left AND the right.", null),
    CROWDED("Crowded", false, "1 more obstacle on screen at once (2 more during DS windows).", null),
    SHRINKING_ARENA("Shrinking Arena", false, "The floor and roof close in a bit every stage (25% by the end).", null),
    SHIFTY_SHAFTS("Shifty Shafts", false, "Every shaft closes in. Closing shafts pump open and shut instead.", null),
    REVOLVER("Revolver", false, "Pillars are often revolving, and revolving pillars spin 50% faster.",
            "INFERNAL: revolving pillars spin 75% faster."),
    STARFALL("Starfall", false, "Stars keep falling from the sky.",
            "INFERNAL: stars fall twice as fast."),
    HARDCORE_STAGES("Hardcore Stages", true, "During DS windows the spikes move in waves.", null),
    SHADOW_GAME("Shadow Game", true, "Dashing summons your Shadow Clone: it copies you 2 s later for 3 s. Don't touch it.", null),
    DARK_MOON("Dark Moon", true, "The moon's phase changes every 10 s. Each quarter, new and full moon cuts something by 50%.", null);

    public final String display_name;
    /** true = an extra-hard sub mode: adds a "+" to your tier and +20% score instead of +10%. */
    public final boolean plus;
    public final String description;
    /** What's different with Infernal on, or null if nothing. */
    public final String infernal_description;

    SubMode(String display_name, boolean plus, String description, String infernal_description) {
        this.display_name = display_name;
        this.plus = plus;
        this.description = description;
        this.infernal_description = infernal_description;
    }

    /** Does Infernal make this one stronger? (The menu shows those in red.) */
    public boolean has_infernal_buff() { return infernal_description != null; }

    // ---- tuning numbers for the sub modes, all in one place ----
    public static final double OVERDRIVE_SPEED = 1.25;      // x obstacle speed
    public static final double HEAVY_GRAVITY = 1.5;         // x gravity
    public static final double HEAVY_JUMP = 0.8;            // x jump height
    public static final double FEATHER_GRAVITY = 0.5;
    public static final double FEATHER_JUMP = 1.2;
    public static final int DASH_TAX_COST = 25;             // score per dash
    public static final double DASH_TAX_COOLDOWN = 1.5;     // seconds
    public static final int DASH_TAX_COST_INFERNAL = 75;
    public static final double DASH_TAX_COOLDOWN_INFERNAL = 2.0;
    public static final double GLASS_CANNON_IFRAMES = 0.75;
    public static final double CHAIN_GANG_MULTIPLIER = 1.5;
    public static final double WIND_PUSH = 1.6;             // px per CMU step
    public static final double WIND_CHANCE = 0.5;           // chance of a gust every 10 s
    public static final double WIND_CHANCE_INFERNAL = 1.0;
    public static final double SHRINK_MAX = 0.25;           // 25% of the arena by the last stage
    public static final double REVOLVER_CHANCE = 0.6;       // chance a pillar becomes revolving
    public static final double REVOLVER_SPIN = 1.5;         // revolving pillars spin 50% faster
    public static final double REVOLVER_SPIN_INFERNAL = 1.75;
    public static final double STARFALL_SPEED_INFERNAL = 2.0;
    public static final double BLACKOUT_OUTLINE = 0.5;      // outline opacity in the dark (x)
    public static final double SPOTLIGHT_OUTLINE = 0.5;     // outline opacity outside the light (x)
    public static final double INFERNAL_OUTLINE = 0.1;      // Infernal: outlines only 10% visible
    public static final double SHADOW_CLONE_SECONDS = 3;
    public static final double DARK_MOON_CUT = 0.5;         // 50%
    public static final double DARK_MOON_PHASE_SECONDS = 10;
    public static final double SPOTLIGHT_RADIUS = 75;

    // ---- score ----
    public static final double SCORE_PER_SUB_MODE = 0.10;   // +10% per sub mode
    public static final double SCORE_PER_PLUS_SUB_MODE = 0.20;
    public static final double INFERNAL_SCORE = 5.0;        // x5 with Infernal
}
