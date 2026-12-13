package babricseasons.client;

import babricseasons.season.Season;

/**
 * Cloud-pass fog policy.
 *
 * Beta renders clouds with fixed-function GL fog enabled. The cloud-only fog
 * target therefore follows the already dynamic sky color, with only a mild
 * seasonal darkening/tint. This keeps distant Autumn/Winter clouds below the
 * sky without collapsing both seasons into the same near-black gray.
 */
public final class SeasonCloudFogColor {
    public static final float FOG_TINT_STRENGTH = 0.20F;

    private SeasonCloudFogColor() {
    }

    public static boolean overridesFog(Season season) {
        return season == Season.AUTUMN || season == Season.WINTER;
    }

    public static float red(float skyRed, Season season) {
        return apply(skyRed, season, 16);
    }

    public static float green(float skyGreen, Season season) {
        return apply(skyGreen, season, 8);
    }

    public static float blue(float skyBlue, Season season) {
        return apply(skyBlue, season, 0);
    }

    public static float fogged(float vertex, float fogColor, float fogFactor) {
        float factor = clamp(fogFactor);
        return clamp(fogColor * (1.0F - factor) + vertex * factor);
    }

    public static float alphaBlend(float source, float destination, float alpha) {
        float a = clamp(alpha);
        return clamp(source * a + destination * (1.0F - a));
    }

    private static float apply(float skyComponent, Season season, int shift) {
        float tint = SeasonCloudColor.profileComponent(season, shift);
        float multiplier = SeasonCloudColor.componentMultiplier(tint, FOG_TINT_STRENGTH);
        return clamp(skyComponent * multiplier);
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
