package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.season.SeasonProfile;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces only the biome's base sky RGB; World keeps vanilla lighting/weather shading. */
@Mixin(Biome.class)
public abstract class BiomeSkyColorMixin {
    @Inject(method = "method_796(F)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void babricSeasons$seasonalSkyColor(float temperature, CallbackInfoReturnable<Integer> cir) {
        SeasonProfile profile = SeasonVisualContext.profileOrFallback();
        if (profile != null) {
            cir.setReturnValue(profile.skyColor());
        }
    }
}
