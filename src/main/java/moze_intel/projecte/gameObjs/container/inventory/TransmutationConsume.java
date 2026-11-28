package moze_intel.projecte.gameObjs.container.inventory;

/**
 * Decides whether the transmutation burn slot accepts an item. Kept free of game classes so it can be unit tested.
 */
public final class TransmutationConsume {

    private TransmutationConsume() {}

    /**
     * Whether the burn slot accepts an item. Whether the stored EMC is at its maximum is deliberately not part of the
     * condition: at the maximum the item is still learned and then destroyed.
     */
    public static boolean accepts(boolean hasEmc, boolean isTome) {
        return hasEmc || isTome;
    }
}
