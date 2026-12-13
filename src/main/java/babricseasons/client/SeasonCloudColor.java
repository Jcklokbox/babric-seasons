package babricseasons.client;

import babricseasons.season.Season;
import babricseasons.season.SeasonProfile;

/** Pure cloud vertex-color math shared by the renderer hook and smoke tests. */
public final class SeasonCloudColor {
    /**
     * Keep some of Beta's original cloud brightness while multiplying the rest
     * by the season tint. This controls cloud vertex color. Distant cloud
     * fragments are handled separately by SeasonCloudFogColor because Beta
     * applies fixed-function fog after texturing/vertex coloring.
     */
    public static final float TINT_STRENGTH = 0.55F;

    private SeasonCloudColor() {
    }

    public static float componentMultiplier(float tintComponent) {
        return componentMultiplier(tintComponent, TINT_STRENGTH);
    }

    public static float componentMultiplier(float tintComponent, float tintStrength) {
        if (tintStrength < 0.0F || tintStrength > 1.0F) {
            throw new IllegalArgumentException("tintStrength must be between 0 and 1");
        }
        return clamp((1.0F - tintStrength) + tintComponent * tintStrength);
    }

    public static float applyComponent(float vanillaComponent, float tintComponent) {
        return clamp(vanillaComponent * componentMultiplier(tintComponent));
    }

    public static float redMultiplier(Season season) {
        return componentMultiplier(component(season.profile(), 16));
    }

    public static float greenMultiplier(Season season) {
        return componentMultiplier(component(season.profile(), 8));
    }

    public static float blueMultiplier(Season season) {
        return componentMultiplier(component(season.profile(), 0));
    }

    public static float applyRed(float value, Season season) {
        return clamp(value * redMultiplier(season));
    }

    public static float applyGreen(float value, Season season) {
        return clamp(value * greenMultiplier(season));
    }

    public static float applyBlue(float value, Season season) {
        return clamp(value * blueMultiplier(season));
    }

    public static int packRgb(float red, float green, float blue) {
        int r = Math.round(clamp(red) * 255.0F);
        int g = Math.round(clamp(green) * 255.0F);
        int b = Math.round(clamp(blue) * 255.0F);
        return (r << 16) | (g << 8) | b;
    }

    public static float profileComponent(Season season, int shift) {
        return component(season.profile(), shift);
    }

    private static float component(SeasonProfile profile, int shift) {
        return ((profile.cloudColor() >> shift) & 0xFF) / 255.0F;
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
