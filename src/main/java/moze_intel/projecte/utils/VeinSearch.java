package moze_intel.projecte.utils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Breadth-first walk over a vein of connected blocks, mining as it goes, with one counter for the whole vein. Knows
 * nothing about Minecraft: the world is behind {@link Miner}.
 */
public final class VeinSearch {

    /** What became of a position handed to {@link Miner#mine}. */
    public enum Outcome {
        /** The position does not belong to the vein. */
        NOT_VEIN,
        /** The position belongs to the vein but was left alone, e.g. for lack of permission. */
        DENIED,
        /** The position belonged to the vein and was mined. */
        MINED
    }

    public interface Miner {

        /** Mines the position if it belongs to the vein. A mined position should no longer belong to the vein. */
        Outcome mine(int x, int y, int z);
    }

    private VeinSearch() {}

    /**
     * Mines the vein around the centre: every vein position in the 3x3x3 blocks around it (the centre included), then
     * the same around each position mined, nearest first. Each 3x3x3 is scanned by x, then y, then z. The search does
     * not continue through positions that are {@link Outcome#DENIED}, and asks about each of those only once.
     *
     * @param limit the most positions to mine in total
     * @return the number of positions mined
     */
    public static int mine(Miner miner, int centerX, int centerY, int centerZ, int limit) {
        if (limit <= 0) {
            return 0;
        }

        // Centres still to scan around, three ints each. Only the positions between head and tail are live.
        int[] queue = new int[3 * 16];
        int head = 0;
        int tail = 0;
        queue[tail++] = centerX;
        queue[tail++] = centerY;
        queue[tail++] = centerZ;

        Set<Long> denied = null;
        int mined = 0;

        while (head < tail) {
            int cx = queue[head++];
            int cy = queue[head++];
            int cz = queue[head++];

            for (int x = cx - 1; x <= cx + 1; x++) {
                for (int y = cy - 1; y <= cy + 1; y++) {
                    for (int z = cz - 1; z <= cz + 1; z++) {
                        if (denied != null && denied.contains(key(x, y, z))) {
                            continue;
                        }

                        Outcome outcome = miner.mine(x, y, z);

                        if (outcome == Outcome.DENIED) {
                            if (denied == null) {
                                denied = new HashSet<>();
                            }
                            denied.add(key(x, y, z));
                        } else if (outcome == Outcome.MINED) {
                            if (++mined >= limit) {
                                return mined;
                            }
                            if (tail + 3 > queue.length) {
                                if (head > 0) {
                                    System.arraycopy(queue, head, queue, 0, tail - head);
                                    tail -= head;
                                    head = 0;
                                }
                                if (tail + 3 > queue.length) {
                                    queue = Arrays.copyOf(queue, queue.length * 2);
                                }
                            }
                            queue[tail++] = x;
                            queue[tail++] = y;
                            queue[tail++] = z;
                        }
                    }
                }
            }
        }
        return mined;
    }

    /** One long per block position: 26 bits each for x and z, 12 for y. */
    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }
}
