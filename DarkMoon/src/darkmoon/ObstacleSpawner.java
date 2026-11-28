// ============================================================================
//  ObstacleSpawner.java  -  decides WHEN and WHAT obstacle appears
// ============================================================================
//  Two ways of spawning:
//
//  1. ORIGINAL RULES (Masochist only) - exactly like generate_obstacle() in
//     APCreateTask.py: keep 6 obstacles alive, each new one placed at
//     x = 500, 600, 700, 800 (cycling), random speed (stage+1 .. stage+4).
//     They overlap and overtake each other. That's the "impossible" original.
//
//  2. NEW RULES (everything else) - each new obstacle is placed a random
//     distance (Difficulty.spacing) behind the last one, so they come in a
//     readable line. The type is picked at random from the current stage's
//     list (StageInfo.obstacles, plus any DS extras).
//
//  CAPS: how many obstacles may be on screen comes from the difficulty's
//  caps(...) list for the current stage (GameScreen works it out and passes
//  it in). Fields have their own, smaller cap: 1 field per 3 obstacles.
//
//  MIRROR: each obstacle randomly comes from the right or the left. Each side
//  keeps its own line, so they're still spaced out properly.
//
//  SIZES: every size uses "intensity" (I). The original Create Task used its
//  stage number (1-10) the same way. On top of that, the SIZE_ constants
//  below make everything bigger. Tweak the numbers in build().
//
//  Extra spawns that don't wait their turn: Chained's bonus chains, Starfall's
//  stars (see the timers at the bottom).
// ============================================================================

