package moze_intel.projecte.gameObjs.tiles;

/**
 * Decides whether an inventory has to be scanned for ticking items on the current tick.
 * <p>
 * The inventory is scanned every tick while the last scan found at least one ticking item, so those items behave
 * exactly as if the gate did not exist. While the last scan found none, the scan only runs again after
 * {@link #invalidate()} was called or after {@link #RECOUNT_INTERVAL} skipped ticks. The periodic recount is a safety
 * net for mutations that cannot be observed (writes to an exposed backing array, stacks changed in place).
 */
public final class ChestItemScanGate {

    /** Maximum number of ticks an unobserved inventory change can go unnoticed. */
    public static final int RECOUNT_INTERVAL = 20;

    private boolean dirty = true;
    private boolean present;
    private int skippedTicks;

    /** Marks the inventory as changed, which forces a scan on the next tick. */
    public void invalidate() {
        dirty = true;
    }

    /**
     * Call once per tick. If this returns true the caller has to scan the inventory and report the outcome through
     * {@link #finishScan(boolean)}. Invalidations that happen during that scan stay pending for the next tick.
     */
    public boolean beginTick() {
        if (present || dirty || ++skippedTicks >= RECOUNT_INTERVAL) {
            dirty = false;
            skippedTicks = 0;
            return true;
        }
        return false;
    }

    /**
     * @param found whether the scan found at least one ticking item
     */
    public void finishScan(boolean found) {
        present = found;
    }
}
