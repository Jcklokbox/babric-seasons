package babricseasons.client;

import net.minecraft.world.World;

/** Internal bridge exposing the World owned by a vanilla WorldRenderer. */
public interface SeasonRenderWorldProvider {
    World babricSeasons$renderWorld();
}
