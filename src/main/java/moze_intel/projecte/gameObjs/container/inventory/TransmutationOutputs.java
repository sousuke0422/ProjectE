package moze_intel.projecte.gameObjs.container.inventory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Picks what the output slots of the transmutation table show. Kept free of Minecraft classes.
 */
final class TransmutationOutputs {

    /** Decides whether a known item may be shown at all. */
    interface Filter<T> {

        boolean accepts(T item, long emc);
    }

    /** Tells fuel items, which have their own slots, from the rest. */
    interface FuelCheck<T> {

        boolean isFuel(T item);
    }

    /**
     * Sorts the items by EMC, highest first. Items with the same EMC keep their order, exactly like sorting the items
     * with a comparator that looks up the EMC, but with one lookup per item instead of one per comparison.
     *
     * @param items The items, sorted in place.
     * @param emc   The EMC of each item, sorted along with the items.
     */
    static <T> void sortByEmcDescending(T[] items, final long[] emc) {
        Integer[] order = new Integer[items.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }

        // Stable, like Collections.sort.
        Arrays.sort(order, new Comparator<Integer>() {

            @Override
            public int compare(Integer i1, Integer i2) {
                return Long.compare(emc[i2], emc[i1]);
            }
        });

        T[] itemsBefore = items.clone();
        long[] emcBefore = emc.clone();
        for (int i = 0; i < order.length; i++) {
            items[i] = itemsBefore[order[i]];
            emc[i] = emcBefore[order[i]];
        }
    }

    /**
     * Goes through the sorted items, drops the ones the filter does not accept, skips the next {@code skip} ones (the
     * earlier pages) and puts the rest into the free matter and fuel slots, in order, until those are full.
     *
     * @param matterCount How many of the matter slots are taken already.
     * @param fuelCount   How many of the fuel slots are taken already.
     * @return The items that are left after filtering and skipping, in order. Complete unless every slot got filled:
     *         then the search stops, and the list ends with the item that filled the last slot. It still is longer
     *         than a page of matter slots in that case, which is what the next-page button looks at.
     */
    static <T> List<T> fill(T[] sorted, long[] emc, Filter<T> filter, FuelCheck<T> fuelCheck, int skip, T[] matter,
        int matterCount, T[] fuel, int fuelCount) {
        List<T> shown = new ArrayList<>();
        int skipped = 0;

        for (int i = 0; i < sorted.length; i++) {
            if (matterCount >= matter.length && fuelCount >= fuel.length && shown.size() > matter.length) {
                // Nothing further down the list can change a slot.
                break;
            }

            T item = sorted[i];

            if (!filter.accepts(item, emc[i])) {
                continue;
            }

            if (skipped < skip) {
                skipped++;
                continue;
            }

            shown.add(item);

            if (fuelCheck.isFuel(item)) {
                if (fuelCount < fuel.length) {
                    fuel[fuelCount++] = item;
                }
            } else {
                if (matterCount < matter.length) {
                    matter[matterCount++] = item;
                }
            }
        }

        return shown;
    }

    private TransmutationOutputs() {}
}
