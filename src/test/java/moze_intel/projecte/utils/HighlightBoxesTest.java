package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Compares the single batch of quads with the box by box, face by face drawing it replaced. */
class HighlightBoxesTest {

    /** The old path: AxisAlignedBB.getBoundingBox with float arguments, then offset by the negated camera. */
    private static List<double[]> oldVertices(int[][] blocks, double px, double py, double pz) {
        List<double[]> out = new ArrayList<>();
        for (int[] b : blocks) {
            int x = b[0];
            int y = b[1];
            int z = b[2];
            double minX = x - 0.02f;
            double minY = y - 0.02f;
            double minZ = z - 0.02f;
            double maxX = x + 1.02f;
            double maxY = y + 1.02f;
            double maxZ = z + 1.02f;
            minX += -px;
            minY += -py;
            minZ += -pz;
            maxX += -px;
            maxY += -py;
            maxZ += -pz;

            // Top
            out.add(new double[] { minX, maxY, minZ });
            out.add(new double[] { maxX, maxY, minZ });
            out.add(new double[] { maxX, maxY, maxZ });
            out.add(new double[] { minX, maxY, maxZ });
            // Bottom
            out.add(new double[] { minX, minY, minZ });
            out.add(new double[] { maxX, minY, minZ });
            out.add(new double[] { maxX, minY, maxZ });
            out.add(new double[] { minX, minY, maxZ });
            // Front
            out.add(new double[] { maxX, maxY, maxZ });
            out.add(new double[] { minX, maxY, maxZ });
            out.add(new double[] { minX, minY, maxZ });
            out.add(new double[] { maxX, minY, maxZ });
            // Back
            out.add(new double[] { maxX, minY, minZ });
            out.add(new double[] { minX, minY, minZ });
            out.add(new double[] { minX, maxY, minZ });
            out.add(new double[] { maxX, maxY, minZ });
            // Left
            out.add(new double[] { minX, maxY, maxZ });
            out.add(new double[] { minX, maxY, minZ });
            out.add(new double[] { minX, minY, minZ });
            out.add(new double[] { minX, minY, maxZ });
            // Right
            out.add(new double[] { maxX, maxY, maxZ });
            out.add(new double[] { maxX, maxY, minZ });
            out.add(new double[] { maxX, minY, minZ });
            out.add(new double[] { maxX, minY, maxZ });
        }
        return out;
    }

    private static List<double[]> newVertices(HighlightBoxes boxes, double px, double py, double pz) {
        final List<double[]> out = new ArrayList<>();
        boxes.emitQuads(px, py, pz, new HighlightBoxes.VertexSink() {

            @Override
            public void addVertex(double x, double y, double z) {
                out.add(new double[] { x, y, z });
            }
        });
        return out;
    }

    private static void assertSameVertices(int[][] blocks, double px, double py, double pz) {
        HighlightBoxes boxes = new HighlightBoxes();
        for (int[] b : blocks) {
            boxes.add(b[0], b[1], b[2]);
        }
        assertEquals(blocks.length, boxes.size());

        List<double[]> expected = oldVertices(blocks, px, py, pz);
        List<double[]> actual = newVertices(boxes, px, py, pz);
        assertEquals(blocks.length * HighlightBoxes.VERTICES_PER_BOX, actual.size());
        assertEquals(expected.size(), actual.size());

        for (int i = 0; i < expected.size(); i++) {
            for (int axis = 0; axis < 3; axis++) {
                // Bit for bit, not within a tolerance: the picture must not move
                assertEquals(
                    Double.doubleToRawLongBits(expected.get(i)[axis]),
                    Double.doubleToRawLongBits(actual.get(i)[axis]),
                    "vertex " + i + " axis " + axis);
            }
        }
    }

    private static int[][] cube(int cx, int cy, int cz, int charge) {
        List<int[]> blocks = new ArrayList<>();
        for (int x = cx - charge; x <= cx + charge; x++) {
            for (int y = cy - charge; y <= cy + charge; y++) {
                for (int z = cz - charge; z <= cz + charge; z++) {
                    blocks.add(new int[] { x, y, z });
                }
            }
        }
        return blocks.toArray(new int[0][]);
    }

    @Test
    void singleBlock() {
        assertSameVertices(new int[][] { { 10, 64, -3 } }, 10.3, 65.62, -2.7);
    }

    @Test
    void fullChargeCube() {
        int[][] blocks = cube(100, 70, 200, 4);
        assertEquals(729, blocks.length);
        assertSameVertices(blocks, 101.25, 71.62, 198.4);
    }

    @Test
    void negativeCoordinates() {
        assertSameVertices(cube(-12, 5, -700, 2), -11.1, 6.62, -698.9);
    }

    @Test
    void farFromTheOrigin() {
        // Here the float coordinate no longer holds 0.02 exactly; the old rounding has to be kept as it was
        assertSameVertices(cube(29_999_900, 200, -29_999_900, 1), 29_999_901.5, 201.62, -29_999_898.5);
        assertSameVertices(cube(1_000_003, 3, 4_194_305, 1), 1_000_001.123456789, 4.62, 4_194_300.987654321);
    }

    @Test
    void clearEmptiesAndTheListCanBeRefilled() {
        HighlightBoxes boxes = new HighlightBoxes();
        assertTrue(boxes.isEmpty());
        for (int[] b : cube(0, 0, 0, 4)) {
            boxes.add(b[0], b[1], b[2]);
        }
        assertEquals(729, boxes.size());

        boxes.clear();
        assertTrue(boxes.isEmpty());
        assertEquals(0, newVertices(boxes, 0, 0, 0).size());

        boxes.add(1, 2, 3);
        assertEquals(1, boxes.size());
        List<double[]> expected = oldVertices(new int[][] { { 1, 2, 3 } }, 0.5, 0.5, 0.5);
        List<double[]> actual = newVertices(boxes, 0.5, 0.5, 0.5);
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i)[0], actual.get(i)[0]);
            assertEquals(expected.get(i)[1], actual.get(i)[1]);
            assertEquals(expected.get(i)[2], actual.get(i)[2]);
        }
    }
}
