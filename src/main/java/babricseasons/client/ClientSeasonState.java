package babricseasons.client;

import net.minecraft.world.World;

/**
 * Last-resort live-client fallback for visual APIs that expose no World/view
 * and execute outside every normal world-render scope.
 *
 * Render paths must use {@link SeasonVisualContext}; this class deliberately
 * does not expose a generic world() accessor so it cannot become the default
 * source of render state again.
 */
public final class ClientSeasonState {
    private static World fallbackWorld;

    private ClientSeasonState() {
    }

    public static void setFallbackWorld(World world) {
        fallbackWorld = world;
    }

    static World fallbackWorld() {
        return fallbackWorld;
    }
}
