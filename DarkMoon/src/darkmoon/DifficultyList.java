// ============================================================================
//  DifficultyList.java  -  ALL the difficulties, written like the planning doc
// ============================================================================
//  This is the file to edit when you change stage times, which obstacles
//  appear in each stage, DS windows, breaks or how hard a difficulty feels.
//
//  Reading a stage line:
//      .stage(1, "0:07", "0:28", UPPER_PILLAR, LOWER_PILLAR, GAP)
//              ^   ^ start  ^ end   ^ obstacles that can spawn in this stage
//      .spikes("0:21", "0:28")        DS window: floor spikes come out
//      .spikes_and("1:18", "1:33", CHAIN)   DS window: spikes + chains allowed
//      .rest("0:49", "0:57")          BREAK: nothing new spawns
//
//  Stage 0 is automatic: it's everything before stage 1 starts (~6-7 seconds),
//  and shows the difficulty name and which sub modes are on.
//
//  Tuning numbers (bottom of each difficulty):
//      intensity(a, b)     how big/fast obstacles are in the first and last
//                          stage. The original Create Task went 1 -> 10.
//      caps(a, b, c...)    most obstacles on screen at once, one number per
//                          stage (Crowded adds 1, or 2 during a DS window).
//                          Fields (Inverse/Slow/Speed/Dark Aura) have their own
//                          cap: 1 field per 3 obstacles of cap.
//      max_obstacles(n)    one cap for every stage (Masochist: 6, like the original)
//      spacing(min, max)   random space between obstacles, in pixels
//      speed_variance(v)   0 = every obstacle in a stage moves at the same
//                          speed; higher = some are faster than others
//
//  all_obstacles() = the doc has no list for that stage yet, so everything is allowed.
// ============================================================================

package darkmoon;

// "import static" lets us write UPPER_PILLAR instead of ObstacleType.UPPER_PILLAR.
// The * means "every value in ObstacleType".
import static darkmoon.ObstacleType.*;

import java.util.List;

public final class DifficultyList {

