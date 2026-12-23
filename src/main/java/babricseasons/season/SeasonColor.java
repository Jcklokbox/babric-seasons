package babricseasons.season;

/** Client-safe pure RGB helpers kept here so they can be tested without Minecraft. */
public final class SeasonColor {
    /** Seasonal base contributes 65%, preserving some Beta biome/leaf variation. */
    public static final int SEASON_WEIGHT = 166;

    private SeasonColor() {
    }

    public static int blendWithSeason(int vanillaColor, int seasonalColor) {
        return blend(vanillaColor, seasonalColor, SEASON_WEIGHT);
    }

    public static int blend(int baseColor, int overlayColor, int overlayWeight) {
        if (overlayWeight < 0 || overlayWeight > 255) {
            throw new IllegalArgumentException("overlayWeight must be between 0 and 255");
        }

        int baseWeight = 255 - overlayWeight;
        int r = (((baseColor >> 16) & 0xFF) * baseWeight + ((overlayColor >> 16) & 0xFF) * overlayWeight + 127) / 255;
        int g = (((baseColor >> 8) & 0xFF) * baseWeight + ((overlayColor >> 8) & 0xFF) * overlayWeight + 127) / 255;
        int b = ((baseColor & 0xFF) * baseWeight + (overlayColor & 0xFF) * overlayWeight + 127) / 255;
        return (r << 16) | (g << 8) | b;
    }
}
