package moze_intel.projecte.gameObjs.items.armor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NightVisionRefreshTest {

    @Test
    void appliesWhenPlayerHasNoNightVision() {
        assertTrue(NightVisionRefresh.needsRefresh(0));
    }

    @Test
    void refreshesAtThresholdButNotAbove() {
        assertTrue(NightVisionRefresh.needsRefresh(NightVisionRefresh.REFRESH_AT));
        assertFalse(NightVisionRefresh.needsRefresh(NightVisionRefresh.REFRESH_AT + 1));
        assertFalse(NightVisionRefresh.needsRefresh(NightVisionRefresh.DURATION));
    }

    @Test
    void leavesLongerEffectsFromOtherSourcesAlone() {
        assertFalse(NightVisionRefresh.needsRefresh(3600));
    }

    @Test
    void remainingDurationNeverReachesTheBlink() {
        // Server tick order: the effect loses one tick, then the helmet checks it.
        int remaining = 0;
        int applications = 0;
        int ticks = 2000;

        for (int tick = 0; tick < ticks; tick++) {
            if (remaining > 0) {
                remaining--;
            }

            if (NightVisionRefresh.needsRefresh(remaining)) {
                remaining = NightVisionRefresh.DURATION;
                applications++;
            }

            // Same margin as renewing to 220 every tick
            assertTrue(remaining > NightVisionRefresh.REFRESH_AT, "remaining " + remaining + " at tick " + tick);
            assertTrue(remaining > NightVisionRefresh.BLINK_BELOW);
        }

        assertEquals(ticks / (NightVisionRefresh.DURATION - NightVisionRefresh.REFRESH_AT), applications);
    }
}
