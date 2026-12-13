package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.client.SeasonVisuals;
import babricseasons.season.SeasonProfile;
import babricseasons.season.SeasonRules;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Seasonal base atmospheric fog color. Clouds additionally use a cloud-pass fog policy. */
@Mixin(World.class)
public abstract class WorldAtmosphereMixin {
    /**
     * World.getFogColor is itself a world-bound visual query. Opening the scope
     * here makes direct/offscreen callers use this World's season and visual
     * clock even when no WorldRenderer scope surrounds the call.
     */
    @Inject(
            method = "method_284(F)Lnet/minecraft/class_26;",
            at = @At("HEAD"),
            remap = false
    )
    private void babricSeasons$enterFogColor(
            float tickDelta,
            CallbackInfoReturnable<Vec3d> cir
    ) {
        SeasonVisualContext.pushWorld((World) (Object) this);
    }

    /**
     * Apply the seasonal fog tint to Beta's base atmospheric fog source, before
     * GameRenderer performs its vanilla render-distance/time/weather blending.
     */
    @Inject(
            method = "method_284(F)Lnet/minecraft/class_26;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private void babricSeasons$seasonalBaseFogColor(
            float tickDelta,
            CallbackInfoReturnable<Vec3d> cir
    ) {
        try {
            World world = (World) (Object) this;
            Vec3d vanilla = cir.getReturnValue();
            if (vanilla == null || !SeasonRules.isSeasonalWorld(world)) {
                return;
            }

            SeasonProfile profile = SeasonVisualContext.profile(world);
            if (profile == null) {
                return;
            }
            int tint = profile.fogColor();
            double red = SeasonVisuals.blendComponent(
                    (float) vanilla.x, SeasonVisuals.red(tint), 0.60F
            );
            double green = SeasonVisuals.blendComponent(
                    (float) vanilla.y, SeasonVisuals.green(tint), 0.60F
            );
            double blue = SeasonVisuals.blendComponent(
                    (float) vanilla.z, SeasonVisuals.blue(tint), 0.60F
            );
            cir.setReturnValue(Vec3d.create(red, green, blue));
        } finally {
            SeasonVisualContext.popWorld();
        }
    }
}
