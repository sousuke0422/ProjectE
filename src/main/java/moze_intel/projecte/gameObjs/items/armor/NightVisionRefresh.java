package moze_intel.projecte.gameObjs.items.armor;

/**
 * Decides when the Gem Helmet has to renew its night vision effect, kept free of Minecraft classes so it can be unit
 * tested.
 * <p>
 * The client lets night vision blink once {@link #BLINK_BELOW} ticks or fewer remain. Renewing the effect every tick
 * used to keep it at {@link #REFRESH_AT} ticks. Renewing it to {@link #DURATION} only once it has run down to
 * {@link #REFRESH_AT} keeps the same distance to the blink, and sends the effect once every {@link #DURATION} -
 * {@link #REFRESH_AT} ticks instead of every tick.
 */
public final class NightVisionRefresh {

    /** Night vision blinks on the client while its remaining duration is at or below this many ticks. */
    public static final int BLINK_BELOW = 200;

    /** Remaining duration in ticks at or below which the effect is renewed. */
    public static final int REFRESH_AT = 220;

    /** Duration in ticks the effect is renewed to. */
    public static final int DURATION = 240;

    private NightVisionRefresh() {}

    /**
     * @param remaining Remaining duration of the player's night vision in ticks, 0 if the player has none
     * @return Whether the effect has to be applied again this tick
     */
    public static boolean needsRefresh(int remaining) {
        return remaining <= REFRESH_AT;
    }
}
