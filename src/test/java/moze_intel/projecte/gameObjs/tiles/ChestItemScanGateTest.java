package moze_intel.projecte.gameObjs.tiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChestItemScanGateTest {

    @Test
    void firstTickAlwaysScans() {
        ChestItemScanGate gate = new ChestItemScanGate();
        assertTrue(gate.beginTick());
    }

    @Test
    void scansEveryTickWhileItemsArePresent() {
        ChestItemScanGate gate = new ChestItemScanGate();
        for (int i = 0; i < 100; i++) {
            assertTrue(gate.beginTick());
            gate.finishScan(true);
        }
    }

    @Test
    void skipsScanWhileEmptyExceptForPeriodicRecount() {
        ChestItemScanGate gate = new ChestItemScanGate();
        assertTrue(gate.beginTick());
        gate.finishScan(false);

        int scans = 0;
        for (int i = 0; i < ChestItemScanGate.RECOUNT_INTERVAL * 10; i++) {
            if (gate.beginTick()) {
                scans++;
                gate.finishScan(false);
            }
        }
        assertEquals(10, scans);
    }

    @Test
    void periodicRecountHappensAfterExactlyTheIntervalOfSkippedTicks() {
        ChestItemScanGate gate = new ChestItemScanGate();
        assertTrue(gate.beginTick());
        gate.finishScan(false);

        for (int i = 1; i < ChestItemScanGate.RECOUNT_INTERVAL; i++) {
            assertFalse(gate.beginTick());
        }
        assertTrue(gate.beginTick());
    }

    @Test
    void invalidateForcesScanOnNextTickOnly() {
        ChestItemScanGate gate = new ChestItemScanGate();
        assertTrue(gate.beginTick());
        gate.finishScan(false);
        assertFalse(gate.beginTick());

        gate.invalidate();
        assertTrue(gate.beginTick());
        gate.finishScan(false);
        assertFalse(gate.beginTick());
    }

    @Test
    void invalidationDuringScanStaysPendingForNextTick() {
        ChestItemScanGate gate = new ChestItemScanGate();
        assertTrue(gate.beginTick());
        gate.invalidate();
        gate.finishScan(false);

        assertTrue(gate.beginTick());
        gate.finishScan(false);
        assertFalse(gate.beginTick());
    }

    @Test
    void stopsScanningOnceItemsAreGone() {
        ChestItemScanGate gate = new ChestItemScanGate();
        assertTrue(gate.beginTick());
        gate.finishScan(true);
        assertTrue(gate.beginTick());
        gate.finishScan(false);
        assertFalse(gate.beginTick());
    }
}
