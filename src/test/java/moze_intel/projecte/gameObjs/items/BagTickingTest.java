package moze_intel.projecte.gameObjs.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import moze_intel.projecte.gameObjs.items.BagTicking.Target;

class BagTickingTest {

    private static final int NO_GUI = -1;

    /**
     * Runs one inventory tick over the carried bags and counts how often each color is ticked through the open
     * container ("open") and through the stored slots ("stored").
     */
    private static Map<String, Integer> tick(int openColor, int... carriedColors) {
        Map<String, Integer> counts = new HashMap<>();

        for (int slot = 0; slot < carriedColors.length; slot++) {
            boolean first = true;

            for (int earlier = 0; earlier < slot; earlier++) {
                if (carriedColors[earlier] == carriedColors[slot]) {
                    first = false;
                }
            }

            Target target = BagTicking.decide(first, openColor != NO_GUI, openColor, carriedColors[slot]);

            if (target == Target.OPEN_CONTAINER) {
                counts.merge("open:" + carriedColors[slot], 1, Integer::sum);
            } else if (target == Target.STORED) {
                counts.merge("stored:" + carriedColors[slot], 1, Integer::sum);
            }
        }

        return counts;
    }

    private static Map<String, Integer> expect(String... keys) {
        Map<String, Integer> counts = new HashMap<>();

        for (String key : keys) {
            counts.put(key, 1);
        }

        return counts;
    }

    @Test
    void singleBag() {
        assertEquals(expect("stored:3"), tick(NO_GUI, 3));
        assertEquals(expect("open:3"), tick(3, 3));
    }

    @Test
    void openBagPlusOtherColorsTicksEachColorOnce() {
        assertEquals(expect("open:0", "stored:1", "stored:2", "stored:15"), tick(0, 0, 1, 2, 15));
        // The position of the open bag among the others does not matter.
        assertEquals(expect("open:2", "stored:0", "stored:1"), tick(2, 0, 1, 2));
    }

    @Test
    void severalBagsOfOneColorDoNotMultiply() {
        assertEquals(expect("stored:5"), tick(NO_GUI, 5, 5, 5));
        assertEquals(expect("open:5"), tick(5, 5, 5, 5));
        assertEquals(expect("open:5", "stored:7"), tick(5, 7, 5, 7, 5));
    }

    @Test
    void closedBagsKeepTickingWhileAnotherColorIsOpen() {
        assertEquals(expect("open:1", "stored:2"), tick(1, 1, 2));
        // The open bag is no longer carried: its container is not ticked, the other colors still are.
        assertEquals(expect("stored:2"), tick(1, 2, 2));
    }

    @Test
    void notFirstOfColorTicksNothing() {
        assertEquals(Target.NONE, BagTicking.decide(false, false, 0, 4));
        assertEquals(Target.NONE, BagTicking.decide(false, true, 4, 4));
    }

    @Test
    void openColorIsIgnoredWithoutGui() {
        assertEquals(Target.STORED, BagTicking.decide(true, false, 4, 4));
    }
}
