package babricseasons.mixin.client;

import babricseasons.client.SpringTerrainTint;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.biome.source.BiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Optional: Station's interpolator caches one XZ sample lattice across colours/renders/seasons.
 * Local tint belongs AFTER that cache. All of its consumers, even non-block ones,
 * must seed it with raw native colour rather than the season or snow at first access. */
@Pseudo
@Mixin(targets="net.modificationstation.stationapi.impl.worldgen.BiomeColorInterpolator",remap=false)
public abstract class StationRawBiomeTintMixin {
    @WrapMethod(method="getColor(Lnet/minecraft/class_519;DD)I",remap=false,require=0)
    private int babricSeasons$cacheBiomeOnly(BiomeSource source,double x,double z,Operation<Integer> original) {
        SpringTerrainTint.enterRaw();
        try{return original.call(source,x,z);}finally{SpringTerrainTint.leaveRaw();}
    }
}
