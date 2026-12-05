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
}
