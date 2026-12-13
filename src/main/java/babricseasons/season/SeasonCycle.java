package babricseasons.season;

/**
 * The complete calendar. There is no stored season state: the current season
 * is a pure function of Minecraft world time.
 */
public final class SeasonCycle {
    public static final long DAY_TICKS = 24_000L;
    public static final long SEASON_DAYS = 24L;
    public static final long SEASON_TICKS = DAY_TICKS * SEASON_DAYS;
    public static final long YEAR_DAYS = SEASON_DAYS * Season.values().length;
    public static final int VANILLA_DAYLIGHT_TICKS = 12_000;

    private static final Season[] SEASONS = Season.values();

    private SeasonCycle() {
    }

    public static Season fromWorldTime(long worldTime) {
        long seasonNumber = Math.floorDiv(worldTime, SEASON_TICKS);
        int index = (int) Math.floorMod(seasonNumber, (long) SEASONS.length);
        return SEASONS[index];
    }

    public static SeasonProfile profile(long worldTime) {
        return fromWorldTime(worldTime).profile();
    }

    /** Returns the 1-based day inside the current season (1..24). */
    public static long dayInSeason(long worldTime) {
        long day = Math.floorDiv(worldTime, DAY_TICKS);
        return Math.floorMod(day, SEASON_DAYS) + 1L;
    }

    /**
     * Converts the real tick inside a 24,000-tick day into the vanilla visual
     * clock. [0, daylightTicks) maps to vanilla day [0, 12000), and the
     * remaining ticks map to vanilla night [12000, 24000). The actual
     * worldTime is never modified by this conversion.
     */
    public static double visualTickOfDay(long worldTime, float tickDelta, int daylightTicks) {
        if (daylightTicks <= 0 || daylightTicks >= DAY_TICKS) {
            throw new IllegalArgumentException("daylightTicks must be between 1 and 23999");
        }

        double tick = Math.floorMod(worldTime, DAY_TICKS) + tickDelta;
        tick %= DAY_TICKS;
        if (tick < 0.0D) {
            tick += DAY_TICKS;
        }

        if (tick < daylightTicks) {
            return tick * VANILLA_DAYLIGHT_TICKS / daylightTicks;
        }

        return VANILLA_DAYLIGHT_TICKS
                + (tick - daylightTicks) * VANILLA_DAYLIGHT_TICKS / (DAY_TICKS - daylightTicks);
    }

    /**
     * Beta 1.7.3's exact celestial-angle curve evaluated on the seasonal
     * visual clock rather than on raw worldTime.
     */
    public static float visualSkyAngle(long worldTime, float tickDelta, int daylightTicks) {
        double visualTick = visualTickOfDay(worldTime, tickDelta, daylightTicks);
        float angle = (float) (visualTick / DAY_TICKS) - 0.25F;

        if (angle < 0.0F) {
            angle += 1.0F;
        }
        if (angle > 1.0F) {
            angle -= 1.0F;
        }

        float linear = angle;
        angle = 1.0F - (float) ((Math.cos(angle * Math.PI) + 1.0D) / 2.0D);
        return linear + (angle - linear) / 3.0F;
    }

    /**
     * Applies a visual sunlight multiplier to the 0..15 sky-light level by
     * converting Beta's ambient-darkness value back and forth. This does not
     * alter saved light data or block-emitted light.
     */
    public static int applySunlightBrightness(int ambientDarkness, float multiplier) {
        int clampedDarkness = Math.max(0, Math.min(15, ambientDarkness));
        int skyLight = 15 - clampedDarkness;
        int adjustedSkyLight = Math.round(skyLight * multiplier);
        adjustedSkyLight = Math.max(0, Math.min(15, adjustedSkyLight));
        return 15 - adjustedSkyLight;
    }

    /**
     * Debug helper: jump to the first day of the next season while preserving
     * the current time of day. No extra season state is stored.
     */
    public static long nextSeasonTime(long worldTime) {
        long seasonNumber = Math.floorDiv(worldTime, SEASON_TICKS);
        long timeOfDay = Math.floorMod(worldTime, DAY_TICKS);
        return Math.addExact(Math.multiplyExact(seasonNumber + 1L, SEASON_TICKS), timeOfDay);
    }
}
