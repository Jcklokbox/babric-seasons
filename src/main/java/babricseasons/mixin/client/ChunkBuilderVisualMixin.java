package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.client.SeasonVisuals;
import babricseasons.season.SeasonRules;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Only the seasonal colour scope; light is the authoritative value, never temporarily mutated.
 */
@Mixin(ChunkBuilder.class)
public abstract class ChunkBuilderVisualMixin {
    @Shadow
    public World world;

    @Inject(method = "method_296()V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterTerrainBuild(CallbackInfo ci) {
        SeasonVisualContext.pushTerrain(world);
    }

    @Inject(method = "method_296()V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveTerrainBuild(CallbackInfo ci) {
        SeasonVisualContext.popTerrain();
    }
}
