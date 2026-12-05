package moze_intel.projecte.gameObjs.tiles;

/**
 * Timing of the periodic lid state resync of chest-like tiles (alchemical chest, condensers).
 * <p>
 * Opening and closing a chest sends the lid state right away; the periodic resync only repairs clients that missed
 * such an event, e.g. because they were out of block event range at that moment. Vanilla chests do not resync at all.
 */
public final class ChestLidSync {

    /** Ticks between two resyncs of the lid state. */
    public static final int SYNC_INTERVAL = 20 * 4;

    private ChestLidSync() {}

    /**
     * @param ticksSinceSync the already incremented tick counter of the tile
     * @return true if the lid state should be sent to nearby clients on this tick
     */
    public static boolean isSyncTick(int ticksSinceSync) {
        return ticksSinceSync % SYNC_INTERVAL == 0;
    }
}
