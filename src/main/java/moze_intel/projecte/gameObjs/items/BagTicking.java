package moze_intel.projecte.gameObjs.items;

/**
 * Decides which inventory a carried Alchemical Bag ticks, so that every bag color is ticked exactly once per inventory
 * tick of the player, however many bags are carried. Kept free of Minecraft classes so it can be unit tested.
 * <p>
 * All bags of one color share one inventory, so only the first bag of a color in the player's inventory ticks it. The
 * color whose GUI is open is ticked through the open container (which works on its own copy of the slots), every
 * other color through the stored slots.
 */
public final class BagTicking {

    public enum Target {
        /** This bag does not tick anything; another bag of the same color does. */
        NONE,
        /** Tick the inventory of the open bag container. */
        OPEN_CONTAINER,
        /** Tick the stored inventory of the bag's color. */
        STORED
    }

    private BagTicking() {}

    /**
     * @param firstOfColor Whether this bag is the first bag of its color in the player's inventory
     * @param bagGuiOpen   Whether the player has a bag GUI open
     * @param openColor    The color of the open bag, ignored if no bag GUI is open
     * @param color        The color of this bag
     */
    public static Target decide(boolean firstOfColor, boolean bagGuiOpen, int openColor, int color) {
        if (!firstOfColor) {
            return Target.NONE;
        }

        return bagGuiOpen && openColor == color ? Target.OPEN_CONTAINER : Target.STORED;
    }
}
