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
 * Alters only the skylight value seen while Beta compiles terrain display
 * lists, then restores the authoritative World value immediately afterward.
 */
@Mixin(ChunkBuilder.class)
public abstract class ChunkBuilderVisualMixin {
    @Shadow
    public World world;

    @Unique
    private int babricSeasons$originalAmbientDarkness;

    @Unique
    private boolean babricSeasons$changedAmbientDarkness;

    @Inject(method = "method_296()V", at = @At("HEAD"), remap = false)
    private void babricSeasons$enterTerrainBuild(CallbackInfo ci) {
        SeasonVisualContext.pushTerrain(world);
        babricSeasons$changedAmbientDarkness = false;

        if (!SeasonRules.isSeasonalWorld(world)) {
            return;
        }

        babricSeasons$originalAmbientDarkness = world.ambientDarkness;
        world.ambientDarkness = SeasonVisuals.ambientDarkness(world, 1.0F);
        babricSeasons$changedAmbientDarkness = true;
    }

    @Inject(method = "method_296()V", at = @At("RETURN"), remap = false)
    private void babricSeasons$leaveTerrainBuild(CallbackInfo ci) {
        if (babricSeasons$changedAmbientDarkness) {
            world.ambientDarkness = babricSeasons$originalAmbientDarkness;
            babricSeasons$changedAmbientDarkness = false;
        }
        SeasonVisualContext.popTerrain();
    }
}
