package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes World-level visual queries self-describing render boundaries. This is
 * important for previews/offscreen callers that ask a World for sky/cloud
 * state directly instead of entering the normal WorldRenderer first.
 */
@Mixin(World.class)
public abstract class WorldVisualQueryMixin {
    @Inject(
            method = "method_279(Lnet/minecraft/class_57;F)Lnet/minecraft/class_26;",
            at = @At("HEAD"),
            remap = false
    )
    private void babricSeasons$enterSkyColor(
            Entity entity,
            float tickDelta,
            CallbackInfoReturnable<Vec3d> cir
    ) {
        SeasonVisualContext.pushWorld((World) (Object) this);
    }

    @Inject(
            method = "method_279(Lnet/minecraft/class_57;F)Lnet/minecraft/class_26;",
            at = @At("RETURN"),
            remap = false
    )
    private void babricSeasons$leaveSkyColor(
            Entity entity,
            float tickDelta,
            CallbackInfoReturnable<Vec3d> cir
    ) {
        SeasonVisualContext.popWorld();
    }

    @Inject(
            method = "method_282(F)Lnet/minecraft/class_26;",
            at = @At("HEAD"),
            remap = false
    )
    private void babricSeasons$enterCloudColor(
            float tickDelta,
            CallbackInfoReturnable<Vec3d> cir
    ) {
        SeasonVisualContext.pushWorld((World) (Object) this);
    }

    @Inject(
            method = "method_282(F)Lnet/minecraft/class_26;",
            at = @At("RETURN"),
            remap = false
    )
    private void babricSeasons$leaveCloudColor(
            float tickDelta,
            CallbackInfoReturnable<Vec3d> cir
    ) {
        SeasonVisualContext.popWorld();
    }
}
