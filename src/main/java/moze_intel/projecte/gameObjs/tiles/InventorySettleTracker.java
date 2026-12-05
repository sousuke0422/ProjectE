package moze_intel.projecte.gameObjs.tiles;

/**
 * Decides whether a per-tick inventory pass (the collector and relay sort) may be skipped.
 * <p>
 * The pass is deterministic: run on the same inventory it does the same thing. So once a pass has left the inventory
 * untouched, running it again is pointless until something changes. Instead of trusting every writer to report its
 * change, the owner scans the inventory each tick and this class compares the scan with the previous one. A scan is a
 * handful of reference and integer comparisons per slot, far cheaper than the pass itself.
 * <p>
 * What is compared per slot: the stack instance, its item, its tag instance, its size and its damage. A tag whose
 * contents are rewritten in place is the one change a scan cannot see; call {@link #invalidate()} for those.
 * <p>
 * Knows nothing about Minecraft, so it can be tested on its own.
 */
public final class InventorySettleTracker {

    private final Object[] stacks;
    private final Object[] items;
    private final Object[] tags;
    private final int[] sizes;
    private final int[] damages;
    private boolean hasSnapshot;
    private boolean settled;
    private boolean scanChanged;

    public InventorySettleTracker(int slotCount) {
        stacks = new Object[slotCount];
        items = new Object[slotCount];
        tags = new Object[slotCount];
        sizes = new int[slotCount];
        damages = new int[slotCount];
    }

    /** Starts a scan. Follow with one {@link #scanSlot} or {@link #scanEmptySlot} per slot. */
    public void beginScan() {
        scanChanged = !hasSnapshot;
    }

    public void scanEmptySlot(int slot) {
        scanSlot(slot, null, null, null, 0, 0);
    }

    /** Records one slot and notes whether it differs from the previous scan. References are compared by identity. */
    public void scanSlot(int slot, Object stack, Object item, Object tag, int size, int damage) {
        if (stacks[slot] != stack || items[slot] != item
            || tags[slot] != tag
            || sizes[slot] != size
            || damages[slot] != damage) {
            scanChanged = true;
            stacks[slot] = stack;
            items[slot] = item;
            tags[slot] = tag;
            sizes[slot] = size;
            damages[slot] = damage;
        }
    }

    /**
     * Ends the scan taken before the pass.
     *
     * @return true if the pass has to run: the inventory changed since the last scan, or the last pass still moved
     *         something
     */
    public boolean endScanBeforePass() {
        hasSnapshot = true;
        if (scanChanged) {
            settled = false;
        }
        return !settled;
    }

    /** Ends the scan taken right after the pass. The inventory is settled if the pass changed nothing. */
    public void endScanAfterPass() {
        hasSnapshot = true;
        settled = !scanChanged;
    }

    /** Forces the next pass to run, for changes a scan cannot see. */
    public void invalidate() {
        settled = false;
    }
}
