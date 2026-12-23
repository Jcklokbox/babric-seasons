package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.client.SpringTerrainTint;
import babricseasons.season.SeasonColor;
import babricseasons.season.SeasonProfile;
import net.minecraft.client.color.world.GrassColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies the seasonal base to every vanilla use of Beta's grass colormap. */
@Mixin(GrassColors.class)
public abstract class GrassColorsMixin {
    @Inject(method = "method_981(DD)I", at = @At("RETURN"), cancellable = true, remap = false)
    private static void babricSeasons$seasonalGrassColor(
            double temperature,
            double humidity,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (SpringTerrainTint.wantsRawBase()) return;
        SeasonProfile profile = SeasonVisualContext.profileOrFallback();
        if (profile == null) {
            return;
        }
        cir.setReturnValue(SeasonColor.blendWithSeason(cir.getReturnValue(), profile.grassColor()));
    }
}