package darkmoon;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ObstacleSpawner {
    private static final double[] ORIGINAL_DISTANCES = {500, 600, 700, 800};
    private static final double SCREEN = GamePanel.WORLD_SIZE;

    // ---- size boosts (1.25 = 25% bigger) ----
    private static final double SIZE_ALL = 1.25;          // every obstacle
    private static final double SIZE_FLOATING = 1.5;      // floating + bouncing squares/stars (instead of 1.25)
    private static final double SIZE_REVOLVING = 1.33;    // revolving pillars (instead of 1.25)
    private static final double SHAFT_LENGTH = 1.2;       // shafts are 20% longer
    private static final double FIELD_WIDTH = 1.75;       // fields are 75% wider
    /** Pillars/crushers always leave at least this much room (px) to get past. */
    private static final double ROOM_TO_PASS = 75;

    private final Difficulty difficulty;
    private final RunSettings settings;
    private final double speed_multiplier;   // 1.25 with Overdrive
    private final boolean infernal;
    private final Random rng = new Random();
    private int original_distance_index = 0;
    private Obstacle last_right;             // the newest lined-up obstacle coming from the right
    private Obstacle last_left;              // ... and from the left (Mirror)
    private double next_spacing;
    private double field_timer = 2;          // seconds until a field may spawn
    private double chain_timer = 2;          // seconds until the next bonus chain
    private double starfall_timer = 1.5;     // seconds until the next falling star

    public ObstacleSpawner(Difficulty difficulty, RunSettings settings) {
        this.difficulty = difficulty;
        this.settings = settings;
        this.speed_multiplier = settings.has_sub_mode(SubMode.OVERDRIVE) ? SubMode.OVERDRIVE_SPEED : 1.0;
        this.infernal = settings.infernal;
        this.next_spacing = random_spacing();
    }

    // ---- small random helpers ----
    /** random.randint(a, b): a whole number from a to b, both included. */
    private int randint(int a, int b) { return a + rng.nextInt(b - a + 1); }

    /** A decimal number from a to b. */
    private double uniform(double a, double b) { return a + rng.nextDouble() * (b - a); }

    /** True with the given chance (0.3 = 30%). */
    private boolean chance(double p) { return rng.nextDouble() < p; }

    private double random_spacing() {
        return uniform(difficulty.spacing_min, difficulty.spacing_max);
    }

    /** How many obstacles count toward the limit right now. */
    private int counted(List<Obstacle> obstacles) {
        int n = 0;
        for (Obstacle o : obstacles) if (o.counts_toward_limit()) n++;
        return n;
    }

    /** How many fields are out right now. */
    private int fields_out(List<Obstacle> obstacles) {
        int n = 0;
        for (Obstacle o : obstacles) if (o instanceof FieldObstacle) n++;
        return n;
    }

    /**
     * Called every tick while spawning is allowed (not Stage 0, not a break).
     * Adds new obstacles to the list if there's room.
     * cap = how many obstacles may be out (GameScreen adds Crowded's extra).
     */
    public void spawn(List<Obstacle> obstacles, List<ObstacleType> pool, double intensity, int cap) {
        if (pool.isEmpty()) return;
        if (difficulty.original_rules) {
            // Original: "while len(app.map_objects) < app.ob_limit: generate_obstacle()"
            while (counted(obstacles) < cap) {
                Obstacle o = build_original((int) Math.round(intensity));
                o.place_left_edge_at(ORIGINAL_DISTANCES[original_distance_index]);
                original_distance_index = (original_distance_index + 1) % ORIGINAL_DISTANCES.length;
                obstacles.add(o);
            }
            return;
        }

        // Split the pool: fields have their own cap and their own timer.
        List<ObstacleType> fields = new ArrayList<>();
        List<ObstacleType> others = new ArrayList<>();
        for (ObstacleType t : pool) {
            if (FieldObstacle.is_field(t)) fields.add(t);
            else others.add(t);
        }
        spawn_field(obstacles, fields, intensity, cap / 3);   // 1 field per 3 obstacles (int division rounds down)

        if (others.isEmpty() || counted(obstacles) >= cap) return;
        // Which sides are ready for a new obstacle? (Only the right, unless Mirror is on.)
        boolean right_ready = next_left(last_right) <= SCREEN + 40;
        boolean left_ready = settings.has_sub_mode(SubMode.MIRROR) && next_left(last_left) <= SCREEN + 40;
        if (!right_ready && !left_ready) return;

        ObstacleType type = others.get(rng.nextInt(others.size()));   // random.choice(pool)
        Obstacle o = build(type, intensity);
        if (o.self_positioned()) {
            obstacles.add(o);            // lasers, homing stars: they pick their own spot
        } else {
            // Both sides ready: flip a coin. Otherwise use whichever is ready.
            boolean from_left = left_ready && (!right_ready || chance(0.5));
            o.mirrored = from_left;
            o.place_left_edge_at(Math.max(SCREEN + 10, next_left(from_left ? last_left : last_right)));
            obstacles.add(o);
            if (from_left) last_left = o;
            else last_right = o;
        }
        next_spacing = random_spacing();
    }

    /**
     * Where the next obstacle on one side may start: a random distance behind
     * the last one on that side. (A mirrored obstacle's x is measured from the
     * left edge as if it were on the right, so the same math works for both.)
     */
    private double next_left(Obstacle last) {
        return last == null ? SCREEN + 10 : last.right() + next_spacing;
    }

    /** A field every 2.5 - 5 seconds, if fewer than field_cap are out. */
    private void spawn_field(List<Obstacle> obstacles, List<ObstacleType> fields, double intensity, int field_cap) {
        field_timer -= 1.0 / GamePanel.TICKS_PER_SECOND;
        if (fields.isEmpty() || field_timer > 0 || fields_out(obstacles) >= field_cap) return;
        field_timer = uniform(2.5, 5);
        Obstacle field = build(fields.get(rng.nextInt(fields.size())), intensity);
        field.mirrored = settings.has_sub_mode(SubMode.MIRROR) && chance(0.5);
        field.place_left_edge_at(SCREEN + 10);   // fields may overlap other obstacles
        obstacles.add(field);
    }

    /** CHAINED sub mode: a chain every 2.5 - 4.5 seconds, from the floor or roof. */
    public void maybe_spawn_bonus_chain(List<Obstacle> obstacles, double intensity) {
        chain_timer -= 1.0 / GamePanel.TICKS_PER_SECOND;
        if (chain_timer > 0) return;
        chain_timer = uniform(2.5, 4.5);
        Obstacle chain = new ChainObstacle(0, chain_height(intensity), chance(0.5), true, speed(intensity));
        chain.mirrored = settings.has_sub_mode(SubMode.MIRROR) && chance(0.5);
        chain.place_left_edge_at(SCREEN + 20);
        obstacles.add(chain);
    }

    /** STARFALL sub mode: a star drops from the sky every 1.2 - 2.5 seconds. */
    public void maybe_spawn_falling_star(List<Obstacle> obstacles, double intensity) {
        starfall_timer -= 1.0 / GamePanel.TICKS_PER_SECOND;
        if (starfall_timer > 0) return;
        starfall_timer = uniform(1.2, 2.5);
        double fall = (2.2 + 0.25 * intensity) * GamePanel.STEP * speed_multiplier;
        if (infernal) fall *= SubMode.STARFALL_SPEED_INFERNAL;   // Infernal: twice as fast
        obstacles.add(new StarMissileObstacle(StarMissileObstacle.Kind.FALLING, uniform(60, 400), -20,
                (9 + intensity * 0.6) * SIZE_ALL, fall, -0.35, 1));
    }

    /** Obstacle speed (px per CMU step) for the new rules. */
    private double speed(double intensity) {
        double base = 2 + 0.75 * intensity;
        return (base + uniform(0, difficulty.speed_variance)) * speed_multiplier;
    }

    private double chain_height(double intensity) {
        return Math.min(Arena.height() - 60, (110 + 6 * intensity) * SIZE_ALL);
    }

    /** A pillar's total length (measured from the top of the window) made bigger, but always passable. */
    private double pillar_length(double length) {
        double reach = (length - Arena.NORMAL_ROOF) * SIZE_ALL;      // how far into the arena
        return Arena.NORMAL_ROOF + Math.min(reach, Arena.height() - ROOM_TO_PASS);
    }

    /**
     * Builds one obstacle of the given type. A "switch" with "case X ->" runs
     * the code for whichever value type is.
     */
    public Obstacle build(ObstacleType type, double intensity) {
        double I = intensity;
        double speed = speed(I);
        double x = 0;   // the spawner moves it into place afterwards

        // Revolver: plain pillars often turn into revolving ones.
        boolean revolver = settings.has_sub_mode(SubMode.REVOLVER);
        if (revolver && chance(SubMode.REVOLVER_CHANCE)) {
            if (type == ObstacleType.UPPER_PILLAR) type = ObstacleType.UPPER_REVOLVING_PILLAR;
            else if (type == ObstacleType.LOWER_PILLAR) type = ObstacleType.LOWER_REVOLVING_PILLAR;
        }
        // Shifty Shafts: shafts close in, and closing shafts pump instead.
        boolean shifty = settings.has_sub_mode(SubMode.SHIFTY_SHAFTS);

        double gap = Math.max(85, 170 - 9 * I);              // normal gap opening (NOT made smaller)
        double gap_width = (45 + 5 * I) * SIZE_ALL;          // how thick a gap's wall is
        double shaft_width = (200 + 20 * I) * SHAFT_LENGTH;  // how long a shaft is

        switch (type) {
            // ---------------- pillars ----------------
            case UPPER_PILLAR, LOWER_PILLAR -> {
                double width = (45 + 2.5 * I) * SIZE_ALL;
                double length = pillar_length(Math.min(290, 200 + 12 * I));
                return new PillarObstacle(x, width, length, type == ObstacleType.UPPER_PILLAR, false, 0, speed);
            }
            case UPPER_REVOLVING_PILLAR, LOWER_REVOLVING_PILLAR -> {
                double width = (30 + 2 * I) * SIZE_REVOLVING;
                double length = Math.min(Arena.height() - 70, Math.min(170, 120 + 6 * I) * SIZE_REVOLVING);   // each end
                double spin = 60 + 6 * I;                      // degrees per second
                if (revolver) spin *= infernal ? SubMode.REVOLVER_SPIN_INFERNAL : SubMode.REVOLVER_SPIN;
                return new PillarObstacle(x, width, length, type == ObstacleType.UPPER_REVOLVING_PILLAR, true, spin, speed);
            }
            case CRUSHER -> {
                double reach = Math.min(Arena.height() - ROOM_TO_PASS, Arena.height() * Math.min(0.72, 0.55 + 0.02 * I) * SIZE_ALL);
                return new CrusherObstacle(x, (55 + 2 * I) * SIZE_ALL, reach, chance(0.5), speed);   // top or bottom
            }
            // ---------------- gaps ----------------
            case GAP -> { return new GapObstacle(x, gap_width, gap, GapObstacle.Kind.STILL, 0, false, speed); }
            case RISING_GAP -> { return new GapObstacle(x, gap_width, gap, GapObstacle.Kind.RISING, 25 + 3 * I, false, speed); }
            case FALLING_GAP -> { return new GapObstacle(x, gap_width, gap, GapObstacle.Kind.FALLING, 25 + 3 * I, false, speed); }
            case ZIGZAG_GAP -> { return new GapObstacle(x, gap_width, gap + 10, GapObstacle.Kind.ZIGZAG, 0, false, speed); }
            case PISTON_GAP -> { return new GapObstacle(x, gap_width, gap + 40, GapObstacle.Kind.PISTON, 0, false, speed); }
            case SHAFT -> {
                if (shifty) return closing_shaft(x, shaft_width, gap, false, speed);
                return new GapObstacle(x, shaft_width, gap + 15, GapObstacle.Kind.STILL, 0, false, speed);
            }
            case SPLIT_SHAFT -> {
                double opening = Math.max(150, gap + 70);   // room above AND below the middle block
                if (shifty) return closing_shaft(x, shaft_width, opening, true, speed);
                return new GapObstacle(x, shaft_width, opening, GapObstacle.Kind.STILL, 0, true, speed);
            }
            case CLOSING_SHAFT -> {
                // Shifty Shafts: a shaft that keeps pumping open and shut (like a Piston Gap).
                if (shifty) return new GapObstacle(x, shaft_width, Math.max(170, gap + 60), GapObstacle.Kind.PISTON, 0, false, speed);
                return closing_shaft(x, shaft_width, gap, false, speed);
            }
            // ---------------- floating things ----------------
            case FLOATING_SQUARE -> {
                double size = (22 + 2 * I) * SIZE_FLOATING;
                return new FloatingShapeObstacle(x, uniform(Arena.roof + size, Arena.floor - size), size, false, speed);
            }
            case FLOATING_STAR -> {
                double size = (28 + 2.4 * I) * SIZE_FLOATING;
                return new FloatingShapeObstacle(x, uniform(Arena.roof + size * 0.6, Arena.floor - size * 0.6), size, true, speed);
            }
            case BOUNCING_SQUARE -> {
                return new BouncingSquareObstacle(x, (24 + 1.5 * I) * SIZE_FLOATING,
                        uniform(90, Math.min(200, Arena.height() - 80)), speed);
            }
            case SQUARE_REVOLUTION, STAR_REVOLUTION -> {
                double item = 21 * SIZE_ALL;
                double radius = Math.min((58 + 3 * I) * SIZE_ALL, Arena.height() / 2 - item);
                int count = randint(4, 6);                 // 4 to 6 on the wheel
                double room = Math.max(0, Arena.height() / 2 - radius - item);   // how far the center can move
                double center = Arena.middle() + uniform(-Math.min(50, room), Math.min(50, room));
                return new RevolutionObstacle(x, center, radius, count, item,
                        type == ObstacleType.STAR_REVOLUTION, 80 + 5 * I, speed);
            }
            case SAW_BLADE -> { return new SawBladeObstacle(x, (24 + 1.5 * I) * SIZE_ALL, speed * 1.15); }
            case HOMING_STAR -> {
                double fly = (2.6 + 0.3 * I) * GamePanel.STEP * speed_multiplier;   // px per tick
                double radius = (12 + 0.8 * I) * SIZE_ALL;
                if (chance(0.75)) {   // most fall from the sky
                    return new StarMissileObstacle(StarMissileObstacle.Kind.HOMING, uniform(180, 420), -20,
                            radius, fly, -0.4, 1);
                }
                return new StarMissileObstacle(StarMissileObstacle.Kind.HOMING, SCREEN + 20,
                        uniform(Arena.roof + 40, Arena.floor - 40), radius, fly, -1, 0);
            }
            case COMET -> {
                double fly = speed * 3 * GamePanel.STEP;                       // 3x a normal obstacle
                double start_x = SCREEN + fly * GamePanel.TICKS_PER_SECOND;  // arrives after ~1 s
                return new StarMissileObstacle(StarMissileObstacle.Kind.COMET, start_x,
                        uniform(Arena.roof + 30, Arena.floor - 30), (11 + 0.6 * I) * SIZE_ALL, fly, -1, 0);
            }
            case LASER -> { return new LaserObstacle(uniform(Arena.roof + 25, Arena.floor - 25)); }
            // ---------------- things that don't kill ----------------
            case CHAIN -> { return new ChainObstacle(x, chain_height(I), chance(0.5), false, speed); }
            case CENTRAL_BOULDER -> {
                return new BoulderObstacle(BoulderObstacle.Kind.CENTRAL, x, 75 * SIZE_ALL, 55 * SIZE_ALL, Arena.middle() + uniform(-20, 20), speed);
            }
            case MOVING_BOULDER -> {
                return new BoulderObstacle(BoulderObstacle.Kind.MOVING, x, 75 * SIZE_ALL, 50 * SIZE_ALL, Arena.middle(), speed);
            }
            case CRUMBLING_BOULDER -> {
                return new BoulderObstacle(BoulderObstacle.Kind.CRUMBLING, x, 80 * SIZE_ALL, 45 * SIZE_ALL, Arena.middle() + uniform(0, 40), speed);
            }
            // ---------------- fields (their own cap, 75% wider) ----------------
            case INVERSE_FIELD -> { return new FieldObstacle(FieldObstacle.Kind.INVERSE, x, (110 + 5 * I) * FIELD_WIDTH, 0, speed); }
            case SLOW_FIELD -> { return new FieldObstacle(FieldObstacle.Kind.SLOW, x, (100 + 5 * I) * FIELD_WIDTH, 0, speed); }
            case SPEED_FIELD -> { return new FieldObstacle(FieldObstacle.Kind.SPEED, x, (100 + 5 * I) * FIELD_WIDTH, 0, speed); }
            case DARK_AURA -> {
                return new FieldObstacle(FieldObstacle.Kind.DARK_AURA, x, 46 * FIELD_WIDTH, uniform(Arena.roof + 60, Arena.floor - 60), speed);
            }
            default -> throw new IllegalArgumentException("No builder for " + type);
        }
    }

    /**
     * A shaft that starts wide open and closes ~22 px per second: never shut
     * by the time it reaches you. split = Split Shaft (block in the middle).
     */
    private Obstacle closing_shaft(double x, double width, double gap, boolean split, double speed) {
        double opening = split ? Math.max(190, gap + 40) : Math.max(170, gap + 80);
        return new GapObstacle(x, width, opening, GapObstacle.Kind.CLOSING, 22, split, speed);
    }

    /**
     * The original Create Task's generate_obstacle(), with the same formulas.
     * stage = app.stage (1-10).
     */
    private Obstacle build_original(int stage) {
        int kind = randint(1, 3);                               // rng_ob
        double speed = randint(stage + 1, stage + 4) * speed_multiplier;   // rng_speed
        double gap = 100;                                       // app.ob_gap
        if (kind == 1 || kind == 2) {
            double width = 45 + 2.5 * stage;
            double height = 200 + (gap * .75 + stage);
            return new PillarObstacle(0, width, height, kind == 2, false, 0, speed);
        }
        double width = 45 + 5 * stage;
        double offset = gap - 7 * stage;                        // half the opening
        return new GapObstacle(0, width, offset * 2, GapObstacle.Kind.STILL, 0, false, speed);
    }
}
