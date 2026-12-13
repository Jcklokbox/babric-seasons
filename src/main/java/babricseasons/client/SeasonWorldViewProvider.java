package babricseasons.client;

import net.minecraft.world.World;

/**
 * Internal bridge for vanilla BlockView implementations that have an owning
 * World even though Beta's BlockView interface does not expose it.
 */
public interface SeasonWorldViewProvider {
    World babricSeasons$world();
}
