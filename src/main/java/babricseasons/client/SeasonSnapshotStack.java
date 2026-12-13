package babricseasons.client;

import babricseasons.season.SeasonSnapshot;
import java.util.Deque;
import java.util.LinkedList;
import java.util.function.Supplier;

/**
 * Identity-keyed nested snapshot stack used by {@link SeasonVisualContext}.
 *
 * A nested scope for the exact same render-world object reuses the existing
 * entry instead of evaluating world time again. Keeping this mechanism free of
 * Minecraft types makes the consistency rule directly smoke-testable.
 */
final class SeasonSnapshotStack<K> {
    private final Deque<Entry<K>> entries = new LinkedList<>();

    Entry<K> push(K key, Supplier<SeasonSnapshot> capture) {
        Entry<K> inherited = find(key);
        Entry<K> entry = inherited != null
                ? inherited
                : new Entry<>(key, capture.get());
        entries.push(entry);
        return entry;
    }

    void pop() {
        if (!entries.isEmpty()) {
            entries.pop();
        }
    }

    boolean isEmpty() {
        return entries.isEmpty();
    }

    Entry<K> current() {
        return entries.isEmpty() ? null : entries.peek();
    }

    Entry<K> find(K key) {
        for (Entry<K> entry : entries) {
            if (entry.key() == key) {
                return entry;
            }
        }
        return null;
    }

    record Entry<K>(K key, SeasonSnapshot snapshot) {
    }
}
