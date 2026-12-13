package babricseasons.season;

/**
 * Immutable season state derived from one observed world-time value.
 *
 * Render code captures this once at a render boundary so every nested visual
 * calculation for that view uses the same season/profile even if the backing
 * World is mutated while the pass is in progress.
 */
public record SeasonSnapshot(long worldTime, Season season, SeasonProfile profile) {
    public static SeasonSnapshot at(long worldTime) {
        Season season = SeasonCycle.fromWorldTime(worldTime);
        return new SeasonSnapshot(worldTime, season, season.profile());
    }
}
