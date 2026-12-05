package moze_intel.projecte.gameObjs.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import javax.vecmath.AxisAngle4d;
import javax.vecmath.Matrix4d;
import javax.vecmath.Vector3d;

import org.junit.jupiter.api.Test;

class HomingArrowMathTest {

    private static final HomingArrowMath.DistanceSq<double[]> FIRST_ELEMENT = new HomingArrowMath.DistanceSq<double[]>() {

        @Override
        public double of(double[] candidate) {
            return candidate[0];
        }
    };

    /** The steering as the arrow computed it with javax.vecmath before the scalar version replaced it. */
    private static double[] steerWithVecmath(double motionX, double motionY, double motionZ, double lookX, double lookY,
        double lookZ) {
        Vector3d lookVec = new Vector3d(lookX, lookY, lookZ);
        Vector3d arrowMotion = new Vector3d(motionX, motionY, motionZ);

        double theta = HomingArrowMath.wrap180Radian(arrowMotion.angle(lookVec));
        theta = HomingArrowMath.clampAbs(theta, Math.PI / 2);

        Vector3d crossProduct = new Vector3d();
        crossProduct.cross(arrowMotion, lookVec);
        crossProduct.normalize();

        Matrix4d transform = new Matrix4d();
        transform.set(new AxisAngle4d(crossProduct, theta));

        Vector3d adjustedLookVec = new Vector3d(arrowMotion);
        transform.transform(arrowMotion, adjustedLookVec);
        return new double[] { adjustedLookVec.x, adjustedLookVec.y, adjustedLookVec.z };
    }

    /**
     * Asserts that both versions give the same result and returns it.
     * <p>
     * The two run the same operations in the same order, so the doubles are normally identical bit for bit. The one
     * exception is not theirs: a Java 8 JVM can return a different last bit from Math.sin and Math.cos in interpreted
     * and in compiled code, and the two versions do not get compiled at the same moment. A difference of that size is
     * accepted, anything else is not.
     */
    private static double[] assertSameAsVecmath(double motionX, double motionY, double motionZ, double lookX,
        double lookY, double lookZ) {
        double[] expected = steerWithVecmath(motionX, motionY, motionZ, lookX, lookY, lookZ);
        double[] actual = new double[3];
        HomingArrowMath.steer(motionX, motionY, motionZ, lookX, lookY, lookZ, actual);
        double scale = Math.max(Math.abs(motionX), Math.max(Math.abs(motionY), Math.abs(motionZ)));
        for (int i = 0; i < 3; i++) {
            if (Double.doubleToLongBits(expected[i]) == Double.doubleToLongBits(actual[i])) {
                continue;
            }
            // Next to the overflow threshold a last bit can decide between a finite value and infinity
            boolean lastBitOnly = scale >= 1.0E300 && scale <= Double.MAX_VALUE
                || !Double.isNaN(expected[i]) && !Double.isInfinite(expected[i])
                    && !Double.isNaN(actual[i])
                    && !Double.isInfinite(actual[i])
                    && Math.abs(expected[i] - actual[i]) <= Math.max(1.0E-12 * scale, 8 * Double.MIN_VALUE);
            assertTrue(
                lastBitOnly,
                "component " + i
                    + " for motion ("
                    + motionX
                    + ", "
                    + motionY
                    + ", "
                    + motionZ
                    + ") look ("
                    + lookX
                    + ", "
                    + lookY
                    + ", "
                    + lookZ
                    + "): expected "
                    + expected[i]
                    + " but was "
                    + actual[i]);
        }
        return actual;
    }

    @Test
    void steeringMatchesVecmathOnRandomVectors() {
        Random rand = new Random(14L);
        for (int i = 0; i < 200_000; i++) {
            // Arrow speeds of a few blocks per tick, targets up to the search range away
            assertSameAsVecmath(
                (rand.nextDouble() - 0.5) * 6,
                (rand.nextDouble() - 0.5) * 6,
                (rand.nextDouble() - 0.5) * 6,
                (rand.nextDouble() - 0.5) * 20,
                (rand.nextDouble() - 0.5) * 20,
                (rand.nextDouble() - 0.5) * 20);
        }
    }

    @Test
    void steeringMatchesVecmathOnExtremeMagnitudes() {
        Random rand = new Random(41L);
        for (int i = 0; i < 200_000; i++) {
            // Exponents wide enough to overflow and underflow the intermediate products
            assertSameAsVecmath(wide(rand), wide(rand), wide(rand), wide(rand), wide(rand), wide(rand));
        }
    }

