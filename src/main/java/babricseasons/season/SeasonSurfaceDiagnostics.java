package babricseasons.season;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.World;

/**
 * Tiny F3-only runtime counters for the seasonal surface pipeline.
 *
 * The counters intentionally live outside the mixin package and are keyed by
 * World with weak references. They make runtime wiring observable: if the
 * active-chunk pass is running, "p" and "c" change even before a target block
 * is encountered. Counters reset automatically on a season change.
 */
public final class SeasonSurfaceDiagnostics {
    private static final Map<World, Stats> STATS = new WeakHashMap<>();

    private SeasonSurfaceDiagnostics() {
    }

    public static synchronized void recordPass(World world, int activeChunkCount) {
        Stats stats = stats(world);
        stats.passes++;
        stats.activeChunks = activeChunkCount;
    }

    public static synchronized void recordSnowMelt(World world) {
        stats(world).snowMelts++;
    }

    public static synchronized void recordIceMelt(World world) {
        stats(world).iceMelts++;
    }

    public static synchronized void recordFreeze(World world) {
        stats(world).freezes++;
    }

    public static synchronized String debugString(World world) {
        if (!SeasonRules.isSeasonalWorld(world)) {
            return "off";
        }

        Stats stats = stats(world);
        return "p=" + stats.passes
                + " c=" + stats.activeChunks
                + " sm=" + stats.snowMelts
                + " im=" + stats.iceMelts
                + " fr=" + stats.freezes;
    }

    private static Stats stats(World world) {
        Season season = SeasonRules.currentSeason(world);
        Stats stats = STATS.get(world);
        if (stats == null || stats.season != season) {
            stats = new Stats(season);
            STATS.put(world, stats);
        }
        return stats;
    }

    private static final class Stats {
        private final Season season;
        private long passes;
        private int activeChunks;
        private long snowMelts;
        private long iceMelts;
        private long freezes;

        private Stats(Season season) {
            this.season = season;
        }
    }
}
