package moze_intel.projecte.gameObjs.items;

/**
 * Sizing of the fuel requests made by {@link ItemPE#consumeFuel}. Kept free of Minecraft classes so it can be unit
 * tested.
 */
public final class FuelBatch {

    private FuelBatch() {}

    /**
     * The amount that is still missing to pay {@code amount} out of a buffer holding {@code current}. Zero when the
     * buffer already covers it.
     */
    public static double missing(double current, double amount) {
        return current >= amount ? 0 : amount - current;
    }

    /**
     * The amount to ask the player's fuel for first: enough to fill the buffer up to {@code batchEmc}, but never less
     * than what is {@link #missing}. A {@code batchEmc} of zero or less disables batching, which gives exactly the
     * missing amount.
     * <p>
     * If this request cannot be met, the caller must fall back to requesting only the missing amount, so that a use
     * fails exactly when it would fail without batching.
     */
    public static double request(double current, double amount, double batchEmc) {
        double missing = missing(current, amount);

        if (missing <= 0) {
            return 0;
        }

        return Math.max(missing, batchEmc - current);
    }
}
