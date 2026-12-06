package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Random;

import org.junit.jupiter.api.Test;

class MetaMemoTest {

    /** Counts how often the lookup really runs. */
    private static final class CountingSource implements MetaMemo.Source<Object, String> {

        int calls;

        @Override
        public String compute(Object key, int meta) {
            calls++;
            return System.identityHashCode(key) + ":" + meta;
        }
    }

    @Test
    void looksUpEachPairOnce() {
        MetaMemo<Object, String> memo = new MetaMemo<>();
        CountingSource source = new CountingSource();
        Object stone = new Object();
        Object dirt = new Object();

        String first = memo.get(stone, 0, source);
        assertEquals(first, memo.get(stone, 0, source));
        memo.get(dirt, 0, source);
        assertEquals(first, memo.get(stone, 0, source));

        assertEquals(2, source.calls);
    }

    @Test
    void metadataIsPartOfTheKey() {
        MetaMemo<Object, String> memo = new MetaMemo<>();
        CountingSource source = new CountingSource();
        Object wool = new Object();

        String white = memo.get(wool, 0, source);
        String red = memo.get(wool, 14, source);

        assertEquals(System.identityHashCode(wool) + ":0", white);
        assertEquals(System.identityHashCode(wool) + ":14", red);
        assertEquals(white, memo.get(wool, 0, source));
        assertEquals(red, memo.get(wool, 14, source));
        assertEquals(2, source.calls);
    }

    @Test
    void keysAreComparedByIdentity() {
        MetaMemo<Object, String> memo = new MetaMemo<>();
        CountingSource source = new CountingSource();

        // Equal, but not the same object
        memo.get(new String("log"), 0, source);
        memo.get(new String("log"), 0, source);

        assertEquals(2, source.calls);
    }

    @Test
    void nullKeyIsRemembered() {
        MetaMemo<Object, String> memo = new MetaMemo<>();
        CountingSource source = new CountingSource();

        memo.get(null, 3, source);
        memo.get(new Object(), 3, source);
        memo.get(null, 3, source);

        assertEquals(2, source.calls);
    }

    @Test
    void nullResultIsNotRemembered() {
        MetaMemo<Object, String> memo = new MetaMemo<>();
        int[] calls = new int[1];
        Object key = new Object();

        for (int i = 0; i < 3; i++) {
            assertNull(memo.get(key, 0, (k, meta) -> {
                calls[0]++;
                return null;
            }));
        }

        assertEquals(3, calls[0]);
    }

    @Test
    void failedLookupIsNotRemembered() {
        MetaMemo<Object, String> memo = new MetaMemo<>();
        CountingSource source = new CountingSource();
        Object key = new Object();

        assertThrows(
            IllegalArgumentException.class,
            () -> memo.get(key, 0, (k, meta) -> { throw new IllegalArgumentException("invalid"); }));
        memo.get(key, 0, source);

        assertEquals(1, source.calls);
    }

    @Test
    void answersMatchTheDirectLookupInAnyOrder() {
        MetaMemo<Object, String> memo = new MetaMemo<>();
        CountingSource cached = new CountingSource();
        CountingSource direct = new CountingSource();
        Object[] keys = { new Object(), new Object(), new Object(), new Object() };
        Random rand = new Random(22L);

        for (int i = 0; i < 10_000; i++) {
            // Runs of the same pair are common in the world, so repeat some
            Object key = keys[rand.nextInt(keys.length)];
            int meta = rand.nextInt(5);
            int repeats = 1 + rand.nextInt(3);

            for (int j = 0; j < repeats; j++) {
                assertEquals(direct.compute(key, meta), memo.get(key, meta, cached));
            }
        }

        assertEquals(keys.length * 5, cached.calls);
    }
}
