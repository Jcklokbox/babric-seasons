package babricseasons.mixin;

import babricseasons.season.SeasonRules;
import babricseasons.season.SeasonWeatherContext;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Seasonalizes vanilla biome precipitation only while a world weather operation
 * is active. The biome objects themselves are never mutated.
 */
@Mixin(Biome.class)
public abstract class BiomeWeatherMixin {
    @Inject(method = "method_793()Z", at = @At("RETURN"), cancellable = true, remap = false)
    private void babricSeasons$seasonalSnow(CallbackInfoReturnable<Boolean> cir) {
        if (SeasonWeatherContext.isVanillaBiomeQuery()) {
            return;
        }

        World world = SeasonWeatherContext.currentWorld();
        if (!SeasonRules.isSeasonalWorld(world)) {
            return;
        }

        Biome biome = (Biome) (Object) this;
        boolean vanillaSnow = cir.getReturnValue();
        boolean vanillaRain;
        SeasonWeatherContext.beginVanillaBiomeQuery();
        try {
            vanillaRain = biome.canRain();
        } finally {
            SeasonWeatherContext.endVanillaBiomeQuery();
        }

        cir.setReturnValue(SeasonWeatherContext.shouldSnow(world, vanillaSnow, vanillaRain));
    }

    @Inject(method = "method_794()Z", at = @At("RETURN"), cancellable = true, remap = false)
    private void babricSeasons$seasonalRain(CallbackInfoReturnable<Boolean> cir) {
        if (SeasonWeatherContext.isVanillaBiomeQuery()) {
            return;
        }

        World world = SeasonWeatherContext.currentWorld();
        if (!SeasonRules.isSeasonalWorld(world)) {
            return;
        }

        Biome biome = (Biome) (Object) this;
        boolean vanillaRain = cir.getReturnValue();
        boolean vanillaSnow;
        SeasonWeatherContext.beginVanillaBiomeQuery();
        try {
            vanillaSnow = biome.canSnow();
        } finally {
            SeasonWeatherContext.endVanillaBiomeQuery();
        }

        cir.setReturnValue(SeasonWeatherContext.shouldRain(world, vanillaSnow, vanillaRain));
    }
}
