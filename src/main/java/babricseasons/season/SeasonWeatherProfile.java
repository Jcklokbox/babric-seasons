package babricseasons.season;

/**
 * Vanilla-weather timing policy for one season. All values are ticks.
 * No custom weather state is persisted; vanilla WorldProperties remains authoritative.
 */
public record SeasonWeatherProfile(
        int clearMinTicks,
        int clearMaxTicks,
        int precipitationMinTicks,
        int precipitationMaxTicks,
        float thunderChance,
        int thunderMinTicks,
        int thunderMaxTicks
) {
    public SeasonWeatherProfile {
        requireRange("clear", clearMinTicks, clearMaxTicks);
        requireRange("precipitation", precipitationMinTicks, precipitationMaxTicks);
        if (thunderChance < 0.0F || thunderChance > 1.0F) {
            throw new IllegalArgumentException("thunderChance must be between 0 and 1");
        }
        if (thunderChance == 0.0F) {
            if (thunderMinTicks != 0 || thunderMaxTicks != 0) {
                throw new IllegalArgumentException("disabled thunder must use a 0..0 duration");
            }
        } else {
            requireRange("thunder", thunderMinTicks, thunderMaxTicks);
        }
    }

    public int randomClearTicks(java.util.Random random) {
        return between(random, clearMinTicks, clearMaxTicks);
    }

    public int randomPrecipitationTicks(java.util.Random random) {
        return between(random, precipitationMinTicks, precipitationMaxTicks);
    }

    public int randomThunderTicks(java.util.Random random) {
        return thunderChance == 0.0F ? 0 : between(random, thunderMinTicks, thunderMaxTicks);
    }

    private static int between(java.util.Random random, int min, int max) {
        if (min == max) {
            return min;
        }
        return min + random.nextInt(max - min + 1);
    }

    private static void requireRange(String name, int min, int max) {
        if (min <= 0 || max < min) {
            throw new IllegalArgumentException(name + " range must be positive and ordered");
        }
    }
}
