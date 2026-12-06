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

    @Test
    void canPayComparesWithWhatIsStored() {
        EmcLedger ledger = new EmcLedger(100);

        assertTrue(ledger.canPay(0));
        assertTrue(ledger.canPay(100));
        assertFalse(ledger.canPay(101));

        ledger.remove(100);
        assertTrue(ledger.canPay(0));
        assertFalse(ledger.canPay(1));
    }

    /**
     * The transmutation mode of the Mercurial Eye as it was: a counter beside the NBT decided what the star could pay
     * for, and a block that gave EMC back doubled that counter instead of adding the gain.
     */
    private static double oldTransmute(double start, int max, long[] gains, long[] costs) {
        OldNbt star = new OldNbt();
        star.storedEmc = start;
        double counter = start;

        for (long gain : gains) {
            counter += counter < 0 ? 0 : (counter > max ? max : counter);
            star.add(gain, max);
        }

        for (long cost : costs) {
            if (counter >= cost) {
                counter -= cost;
                star.remove(cost);
            }
        }

        return star.storedEmc;
    }

    /** The same blocks with the ledger as the only count. Returns the stored EMC and the number of blocks paid for. */
    private static double[] newTransmute(double start, int max, long[] gains, long[] costs) {
        EmcLedger ledger = new EmcLedger(start);
        int paid = 0;

        for (long gain : gains) {
            ledger.add(gain, max);
        }

        for (long cost : costs) {
            if (ledger.canPay(cost)) {
                ledger.remove(cost);
                paid++;
            }
        }

        return new double[] { ledger.getStored(), paid };
    }

    @Test
    void oldCounterLetTheStarGoIntoDebt() {
        // Three blocks give 1 EMC each, so the old counter read 8000 while the star held 1003
        long[] gains = { 1, 1, 1 };
        long[] costs = { 500, 500, 500, 500 };

        assertEquals(-997.0, oldTransmute(1000, 50_000, gains, costs));

        double[] result = newTransmute(1000, 50_000, gains, costs);
        assertEquals(3.0, result[0]);
        assertEquals(2.0, result[1]);
    }

    @Test
    void oldCounterIgnoredGainsOfAnEmptyStar() {
        // Doubling zero stays zero: the old code skipped blocks the star could pay for after the gain
        long[] gains = { 4000 };
        long[] costs = { 1500, 1500 };

        assertEquals(4000.0, oldTransmute(0, 50_000, gains, costs));

        double[] result = newTransmute(0, 50_000, gains, costs);
        assertEquals(1000.0, result[0]);
        assertEquals(2.0, result[1]);
    }

    @Test
    void askingFirstNeverOverdraws() {
        Random rand = new Random(29L);

        for (int run = 0; run < 200; run++) {
            int max = 50_000 << rand.nextInt(6);
            EmcLedger ledger = new EmcLedger(rand.nextInt(max + 1));

            for (int step = 0; step < 81; step++) {
                long amount = rand.nextInt(60_000);

                if (rand.nextInt(4) == 0) {
                    ledger.add(amount, max);
                } else if (ledger.canPay(amount)) {
                    ledger.remove(amount);
                }

                assertTrue(ledger.getStored() >= 0 && ledger.getStored() <= max, "stored: " + ledger.getStored());
            }
        }
    }
}
