// ============================================================================
//  Difficulty.java  -  everything that defines one difficulty
// ============================================================================
//  A Difficulty is: a song, a list of stages with exact start/end times, the
//  DS windows, the breaks, and a few tuning numbers (how big/fast obstacles get).
//
//  The actual Easy / Normal / Hard / Eternity / Masochist values are written in
//  DifficultyList.java, laid out like your planning doc. You normally only edit
//  that file; this one is the "shape" of the data.
//
//  It uses the BUILDER pattern: instead of one constructor with 15 inputs you
//  chain small, readable calls:
//      new Difficulty.Builder("easy", "Easy").song("audio/Easy.mp3").stage(...)...build();
// ============================================================================

package darkmoon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Difficulty {

    public final String id;                   // used in save keys, e.g. "hard"
    public final String display_name;         // shown in menus, e.g. "Hard"
    public final String song_path;            // inside assets/
    public final List<StageInfo> stages;      // stage 1, 2, 3...  (stage 0 is automatic)
    public final List<DangerWindow> danger_windows;
    public final List<double[]> breaks;       // each break is {start, end}
    /** You win when the song reaches this time (the end of the last stage). */
    public final double victory_seconds;

    // ---- tuning (how hard the obstacles are) ----
    /** "Intensity" in the first and last stage. The original game used its stage number (1-10). */
    public final double intensity_start, intensity_end;
    public final int max_obstacles;           // most obstacles on screen at once (if no per-stage caps)
    /** Obstacle cap for each stage: stage_caps[0] is stage 1. Empty = use max_obstacles. */
    private final int[] stage_caps;
    public final double spacing_min, spacing_max;   // space between obstacles (px)
    public final double speed_variance;       // 0 = all the same speed; 3 = original chaos
    /** true = Masochist: the original Create Task's sizes, speeds and spawning, untouched. */
    public final boolean original_rules;
    /** Id of the difficulty you must clear first (null = always unlocked). */
    public final String unlock_requires;
    /** true = not shown in the menu by itself (Masochist is reached via Eternity + Infernal). */
    public final boolean hidden;

    // "private" constructor: only the Builder below can create a Difficulty.
    private Difficulty(Builder b) {
        id = b.id;
        display_name = b.display_name;
        song_path = b.song_path;
        stages = List.copyOf(b.stages);
        danger_windows = List.copyOf(b.danger_windows);
        breaks = List.copyOf(b.breaks);
        victory_seconds = stages.get(stages.size() - 1).end_seconds;   // [-1] in Python
        intensity_start = b.intensity_start;
        intensity_end = b.intensity_end;
        max_obstacles = b.max_obstacles;
        stage_caps = b.stage_caps;
        spacing_min = b.spacing_min;
        spacing_max = b.spacing_max;
        speed_variance = b.speed_variance;
        original_rules = b.original_rules;
        unlock_requires = b.unlock_requires;
        hidden = b.hidden;
    }

    /**
     * How many obstacles may be on screen at once during this stage (before
     * Crowded adds its extra). Stage 0 uses stage 1's cap.
     */
    public int cap_for_stage(int stage_number) {
        if (stage_caps.length == 0) return max_obstacles;
        int index = Math.max(0, Math.min(stage_caps.length - 1, stage_number - 1));
        return stage_caps[index];
    }

    /**
     * The highest stage number. (Not always the number of stages: Masochist's
     * stage 14 is split in two by a break, so it appears twice in the list.)
     */
    public int max_stage() {
        int max = 0;
        for (StageInfo s : stages) max = Math.max(max, s.number);
        return max;
    }

    /** When stage 1 starts. Everything before it is "Stage 0" (the intro). */
    public double first_stage_start() { return stages.get(0).start_seconds; }

    /** The stage at this song time, or null during Stage 0. */
    public StageInfo stage_at(double seconds) {
        StageInfo current = null;
        for (StageInfo s : stages) {
            if (seconds >= s.start_seconds) current = s;
        }
        return current;
    }

    public boolean is_break(double seconds) {
        for (double[] b : breaks) {
            if (seconds >= b[0] && seconds < b[1]) return true;
        }
        return false;
    }

    /** The DS window active at this time, or null. */
    public DangerWindow danger_at(double seconds) {
        for (DangerWindow w : danger_windows) {
            if (w.contains(seconds)) return w;
        }
        return null;
    }

    /** The next DS window that starts after this time (for the spike warning), or null. */
    public DangerWindow next_danger_after(double seconds) {
        DangerWindow best = null;
        for (DangerWindow w : danger_windows) {
            if (w.start_seconds > seconds && (best == null || w.start_seconds < best.start_seconds)) best = w;
        }
        return best;
    }

    /**
     * How tough obstacles are in this stage: grows evenly from intensity_start
     * (stage 1) to intensity_end (last stage). The obstacle formulas use it the
     * way the original used app.stage.
     */
    public double intensity_for_stage(int stage_number) {
        if (max_stage() <= 1) return intensity_start;
        double progress = (stage_number - 1) / (double) (max_stage() - 1);   // 0.0 to 1.0
        progress = Math.max(0, Math.min(1, progress));
        return intensity_start + (intensity_end - intensity_start) * progress;
    }

    /** "The End draws near..." kicks in for the last 2 stages. */
    public boolean is_endgame_stage(int stage_number) {
        return stage_number >= max_stage() - 1;
    }

    /** Turns "1:33" into 93.0 seconds. Lets DifficultyList use the doc's timestamps directly. */
    public static double time(String m_ss) {
        String[] parts = m_ss.trim().split(":");          // "1:33" -> ["1", "33"]
        return Integer.parseInt(parts[0]) * 60 + Double.parseDouble(parts[1]);
    }

    // ========================================================================
    //  Builder
    // ========================================================================
    public static final class Builder {
        private final String id;
        private final String display_name;
        private String song_path = "";
        private final List<StageInfo> stages = new ArrayList<>();
        private final List<DangerWindow> danger_windows = new ArrayList<>();
        private final List<double[]> breaks = new ArrayList<>();
        private double intensity_start = 1, intensity_end = 5;
        private int max_obstacles = 5;
        private int[] stage_caps = new int[0];
        private double spacing_min = 140, spacing_max = 200;
        private double speed_variance = 0;
        private boolean original_rules = false;
        private String unlock_requires = null;
        private boolean hidden = false;

        public Builder(String id, String display_name) {
            this.id = id;
            this.display_name = display_name;
        }

        // Each method sets something and returns "this" (the builder itself),
        // which is what lets you chain .song(...).stage(...).stage(...)

        public Builder song(String path) { song_path = path; return this; }

        /**
         * Add a stage. "ObstacleType... obstacles" is VARARGS: you can pass as
         * many obstacle types as you like, separated by commas (like *args).
         */
        public Builder stage(int number, String start, String end, ObstacleType... obstacles) {
            stages.add(new StageInfo(number, time(start), time(end), Arrays.asList(obstacles)));
            return this;
        }

        /** A DS window where the floor spikes come out. */
        public Builder spikes(String start, String end) {
            danger_windows.add(new DangerWindow(time(start), time(end), true, List.of()));
            return this;
        }

        /** A DS window with spikes AND extra obstacle types allowed to spawn. */
        public Builder spikes_and(String start, String end, ObstacleType... extra) {
            danger_windows.add(new DangerWindow(time(start), time(end), true, Arrays.asList(extra)));
            return this;
        }

        /** A BREAK: nothing new spawns. */
        public Builder rest(String start, String end) {
            breaks.add(new double[] {time(start), time(end)});
            return this;
        }

        public Builder intensity(double start, double end) { intensity_start = start; intensity_end = end; return this; }
        public Builder max_obstacles(int n) { max_obstacles = n; return this; }

        /**
         * The obstacle cap for every stage, in order: caps(2, 2, 3, 4) means
         * stage 1 = 2, stage 2 = 2, stage 3 = 3, stage 4 = 4. ("int... caps" is
         * varargs again: Java packs the numbers into an int[] array.)
         */
        public Builder caps(int... caps) {
            stage_caps = caps;
            max_obstacles = Arrays.stream(caps).max().orElse(max_obstacles);   // the biggest one
            return this;
        }
        public Builder spacing(double min, double max) { spacing_min = min; spacing_max = max; return this; }
        public Builder speed_variance(double v) { speed_variance = v; return this; }
        public Builder original_rules() { original_rules = true; return this; }
        public Builder unlocked_by_clearing(String other_id) { unlock_requires = other_id; return this; }
        public Builder hidden() { hidden = true; return this; }

        public Difficulty build() {
            if (stages.isEmpty()) throw new IllegalStateException(id + " has no stages");
            return new Difficulty(this);
        }
    }
}
