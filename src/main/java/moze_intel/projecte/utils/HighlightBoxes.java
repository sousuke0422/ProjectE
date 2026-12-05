package moze_intel.projecte.utils;

import java.util.Arrays;

/**
 * Block positions of the philosopher's stone overlay, kept as plain ints so a frame allocates nothing per block.
 * The box of a position is the block inflated by 0.02 on every side, moved to camera space when it is drawn.
 */
public final class HighlightBoxes {

    /** Receives the quad corners; {@code Tessellator.addVertex} on the client. */
    public interface VertexSink {

        void addVertex(double x, double y, double z);
    }

    /** Corners sent per box: six quads. */
    public static final int VERTICES_PER_BOX = 24;

    private int[] positions = new int[3 * 32];
    private int size;

    public void clear() {
        size = 0;
    }

    public void add(int x, int y, int z) {
        int at = size * 3;
        if (at == positions.length) {
            positions = Arrays.copyOf(positions, positions.length * 2);
        }
        positions[at] = x;
        positions[at + 1] = y;
        positions[at + 2] = z;
        size++;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Sends the quads of every box, in the order the positions were added, with the camera at the given position.
     * The float arithmetic on the block coordinate and the subtraction in double are the ones the overlay has
     * always used; changing either moves the vertices by a rounding step.
     */
    public void emitQuads(double cameraX, double cameraY, double cameraZ, VertexSink sink) {
        for (int i = 0; i < size; i++) {
            int x = positions[i * 3];
            int y = positions[i * 3 + 1];
            int z = positions[i * 3 + 2];

            double minX = (double) (x - 0.02f) - cameraX;
            double minY = (double) (y - 0.02f) - cameraY;
            double minZ = (double) (z - 0.02f) - cameraZ;
            double maxX = (double) (x + 1.02f) - cameraX;
            double maxY = (double) (y + 1.02f) - cameraY;
            double maxZ = (double) (z + 1.02f) - cameraZ;

            // Top
            sink.addVertex(minX, maxY, minZ);
            sink.addVertex(maxX, maxY, minZ);
            sink.addVertex(maxX, maxY, maxZ);
            sink.addVertex(minX, maxY, maxZ);

            // Bottom
            sink.addVertex(minX, minY, minZ);
            sink.addVertex(maxX, minY, minZ);
            sink.addVertex(maxX, minY, maxZ);
            sink.addVertex(minX, minY, maxZ);

            // Front
            sink.addVertex(maxX, maxY, maxZ);
            sink.addVertex(minX, maxY, maxZ);
            sink.addVertex(minX, minY, maxZ);
            sink.addVertex(maxX, minY, maxZ);

            // Back
            sink.addVertex(maxX, minY, minZ);
            sink.addVertex(minX, minY, minZ);
            sink.addVertex(minX, maxY, minZ);
            sink.addVertex(maxX, maxY, minZ);

            // Left
            sink.addVertex(minX, maxY, maxZ);
            sink.addVertex(minX, maxY, minZ);
            sink.addVertex(minX, minY, minZ);
            sink.addVertex(minX, minY, maxZ);

            // Right
            sink.addVertex(maxX, maxY, maxZ);
            sink.addVertex(maxX, maxY, minZ);
            sink.addVertex(maxX, minY, minZ);
            sink.addVertex(maxX, minY, maxZ);
        }
    }
}
