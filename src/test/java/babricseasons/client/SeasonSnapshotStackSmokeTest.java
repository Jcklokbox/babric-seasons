package babricseasons.client;

import babricseasons.season.Season;
import babricseasons.season.SeasonCycle;
import babricseasons.season.SeasonSnapshot;
import java.util.concurrent.atomic.AtomicInteger;

/** Dependency-free test for the render-context identity/snapshot invariant. */
public final class SeasonSnapshotStackSmokeTest {
    private SeasonSnapshotStackSmokeTest() {
    }

    public static void main(String[] args) {
        SeasonSnapshotStack<Object> stack = new SeasonSnapshotStack<>();
        Object worldA = new Object();
        Object worldB = new Object();
        AtomicInteger captures = new AtomicInteger();

        long springLastTick = 24L * SeasonCycle.DAY_TICKS - 1L;
        SeasonSnapshot spring = SeasonSnapshot.at(springLastTick);
        SeasonSnapshot summer = SeasonSnapshot.at(springLastTick + 1L);
        SeasonSnapshot winter = SeasonSnapshot.at(72L * SeasonCycle.DAY_TICKS);

        stack.push(worldA, () -> {
            captures.incrementAndGet();
            return spring;
        });
        expect(Season.SPRING, stack.current().snapshot().season());

        // Simulate world time crossing the season boundary while a nested
        // component of the same rendered view starts. Its supplier must never
        // run: the outer snapshot is the view's immutable authority.
        stack.push(worldA, () -> {
            captures.incrementAndGet();
            return summer;
        });
        expectInt(1, captures.get());
        expect(Season.SPRING, stack.current().snapshot().season());
        stack.pop();
        expect(Season.SPRING, stack.current().snapshot().season());

        // A genuinely different world gets its own state and restores the
        // parent view exactly when the nested scope ends.
        stack.push(worldB, () -> {
            captures.incrementAndGet();
            return winter;
        });
        expectInt(2, captures.get());
        expect(Season.WINTER, stack.current().snapshot().season());
        stack.pop();
        expect(Season.SPRING, stack.current().snapshot().season());

        // World identity, rather than equals(), defines view ownership.
        String equalA = new String("world");
        String equalB = new String("world");
        SeasonSnapshotStack<String> identityStack = new SeasonSnapshotStack<>();
        identityStack.push(equalA, () -> spring);
        identityStack.push(equalB, () -> winter);
        expect(Season.WINTER, identityStack.current().snapshot().season());

        stack.pop();
        if (!stack.isEmpty()) {
            throw new AssertionError("Expected the render snapshot stack to be empty");
        }
        System.out.println("SeasonSnapshotStackSmokeTest: OK");
    }

    private static void expect(Season expected, Season actual) {
        if (expected != actual) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static void expectInt(int expected, int actual) {
        if (expected != actual) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}
