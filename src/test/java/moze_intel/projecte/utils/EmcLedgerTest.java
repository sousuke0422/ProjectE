package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

/** Compares the ledger with the per-block NBT updates of the Mercurial Eye it replaced. */
class EmcLedgerTest {

    /** The old code: every change read the stored value from NBT and wrote it straight back. */
    private static final class OldNbt {

        double storedEmc;

        void add(long amount, int max) {
            double value = storedEmc + amount;
            // MathHelper.clamp_double
            storedEmc = value < 0 ? 0 : (value > max ? max : value);
        }

        void remove(long amount) {
            storedEmc = storedEmc - amount;
        }
    }

    @Test
    void untouchedLedgerNeedsNoWrite() {
        EmcLedger ledger = new EmcLedger(1234.5);

        assertFalse(ledger.hasChanged());
        assertEquals(1234.5, ledger.getStored());
    }

    @Test
    void removeSubtractsWithoutLowerLimit() {
        EmcLedger ledger = new EmcLedger(10);

        ledger.remove(4);
        ledger.remove(8);

        assertTrue(ledger.hasChanged());
        assertEquals(-2.0, ledger.getStored());
    }

    @Test
    void addStopsAtTheMaximum() {
        EmcLedger ledger = new EmcLedger(40);

        ledger.add(30, 50);
        assertEquals(50.0, ledger.getStored());

        // What was cut off is gone: a later removal starts from the maximum
        ledger.remove(20);
        assertEquals(30.0, ledger.getStored());
    }

    @Test
    void addNeverLeavesANegativeValue() {
        EmcLedger ledger = new EmcLedger(-100);

        ledger.add(30, 50);

        assertEquals(0.0, ledger.getStored());
    }

    @Test
    void zeroAmountStillCountsAsAChange() {
        // The old code wrote the tag even when the amount was zero
        EmcLedger ledger = new EmcLedger(7);

        ledger.remove(0);

        assertTrue(ledger.hasChanged());
        assertEquals(7.0, ledger.getStored());
    }

    @Test
    void matchesThePerBlockUpdatesAfterEveryStep() {
        Random rand = new Random(22L);

        for (int run = 0; run < 200; run++) {
            int max = 50_000 << rand.nextInt(6);
            double start = rand.nextInt(max + 1) + (rand.nextBoolean() ? 0.5 : 0.0);
            OldNbt old = new OldNbt();
            old.storedEmc = start;
            EmcLedger ledger = new EmcLedger(start);

            for (int step = 0; step < 81; step++) {
                long amount = rand.nextInt(20_000);

                if (rand.nextBoolean()) {
                    old.add(amount, max);
                    ledger.add(amount, max);
                } else {
                    old.remove(amount);
                    ledger.remove(amount);
                }

                // Bit for bit, so an operation that stops midway writes the same value
                assertEquals(Double.doubleToLongBits(old.storedEmc), Double.doubleToLongBits(ledger.getStored()));
            }
        }
    }
}
