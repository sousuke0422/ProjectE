package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Checks the breadth-first vein search, and compares it with the recursive search it replaced. */
class VeinSearchTest {

    private static final int LIMIT = 250;

    private static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    /** A world of vein blocks, some of which may not be broken, that records what is mined in order. */
    private static class FakeWorld implements VeinSearch.Miner {

        final Set<String> vein = new HashSet<>();
        final Set<String> protectedPositions = new HashSet<>();
        final List<String> mined = new ArrayList<>();
        final Map<String, Integer> permissionChecks = new HashMap<>();
        /** Vein blocks that stay where they are when mined. */
        boolean indestructible;

        void add(int x, int y, int z) {
            vein.add(key(x, y, z));
        }

        void fill(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        add(x, y, z);
                    }
                }
            }
        }

        @Override
        public VeinSearch.Outcome mine(int x, int y, int z) {
            String key = key(x, y, z);
            if (!vein.contains(key)) {
                return VeinSearch.Outcome.NOT_VEIN;
            }
            permissionChecks.merge(key, 1, Integer::sum);
            if (protectedPositions.contains(key)) {
                return VeinSearch.Outcome.DENIED;
            }
            if (!indestructible) {
                vein.remove(key);
            }
            mined.add(key);
            return VeinSearch.Outcome.MINED;
        }

        /** The search before the rewrite, as WorldHelper.harvestVein had it. */
        void oldHarvest(int cx, int cy, int cz, int numMined) {
            if (numMined >= LIMIT) {
                return;
            }
            for (int x = cx - 1; x <= cx + 1; x++) {
                for (int y = cy - 1; y <= cy + 1; y++) {
                    for (int z = cz - 1; z <= cz + 1; z++) {
                        String key = key(x, y, z);
                        if (vein.contains(key)) {
                            numMined++;
                            if (!protectedPositions.contains(key)) {
                                vein.remove(key);
                                mined.add(key);
                                oldHarvest(x, y, z, numMined);
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void emptyWorldMinesNothing() {
        FakeWorld world = new FakeWorld();
        assertEquals(0, VeinSearch.mine(world, 0, 0, 0, LIMIT));
        assertTrue(world.mined.isEmpty());
    }

    @Test
    void minesAWholeSmallVein() {
        FakeWorld world = new FakeWorld();
        world.fill(0, 60, 0, 3, 62, 4);
        assertEquals(60, VeinSearch.mine(world, 1, 61, 1, LIMIT));
        assertTrue(world.vein.isEmpty());
        assertEquals(60, new HashSet<>(world.mined).size(), "a position was mined twice");
    }

    @Test
    void followsDiagonals() {
        FakeWorld world = new FakeWorld();
        for (int i = 0; i < 20; i++) {
            world.add(i, 10 + i, -i);
        }
        assertEquals(20, VeinSearch.mine(world, 0, 10, 0, LIMIT));
    }

    @Test
    void doesNotJumpGaps() {
        FakeWorld world = new FakeWorld();
        world.add(0, 0, 0);
        world.add(2, 0, 0);
        assertEquals(1, VeinSearch.mine(world, 0, 0, 0, LIMIT));
        assertEquals(Arrays.asList(key(0, 0, 0)), world.mined);
    }

    @Test
    void centreNeedNotBelongToTheVein() {
        FakeWorld world = new FakeWorld();
        world.add(1, 1, 1);
        world.add(2, 2, 2);
        assertEquals(2, VeinSearch.mine(world, 0, 0, 0, LIMIT));
    }

    @Test
    void scansEachCubeByXThenYThenZ() {
        FakeWorld world = new FakeWorld();
        world.fill(-1, -1, -1, 1, 1, 1);
        VeinSearch.mine(world, 0, 0, 0, 5);
        assertEquals(
            Arrays.asList(key(-1, -1, -1), key(-1, -1, 0), key(-1, -1, 1), key(-1, 0, -1), key(-1, 0, 0)),
            world.mined);
    }

    @Test
    void branchingVeinStopsAtTheLimit() {
        FakeWorld world = new FakeWorld();
        world.fill(-10, 0, -10, 10, 20, 10);
        assertEquals(LIMIT, VeinSearch.mine(world, 0, 10, 0, LIMIT));
        assertEquals(LIMIT, world.mined.size());
        assertEquals(21 * 21 * 21 - LIMIT, world.vein.size());
    }

    @Test
    void takesTheNearestBlocksFirst() {
        FakeWorld world = new FakeWorld();
        world.fill(-10, -10, -10, 10, 10, 10);
        // 5x5x5 = 125 blocks lie within two of the centre
        VeinSearch.mine(world, 0, 0, 0, 125);
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    assertFalse(world.vein.contains(key(x, y, z)), "left behind " + key(x, y, z));
                }
            }
        }
    }

    @Test
    void limitOfZeroOrLessMinesNothing() {
        FakeWorld world = new FakeWorld();
        world.fill(0, 0, 0, 2, 2, 2);
        assertEquals(0, VeinSearch.mine(world, 1, 1, 1, 0));
        assertEquals(0, VeinSearch.mine(world, 1, 1, 1, -5));
        assertTrue(world.mined.isEmpty());
    }

    @Test
    void protectedBlocksStayAndAreAskedAboutOnce() {
        FakeWorld world = new FakeWorld();
        world.fill(0, 0, 0, 9, 0, 0);
        world.fill(0, 1, 0, 9, 1, 0);
        for (int x = 0; x <= 9; x++) {
            world.protectedPositions.add(key(x, 1, 0));
        }
        assertEquals(10, VeinSearch.mine(world, 0, 0, 0, LIMIT));
        assertEquals(world.protectedPositions, world.vein);
        for (String key : world.protectedPositions) {
            assertEquals(1, world.permissionChecks.get(key), "asked again about " + key);
        }
    }

    @Test
    void doesNotSearchThroughProtectedBlocks() {
        FakeWorld world = new FakeWorld();
        world.fill(0, 0, 0, 10, 0, 0);
        world.protectedPositions.add(key(5, 0, 0));
        assertEquals(5, VeinSearch.mine(world, 0, 0, 0, LIMIT));
        assertTrue(world.vein.contains(key(6, 0, 0)));
    }

    @Test
    void blocksThatWillNotBreakStillEndAtTheLimit() {
        FakeWorld world = new FakeWorld();
        world.indestructible = true;
        world.fill(0, 0, 0, 2, 2, 2);
        assertEquals(LIMIT, VeinSearch.mine(world, 1, 1, 1, LIMIT));
    }

    @Test
    void farFromTheOriginAndBelowTheWorld() {
        FakeWorld world = new FakeWorld();
        world.fill(-29999990, -3, 29999980, -29999985, 2, 29999985);
        world.protectedPositions.add(key(-29999990, -3, 29999980));
        assertEquals(6 * 6 * 6 - 1, VeinSearch.mine(world, -29999988, 0, 29999982, LIMIT));
    }

    @Test
    void sameBlocksAsTheOldSearchWhileTheVeinFitsTheLimit() {
        Random rand = new Random(20L);
        for (int round = 0; round < 200; round++) {
            FakeWorld fresh = new FakeWorld();
            FakeWorld old = new FakeWorld();
            // At most 6x6x6 = 216 blocks, so neither search can run into the limit
            for (int x = 0; x < 6; x++) {
                for (int y = 0; y < 6; y++) {
                    for (int z = 0; z < 6; z++) {
                        if (rand.nextInt(100) < 20 + round % 60) {
                            fresh.add(x, y, z);
                            old.add(x, y, z);
                            if (rand.nextInt(10) == 0) {
                                fresh.protectedPositions.add(key(x, y, z));
                                old.protectedPositions.add(key(x, y, z));
                            }
                        }
                    }
                }
            }
            int cx = rand.nextInt(6);
            int cy = rand.nextInt(6);
            int cz = rand.nextInt(6);

            int count = VeinSearch.mine(fresh, cx, cy, cz, LIMIT);
            old.oldHarvest(cx, cy, cz, 0);

            assertEquals(new HashSet<>(old.mined), new HashSet<>(fresh.mined), "round " + round);
            assertEquals(old.mined.size(), count, "round " + round);
            // Both start with the same block
            if (!old.mined.isEmpty()) {
                assertEquals(old.mined.get(0), fresh.mined.get(0), "round " + round);
            }
        }
    }

    @Test
    void oldSearchWentPastTheLimit() {
        FakeWorld old = new FakeWorld();
        old.fill(0, 0, 0, 9, 9, 9);
        old.oldHarvest(5, 5, 5, 0);
        assertTrue(old.mined.size() > LIMIT, "the old search mined " + old.mined.size());

        FakeWorld fresh = new FakeWorld();
        fresh.fill(0, 0, 0, 9, 9, 9);
        assertEquals(LIMIT, VeinSearch.mine(fresh, 5, 5, 5, LIMIT));
    }
}
