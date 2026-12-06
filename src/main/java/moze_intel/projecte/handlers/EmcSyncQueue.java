package moze_intel.projecte.handlers;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The bookkeeping of {@link EmcSyncThrottler}, kept free of Minecraft classes.
 * <p>
 * Once a value was requested for a player, the latest requested value is sent every {@link #intervalTicks} ticks for as
 * long as that player has the transmutation table open. The repeats correct a client whose value drifted. The player is
 * forgotten when the table is found closed.
 */
final class EmcSyncQueue {

    /** Where the queue sends values. */
    interface Target {

        /**
         * Sends the value if the player has a transmutation table open.
         *
         * @return False if the player has no table open (or is gone), nothing was sent then.
         */
        boolean sendToOpenTable(String player, double emc);
    }

    private final int intervalTicks;
    private final Map<String, PendingSync> pending = new HashMap<>();

    EmcSyncQueue(int intervalTicks) {
        this.intervalTicks = intervalTicks;
    }

    /**
     * Asks for the value to be sent to the player, from the next send on.
     */
    void request(String player, double emc) {
        PendingSync sync = pending.get(player);
        if (sync == null) {
            sync = new PendingSync();
            sync.ticksUntilSend = intervalTicks;
            pending.put(player, sync);
        }
        sync.emc = emc;
    }

    /**
     * To be called once per tick. Sends the values whose interval is over.
     */
    void tick(Target target) {
        for (Iterator<Map.Entry<String, PendingSync>> it = pending.entrySet()
            .iterator(); it.hasNext();) {
            Map.Entry<String, PendingSync> entry = it.next();
            PendingSync sync = entry.getValue();
            sync.ticksUntilSend--;
            if (sync.ticksUntilSend <= 0) {
                if (target.sendToOpenTable(entry.getKey(), sync.emc)) {
                    sync.ticksUntilSend = intervalTicks; // The next send is one interval away
                } else {
                    it.remove(); // The table was closed, or the player left
                }
            }
        }
    }

    void remove(String player) {
        pending.remove(player);
    }

    int pendingCount() {
        return pending.size();
    }

    private static final class PendingSync {

        double emc;
        int ticksUntilSend;
    }
}