    public static final Difficulty EASY = new Difficulty.Builder("easy", "Easy")
            .song("audio/Easy.mp3")
            .stage(1, "0:07", "0:28", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .spikes("0:21", "0:28")
            .stage(2, "0:28", "0:49", UPPER_PILLAR, LOWER_PILLAR, GAP, RISING_GAP, FALLING_GAP)
            .spikes("0:42", "0:49")
            .rest("0:49", "0:57")
            .stage(3, "0:57", "1:33", UPPER_PILLAR, LOWER_PILLAR, UPPER_REVOLVING_PILLAR, LOWER_REVOLVING_PILLAR,
                    GAP, RISING_GAP, FALLING_GAP)
            .spikes_and("1:18", "1:33", CHAIN)
            .stage(4, "1:33", "1:54", UPPER_PILLAR, LOWER_PILLAR, UPPER_REVOLVING_PILLAR, LOWER_REVOLVING_PILLAR,
                    GAP, RISING_GAP, FALLING_GAP, FLOATING_SQUARE)
            .intensity(1, 2.5)
            .caps(2, 2, 3, 4)
            .spacing(150, 180)
            .speed_variance(0)
            .build();

    public static final Difficulty NORMAL = new Difficulty.Builder("normal", "Normal")
            .song("audio/Normal.mp3")
            .stage(1, "0:06", "0:23", UPPER_PILLAR, LOWER_PILLAR, GAP, RISING_GAP, FALLING_GAP)
            .stage(2, "0:23", "0:56", UPPER_PILLAR, LOWER_PILLAR, UPPER_REVOLVING_PILLAR, LOWER_REVOLVING_PILLAR,
                    GAP, RISING_GAP, FALLING_GAP, FLOATING_SQUARE)
            .spikes("0:29", "0:31")
            .spikes("0:46", "0:48")
            .stage(3, "0:56", "1:29", UPPER_PILLAR, LOWER_PILLAR, UPPER_REVOLVING_PILLAR, LOWER_REVOLVING_PILLAR,
                    GAP, RISING_GAP, FALLING_GAP)
            .spikes("1:24", "1:29")
            .stage(4, "1:29", "1:55", UPPER_PILLAR, LOWER_PILLAR, ZIGZAG_GAP, SHAFT)
            .spikes("1:47", "1:55")
            // Stages 5-7: no obstacle lists in the doc yet, so EVERY obstacle is allowed for now.
            .stage(5, "1:55", "2:29", all_obstacles())
            .spikes("1:55", "2:04")
            .stage(6, "2:29", "2:46", all_obstacles())
            .spikes("2:35", "2:37")
            .stage(7, "2:46", "3:21", all_obstacles())
            .spikes("3:03", "3:20")
            .intensity(1.5, 4.5)
            .caps(2, 3, 4, 3, 5, 5, 5)                   // stage 4 drops back to 3 on purpose
            .spacing(120, 150)
            .speed_variance(0.5)
            .build();

    // Hard: the doc has the times and DS but no obstacle lists yet, so EVERY
    // obstacle is allowed in every stage for now (you'll fill these in).
    public static final Difficulty HARD = new Difficulty.Builder("hard", "Hard")
            .song("audio/Hard.mp3")
            .stage(1, "0:07", "0:26", all_obstacles())
            .stage(2, "0:26", "0:45", all_obstacles())
            .stage(3, "0:45", "1:14", all_obstacles())
            .stage(4, "1:14", "1:43", all_obstacles())
            .spikes("1:23", "1:43")
            .stage(5, "1:43", "2:02", all_obstacles())
            .stage(6, "2:02", "2:31", all_obstacles())
            .stage(7, "2:31", "3:09", all_obstacles())
            .stage(8, "3:09", "3:38", all_obstacles())
            .stage(9, "3:38", "3:57", all_obstacles())
            .stage(10, "3:57", "4:27", all_obstacles())
            .intensity(2.5, 7)
            .caps(3, 3, 4, 4, 5, 5, 6, 6, 6, 6)
            .spacing(95, 125)
            .speed_variance(1)
            .build();

    // Eternity: "the original but toned down so it's actually possible".
    // Unlocked by clearing Hard. No obstacle lists in the doc yet: everything allowed.
    public static final Difficulty ETERNITY = new Difficulty.Builder("eternity", "Eternity")
            .song("audio/Eternity.mp3")
            .stage(1, "0:06", "0:26", all_obstacles())
            .spikes("0:13", "0:26")
            .stage(2, "0:26", "0:52", all_obstacles())
            .spikes("0:39", "0:52")
            .stage(3, "0:52", "1:47", all_obstacles())
            .spikes("1:32", "1:47")
            .stage(4, "1:47", "2:14", all_obstacles())
            .stage(5, "2:14", "2:40", all_obstacles())
            .spikes("2:27", "2:40")
            .rest("2:40", "2:47")
            .stage(6, "2:47", "3:28", all_obstacles())
            .stage(7, "3:28", "3:55", all_obstacles())
            .stage(8, "3:55", "4:16", all_obstacles())
            .spikes("4:03", "4:16")
            .stage(9, "4:16", "4:29", all_obstacles())
            .stage(10, "4:29", "4:56", all_obstacles())
            .spikes("4:43", "4:56")
            .stage(11, "4:56", "5:16", all_obstacles())
            .intensity(3, 8.5)
            .caps(4, 5, 5, 5, 5, 6, 6, 6, 6, 6, 3)       // 5 until the break, 6 after it, the last stage drops to 3
            .spacing(80, 110)
            .speed_variance(2)
            .unlocked_by_clearing("hard")
            .build();

    // Masochist = Eternity with Infernal on. The original Create Task as it was:
    // original obstacles (pillars + gaps), original sizes, speeds and spawning.
    // (original_rules makes the spawner ignore the tuning numbers.)
    // Stage 14 is split in two by a 1 second break, so it's listed twice.
    public static final Difficulty MASOCHIST = new Difficulty.Builder("masochist", "Masochist")
            .song("audio/Masochist.mp3")
            .stage(1, "0:06", "0:40", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(2, "0:40", "1:18", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(3, "1:18", "1:56", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(4, "1:56", "2:22", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(5, "2:22", "2:47", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(6, "2:47", "3:02", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(7, "3:02", "3:28", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(8, "3:28", "3:53", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(9, "3:53", "4:32", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .spikes("4:06", "4:32")
            .stage(10, "4:32", "4:57", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .spikes("4:44", "4:57")
            .stage(11, "4:57", "5:23", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .stage(12, "5:23", "5:48", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .spikes("5:29", "5:48")
            .stage(13, "5:48", "6:14", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .spikes("6:01", "6:14")
            .stage(14, "6:14", "6:27", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .rest("6:27", "6:28")
            .stage(14, "6:28", "7:14", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .spikes("6:28", "7:14")
            .stage(15, "7:14", "7:26", UPPER_PILLAR, LOWER_PILLAR, GAP)
            .original_rules()
            .max_obstacles(6)
            .hidden()
            .unlocked_by_clearing("hard")
            .build();

    /** The order they appear in the menu (Masochist is hidden; it's Eternity + Infernal). */
    public static final List<Difficulty> ALL = List.of(EASY, NORMAL, HARD, ETERNITY, MASOCHIST);

    /** Every obstacle type (used for stages without a list yet). */
    private static ObstacleType[] all_obstacles() {
        return ObstacleType.values();   // .values() = every value of an enum, as an array
    }

    private DifficultyList() { }
}
