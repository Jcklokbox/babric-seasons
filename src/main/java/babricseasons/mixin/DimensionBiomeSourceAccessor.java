package babricseasons.mixin;

import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.dimension.Dimension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exact intermediary accessor used by common seasonal surface logic. */
@Mixin(Dimension.class)
public interface DimensionBiomeSourceAccessor {
    @Accessor(value = "field_2174", remap = false)
    BiomeSource babricSeasons$getBiomeSource();
}
