// ============================================================================
//  DangerWindow.java  -  a "DS" (difficulty spike) from the planning doc
// ============================================================================
//  e.g. [DS (0:21 - 0:28): Spikes come out of the ground]
//  During the window the floor spikes come up, and optionally extra obstacle
//  types can spawn (Easy stage 3's DS adds Floor Chains).
// ============================================================================

package darkmoon;

import java.util.List;

public final class DangerWindow {
    public final double start_seconds;
    public final double end_seconds;
    public final boolean spikes;                       // do the floor spikes come out?
    public final List<ObstacleType> extra_obstacles;   // added to the stage's list

    public DangerWindow(double start_seconds, double end_seconds, boolean spikes, List<ObstacleType> extra_obstacles) {
        this.start_seconds = start_seconds;
        this.end_seconds = end_seconds;
        this.spikes = spikes;
        this.extra_obstacles = List.copyOf(extra_obstacles);
    }

    /** Is the song time inside this window? */
    public boolean contains(double seconds) {
        return seconds >= start_seconds && seconds < end_seconds;
    }
}
