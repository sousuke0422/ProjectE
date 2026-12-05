package moze_intel.projecte.handlers;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The bookkeeping of {@link EmcSyncThrottler}, kept free of Minecraft classes.
 * <p>
 * A request is sent {@link #delayTicks} ticks after it was made, with the latest value requested until then, and is
 * forgotten once sent. So a player gets at most one value per {@link #delayTicks} ticks and nothing at all while no
 * one asks. A request for the value the same open table already received is ignored.
 */
final class EmcSyncQueue {

    /** Where the queue looks up players and sends values. */
    interface Target {

        /**
         * @return The transmutation table the player has open, or null if there is none (or the player is gone).
         */
        Object getOpenTable(String player);

        void send(String player, double emc);
    }

    private final int delayTicks;
    private final Map<String, Pending> pending = new HashMap<>();
    private final Map<String, Sent> lastSent = new HashMap<>();

    EmcSyncQueue(int delayTicks) {
        this.delayTicks = delayTicks;
    }

    /**
     * Asks for the value to be sent to the player.
     *
     * @param openTable The table the player has open, or null if unknown.
     */
    void request(String player, Object openTable, double emc) {
        Pending sync = pending.get(player);
        if (sync == null) {
            Sent sent = lastSent.get(player);
            if (sent != null && openTable != null && sent.table.get() == openTable && sent.emc == emc) {
                // This table already shows the value and nothing else was requested since.
                return;
            }
            sync = new Pending();
            sync.ticksUntilSend = delayTicks;
            pending.put(player, sync);
        }
        sync.emc = emc;
    }

    /**
     * Like {@link #request}, but also sends a value the open table already received. For when the client may have
     * replaced that value with another one.
     */
    void requestResync(String player, double emc) {
        lastSent.remove(player);
        request(player, null, emc);
    }

    /**
     * To be called once per tick. Sends the requests that have waited long enough.
     */
    void tick(Target target) {
        for (Iterator<Map.Entry<String, Pending>> it = pending.entrySet()
            .iterator(); it.hasNext();) {
            Map.Entry<String, Pending> entry = it.next();
            Pending sync = entry.getValue();
            sync.ticksUntilSend--;
            if (sync.ticksUntilSend <= 0) {
                it.remove();
                String player = entry.getKey();
                Object openTable = target.getOpenTable(player);
                if (openTable != null) {
                    target.send(player, sync.emc);
                    lastSent.put(player, new Sent(openTable, sync.emc));
                } else {
                    // The table was closed in the meantime, closing it syncs everything.
                    lastSent.remove(player);
                }
            }
        }
    }

    void remove(String player) {
        pending.remove(player);
        lastSent.remove(player);
    }

    int pendingCount() {
        return pending.size();
    }

    private static final class Pending {

        double emc;
        int ticksUntilSend;
    }

    private static final class Sent {

        final WeakReference<Object> table;
        final double emc;

        Sent(Object table, double emc) {
            this.table = new WeakReference<>(table);
            this.emc = emc;
        }
    }
}
