package moze_intel.projecte.gameObjs.container.inventory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class TransmutationOutputsTest {

    private static final int MATTER_SLOTS = 12;
    private static final int FUEL_SLOTS = 4;

    private static final class Known {

        final int id;
        final long emc;
        final boolean fuel;
        final boolean matchesSearch;

        Known(int id, long emc, boolean fuel, boolean matchesSearch) {
            this.id = id;
            this.emc = emc;
            this.fuel = fuel;
            this.matchesSearch = matchesSearch;
        }

        @Override
        public String toString() {
            return id + ":" + emc + (fuel ? "F" : "M");
        }
    }

    private static final Comparator<Known> EMC_DESCENDING = new Comparator<Known>() {

        @Override
        public int compare(Known s1, Known s2) {
            if (s1.emc < s2.emc) {
                return 1;
            }

            if (s1.emc > s2.emc) {
                return -1;
            }

            return 0;
        }
    };

    private static final TransmutationOutputs.FuelCheck<Known> FUEL_CHECK = new TransmutationOutputs.FuelCheck<Known>() {

        @Override
        public boolean isFuel(Known item) {
            return item.fuel;
        }
    };

    private static TransmutationOutputs.Filter<Known> filter(final long maxEmc, final Known lock) {
        return new TransmutationOutputs.Filter<Known>() {

            @Override
            public boolean accepts(Known item, long emc) {
                assertEquals(item.emc, emc, "EMC has to stay with its item");
                return emc <= maxEmc && item != lock && item.matchesSearch;
            }
        };
    }

    /** What the table did before: sort with a comparator, remove from the list, then fill the slots. */
    private static List<Known> reference(List<Known> knowledge, long maxEmc, Known lock, int skip, Known[] matter,
        Known[] fuel) {
        List<Known> list = new ArrayList<>(knowledge);
        Collections.sort(list, EMC_DESCENDING);

        Iterator<Known> iter = list.iterator();
        int pagecounter = 0;
        while (iter.hasNext()) {
            Known item = iter.next();

            if (item.emc > maxEmc) {
                iter.remove();
                continue;
            }

            if (item == lock) {
                iter.remove();
                continue;
            }

            if (!item.matchesSearch) {
                iter.remove();
                continue;
            }

            if (pagecounter < skip) {
                pagecounter++;
                iter.remove();
                continue;
            }
        }

        int matterCounter = 0;
        int fuelCounter = 0;

        if (lock != null) {
            if (lock.fuel) {
                fuel[fuelCounter++] = lock;
            } else {
                matter[matterCounter++] = lock;
            }
        }

        for (Known item : list) {
            if (item.fuel) {
                if (fuelCounter < FUEL_SLOTS) {
                    fuel[fuelCounter++] = item;
                }
            } else {
                if (matterCounter < MATTER_SLOTS) {
                    matter[matterCounter++] = item;
                }
            }
        }
        return list;
    }

    private static List<Known> actual(List<Known> knowledge, long maxEmc, Known lock, int skip, Known[] matter,
        Known[] fuel) {
        Known[] sorted = knowledge.toArray(new Known[0]);
        long[] emc = new long[sorted.length];
        for (int i = 0; i < sorted.length; i++) {
            emc[i] = sorted[i].emc;
        }
        TransmutationOutputs.sortByEmcDescending(sorted, emc);

        int matterCounter = 0;
        int fuelCounter = 0;

        if (lock != null) {
            if (lock.fuel) {
                fuel[fuelCounter++] = lock;
            } else {
                matter[matterCounter++] = lock;
            }
        }

        return TransmutationOutputs
            .fill(sorted, emc, filter(maxEmc, lock), FUEL_CHECK, skip, matter, matterCounter, fuel, fuelCounter);
    }

    private static List<Known> randomKnowledge(Random rand, int size, int fuelOneIn) {
        List<Known> knowledge = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            // Few distinct values, so there are many ties whose order matters.
            long emc = rand.nextInt(4) == 0 ? rand.nextInt(100_000) : rand.nextInt(12) * 64L;
            knowledge.add(new Known(i, emc, rand.nextInt(fuelOneIn) == 0, rand.nextInt(5) != 0));
        }
        return knowledge;
    }

    private static void assertSameAsReference(List<Known> knowledge, long maxEmc, Known lock, int skip) {
        Known[] expectedMatter = new Known[MATTER_SLOTS];
        Known[] expectedFuel = new Known[FUEL_SLOTS];
        List<Known> expectedLeft = reference(knowledge, maxEmc, lock, skip, expectedMatter, expectedFuel);

        Known[] matter = new Known[MATTER_SLOTS];
        Known[] fuel = new Known[FUEL_SLOTS];
        List<Known> left = actual(knowledge, maxEmc, lock, skip, matter, fuel);

        assertArrayEquals(expectedMatter, matter);
        assertArrayEquals(expectedFuel, fuel);

        // The next-page button only asks whether more than one page is left.
        assertEquals(expectedLeft.size() <= MATTER_SLOTS, left.size() <= MATTER_SLOTS);
        assertTrue(left.size() <= expectedLeft.size());
        assertEquals(expectedLeft.subList(0, left.size()), left);
        if (left.size() < expectedLeft.size()) {
            assertTrue(matter[MATTER_SLOTS - 1] != null && fuel[FUEL_SLOTS - 1] != null, "stopped before slots full");
        }
    }

    @Test
    void sortsLikeTheComparatorDid() {
        Random rand = new Random(4711L);
        for (int round = 0; round < 300; round++) {
            List<Known> knowledge = randomKnowledge(rand, rand.nextInt(200), 6);

            List<Known> expected = new ArrayList<>(knowledge);
            Collections.sort(expected, EMC_DESCENDING);

            Known[] sorted = knowledge.toArray(new Known[0]);
            long[] emc = new long[sorted.length];
            for (int i = 0; i < sorted.length; i++) {
                emc[i] = sorted[i].emc;
            }
            TransmutationOutputs.sortByEmcDescending(sorted, emc);

            assertArrayEquals(expected.toArray(), sorted);
            for (int i = 0; i < sorted.length; i++) {
                assertEquals(sorted[i].emc, emc[i]);
            }
        }
    }

    @Test
    void fillsTheSlotsLikeBefore() {
        Random rand = new Random(20261205L);
        for (int round = 0; round < 3000; round++) {
            int fuelOneIn = 1 + rand.nextInt(12);
            List<Known> knowledge = randomKnowledge(rand, rand.nextInt(150), fuelOneIn);
            long maxEmc = rand.nextInt(3) == 0 ? Long.MAX_VALUE : rand.nextInt(1000);
            int skip = rand.nextInt(4) * 12;

            Known lock = null;
            if (!knowledge.isEmpty() && rand.nextBoolean()) {
                lock = knowledge.get(rand.nextInt(knowledge.size()));
            }

            assertSameAsReference(knowledge, maxEmc, lock, skip);
        }
    }

    @Test
    void stopsOnceEverySlotIsFilled() {
        List<Known> knowledge = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            knowledge.add(new Known(i, 1000 - i, i % 2 == 0, true));
        }

        final int[] looked = new int[1];
        Known[] sorted = knowledge.toArray(new Known[0]);
        long[] emc = new long[sorted.length];
        for (int i = 0; i < sorted.length; i++) {
            emc[i] = sorted[i].emc;
        }

        Known[] matter = new Known[MATTER_SLOTS];
        Known[] fuel = new Known[FUEL_SLOTS];
        List<Known> left = TransmutationOutputs.fill(sorted, emc, new TransmutationOutputs.Filter<Known>() {

            @Override
            public boolean accepts(Known item, long itemEmc) {
                looked[0]++;
                return true;
            }
        }, FUEL_CHECK, 12, matter, 0, fuel, 0);

        // 12 skipped, then matter and fuel alternate until the 12th matter item.
        assertEquals(12 + 24, looked[0]);
        assertEquals(24, left.size());
        assertEquals(13, matter[0].id);
        assertEquals(12, fuel[0].id);
    }

    @Test
    void keepsLookingForFuelWhenMatterIsFull() {
        List<Known> knowledge = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            knowledge.add(new Known(i, 1000 - i, i == 99, true));
        }
        assertSameAsReference(knowledge, Long.MAX_VALUE, null, 0);

        Known[] matter = new Known[MATTER_SLOTS];
        Known[] fuel = new Known[FUEL_SLOTS];
        List<Known> left = actual(knowledge, Long.MAX_VALUE, null, 0, matter, fuel);
        assertEquals(99, fuel[0].id);
        assertEquals(100, left.size());
    }
}
