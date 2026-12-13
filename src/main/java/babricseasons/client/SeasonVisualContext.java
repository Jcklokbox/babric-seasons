package babricseasons.client;

import babricseasons.season.Season;
import babricseasons.season.SeasonProfile;
import babricseasons.season.SeasonRules;
import babricseasons.season.SeasonSnapshot;
import java.util.Deque;
import java.util.LinkedList;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Client-only transient render context.
 *
 * The context is nested and thread-local because Beta can enter helper render
 * paths from other render paths. A child scope for the same World reuses the
 * parent's immutable SeasonSnapshot, so sky, clouds, terrain and colormaps in
 * one view cannot observe different seasons at a boundary tick.
 */
public final class SeasonVisualContext {
    private static final ThreadLocal<SeasonSnapshotStack<World>> STATES =
            ThreadLocal.withInitial(SeasonSnapshotStack::new);
    private static final ThreadLocal<Deque<SkyFrame>> SKY_FRAMES =
            ThreadLocal.withInitial(LinkedList::new);
    private static final ThreadLocal<Deque<World>> CLOUD_WORLDS =
            ThreadLocal.withInitial(LinkedList::new);
    private static final ThreadLocal<Deque<World>> TERRAIN_WORLDS =
            ThreadLocal.withInitial(LinkedList::new);

    private SeasonVisualContext() {
    }

    /** Opens the general scope for one rendered world/view. */
    public static void pushWorld(World world) {
        STATES.get().push(world, () -> captureSnapshot(world));
    }

    public static void popWorld() {
        popState();
    }

    public static World world() {
        SeasonSnapshotStack.Entry<World> state = currentState();
        return state == null ? null : state.key();
    }

    /**
     * Resolves a visual world. Active render state always wins. The live-client
     * pointer is used only when no standard render boundary supplied a world.
     */
    public static World worldOrFallback() {
        World world = world();
        return world != null ? world : ClientSeasonState.fallbackWorld();
    }

    /**
     * BlockView itself has no owning-world/time contract in Beta. A World can
     * therefore be resolved directly; WorldRegion and other view wrappers are
     * resolved by the surrounding renderer/chunk scope that created them.
     */
    public static World worldFor(BlockView view) {
        if (view instanceof World world) {
            return world;
        }
        if (view instanceof SeasonWorldViewProvider provider) {
            World world = provider.babricSeasons$world();
            if (world != null) {
                return world;
            }
        }
        return worldOrFallback();
    }

    public static Season season(World world) {
        SeasonSnapshotStack.Entry<World> state = stateFor(world);
        return state == null || state.snapshot() == null
                ? null
                : state.snapshot().season();
    }

    public static SeasonProfile profile(World world) {
        SeasonSnapshotStack.Entry<World> state = stateFor(world);
        return state == null || state.snapshot() == null
                ? null
                : state.snapshot().profile();
    }

    /** Returns the immutable snapshot owned by this render scope. */
    public static SeasonSnapshot snapshot(World world) {
        SeasonSnapshotStack.Entry<World> state = stateFor(world);
        return state == null ? null : state.snapshot();
    }

    public static long worldTime(World world) {
        if (world == null) {
            return 0L;
        }
        SeasonSnapshotStack.Entry<World> state = stateFor(world);
        return state != null && state.snapshot() != null
                ? state.snapshot().worldTime()
                : world.getTime();
    }

    public static Season seasonOrFallback() {
        return season(worldOrFallback());
    }

    public static SeasonProfile profileOrFallback() {
        return profile(worldOrFallback());
    }

    public static void pushVisualTime(World world) {
        pushWorld(world);
    }

    public static void popVisualTime() {
        popWorld();
    }

    public static World visualTimeWorld() {
        return world();
    }

    public static void pushSky(World world, float tickDelta) {
        pushWorld(world);
        SKY_FRAMES.get().push(new SkyFrame(world, tickDelta));
    }

    public static void popSky() {
        Deque<SkyFrame> frames = SKY_FRAMES.get();
        if (!frames.isEmpty()) {
            frames.pop();
        }
        if (frames.isEmpty()) {
            SKY_FRAMES.remove();
        }
        popWorld();
    }

    public static World skyWorld() {
        SkyFrame frame = skyFrame();
        return frame == null ? null : frame.world();
    }

    public static float skyTickDelta() {
        SkyFrame frame = skyFrame();
        return frame == null ? 0.0F : frame.tickDelta();
    }

    public static void pushTerrain(World world) {
        pushWorld(world);
        TERRAIN_WORLDS.get().push(world);
    }

    public static void popTerrain() {
        popWorldMarker(TERRAIN_WORLDS);
        popWorld();
    }

    public static World terrainWorld() {
        return peekWorld(TERRAIN_WORLDS);
    }

    public static void pushClouds(World world) {
        pushWorld(world);
        CLOUD_WORLDS.get().push(world);
    }

    public static void popClouds() {
        popWorldMarker(CLOUD_WORLDS);
        popWorld();
    }

    public static World cloudWorld() {
        return peekWorld(CLOUD_WORLDS);
    }

    private static SeasonSnapshotStack.Entry<World> stateFor(World world) {
        if (world == null || !SeasonRules.isSeasonalWorld(world)) {
            return null;
        }
        SeasonSnapshotStack.Entry<World> active = STATES.get().find(world);
        return active != null
                ? active
                : new SeasonSnapshotStack.Entry<>(world, captureSnapshot(world));
    }

    private static SeasonSnapshot captureSnapshot(World world) {
        return SeasonRules.isSeasonalWorld(world)
                ? SeasonSnapshot.at(world.getTime())
                : null;
    }

    private static SeasonSnapshotStack.Entry<World> currentState() {
        return STATES.get().current();
    }

    private static void popState() {
        SeasonSnapshotStack<World> states = STATES.get();
        states.pop();
        if (states.isEmpty()) {
            STATES.remove();
        }
    }

    private static SkyFrame skyFrame() {
        Deque<SkyFrame> frames = SKY_FRAMES.get();
        return frames.isEmpty() ? null : frames.peek();
    }

    private static World peekWorld(ThreadLocal<Deque<World>> local) {
        Deque<World> worlds = local.get();
        return worlds.isEmpty() ? null : worlds.peek();
    }

    private static void popWorldMarker(ThreadLocal<Deque<World>> local) {
        Deque<World> worlds = local.get();
        if (!worlds.isEmpty()) {
            worlds.pop();
        }
        if (worlds.isEmpty()) {
            local.remove();
        }
    }

    private record SkyFrame(World world, float tickDelta) {
    }
}
