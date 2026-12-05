package moze_intel.projecte.gameObjs.tiles;

/**
 * The arithmetic of the matter furnace's "merge an incoming stack into a slot" loops, kept apart from Minecraft so it
 * can be tested on its own.
 */
public final class SlotMerge {

    private SlotMerge() {}

    /**
     * Whether merging an incoming stack into an occupied slot holding the same item changes either stack. The merge
     * moves {@code min(incomingSize, room)} items, and removes the incoming stack when {@code incomingSize <= room}.
     * It therefore does nothing only when the slot is exactly full and the incoming stack is not empty.
     *
     * @param room         max stack size of the slot's stack minus its current size
     * @param incomingSize size of the incoming stack
     */
    public static boolean sameItemMergeChangesAnything(int room, int incomingSize) {
        return room != 0 || incomingSize <= 0;
    }

    /**
     * The exclusive end of the slot range the furnace fills when pulling from the inventory above it.
     *
     * @param lastInputSlot   index of the last slot of the input storage (inclusive)
     * @param includeLastSlot true to fill the whole input storage; false for the old behaviour, which stopped one slot
     *                        short and never filled the last slot
     */
    public static int pullEndExclusive(int lastInputSlot, boolean includeLastSlot) {
        return includeLastSlot ? lastInputSlot + 1 : lastInputSlot;
    }
}
