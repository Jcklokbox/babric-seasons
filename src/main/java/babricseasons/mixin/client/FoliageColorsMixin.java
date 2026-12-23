package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.client.SpringTerrainTint;
import babricseasons.season.SeasonColor;
import babricseasons.season.SeasonProfile;
import net.minecraft.client.color.world.FoliageColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies the seasonal base to normal, birch and spruce foliage colors. */
@Mixin(FoliageColors.class)
public abstract class FoliageColorsMixin {
    @Inject(method = "method_1080(DD)I", at = @At("RETURN"), cancellable = true, remap = false)
    private static void babricSeasons$seasonalBiomeFoliage(
            double temperature,
            double humidity,
            CallbackInfoReturnable<Integer> cir
    ) {
        applySeason(cir);
    }

    @Inject(
            method = {"method_1083()I", "method_1079()I", "method_1082()I"},
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private static void babricSeasons$seasonalFixedFoliage(CallbackInfoReturnable<Integer> cir) {
        applySeason(cir);
    }

    private static void applySeason(CallbackInfoReturnable<Integer> cir) {
        if (SpringTerrainTint.wantsRawBase()) return;
        SeasonProfile profile = SeasonVisualContext.profileOrFallback();
        if (profile == null) {
            return;
        }
        cir.setReturnValue(SeasonColor.blendWithSeason(cir.getReturnValue(), profile.foliageColor()));
    }
}
