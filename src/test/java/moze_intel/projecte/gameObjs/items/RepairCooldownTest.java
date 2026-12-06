package moze_intel.projecte.gameObjs.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import moze_intel.projecte.gameObjs.items.RepairCooldown.Action;

class RepairCooldownTest {

    @Test
    void countsDownWhileCooldownIsRunning() {
        assertEquals(Action.COUNT_DOWN, RepairCooldown.decide(true, (byte) 19, 0));
        assertEquals(Action.COUNT_DOWN, RepairCooldown.decide(true, (byte) 1, 7));
    }

    @Test
    void scansRightAfterCooldownRanOutWhateverTheWorldTime() {
        for (long time = 0; time < 40; time++) {
            assertEquals(Action.SCAN, RepairCooldown.decide(true, (byte) 0, time));
        }
    }

    @Test
    void idleTalismanOnlyScansOnTheInterval() {
        for (long time = 0; time < 100; time++) {
            Action expected = time % 20 == 0 ? Action.SCAN : Action.SKIP;
            assertEquals(expected, RepairCooldown.decide(false, (byte) 0, time));
        }
    }

    @Test
    void repairingKeepsOnePassEveryTwentyTicks() {
        // Simulates a talisman that always finds something to repair, starting off the idle interval.
        boolean hasTag = true;
        byte coolDown = 0;
        int passes = 0;
        int writes = 0;

        for (long time = 7; time < 7 + 200; time++) {
            switch (RepairCooldown.decide(hasTag, coolDown, time)) {
                case COUNT_DOWN:
                    coolDown--;
                    writes++;
                    break;
                case SCAN:
                    passes++;
                    coolDown = RepairCooldown.COOLDOWN;
                    hasTag = true;
                    writes++;
                    break;
                default:
                    break;
            }
        }

        assertEquals(10, passes);
        assertEquals(200, writes);
    }

    @Test
    void idleTalismanWritesNothing() {
        // Simulates a talisman that never finds anything: the leftover tag is dropped once, then nothing is written.
        boolean hasTag = true;
        byte coolDown = 2;
        int passes = 0;
        int writes = 0;

        for (long time = 1; time <= 400; time++) {
            switch (RepairCooldown.decide(hasTag, coolDown, time)) {
                case COUNT_DOWN:
                    coolDown--;
                    writes++;
                    break;
                case SCAN:
                    passes++;
                    if (hasTag) {
                        hasTag = false;
                        writes++;
                    }
                    break;
                default:
                    break;
            }
        }

        // Two count downs and one tag removal; one pass at tick 3, then one per 20 ticks (20, 40, ... 400).
        assertEquals(3, writes);
        assertEquals(21, passes);
    }
}
