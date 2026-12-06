package moze_intel.projecte.gameObjs.customRecipes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class ShapelessMatchTest {

    private static final int WILDCARD = 32767;

    /** Stand-in for an ItemStack: an item id and a damage value. */
    private static final class Stack {

        final int item;
        final int damage;

        Stack(int item, int damage) {
            this.item = item;
            this.damage = damage;
        }
    }

    /** Same rule as OreDictionary.itemMatches(target, input, false). */
    private static boolean itemMatches(Stack target, Stack input) {
        return target.item == input.item && (target.damage == WILDCARD || target.damage == input.damage);
    }

    private static final ShapelessMatch.Slots<Stack[], Stack> SLOTS = new ShapelessMatch.Slots<Stack[], Stack>() {

        @Override
        public int size(Stack[] grid) {
            return grid.length;
        }

        @Override
        public Stack get(Stack[] grid, int slot) {
            return grid[slot];
        }
    };

    private static final ShapelessMatch.Ingredients<Object, Stack> INGREDIENTS = new ShapelessMatch.Ingredients<Object, Stack>() {

        @SuppressWarnings("unchecked")
        @Override
        public boolean accepts(Object ingredient, Stack stack) {
            if (ingredient instanceof Stack) {
                return itemMatches((Stack) ingredient, stack);
            }

            if (ingredient instanceof ArrayList) {
                for (Stack ore : (ArrayList<Stack>) ingredient) {
                    if (itemMatches(ore, stack)) {
                        return true;
                    }
                }
            }

            return false;
        }
    };

    /** The loop RecipeShapelessHidden.matches() used before, on a copy of the ingredient list. */
    @SuppressWarnings("unchecked")
    private static boolean reference(List<Object> input, Stack[] grid) {
        ArrayList<Object> required = new ArrayList<Object>(input);

        for (int x = 0; x < grid.length; x++) {
            Stack slot = grid[x];

            if (slot != null) {
                boolean inRecipe = false;
                Iterator<Object> req = required.iterator();

                while (req.hasNext()) {
                    boolean match = false;

                    Object next = req.next();

                    if (next instanceof Stack) {
                        match = itemMatches((Stack) next, slot);
                    } else if (next instanceof ArrayList) {
                        Iterator<Stack> itr = ((ArrayList<Stack>) next).iterator();
                        while (itr.hasNext() && !match) {
                            match = itemMatches(itr.next(), slot);
                        }
                    }

                    if (match) {
                        inRecipe = true;
                        required.remove(next);
                        break;
                    }
                }

                if (!inRecipe) {
                    return false;
                }
            }
        }

        return required.isEmpty();
    }

    private static boolean matches(List<Object> input, Stack... grid) {
        return ShapelessMatch.matches(input, grid, SLOTS, INGREDIENTS);
    }

    private static ArrayList<Stack> ores(Stack... stacks) {
        return new ArrayList<Stack>(Arrays.asList(stacks));
    }

    private static Stack randomStack(Random rand, boolean allowWildcard) {
        int damage = allowWildcard && rand.nextInt(4) == 0 ? WILDCARD : rand.nextInt(2);
        return new Stack(rand.nextInt(3), damage);
    }

    @Test
    void matchesInAnyOrderAndAnySlot() {
        List<Object> input = Arrays.<Object>asList(new Stack(1, 0), new Stack(2, 0), new Stack(2, 0));

        assertTrue(
            matches(input, null, new Stack(2, 0), null, new Stack(1, 0), null, null, new Stack(2, 0), null, null));
    }

    @Test
    void refusesMissingAndSurplusItems() {
        List<Object> input = Arrays.<Object>asList(new Stack(1, 0), new Stack(2, 0));

        assertFalse(matches(input, new Stack(1, 0), null, null, null));
        assertFalse(matches(input, new Stack(1, 0), new Stack(2, 0), new Stack(2, 0), null));
        assertFalse(matches(input, new Stack(1, 0), new Stack(3, 0), null, null));
        assertFalse(matches(input, null, null, null, null));
    }

    @Test
    void emptyRecipeMatchesOnlyAnEmptyGrid() {
        List<Object> input = new ArrayList<Object>();

        assertTrue(matches(input, null, null, null, null));
        assertFalse(matches(input, null, new Stack(1, 0), null, null));
    }

    @Test
    void wildcardDamageAcceptsAnyDamage() {
        List<Object> input = Arrays.<Object>asList(new Stack(1, WILDCARD), new Stack(2, 1));

        assertTrue(matches(input, new Stack(1, 7), new Stack(2, 1)));
        assertFalse(matches(input, new Stack(1, 7), new Stack(2, 0)));
    }

    @Test
    void oreListAcceptsAnyOfItsEntries() {
        List<Object> input = Arrays.<Object>asList(ores(new Stack(1, 0), new Stack(2, WILDCARD)), new Stack(3, 0));

        assertTrue(matches(input, new Stack(3, 0), new Stack(2, 5)));
        assertTrue(matches(input, new Stack(1, 0), new Stack(3, 0)));
        assertFalse(matches(input, new Stack(1, 1), new Stack(3, 0)));
        // An empty ore list accepts nothing
        assertFalse(matches(Arrays.<Object>asList(ores()), new Stack(1, 0)));
    }

    @Test
    void assignmentStaysGreedy() {
        // The first slot takes the wildcard ingredient, which leaves nothing for the second one. A full matching
        // would accept this grid; the greedy loop never did.
        List<Object> input = Arrays.<Object>asList(new Stack(1, WILDCARD), new Stack(1, 0));

        assertFalse(matches(input, new Stack(1, 0), new Stack(1, 1)));
        assertTrue(matches(input, new Stack(1, 1), new Stack(1, 0)));
    }

    @Test
    void moreIngredientsThanMaskBits() {
        List<Object> input = new ArrayList<Object>();
        Stack[] grid = new Stack[70];
        for (int i = 0; i < 70; i++) {
            input.add(new Stack(i, 0));
            grid[69 - i] = new Stack(i, 0);
        }

        assertTrue(matches(input, grid));
        grid[3] = new Stack(200, 0);
        assertFalse(matches(input, grid));
    }

    @Test
    void sameResultAsTheListBasedLoop() {
        Random rand = new Random(12345L);
        int matched = 0;

        for (int run = 0; run < 200_000; run++) {
            List<Object> input = new ArrayList<Object>();
            ArrayList<Stack> shared = ores(randomStack(rand, true), randomStack(rand, true));
            int count = rand.nextInt(6);
            for (int i = 0; i < count; i++) {
                switch (rand.nextInt(5)) {
                    case 0:
                        // The same list instance several times, as OreDictionary.getOres() hands it out
                        input.add(shared);
                        break;
                    case 1:
                        // An equal but distinct list
                        input.add(new ArrayList<Stack>(shared));
                        break;
                    case 2:
                        input.add(ores(randomStack(rand, true)));
                        break;
                    default:
                        input.add(randomStack(rand, true));
                        break;
                }
            }

            Stack[] grid = new Stack[9];
            for (int i = 0; i < grid.length; i++) {
                if (rand.nextInt(9) < count + 1) {
                    grid[i] = randomStack(rand, false);
                }
            }

            boolean expected = reference(input, grid);
            assertEquals(expected, matches(input, grid), "run " + run);
            if (expected) {
                matched++;
            }
        }

        // Make sure the comparison is not only about grids that fail
        assertTrue(matched > 1000, "matching grids: " + matched);
    }
}
