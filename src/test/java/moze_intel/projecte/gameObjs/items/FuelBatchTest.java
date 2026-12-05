package moze_intel.projecte.gameObjs.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FuelBatchTest {

    @Test
    void missingIsTheShortfall() {
        assertEquals(0.5, FuelBatch.missing(0.0, 0.5));
        assertEquals(24.0, FuelBatch.missing(8.0, 32.0));
        assertEquals(0.0, FuelBatch.missing(32.0, 32.0));
        assertEquals(0.0, FuelBatch.missing(100.0, 32.0));
    }

    @Test
    void requestsNothingWhenBufferCoversTheUse() {
        assertEquals(0.0, FuelBatch.request(32.0, 32.0, 64.0));
        assertEquals(0.0, FuelBatch.request(100.0, 32.0, 64.0));
    }

    @Test
    void fillsBufferUpToBatchSize() {
        assertEquals(64.0, FuelBatch.request(0.0, 0.5, 64.0));
        assertEquals(63.75, FuelBatch.request(0.25, 0.5, 64.0));
        assertEquals(60.0, FuelBatch.request(4.0, 8.0, 64.0));
    }

    @Test
    void neverRequestsLessThanTheShortfall() {
        // A single use that costs more than a batch is requested as before.
        assertEquals(2304.0, FuelBatch.request(0.0, 2304.0, 64.0));
        assertEquals(2300.0, FuelBatch.request(4.0, 2304.0, 64.0));
        assertEquals(1.0, FuelBatch.request(63.5, 64.5, 64.0));
    }

    @Test
    void zeroOrNegativeBatchGivesTheOldExactRequest() {
        assertEquals(0.5, FuelBatch.request(0.0, 0.5, 0.0));
        assertEquals(24.0, FuelBatch.request(8.0, 32.0, 0.0));
        assertEquals(24.0, FuelBatch.request(8.0, 32.0, -10.0));
    }

    @Test
    void bufferNeverExceedsTheLargerOfBatchAndCostAfterAnExactRefill() {
        double batch = 64.0;

        for (double amount : new double[] { 0.5, 1.5, 8.0, 64.0, 100.0, 2304.0 }) {
            for (double current = 0; current < amount; current += amount / 7) {
                double request = FuelBatch.request(current, amount, batch);
                assertTrue(request >= FuelBatch.missing(current, amount));
                assertTrue(current + request <= Math.max(batch, amount) + 1e-9);
            }
        }
    }

    @Test
    void draining() {
        // 0.5 EMC per use with a 64 EMC batch refills once every 128 uses, and never loses or invents EMC.
        double buffer = 0;
        double pulled = 0;
        int refills = 0;

        for (int use = 0; use < 1280; use++) {
            double request = FuelBatch.request(buffer, 0.5, 64.0);

            if (request > 0) {
                buffer += request;
                pulled += request;
                refills++;
            }

            buffer -= 0.5;
        }

        assertEquals(10, refills);
        assertEquals(640.0, pulled);
        assertEquals(0.0, buffer);
    }
}
