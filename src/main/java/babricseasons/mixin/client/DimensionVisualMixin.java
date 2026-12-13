package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.client.SeasonVisuals;
import babricseasons.season.SeasonCycle;
import babricseasons.season.SeasonProfile;
import babricseasons.season.SeasonRules;
import net.minecraft.world.World;
import net.minecraft.world.dimension.Dimension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Seasonal visual clock and sunrise/sunset tint, scoped strictly to rendering. */
@Mixin(Dimension.class)
public abstract class DimensionVisualMixin {
    @Inject(method = "method_1771(JF)F", at = @At("HEAD"), cancellable = true, remap = false)
    private void babricSeasons$seasonalVisualTime(
            long time,
            float tickDelta,
            CallbackInfoReturnable<Float> cir
    ) {
        World world = SeasonVisualContext.visualTimeWorld();
        if (!SeasonRules.isSeasonalWorld(world)
                || world.dimension != (Dimension) (Object) this) {
            return;
        }

        SeasonProfile profile = SeasonVisualContext.profile(world);
        if (profile == null) {
            return;
        }

        cir.setReturnValue(SeasonCycle.visualSkyAngle(time, tickDelta, profile.daylightTicks()));
    }

    @Inject(method = "method_1761(FF)[F", at = @At("RETURN"), cancellable = true, remap = false)
    private void babricSeasons$seasonalSunriseSunset(
            float timeOfDay,
            float tickDelta,
            CallbackInfoReturnable<float[]> cir
    ) {
        float[] vanilla = cir.getReturnValue();
        World world = SeasonVisualContext.skyWorld();
        if (vanilla == null
                || !SeasonRules.isSeasonalWorld(world)
                || world.dimension != (Dimension) (Object) this) {
            return;
        }

        SeasonProfile profile = SeasonVisualContext.profile(world);
        if (profile == null) {
            return;
        }
        int tint = profile.sunriseSunsetColor();
        float[] seasonal = vanilla.clone();
        seasonal[0] = SeasonVisuals.clampColor(seasonal[0] * SeasonVisuals.red(tint));
        seasonal[1] = SeasonVisuals.clampColor(seasonal[1] * SeasonVisuals.green(tint));
        seasonal[2] = SeasonVisuals.clampColor(seasonal[2] * SeasonVisuals.blue(tint));
        cir.setReturnValue(seasonal);
    }
}
