package babricseasons.season;

/**
 * Immutable visual and weather profile for one season.
 * RGB colors are stored as 0xRRGGBB.
 */
public record SeasonProfile(
        int skyColor,
        int grassColor,
        int foliageColor,
        float cloudDensity,
        int daylightTicks,
        float sunlightBrightness,
        int sunColor,
        int waterColor,
        int sunriseSunsetColor,
        int fogColor,
        float fogDensity,
        int cloudColor,
        SeasonWeatherProfile weather
) {
    public SeasonProfile {
        if (cloudDensity < 0.0F || cloudDensity > 1.0F) {
            throw new IllegalArgumentException("cloudDensity must be between 0 and 1");
        }
        if (daylightTicks <= 0 || daylightTicks >= SeasonCycle.DAY_TICKS) {
            throw new IllegalArgumentException("daylightTicks must be between 1 and 23999");
        }
        if (sunlightBrightness <= 0.0F) {
            throw new IllegalArgumentException("sunlightBrightness must be positive");
        }
        if (fogDensity <= 0.0F) {
            throw new IllegalArgumentException("fogDensity must be positive");
        }
        if (weather == null) {
            throw new IllegalArgumentException("weather profile is required");
        }
    }
}
