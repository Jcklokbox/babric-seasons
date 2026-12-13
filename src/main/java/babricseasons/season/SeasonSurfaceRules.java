package babricseasons.season;

/** Pure decision/index helpers for the seasonal surface pass. */
public final class SeasonSurfaceRules {
    public static final int FREEZE_BLOCK_LIGHT_LIMIT = 10;
    public static final int LOCAL_COLUMN_COUNT = 16 * 16;

    /**
     * One surface probe per active chunk every 8 world ticks. A full 16x16
     * surface traversal therefore takes 2048 ticks (about 102.4 seconds at
     * 20 TPS) instead of looking like an almost instant wipe/fill.
     */
    public static final int SAMPLE_INTERVAL_TICKS = 8;
    public static final int FULL_TRAVERSAL_TICKS = LOCAL_COLUMN_COUNT * SAMPLE_INTERVAL_TICKS;

    /**
     * Fixed shuffled 0..255 permutation. It is generated once from a constant
     * seed and never consumes Minecraft's World.random. Sequential sample
     * ordinals consequently jump around the chunk instead of walking X/Z rows.
     */
    private static final int[] COLUMN_PERMUTATION = createColumnPermutation();

    private SeasonSurfaceRules() {
    }

    /**
     * Spreads active chunks across the eight cadence slots so the whole loaded
     * area does not probe on the same world tick.
     */
    public static boolean shouldSample(long surfaceTick, int chunkX, int chunkZ) {
        int cadencePhase = chunkHash(chunkX, chunkZ) & (SAMPLE_INTERVAL_TICKS - 1);
        return Math.floorMod(surfaceTick + cadencePhase, SAMPLE_INTERVAL_TICKS) == 0L;
    }

    /**
     * Returns the monotonically increasing sample ordinal for a fixed chunk on
     * one of its eligible cadence ticks.
     */
    public static long sampleOrdinal(long surfaceTick, int chunkX, int chunkZ) {
        int cadencePhase = chunkHash(chunkX, chunkZ) & (SAMPLE_INTERVAL_TICKS - 1);
        return Math.floorDiv(surfaceTick + cadencePhase, SAMPLE_INTERVAL_TICKS);
    }

    /**
     * Maps a sequential per-chunk sample ordinal to a shuffled local 0..255
     * column index. For every fixed chunk, any 256 consecutive ordinals visit
     * all 256 columns exactly once, but in a deliberately non-row-major order.
     */
    public static int localColumnIndex(long sampleOrdinal, int chunkX, int chunkZ) {
        int hash = chunkHash(chunkX, chunkZ);
        int sequencePhase = (hash >>> 8) & 255;
        int coordinateMask = (hash >>> 16) & 255;
        int slot = ((int) sampleOrdinal + sequencePhase) & 255;
        return COLUMN_PERMUTATION[slot] ^ coordinateMask;
    }

    public static boolean shouldMeltSnow(PrecipitationMode mode, boolean snowLayerAtSurface) {
        return mode == PrecipitationMode.RAIN && snowLayerAtSurface;
    }

    public static boolean shouldMeltIce(PrecipitationMode mode, boolean iceAtSurface) {
        return mode == PrecipitationMode.RAIN && iceAtSurface;
    }

    public static boolean shouldFreezeWater(
            PrecipitationMode mode,
            boolean stillSourceWaterAtSurface,
            int blockLight
    ) {
        return mode == PrecipitationMode.SNOW
                && stillSourceWaterAtSurface
                && blockLight < FREEZE_BLOCK_LIGHT_LIMIT;
    }

    private static int[] createColumnPermutation() {
        int[] permutation = new int[LOCAL_COLUMN_COUNT];
        for (int i = 0; i < permutation.length; ++i) {
            permutation[i] = i;
        }

        int state = 0x51A7B173;
        for (int i = permutation.length - 1; i > 0; --i) {
            state = xorshift32(state);
            int j = Integer.remainderUnsigned(state, i + 1);
            int tmp = permutation[i];
            permutation[i] = permutation[j];
            permutation[j] = tmp;
        }
        return permutation;
    }

    private static int xorshift32(int value) {
        value ^= value << 13;
        value ^= value >>> 17;
        value ^= value << 5;
        return value;
    }

    private static int chunkHash(int chunkX, int chunkZ) {
        int value = chunkX * 0x1F123BB5 ^ chunkZ * 0x5F356495 ^ 0x6D2B79F5;
        value ^= value >>> 16;
        value *= 0x7FEB352D;
        value ^= value >>> 15;
        value *= 0x846CA68B;
        value ^= value >>> 16;
        return value;
    }
}
