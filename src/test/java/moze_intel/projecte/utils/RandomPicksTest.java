package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

class RandomPicksTest {

    private static final int CALLS = 200_000;

    /** The mean number of picks over many calls with a fixed seed. */
    private static double mean(int positions) {
        Random rand = new Random(12345L);
        long total = 0;
        for (int i = 0; i < CALLS; i++) {
            int picks = RandomPicks.count(rand, positions);
            int whole = positions / RandomPicks.ODDS;
            assertTrue(picks == whole || picks == whole + 1, "picks out of range: " + picks);
            total += picks;
        }
        return (double) total / CALLS;
    }

    @Test
    void multipleOfTheOddsAlwaysGivesTheSameCount() {
        Random rand = new Random(1L);
        for (int i = 0; i < 1000; i++) {
            assertEquals(3, RandomPicks.count(rand, 3 * RandomPicks.ODDS));
        }
    }

    @Test
    void noPositionsGiveNoPicks() {
        Random rand = new Random(1L);
        for (int i = 0; i < 1000; i++) {
            assertEquals(0, RandomPicks.count(rand, 0));
        }
    }

    @Test
    void fewerPositionsThanTheOddsPickOneInProportion() {
        // 32 positions: one pick in a quarter of the calls
        assertEquals(32.0 / RandomPicks.ODDS, mean(32), 0.005);
    }

    @Test
    void remainderAddsOnePickInProportion() {
        // The fire area of the Ring of Ignition: 17 x 11 x 17 = 3179 positions, 24.84 picks per call
        assertEquals(3179.0 / RandomPicks.ODDS, mean(3179), 0.005);
    }
}
