package moze_intel.projecte.network.codec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Random;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class ParticleListTest {

    /** Far less than anything visible: a pixel of a block texture is 1/16 block. */
    private static final double POSITION_TOLERANCE = 1e-4;
    private static final double VELOCITY_TOLERANCE = 1e-6;

    private static ParticleList roundTrip(ParticleList list) {
        ByteBuf buf = Unpooled.buffer();
        list.write(buf);
        ParticleList read = ParticleList.read(buf);
        assertEquals(0, buf.readableBytes());
        return read;
    }

    private static int encodedSize(ParticleList list) {
        ByteBuf buf = Unpooled.buffer();
        list.write(buf);
        return buf.readableBytes();
    }

    /** The payload of the old packet: the name with a length byte and six doubles, one packet per particle. */
    private static int oldSize(String name) {
        return 1 + name.getBytes(StandardCharsets.UTF_8).length + 6 * 8;
    }

    private static void assertClose(ParticleList expected, ParticleList actual) {
        assertEquals(expected.getName(), actual.getName());
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.getX(i), actual.getX(i), POSITION_TOLERANCE);
            assertEquals(expected.getY(i), actual.getY(i), POSITION_TOLERANCE);
            assertEquals(expected.getZ(i), actual.getZ(i), POSITION_TOLERANCE);
            assertEquals(expected.getVelX(i), actual.getVelX(i), VELOCITY_TOLERANCE);
            assertEquals(expected.getVelY(i), actual.getVelY(i), VELOCITY_TOLERANCE);
            assertEquals(expected.getVelZ(i), actual.getVelZ(i), VELOCITY_TOLERANCE);
        }
    }

    @Test
    void blockCoordinatesAreExactEvenAtTheWorldBorder() {
        // A float of the absolute coordinate would be off by a block out here
        int[] bases = { 0, -1, 12345, -29_999_999, 29_999_983, 16_777_217 };
        for (int base : bases) {
            ParticleList list = new ParticleList("largesmoke");
            for (int i = 0; i < 50; i++) {
                list.add(base + i, 64 + (i % 7), base - i, 0, 0, 0);
            }
            ParticleList read = roundTrip(list);
            for (int i = 0; i < list.size(); i++) {
                assertEquals(list.getX(i), read.getX(i), 0.0);
                assertEquals(list.getY(i), read.getY(i), 0.0);
                assertEquals(list.getZ(i), read.getZ(i), 0.0);
                assertEquals(0.0, read.getVelX(i), 0.0);
                assertEquals(0.0, read.getVelY(i), 0.0);
                assertEquals(0.0, read.getVelZ(i), 0.0);
            }
        }
    }

    @Test
    void fractionalPositionsAndVelocitiesStayWithinTolerance() {
        Random rand = new Random(7L);
        double[] centers = { 0.3, -0.7, 1234.56, -29_999_990.25, 29_999_990.75 };
        for (double center : centers) {
            ParticleList list = new ParticleList("portal");
            for (int i = 0; i < 200; i++) {
                list.add(
                    center + (rand.nextDouble() - 0.5) * 100,
                    rand.nextDouble() * 255,
                    center + (rand.nextDouble() - 0.5) * 100,
                    (rand.nextDouble() - 0.5) * 2,
                    -rand.nextDouble(),
                    (rand.nextDouble() - 0.5) * 2);
            }
            assertClose(list, roundTrip(list));
        }
    }

    @Test
    void emptyListRoundTrips() {
        ParticleList read = roundTrip(new ParticleList("flame"));
        assertEquals("flame", read.getName());
        assertEquals(0, read.size());
    }

    @Test
    void packetThatClaimsMoreParticlesThanItHasIsRejected() {
        ByteBuf buf = Unpooled.buffer();
        buf.writeByte(0);
        VarInts.writeVarInt(buf, 1);
        buf.writeByte('x');
        buf.writeInt(0);
        buf.writeInt(0);
        buf.writeInt(0);
        VarInts.writeVarInt(buf, 1_000_000);
        buf.writeFloat(0);
        assertThrows(IllegalArgumentException.class, () -> ParticleList.read(buf));
    }

    @Test
    void selectionIsTheRangeCheckPerParticle() {
        ParticleList list = new ParticleList("largesmoke");
        double[] targets = new double[4 * 3];
        for (int i = 0; i < 4; i++) {
            list.add(i * 20, 64, 0, 0, 0, 0);
            targets[i * 3] = i * 20;
            targets[i * 3 + 1] = 65;
            targets[i * 3 + 2] = 0;
        }

        // In range of everything
        assertSame(list, list.selectInRange(targets, 30, 65, 0, 32));
        // In range of nothing; exactly at the range is out, like FML's check
        assertNull(list.selectInRange(targets, 500, 65, 0, 32));
        assertNull(list.selectInRange(targets, -32, 65, 0, 32));

        // Only the two particles at x = 0 and x = 20
        ParticleList near = list.selectInRange(targets, -10, 65, 0, 32);
        assertEquals(2, near.size());
        assertEquals(0.0, near.getX(0), 0.0);
        assertEquals(20.0, near.getX(1), 0.0);

        // Only the last two
        ParticleList far = list.selectInRange(targets, 70, 65, 0, 32);
        assertEquals(2, far.size());
        assertEquals(40.0, far.getX(0), 0.0);
        assertEquals(60.0, far.getX(1), 0.0);

        // The point decides, not the position of the particle: this one is in range of the first point only by y
        targets[1] = 90;
        ParticleList byTarget = list.selectInRange(targets, 0, 100, 0, 32);
        assertEquals(1, byTarget.size());
        assertEquals(0.0, byTarget.getX(0), 0.0);
    }

    /** The numbers behind the change. */
    @Test
    void batchesAreSmallerThanSinglePackets() {
        ParticleList single = new ParticleList("largesmoke");
        single.add(100, 64, -200, 0, 0, 0);

        ParticleList smoke = new ParticleList("largesmoke");
        for (int i = 0; i < 16; i++) {
            smoke.add(100 + i, 64, -200, 0, 0, 0);
        }

        ParticleList portal = new ParticleList("portal");
        for (int i = 0; i < 4; i++) {
            portal.add(100.5 + i * 0.1, 64.2, -200.3, 0.5, -0.5, 0.25);
        }

        System.out.printf(
            "Particle payload: 1 largesmoke old %d, new %d bytes; 16 largesmoke old %d in 16 packets, "
                + "new %d bytes in 1 packet; 4 portal old %d in 4 packets, new %d bytes in 1 packet%n",
            oldSize("largesmoke"),
            encodedSize(single),
            16 * oldSize("largesmoke"),
            encodedSize(smoke),
            4 * oldSize("portal"),
            encodedSize(portal));

        assertEquals(59, oldSize("largesmoke"));
        assertEquals(37, encodedSize(single));
        assertEquals(37 + 15 * 12, encodedSize(smoke));
        assertEquals(1 + 7 + 12 + 1 + 4 * 24, encodedSize(portal));
        assertTrue(encodedSize(portal) < 4 * oldSize("portal"));
    }
}
