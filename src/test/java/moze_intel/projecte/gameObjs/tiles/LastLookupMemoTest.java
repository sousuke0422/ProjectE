package moze_intel.projecte.gameObjs.tiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LastLookupMemoTest {

    private static final Object COAL = new Object();
    private static final Object IRON_ORE = new Object();

    @Test
    void emptyMemoHoldsNothing() {
        LastLookupMemo memo = new LastLookupMemo();

        assertFalse(memo.holds(COAL, 0));
        assertFalse(memo.holds(null, 0));
    }

    @Test
    void remembersBothAnswers() {
        LastLookupMemo memo = new LastLookupMemo();

        memo.store(COAL, 0, true);
        assertTrue(memo.holds(COAL, 0));
        assertTrue(memo.value());

        memo.store(IRON_ORE, 0, false);
        assertTrue(memo.holds(IRON_ORE, 0));
        assertFalse(memo.value());
    }

    @Test
    void differentItemOrDamageIsAMiss() {
        LastLookupMemo memo = new LastLookupMemo();
        memo.store(COAL, 0, true);

        assertFalse(memo.holds(IRON_ORE, 0));
        assertFalse(memo.holds(COAL, 1)); // charcoal
    }

    @Test
    void holdsOnlyTheLatestKey() {
        LastLookupMemo memo = new LastLookupMemo();
        memo.store(COAL, 0, true);
        memo.store(IRON_ORE, 0, false);

        assertFalse(memo.holds(COAL, 0));
    }

    @Test
    void clearForgetsTheAnswer() {
        LastLookupMemo memo = new LastLookupMemo();
        memo.store(COAL, 0, true);

        memo.clear();

        assertFalse(memo.holds(COAL, 0));
    }

    @Test
    void savesLookupsOnARunOfTheSameItem() {
        LastLookupMemo memo = new LastLookupMemo();
        Object[] slots = { COAL, COAL, COAL, IRON_ORE, IRON_ORE, COAL };
        int lookups = 0;

        for (Object item : slots) {
            if (!memo.holds(item, 0)) {
                lookups++;
                memo.store(item, 0, item == COAL);
            }
            assertEquals(item == COAL, memo.value());
        }

        assertEquals(3, lookups);
    }
}
