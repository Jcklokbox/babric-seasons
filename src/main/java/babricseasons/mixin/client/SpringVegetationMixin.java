package babricseasons.mixin.client;

import babricseasons.client.SpringTerrainTint;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.block.GrassBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;

/** Keep the real block coordinates, including when Beta offsets its climate lookup for tall grass. */
@Mixin({GrassBlock.class, LeavesBlock.class, TallPlantBlock.class})
public abstract class SpringVegetationMixin {
    @WrapMethod(method="method_1600(Lnet/minecraft/class_14;III)I", remap=false)
    private int babricSeasons$localSpring(BlockView view,int x,int y,int z,Operation<Integer> original) {
        return SpringTerrainTint.sample(view,x,y,z,(Object)this instanceof LeavesBlock,(Object)this instanceof TallPlantBlock,original);
    }
}
