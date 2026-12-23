package babricseasons.mixin;

import babricseasons.season.SeasonCycle;
import babricseasons.season.SeasonRules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overworld's celestial phase is a function of its own calendar, not of which renderer
 * happens to be running. Beta retains the tick-time light commit, listener notification,
 * weather attenuation, chunk sky/block maximum and all gameplay predicates.
 */
@Mixin(World.class)
abstract class WorldSolarClockMixin {
    @Inject(method="method_198(F)F",at=@At("HEAD"),cancellable=true,require=1,remap=false)
    private void babricSeasons$solarPhase(float delta,CallbackInfoReturnable<Float> cir) {
        World w=(World)(Object)this;
        if(!SeasonRules.isSeasonalWorld(w)) return;
        long day=w.getTime();
        cir.setReturnValue(SeasonCycle.visualSkyAngle(day, delta, SeasonCycle.profile(day).daylightTicks()));
    }

    @Inject(method="method_151(F)I",at=@At("RETURN"),cancellable=true,require=1,remap=false)
    private void babricSeasons$seasonalSkyStrength(float delta,CallbackInfoReturnable<Integer> cir) {
        World w=(World)(Object)this;
        if(SeasonRules.isSeasonalWorld(w))
            cir.setReturnValue(SeasonCycle.applySunlightBrightness(cir.getReturnValueI(), SeasonRules.currentProfile(w).sunlightBrightness()));
    }
}
