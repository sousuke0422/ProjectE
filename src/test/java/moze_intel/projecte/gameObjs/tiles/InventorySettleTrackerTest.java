package moze_intel.projecte.gameObjs.tiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InventorySettleTrackerTest {

    /** A stand-in for an item stack: mutable, compared by identity. */
    private static final class Stack {

        Object item;
        Object tag;
        int size;
        int damage;

        Stack(Object item, int size) {
            this.item = item;
            this.size = size;
        }
    }

    private static final Object COAL = new Object();
    private static final Object REDSTONE = new Object();

    private final Stack[] inventory = new Stack[4];
    private final InventorySettleTracker tracker = new InventorySettleTracker(inventory.length);
    private int passes;

    private void scan() {
        tracker.beginScan();
        for (int i = 0; i < inventory.length; i++) {
            Stack stack = inventory[i];
            if (stack == null) {
                tracker.scanEmptySlot(i);
            } else {
                tracker.scanSlot(i, stack, stack.item, stack.tag, stack.size, stack.damage);
            }
        }
    }

    /** One tick as the tiles run it. The pass moves the stack in slot 1 to slot 0 if that is empty. */
    private boolean tick() {
        scan();
        if (!tracker.endScanBeforePass()) {
            return false;
        }
        passes++;
        if (inventory[0] == null && inventory[1] != null) {
            inventory[0] = inventory[1];
            inventory[1] = null;
        }
        scan();
        tracker.endScanAfterPass();
        return true;
    }

    @Test
    void firstTickAlwaysRunsThePass() {
        assertTrue(tick());
    }

    @Test
    void emptyInventorySettlesAfterOnePass() {
        assertTrue(tick());
        assertFalse(tick());
        assertFalse(tick());
        assertEquals(1, passes);
    }

    @Test
    void passThatMovedSomethingRunsAgainUntilNothingMoves() {
        inventory[1] = new Stack(COAL, 3);

        assertTrue(tick()); // moves the stack
        assertTrue(tick()); // nothing left to move, but that is only known after running
        assertFalse(tick());
    }

    @Test
    void newStackInASlotIsNoticed() {
        tick();
        tick();
        assertFalse(tick());

        inventory[1] = new Stack(COAL, 1);

        assertTrue(tick());
        assertEquals(COAL, inventory[0].item);
    }

    @Test
    void stackSizeChangedInPlaceIsNoticed() {
        inventory[0] = new Stack(COAL, 3);
        tick();
        assertFalse(tick());

        inventory[0].size++;

        assertTrue(tick());
        assertFalse(tick());
    }

    @Test
    void itemDamageAndTagChangedInPlaceAreNoticed() {
        inventory[0] = new Stack(COAL, 3);
        tick();
        assertFalse(tick());

        inventory[0].item = REDSTONE;
        assertTrue(tick());
        assertFalse(tick());

        inventory[0].damage = 1;
        assertTrue(tick());
        assertFalse(tick());

        inventory[0].tag = new Object();
        assertTrue(tick());
        assertFalse(tick());
    }

    @Test
    void equalLookingReplacementStackIsNoticed() {
        inventory[0] = new Stack(COAL, 3);
        tick();
        assertFalse(tick());

        // What reading the tile from NBT does: same contents, new instances.
        inventory[0] = new Stack(COAL, 3);

        assertTrue(tick());
    }

    @Test
    void removedStackIsNoticed() {
        inventory[0] = new Stack(COAL, 3);
        tick();
        assertFalse(tick());

        inventory[0] = null;

        assertTrue(tick());
    }

    @Test
    void invalidateForcesOnePass() {
        tick();
        assertFalse(tick());

        tracker.invalidate();

        assertTrue(tick());
        assertFalse(tick());
    }

    @Test
    void changeMadeBetweenThePassAndTheNextTickIsNoticed() {
        inventory[0] = new Stack(COAL, 3);
        assertTrue(tick());

        // The tile consumes fuel after sorting, in the same tick.
        inventory[0].size--;

        assertTrue(tick());
        assertFalse(tick());
    }
}
