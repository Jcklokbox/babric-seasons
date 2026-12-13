package babricseasons.mixin.client;

import babricseasons.client.SeasonWorldViewProvider;
import net.minecraft.world.World;
import net.minecraft.world.WorldRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Exposes the owning world already carried by vanilla WorldRegion. */
@Mixin(WorldRegion.class)
public abstract class WorldRegionVisualContextMixin implements SeasonWorldViewProvider {
    @Shadow
    private World world;

    @Override
    public World babricSeasons$world() {
        return world;
    }
}
