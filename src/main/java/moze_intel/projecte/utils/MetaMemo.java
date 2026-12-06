package moze_intel.projecte.utils;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Remembers a value per (key, metadata) pair for the duration of one area operation, so a lookup that only depends on
 * the kind of block or item is done once per kind instead of once per position.
 * <p>
 * Keys are compared by identity, which is how blocks and items are compared everywhere else. A {@code null} result is
 * not remembered, and neither is a lookup that throws: both are computed again on the next request.
 */
public final class MetaMemo<K, V> {

    /** The lookup whose results are remembered. */
    public interface Source<K, V> {

        V compute(K key, int meta);
    }

    private final Map<K, Map<Integer, V>> values = new IdentityHashMap<>();

    // Neighbouring positions usually hold the same kind, so the last answer is kept at hand
    private K lastKey;
    private int lastMeta;
    private V lastValue;

    public V get(K key, int meta, Source<K, V> source) {
        if (lastValue != null && key == lastKey && meta == lastMeta) {
            return lastValue;
        }

        Map<Integer, V> byMeta = values.get(key);
        V value = byMeta == null ? null : byMeta.get(meta);

        if (value == null) {
            value = source.compute(key, meta);

            if (value == null) {
                return null;
            }

            if (byMeta == null) {
                byMeta = new HashMap<>();
                values.put(key, byMeta);
            }

            byMeta.put(meta, value);
        }

        lastKey = key;
        lastMeta = meta;
        lastValue = value;
        return value;
    }
}
