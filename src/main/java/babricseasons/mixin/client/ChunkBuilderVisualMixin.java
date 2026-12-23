package babricseasons.mixin.client;

import babricseasons.client.SeasonVisualContext;
import babricseasons.client.SpringTerrainTint;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Per-mesh colour cache lifetime, even when another renderer throws. Never writes world light. */
@Mixin(ChunkBuilder.class)
public abstract class ChunkBuilderVisualMixin {
    @Shadow public World world;
    @WrapMethod(method="method_296()V",remap=false)
    private void babricSeasons$compileWithTerrainScope(Operation<Void> original) {
        SeasonVisualContext.pushTerrain(world);
        try {
            SpringTerrainTint.enterBuild();
            try { original.call(); } finally { SpringTerrainTint.leaveBuild(); }
        } finally { SeasonVisualContext.popTerrain(); }
    }
}
