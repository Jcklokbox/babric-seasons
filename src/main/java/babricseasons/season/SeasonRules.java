package babricseasons.season;

import net.minecraft.world.World;

/** Small boundary between the pure calendar and vanilla world rules. */
public final class SeasonRules {
    private SeasonRules() {
    }

    public static boolean isSeasonalWorld(World world) {
        return world != null && world.dimension != null && world.dimension.id == 0;
    }

    public static Season currentSeason(World world) {
        return SeasonCycle.fromWorldTime(world.getTime());
    }

    public static SeasonProfile currentProfile(World world) {
        return SeasonCycle.profile(world.getTime());
    }

    /**
     * Returns the current seasonal precipitation/surface regime for a vanilla
     * biome described by its original snow/rain flags.
     */
    public static PrecipitationMode precipitationMode(
            World world,
            boolean vanillaSnow,
            boolean vanillaRain
    ) {
        if (!isSeasonalWorld(world)) {
            return vanillaMode(vanillaSnow, vanillaRain);
        }
        return precipitationMode(currentSeason(world), vanillaSnow, vanillaRain);
    }

    /**
     * Precipitation policy for vanilla snowy/cold biomes:
     * snow in spring, autumn, and winter; rain only in summer.
     * Ordinary rain biomes snow only in winter. Dry biomes stay dry.
     */
    public static boolean shouldSnow(World world, boolean vanillaSnow, boolean vanillaRain) {
        return precipitationMode(world, vanillaSnow, vanillaRain) == PrecipitationMode.SNOW;
    }

    /** Complements {@link #shouldSnow}: non-snow precipitation is rain. */
    public static boolean shouldRain(World world, boolean vanillaSnow, boolean vanillaRain) {
        return precipitationMode(world, vanillaSnow, vanillaRain) == PrecipitationMode.RAIN;
    }

    static PrecipitationMode precipitationMode(
            Season season,
            boolean vanillaSnow,
            boolean vanillaRain
    ) {
        boolean precipitationCapable = vanillaSnow || vanillaRain;
        if (!precipitationCapable) {
            return PrecipitationMode.DRY;
        }

        if (season == Season.WINTER) {
            return PrecipitationMode.SNOW;
        }

        if (vanillaSnow && season != Season.SUMMER) {
            return PrecipitationMode.SNOW;
        }

        return PrecipitationMode.RAIN;
    }

    static boolean precipitationIsSnow(Season season, boolean vanillaSnow, boolean vanillaRain) {
        return precipitationMode(season, vanillaSnow, vanillaRain) == PrecipitationMode.SNOW;
    }

    static boolean precipitationIsRain(Season season, boolean vanillaSnow, boolean vanillaRain) {
        return precipitationMode(season, vanillaSnow, vanillaRain) == PrecipitationMode.RAIN;
    }

    private static PrecipitationMode vanillaMode(boolean vanillaSnow, boolean vanillaRain) {
        if (vanillaSnow) {
            return PrecipitationMode.SNOW;
        }
        if (vanillaRain) {
            return PrecipitationMode.RAIN;
        }
        return PrecipitationMode.DRY;
    }
}
