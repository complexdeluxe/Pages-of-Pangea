// ============================================================================
//  StageInfo.java  -  one stage of a difficulty
// ============================================================================
//  e.g. Easy Stage 1 [0:07 - 0:28]: Upper Pillars, Lower Pillars, Gaps.
//  A plain "data holder" class: just fields, filled in once.
// ============================================================================

package darkmoon;

import java.util.List;

public final class StageInfo {
    public final int number;              // 1, 2, 3...
    public final double start_seconds;    // when this stage begins (song time)
    public final double end_seconds;      // when it ends
    /** Which obstacles can spawn during this stage. */
    public final List<ObstacleType> obstacles;

    public StageInfo(int number, double start_seconds, double end_seconds, List<ObstacleType> obstacles) {
        this.number = number;
        this.start_seconds = start_seconds;
        this.end_seconds = end_seconds;
        // List.copyOf makes a copy that can't be changed later (safer).
        this.obstacles = List.copyOf(obstacles);
    }
}
