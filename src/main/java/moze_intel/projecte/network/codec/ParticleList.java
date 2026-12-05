package moze_intel.projecte.network.codec;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import io.netty.buffer.ByteBuf;

/**
 * Particles of one kind that are sent in one packet, and their wire format. Kept free of Minecraft classes.
 *
 * <pre>
 * byte    flags        {@link #FLAG_VELOCITIES}
 * varint  name length, then the name as UTF-8
 * int     base x, y, z the block the first particle is in
 * varint  particle count
 * per particle:
 *   float x, y, z      position relative to the base
 *   float x, y, z      velocity, only with {@link #FLAG_VELOCITIES}, 0 otherwise
 * </pre>
 *
 * The positions are relative to a block next to them, because a float of an absolute coordinate is off by up to a
 * block far away from the origin (its step is 2 blocks beyond 16.7 million blocks). The particles of one packet are
 * within some dozen blocks of each other, so the relative floats are exact for whole coordinates and off by less
 * than 1/10000 block otherwise.
 */
public final class ParticleList {

    /** The particles carry velocities, because at least one of them is not 0. */
    public static final int FLAG_VELOCITIES = 1;

    private static final int VALUES = 6;
    private static final int MAX_NAME_BYTES = 256;

    private final String name;
    /** x, y, z, velocity x, y, z of every particle */
    private double[] values;
    private int size;

    public ParticleList(String name) {
        this(name, 4);
    }

    private ParticleList(String name, int capacity) {
        this.name = name;
        this.values = new double[Math.max(1, capacity) * VALUES];
    }

    public void add(double x, double y, double z, double velX, double velY, double velZ) {
        if (size * VALUES == values.length) {
            values = Arrays.copyOf(values, values.length * 2);
        }
        int i = size * VALUES;
        values[i] = x;
        values[i + 1] = y;
        values[i + 2] = z;
        values[i + 3] = velX;
        values[i + 4] = velY;
        values[i + 5] = velZ;
        size++;
    }

    public String getName() {
        return name;
    }

    public int size() {
        return size;
    }

    public double getX(int index) {
        return values[index * VALUES];
    }

    public double getY(int index) {
        return values[index * VALUES + 1];
    }

    public double getZ(int index) {
        return values[index * VALUES + 2];
    }

    public double getVelX(int index) {
        return values[index * VALUES + 3];
    }

    public double getVelY(int index) {
        return values[index * VALUES + 4];
    }

    public double getVelZ(int index) {
        return values[index * VALUES + 5];
    }

    /**
     * Picks the particles a player at the given position has to receive. Every particle has a point of its own it
     * is sent around (x, y, z per particle in {@code targets}), the player gets it if that point is closer than
     * {@code range}. This is the check of FML's "all around point" target, done per particle.
     *
     * @return This list if the player gets all particles, null if the player gets none, a new list otherwise.
     */
    public ParticleList selectInRange(double[] targets, double playerX, double playerY, double playerZ, double range) {
        ParticleList selected = null;
        int inRange = 0;

        for (int i = 0; i < size; i++) {
            double dx = targets[i * 3] - playerX;
            double dy = targets[i * 3 + 1] - playerY;
            double dz = targets[i * 3 + 2] - playerZ;

            if (dx * dx + dy * dy + dz * dz < range * range) {
                if (selected != null) {
                    selected.addFrom(this, i);
                }
                inRange++;
            } else if (selected == null) {
                // The first particle out of range: from here on the picked ones need a list of their own
                selected = new ParticleList(name, size);
                for (int j = 0; j < i; j++) {
                    selected.addFrom(this, j);
                }
            }
        }

        if (inRange == size) {
            return this;
        }
        return inRange == 0 ? null : selected;
    }

    private void addFrom(ParticleList other, int index) {
        add(
            other.getX(index),
            other.getY(index),
            other.getZ(index),
            other.getVelX(index),
            other.getVelY(index),
            other.getVelZ(index));
    }

    public void write(ByteBuf buf) {
        boolean hasVelocities = false;
        for (int i = 0; i < size && !hasVelocities; i++) {
            hasVelocities = getVelX(i) != 0 || getVelY(i) != 0 || getVelZ(i) != 0;
        }

        int baseX = size == 0 ? 0 : floor(getX(0));
        int baseY = size == 0 ? 0 : floor(getY(0));
        int baseZ = size == 0 ? 0 : floor(getZ(0));

        buf.writeByte(hasVelocities ? FLAG_VELOCITIES : 0);
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        VarInts.writeVarInt(buf, nameBytes.length);
        buf.writeBytes(nameBytes);
        buf.writeInt(baseX);
        buf.writeInt(baseY);
        buf.writeInt(baseZ);
        VarInts.writeVarInt(buf, size);

        for (int i = 0; i < size; i++) {
            buf.writeFloat((float) (getX(i) - baseX));
            buf.writeFloat((float) (getY(i) - baseY));
            buf.writeFloat((float) (getZ(i) - baseZ));
            if (hasVelocities) {
                buf.writeFloat((float) getVelX(i));
                buf.writeFloat((float) getVelY(i));
                buf.writeFloat((float) getVelZ(i));
            }
        }
    }

    public static ParticleList read(ByteBuf buf) {
        boolean hasVelocities = (buf.readByte() & FLAG_VELOCITIES) != 0;
        int nameLength = VarInts.readVarInt(buf);
        if (nameLength < 0 || nameLength > MAX_NAME_BYTES || nameLength > buf.readableBytes()) {
            throw new IllegalArgumentException("Bad particle name length: " + nameLength);
        }
        byte[] nameBytes = new byte[nameLength];
        buf.readBytes(nameBytes);

        int baseX = buf.readInt();
        int baseY = buf.readInt();
        int baseZ = buf.readInt();
        int count = VarInts.readVarInt(buf);
        int bytesPerParticle = hasVelocities ? 24 : 12;
        if (count < 0 || (long) count * bytesPerParticle > buf.readableBytes()) {
            throw new IllegalArgumentException(
                "Particle packet claims " + count + " particles, but only has " + buf.readableBytes() + " bytes");
        }

        ParticleList list = new ParticleList(new String(nameBytes, StandardCharsets.UTF_8), count);
        for (int i = 0; i < count; i++) {
            double x = baseX + (double) buf.readFloat();
            double y = baseY + (double) buf.readFloat();
            double z = baseZ + (double) buf.readFloat();
            if (hasVelocities) {
                list.add(x, y, z, buf.readFloat(), buf.readFloat(), buf.readFloat());
            } else {
                list.add(x, y, z, 0, 0, 0);
            }
        }
        return list;
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }
}
