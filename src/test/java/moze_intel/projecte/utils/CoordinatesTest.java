package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CoordinatesTest {

    @Test
    void equalCoordinatesHaveTheSameHash() {
        for (int x = -40; x <= 40; x += 8) {
            for (int y = 0; y <= 255; y += 51) {
                for (int z = -40; z <= 40; z += 8) {
                    Coordinates first = new Coordinates(x, y, z);
                    Coordinates second = new Coordinates(x, y, z);
                    assertEquals(first, second);
                    assertEquals(first.hashCode(), second.hashCode());
                }
            }
        }
    }

    @Test
    void swappedAxesAreDifferentPositionsWithDifferentHashes() {
        Coordinates first = new Coordinates(1, 2, 3);
        Coordinates second = new Coordinates(3, 2, 1);
        assertNotEquals(first, second);
        assertNotEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void neighbouringPositionsSpreadOverManyHashes() {
        Set<Integer> hashes = new HashSet<>();
        int positions = 0;
        for (int x = -8; x < 8; x++) {
            for (int y = 60; y < 76; y++) {
                for (int z = -8; z < 8; z++) {
                    hashes.add(new Coordinates(x, y, z).hashCode());
                    positions++;
                }
            }
        }
        // 31 is larger than the 16 values per axis, so no two positions of this cube share a hash.
        assertEquals(positions, hashes.size());
    }

    @Test
    void textFormIsUnchanged() {
        assertEquals("-5:64:12", new Coordinates(-5, 64, 12).toString());
        assertTrue(new Coordinates(-5, 64, 12).equals(new Coordinates(-5, 64, 12)));
    }
}
