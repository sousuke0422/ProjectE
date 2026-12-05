package moze_intel.projecte.gameObjs.tiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChestLidSyncTest {

    @Test
    void syncsEveryEightyTicksNotEveryTwenty() {
        assertEquals(80, ChestLidSync.SYNC_INTERVAL);

        assertFalse(ChestLidSync.isSyncTick(20));
        assertFalse(ChestLidSync.isSyncTick(40));
        assertFalse(ChestLidSync.isSyncTick(60));
        assertTrue(ChestLidSync.isSyncTick(80));
        assertTrue(ChestLidSync.isSyncTick(160));
    }

    @Test
    void syncsExactlyOncePerInterval() {
        int syncs = 0;
        for (int tick = 1; tick <= 800; tick++) {
            if (ChestLidSync.isSyncTick(tick)) {
                syncs++;
            }
        }
        assertEquals(10, syncs);
    }

    @Test
    void keepsSyncingAfterCounterOverflow() {
        int syncs = 0;
        int tick = Integer.MAX_VALUE - 100;
        for (int i = 0; i < 800; i++) {
            if (ChestLidSync.isSyncTick(++tick)) {
                syncs++;
            }
        }
        assertTrue(tick < 0);
        assertTrue(syncs >= 9 && syncs <= 11);
    }
}
