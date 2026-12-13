package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives direct BlockRenderManager users the same render-world propagation that
 * ChunkBuilder already receives from its explicit World field.
 */
@Mixin(BlockRenderManager.class)
public abstract class BlockRenderManagerVisualContextMixin {
    @Shadow
    private BlockView blockView;

    @Inject(
            method = "method_57(Lnet/minecraft/class_17;III)Z",
            at = @At("HEAD"),
            remap = false
    )
    private void babricSeasons$enterBlockRender(
            Block block,
            int x,
            int y,
            int z,
            CallbackInfoReturnable<Boolean> cir
    ) {
        SeasonVisualContext.pushWorld(SeasonVisualContext.worldFor(blockView));
    }

    @Inject(
            method = "method_57(Lnet/minecraft/class_17;III)Z",
            at = @At("RETURN"),
            remap = false
    )
    private void babricSeasons$leaveBlockRender(
            Block block,
            int x,
            int y,
            int z,
            CallbackInfoReturnable<Boolean> cir
    ) {
        SeasonVisualContext.popWorld();
    }
}
