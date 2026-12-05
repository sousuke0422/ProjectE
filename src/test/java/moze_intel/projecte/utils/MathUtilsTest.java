package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MathUtilsTest {

    @Test
    void randomIntStaysInTheInclusiveRange() {
        boolean[] seen = new boolean[6];
        for (int i = 0; i < 20_000; i++) {
            int value = MathUtils.randomIntInRange(3, 8);
            assertTrue(value >= 3 && value <= 8, "out of range: " + value);
            seen[value - 3] = true;
        }
        for (int i = 0; i < seen.length; i++) {
            assertTrue(seen[i], "never returned " + (i + 3));
        }
    }

    @Test
    void randomIntIsUniform() {
        int calls = 600_000;
        int[] counts = new int[6];
        for (int i = 0; i < calls; i++) {
            counts[MathUtils.randomIntInRange(-2, 3) + 2]++;
        }
        // Expected 100000 per value with a standard deviation of about 289.
        for (int count : counts) {
            assertTrue(Math.abs(count - calls / 6) < 3000, "count far from uniform: " + count);
        }
    }

    @Test
    void singleValueRange() {
        for (int i = 0; i < 100; i++) {
            assertEquals(7, MathUtils.randomIntInRange(7, 7));
        }
    }
}
