package moze_intel.projecte.gameObjs.items;

/**
 * Decides what a Talisman of Repair inside an alchemical chest or bag does in a tick. Kept free of Minecraft classes
 * so it can be unit tested.
 * <p>
 * The talisman's "Cooldown" tag only exists while it is repairing: a pass that repaired something sets it to
 * {@link #COOLDOWN}, it counts down to zero, and the next pass runs right after. A pass that finds nothing removes
 * the tag. Without the tag the talisman is idle: it writes no NBT and only looks again every {@link #IDLE_INTERVAL}
 * ticks of world time.
 */
public final class RepairCooldown {

    /** Ticks to wait after a pass that repaired something. */
    public static final byte COOLDOWN = 19;

    /** An idle talisman scans when the world time is a multiple of this. */
    public static final int IDLE_INTERVAL = 20;

    public enum Action {
        /** Count the cooldown tag down by one. */
        COUNT_DOWN,
        /** Look for items to repair. */
        SCAN,
        /** Do nothing and write nothing. */
        SKIP
    }

    private RepairCooldown() {}

    /**
     * @param hasCooldownTag Whether the talisman has a "Cooldown" tag at all
     * @param coolDown       The value of that tag (zero if absent)
     * @param worldTime      Total world time in ticks
     */
    public static Action decide(boolean hasCooldownTag, byte coolDown, long worldTime) {
        if (coolDown > 0) {
            return Action.COUNT_DOWN;
        }

        if (hasCooldownTag) {
            // A cooldown just ran out (or the stack comes from an older version): scan right away, so the repair rate
            // stays at one pass every COOLDOWN + 1 ticks.
            return Action.SCAN;
        }

        return worldTime % IDLE_INTERVAL == 0 ? Action.SCAN : Action.SKIP;
    }
}
