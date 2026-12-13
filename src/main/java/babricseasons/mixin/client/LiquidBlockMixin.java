package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.season.SeasonColor;
import babricseasons.season.SeasonProfile;
import net.minecraft.block.Block;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.material.Material;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies the same 65/35 seasonal-to-vanilla blend to water, never lava. */
@Mixin(LiquidBlock.class)
public abstract class LiquidBlockMixin {
    @Inject(
            method = "method_1600(Lnet/minecraft/class_14;III)I",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private void babricSeasons$seasonalWaterColor(
            BlockView view,
            int x,
            int y,
            int z,
            CallbackInfoReturnable<Integer> cir
    ) {
        Block block = (Block) (Object) this;
        if (block.material != Material.WATER) {
            return;
        }

        World world = SeasonVisualContext.worldFor(view);
        SeasonProfile profile = SeasonVisualContext.profile(world);
        if (profile == null) {
            return;
        }

        cir.setReturnValue(SeasonColor.blendWithSeason(cir.getReturnValue(), profile.waterColor()));
    }
}
