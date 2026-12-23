package babricseasons.client;

import babricseasons.season.SeasonCycle;
import babricseasons.season.SeasonProfile;
import babricseasons.season.SeasonRules;
import net.minecraft.world.World;

/** Render-only calculations that deliberately leave authoritative world state alone. */
public final class SeasonVisuals {
    private SeasonVisuals() {
    }

    public static int ambientDarkness(World world, float tickDelta) {
        // Public compatibility entry point (e.g. Memento capture). Same committed
        // sample as terrain/entities throughout a tick; no double attenuation.
        return world == null ? 0 : world.ambientDarkness;
    }

    public static float red(int rgb) {
        return ((rgb >> 16) & 0xFF) / 255.0F;
    }

    public static float green(int rgb) {
        return ((rgb >> 8) & 0xFF) / 255.0F;
    }

    public static float blue(int rgb) {
        return (rgb & 0xFF) / 255.0F;
    }

    public static float blendComponent(float vanilla, float seasonal, float seasonalWeight) {
        if (seasonalWeight < 0.0F || seasonalWeight > 1.0F) {
            throw new IllegalArgumentException("seasonalWeight must be between 0 and 1");
        }
        return clampColor(vanilla * (1.0F - seasonalWeight) + seasonal * seasonalWeight);
    }

    public static float tintMultiplier(float tintComponent, float strength) {
        if (strength < 0.0F || strength > 1.0F) {
            throw new IllegalArgumentException("strength must be between 0 and 1");
        }
        return (1.0F - strength) + tintComponent * strength;
    }

    public static float clampColor(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