    private static double wide(Random rand) {
        int pick = rand.nextInt(20);
        if (pick == 0) {
            return 0.0;
        }
        if (pick == 1) {
            return -0.0;
        }
        return (rand.nextDouble() - 0.5) * Math.pow(10, rand.nextInt(640) - 320);
    }

    @Test
    void steeringMatchesVecmathOnSpecialValues() {
        double[] values = { 0.0, -0.0, 1.0, -1.0, 0.5, 3.0, 1.0E-200, 1.0E200, Double.MIN_VALUE, Double.MAX_VALUE,
            Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN };
        int n = values.length;
        Random rand = new Random(7L);
        // All combinations for the motion, with a sample of look vectors each
        for (int a = 0; a < n; a++) {
            for (int b = 0; b < n; b++) {
                for (int c = 0; c < n; c++) {
                    for (int k = 0; k < 200; k++) {
                        assertSameAsVecmath(
                            values[a],
                            values[b],
                            values[c],
                            values[rand.nextInt(n)],
                            values[rand.nextInt(n)],
                            values[rand.nextInt(n)]);
                    }
                }
            }
        }
    }

    @Test
    void degenerateVectorsGiveNaNAsBefore() {
        // Parallel, opposite and zero vectors have no rotation axis
        double[][] cases = { { 1, 2, 3, 2, 4, 6 }, { 1, 2, 3, -1, -2, -3 }, { 0, 1, 0, 0, 5, 0 }, { 0, 0, 0, 1, 2, 3 },
            { 1, 2, 3, 0, 0, 0 }, { 0, 0, 0, 0, 0, 0 } };
        for (double[] c : cases) {
            double[] out = assertSameAsVecmath(c[0], c[1], c[2], c[3], c[4], c[5]);
            for (int i = 0; i < 3; i++) {
                assertTrue(Double.isNaN(out[i]), "component " + i + " should be NaN but was " + out[i]);
            }
        }
    }

    @Test
    void steeringTurnsAtMostAQuarterTurn() {
        // Target straight to the side: the motion ends up pointing at it, keeping its length
        double[] out = assertSameAsVecmath(2, 0, 0, 0, 0, 7);
        assertEquals(0.0, out[0], 1.0E-12);
        assertEquals(0.0, out[1], 1.0E-12);
        assertEquals(2.0, out[2], 1.0E-12);

        // Target almost straight behind: clamped to a quarter turn towards it
        out = assertSameAsVecmath(2, 0, 0, -7, 0, 0.001);
        assertEquals(0.0, out[0], 1.0E-12);
        assertEquals(0.0, out[1], 1.0E-12);
        assertEquals(2.0, out[2], 1.0E-12);
    }

    /** The first candidate after sorting by distance the way the arrow did. */
    private static double[] nearestBySorting(List<double[]> candidates) {
        List<double[]> sorted = new ArrayList<double[]>(candidates);
        Collections.sort(sorted, new Comparator<double[]>() {

            @Override
            public int compare(double[] o1, double[] o2) {
                double dist = o1[0] - o2[0];
                if (dist == 0.0) {
                    return 0;
                } else {
                    return dist > 0.0 ? 1 : -1;
                }
            }
        });
        return sorted.isEmpty() ? null : sorted.get(0);
    }

    @Test
    void nearestOfNoCandidatesIsNull() {
        assertNull(HomingArrowMath.nearest(new ArrayList<double[]>(), FIRST_ELEMENT));
    }

    @Test
    void nearestKeepsTheFirstOfEquallyNearCandidates() {
        List<double[]> candidates = new ArrayList<double[]>();
        candidates.add(new double[] { 9.0 });
        candidates.add(new double[] { 4.0 });
        candidates.add(new double[] { 4.0 });
        candidates.add(new double[] { 16.0 });
        assertSame(candidates.get(1), HomingArrowMath.nearest(candidates, FIRST_ELEMENT));
        assertSame(candidates.get(1), nearestBySorting(candidates));
    }

    @Test
    void nearestMatchesTheSortOnRandomLists() {
        Random rand = new Random(2014L);
        for (int i = 0; i < 20_000; i++) {
            // Up to 80 candidates, with few distinct distances so that ties are common
            int size = rand.nextInt(81);
            int distinct = 1 + rand.nextInt(12);
            List<double[]> candidates = new ArrayList<double[]>(size);
            for (int j = 0; j < size; j++) {
                candidates.add(new double[] { rand.nextInt(distinct) * 0.25 });
            }
            assertSame(nearestBySorting(candidates), HomingArrowMath.nearest(candidates, FIRST_ELEMENT));
        }
    }
}
