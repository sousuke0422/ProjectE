package moze_intel.projecte.emc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * NBTWhitelist stores its entries (quantity 1, wildcard damage) in a HashSet. These tests pin down that a hash lookup
 * gives the same answers as the linear list search it replaced.
 */
class SimpleStackSetLookupTest {

    private static final int WILDCARD = Short.MAX_VALUE;

    private static SimpleStack entry(int id) {
        return new SimpleStack(id, 1, WILDCARD);
    }

    @Test
    void setLookupMatchesListLookup() {
        List<SimpleStack> list = new ArrayList<>();
        Set<SimpleStack> set = new HashSet<>();
        for (int id : new int[] { 1, 5, 17, 256, 4095 }) {
            list.add(entry(id));
            set.add(entry(id));
        }

        for (int id = 0; id < 300; id++) {
            for (int qnty : new int[] { 0, 1, 2, 64 }) {
                for (int damage : new int[] { 0, 1, 15, WILDCARD }) {
                    SimpleStack query = new SimpleStack(id, qnty, damage);
                    String description = "id:" + id + " qnty:" + qnty + " damage:" + damage;
                    assertEquals(list.contains(query), set.contains(query), description);
                }
            }
        }
    }

    @Test
    void lookupIgnoresDamageButNotQuantity() {
        Set<SimpleStack> set = new HashSet<>();
        set.add(entry(42));

        assertTrue(set.contains(new SimpleStack(42, 1, 0)));
        assertTrue(set.contains(new SimpleStack(42, 1, 7)));
        assertFalse(set.contains(new SimpleStack(42, 2, 0)));
        assertFalse(set.contains(new SimpleStack(43, 1, 0)));
    }

    @Test
    void duplicateEntriesAreRejectedLikeTheListDid() {
        Set<SimpleStack> set = new HashSet<>();

        assertTrue(set.add(entry(42)));
        assertFalse(set.add(entry(42)));
        assertTrue(set.add(entry(43)));
        assertEquals(2, set.size());
    }
}
