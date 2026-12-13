package babricseasons.season;

import java.util.Deque;
import java.util.LinkedList;
import net.minecraft.world.World;

/**
 * Thread-local context used while vanilla evaluates biome precipitation rules
 * for a specific world.
 *
 * Each frame carries an immutable season snapshot. Client rendering may supply
 * the snapshot captured by its render scope; gameplay/server callers capture
 * from their authoritative World when entering the weather operation.
 */
public final class SeasonWeatherContext {
    private static final ThreadLocal<Deque<WeatherState>> STATES =
            ThreadLocal.withInitial(LinkedList::new);
    private static final ThreadLocal<Integer> VANILLA_QUERY_DEPTH =
            ThreadLocal.withInitial(() -> 0);

    private SeasonWeatherContext() {
    }

    public static void push(World world) {
        push(world, null);
    }

    /** Opens a weather scope using a render-owned snapshot when one exists. */
    public static void push(World world, SeasonSnapshot snapshot) {
        Deque<WeatherState> states = STATES.get();
        WeatherState inherited = findState(world, states);
        if (inherited != null) {
            states.push(inherited);
            return;
        }

        SeasonSnapshot resolved = null;
        if (SeasonRules.isSeasonalWorld(world)) {
            resolved = snapshot != null ? snapshot : SeasonSnapshot.at(world.getTime());
        }
        states.push(new WeatherState(world, resolved));
    }

    public static void pop() {
        Deque<WeatherState> states = STATES.get();
        if (!states.isEmpty()) {
            states.pop();
        }
        if (states.isEmpty()) {
            STATES.remove();
        }
    }

    public static World currentWorld() {
        Deque<WeatherState> states = STATES.get();
        return states.isEmpty() ? null : states.peek().world();
    }

    /** Uses the snapshot belonging to the active operation for this world. */
    public static boolean shouldSnow(World world, boolean vanillaSnow, boolean vanillaRain) {
        WeatherState state = stateFor(world);
        if (state != null && state.snapshot() != null) {
            return SeasonRules.precipitationIsSnow(
                    state.snapshot().season(), vanillaSnow, vanillaRain
            );
        }
        return SeasonRules.shouldSnow(world, vanillaSnow, vanillaRain);
    }

    /** Uses the snapshot belonging to the active operation for this world. */
    public static boolean shouldRain(World world, boolean vanillaSnow, boolean vanillaRain) {
        WeatherState state = stateFor(world);
        if (state != null && state.snapshot() != null) {
            return SeasonRules.precipitationIsRain(
                    state.snapshot().season(), vanillaSnow, vanillaRain
            );
        }
        return SeasonRules.shouldRain(world, vanillaSnow, vanillaRain);
    }

    public static void beginVanillaBiomeQuery() {
        VANILLA_QUERY_DEPTH.set(VANILLA_QUERY_DEPTH.get() + 1);
    }

    public static void endVanillaBiomeQuery() {
        int depth = VANILLA_QUERY_DEPTH.get() - 1;
        if (depth <= 0) {
            VANILLA_QUERY_DEPTH.remove();
        } else {
            VANILLA_QUERY_DEPTH.set(depth);
        }
    }

    public static boolean isVanillaBiomeQuery() {
        return VANILLA_QUERY_DEPTH.get() > 0;
    }

    private static WeatherState stateFor(World world) {
        if (world == null) {
            return null;
        }
        return findState(world, STATES.get());
    }

    private static WeatherState findState(World world, Deque<WeatherState> states) {
        if (world == null) {
            return null;
        }
        for (WeatherState state : states) {
            if (state.world() == world) {
                return state;
            }
        }
        return null;
    }

    private record WeatherState(World world, SeasonSnapshot snapshot) {
    }
}
