package moze_intel.projecte.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds duplicates in a list without comparing every element with every other one.
 */
public final class FirstOccurrences {

    /** Tells which elements count as the same. */
    public interface Identity<T> {

        /**
         * A cheap pre-sorting: elements that are the same must return equal keys (by equals and hashCode). Elements
         * with equal keys are still compared with {@link #isSame}.
         */
        Object keyOf(T element);

        boolean isSame(T first, T other);
    }

    /**
     * @return For every index of the list the index of the first element that is the same as the element there. That
     *         is the index itself if no earlier element is the same.
     */
    public static <T> int[] find(List<T> list, Identity<T> identity) {
        int[] result = new int[list.size()];
        Map<Object, List<Integer>> firstsByKey = new HashMap<>();
        int index = 0;

        for (T element : list) {
            Object key = identity.keyOf(element);
            List<Integer> firsts = firstsByKey.get(key);
            if (firsts == null) {
                firsts = new ArrayList<>(1);
                firstsByKey.put(key, firsts);
            }

            int first = index;
            for (int i = 0; i < firsts.size(); i++) {
                int candidate = firsts.get(i);
                if (identity.isSame(list.get(candidate), element)) {
                    first = candidate;
                    break;
                }
            }
            if (first == index) {
                firsts.add(index);
            }

            result[index++] = first;
        }
        return result;
    }

    private FirstOccurrences() {}
}
