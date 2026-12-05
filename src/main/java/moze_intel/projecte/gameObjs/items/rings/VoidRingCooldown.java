package moze_intel.projecte.gameObjs.items.rings;

/**
 * Teleport cooldown arithmetic of the Void Ring, kept free of Minecraft classes so it can be unit tested.
 */
public final class VoidRingCooldown {

    /** Cooldown in ticks set after a teleport and on a ring that has no cooldown stored yet. */
    public static final byte AFTER_TELEPORT = 10;

    private VoidRingCooldown() {}

    /**
     * @param current    The stored cooldown
     * @param stopAtZero True to count down to zero and stay there. False for the old behaviour of decrementing
     *                   forever, which wraps from -128 to 127 and so blocks the teleport again.
     * @return The cooldown to store after one tick
     */
    public static byte afterTick(byte current, boolean stopAtZero) {
        if (stopAtZero && current <= 0) {
            return current;
        }

        return (byte) (current - 1);
    }

    /**
     * @return Whether the stored cooldown still blocks the teleport
     */
    public static boolean blocksTeleport(byte current) {
        return current > 0;
    }
}
