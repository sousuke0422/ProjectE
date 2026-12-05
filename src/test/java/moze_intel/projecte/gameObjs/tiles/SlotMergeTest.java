package moze_intel.projecte.gameObjs.tiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SlotMergeTest {

    /** The merge as the furnace loops perform it; returns {slotSize, incomingSize, incomingRemoved}. */
    private static int[] referenceMerge(int slotSize, int maxSize, int incomingSize) {
        int remain = maxSize - slotSize;
        if (incomingSize <= remain) {
            return new int[] { slotSize + incomingSize, incomingSize, 1 };
        }
        return new int[] { slotSize + remain, incomingSize - remain, 0 };
    }

    @Test
    void fullSlotIgnoresANonEmptyStack() {
        assertFalse(SlotMerge.sameItemMergeChangesAnything(0, 1));
        assertFalse(SlotMerge.sameItemMergeChangesAnything(0, 64));
    }

    @Test
    void slotWithRoomTakesItems() {
        assertTrue(SlotMerge.sameItemMergeChangesAnything(1, 1));
        assertTrue(SlotMerge.sameItemMergeChangesAnything(10, 64));
    }

    @Test
    void emptyIncomingStackIsStillRemovedFromItsSource() {
        assertTrue(SlotMerge.sameItemMergeChangesAnything(0, 0));
    }

    @Test
    void agreesWithTheMergeLoopForEverySize() {
        int maxSize = 8;
        // Slot sizes above the maximum cover over-full stacks, incoming sizes of 0 cover empty stacks.
        for (int slotSize = 1; slotSize <= maxSize + 2; slotSize++) {
            for (int incomingSize = 0; incomingSize <= maxSize + 2; incomingSize++) {
                int[] merged = referenceMerge(slotSize, maxSize, incomingSize);
                boolean changed = merged[0] != slotSize || merged[1] != incomingSize || merged[2] == 1;

                assertEquals(
                    changed,
                    SlotMerge.sameItemMergeChangesAnything(maxSize - slotSize, incomingSize),
                    "slot " + slotSize + ", incoming " + incomingSize);
            }
        }
    }
}
