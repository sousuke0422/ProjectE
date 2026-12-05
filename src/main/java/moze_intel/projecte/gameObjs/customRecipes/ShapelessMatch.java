package moze_intel.projecte.gameObjs.customRecipes;

import java.util.List;

/**
 * Shapeless ingredient matching without copying the ingredient list. Kept free of game classes so it can be unit
 * tested.
 * <p>
 * The assignment is the same greedy one the list based loop of ShapelessOreRecipe does: the filled slots are visited in
 * order and each one takes the first ingredient, in recipe order, that is still free and accepts it.
 */
public final class ShapelessMatch {

    /** Number of ingredients a long can track. */
    private static final int MASK_BITS = 64;

    private ShapelessMatch() {}

    /**
     * Reads the slots of a crafting grid.
     */
    public interface Slots<G, S> {

        int size(G grid);

        /**
         * @return The content of the slot, null if it is empty.
         */
        S get(G grid, int slot);
    }

    /**
     * Decides whether an ingredient accepts the content of a slot.
     */
    public interface Ingredients<I, S> {

        boolean accepts(I ingredient, S stack);
    }

    /**
     * @return Whether every filled slot of the grid can be assigned to an ingredient of its own, with no ingredient
     *         left over.
     */
    public static <G, I, S> boolean matches(List<I> required, G grid, Slots<G, S> slots, Ingredients<I, S> test) {
        int count = required.size();
        int size = slots.size(grid);

        // Every filled slot uses up exactly one ingredient, so the numbers have to be equal
        int filled = 0;
        for (int x = 0; x < size; x++) {
            if (slots.get(grid, x) != null && ++filled > count) {
                return false;
            }
        }

        if (filled != count) {
            return false;
        }

        if (count > MASK_BITS) {
            return matchesLarge(required, grid, slots, test);
        }

        // Bit i is set once ingredient i is taken
        long used = 0L;

        for (int x = 0; x < size; x++) {
            S slot = slots.get(grid, x);

            if (slot != null) {
                boolean inRecipe = false;

                for (int i = 0; i < count; i++) {
                    long bit = 1L << i;

                    if ((used & bit) == 0L && test.accepts(required.get(i), slot)) {
                        used |= bit;
                        inRecipe = true;
                        break;
                    }
                }

                if (!inRecipe) {
                    return false;
                }
            }
        }

        // As many ingredients were taken as there are filled slots, which is all of them
        return true;
    }

    /**
     * Same as above for recipes with more ingredients than a long has bits.
     */
    private static <G, I, S> boolean matchesLarge(List<I> required, G grid, Slots<G, S> slots, Ingredients<I, S> test) {
        int count = required.size();
        int size = slots.size(grid);
        boolean[] used = new boolean[count];

        for (int x = 0; x < size; x++) {
            S slot = slots.get(grid, x);

            if (slot != null) {
                boolean inRecipe = false;

                for (int i = 0; i < count; i++) {
                    if (!used[i] && test.accepts(required.get(i), slot)) {
                        used[i] = true;
                        inRecipe = true;
                        break;
                    }
                }

                if (!inRecipe) {
                    return false;
                }
            }
        }

        return true;
    }
}
