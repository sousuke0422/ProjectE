package moze_intel.projecte.network.codec;

import io.netty.buffer.ByteBuf;

/**
 * Variable length integers (7 bits per byte, least significant group first), kept free of Minecraft classes. Small
 * non-negative numbers take one byte, negative ones the maximum (5 bytes for an int, 10 for a long).
 */
public final class VarInts {

    /** The most bytes {@link #writeVarInt} writes. */
    public static final int MAX_INT_BYTES = 5;
    /** The most bytes {@link #writeVarLong} writes. */
    public static final int MAX_LONG_BYTES = 10;

    private VarInts() {}

    public static void writeVarInt(ByteBuf buf, int value) {
        while ((value & ~0x7F) != 0) {
            buf.writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        buf.writeByte(value);
    }

    public static int readVarInt(ByteBuf buf) {
        int value = 0;
        for (int shift = 0; shift < 7 * MAX_INT_BYTES; shift += 7) {
            byte b = buf.readByte();
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
        }
        throw new IllegalArgumentException("Variable length int is longer than " + MAX_INT_BYTES + " bytes");
    }

    public static void writeVarLong(ByteBuf buf, long value) {
        while ((value & ~0x7FL) != 0) {
            buf.writeByte(((int) value & 0x7F) | 0x80);
            value >>>= 7;
        }
        buf.writeByte((int) value);
    }

    public static long readVarLong(ByteBuf buf) {
        long value = 0;
        for (int shift = 0; shift < 7 * MAX_LONG_BYTES; shift += 7) {
            byte b = buf.readByte();
            value |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
        }
        throw new IllegalArgumentException("Variable length long is longer than " + MAX_LONG_BYTES + " bytes");
    }
}
