package moze_intel.projecte.network.codec;

import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * The wire format of the EMC map sync, kept free of Minecraft classes.
 * <p>
 * The map is split into chunks, one chunk is the whole payload of one packet:
 *
 * <pre>
 * byte    flags        {@link #FLAG_FIRST}, {@link #FLAG_LAST}, {@link #FLAG_QUANTITIES}
 * varint  entry count
 * per entry:
 *   varint  item id
 *   varint  quantity   only with {@link #FLAG_QUANTITIES}, 1 otherwise
 *   varint  damage
 *   varlong EMC
 * </pre>
 *
 * Every value is written in full (a negative one just takes the maximum number of bytes), so decoding gives back
 * exactly what was encoded, in the same order.
 */
public final class EmcSyncCodec {

    /** The receiver has to drop its map before it applies this chunk. */
    public static final int FLAG_FIRST = 1;
    /** The map is complete after this chunk. */
    public static final int FLAG_LAST = 2;
    /** The entries of this chunk carry their quantity, because at least one of them is not 1. */
    public static final int FLAG_QUANTITIES = 4;

    /**
     * The chunk size used for the sync packets. A server to client custom payload of 1.7.10 may be up to 2097050
     * bytes (S3FPacketCustomPayload), this stays far below that and also below the 32767 bytes of the other
     * direction, so no single packet becomes a large allocation.
     */
    public static final int DEFAULT_CHUNK_BYTES = 32 * 1024 - 256;

    /** The most bytes one entry can take. */
    static final int MAX_ENTRY_BYTES = 3 * VarInts.MAX_INT_BYTES + VarInts.MAX_LONG_BYTES;
    /** The most bytes the flags and the entry count can take. */
    static final int MAX_HEADER_BYTES = 1 + VarInts.MAX_INT_BYTES;
    /** The fewest bytes one entry takes: id, damage and EMC. */
    private static final int MIN_ENTRY_BYTES = 3;

    private EmcSyncCodec() {}

    /** Takes the entries of an EMC map one by one. */
    public interface EntrySink {

        void accept(int id, int quantity, int damage, long emc);
    }

    /** Something that can list the entries of an EMC map, in the order of the map. */
    public interface EntrySource {

        void forEach(EntrySink sink);
    }

    /**
     * A number that identifies the entries and their order, to tell whether encoded chunks still match a map.
     */
    public static long fingerprint(EntrySource source) {
        Fingerprint fingerprint = new Fingerprint();
        source.forEach(fingerprint);
        return fingerprint.value();
    }

    /** Encodes all entries of the source. */
    public static byte[][] encode(EntrySource source, int maxChunkBytes) {
        Encoder encoder = new Encoder(maxChunkBytes);
        source.forEach(encoder);
        return encoder.finish();
    }

    /** Reads one chunk. */
    public static Chunk decode(ByteBuf buf) {
        int flags = buf.readByte();
        int count = VarInts.readVarInt(buf);
        boolean hasQuantities = (flags & FLAG_QUANTITIES) != 0;
        int minBytes = hasQuantities ? MIN_ENTRY_BYTES + 1 : MIN_ENTRY_BYTES;
        if (count < 0 || (long) count * minBytes > buf.readableBytes()) {
            throw new IllegalArgumentException(
                "EMC chunk claims " + count + " entries, but only has " + buf.readableBytes() + " bytes");
        }

        int[] ids = new int[count];
        int[] quantities = hasQuantities ? new int[count] : null;
        int[] damages = new int[count];
        long[] emcs = new long[count];
        for (int i = 0; i < count; i++) {
            ids[i] = VarInts.readVarInt(buf);
            if (hasQuantities) {
                quantities[i] = VarInts.readVarInt(buf);
            }
            damages[i] = VarInts.readVarInt(buf);
            emcs[i] = VarInts.readVarLong(buf);
        }
        return new Chunk((flags & FLAG_FIRST) != 0, (flags & FLAG_LAST) != 0, ids, quantities, damages, emcs);
    }

    /** One decoded chunk. */
    public static final class Chunk {

        private final boolean first;
        private final boolean last;
        private final int[] ids;
        private final int[] quantities;
        private final int[] damages;
        private final long[] emcs;

        Chunk(boolean first, boolean last, int[] ids, int[] quantities, int[] damages, long[] emcs) {
            this.first = first;
            this.last = last;
            this.ids = ids;
            this.quantities = quantities;
            this.damages = damages;
            this.emcs = emcs;
        }

        /** @return Whether the receiver has to drop its map before it applies this chunk. */
        public boolean isFirst() {
            return first;
        }

        /** @return Whether the map is complete after this chunk. */
        public boolean isLast() {
            return last;
        }

        public int size() {
            return ids.length;
        }

        /** Passes the entries on, in the order they were encoded. */
        public void forEach(EntrySink sink) {
            for (int i = 0; i < ids.length; i++) {
                sink.accept(ids[i], quantities == null ? 1 : quantities[i], damages[i], emcs[i]);
            }
        }
    }

    /** Collects entries into chunks of a limited size. */
    public static final class Encoder implements EntrySink {

        private final int maxEntryBytes;
        private final List<byte[]> chunks = new ArrayList<>();
        private final ByteBuf entries = Unpooled.buffer();
        private final Fingerprint fingerprint = new Fingerprint();
        private int chunkCount;
        private boolean chunkHasQuantities;

        /**
         * @param maxChunkBytes No chunk gets larger than this.
         */
        public Encoder(int maxChunkBytes) {
            if (maxChunkBytes < MAX_HEADER_BYTES + MAX_ENTRY_BYTES) {
                throw new IllegalArgumentException("Chunk size too small: " + maxChunkBytes);
            }
            this.maxEntryBytes = maxChunkBytes - MAX_HEADER_BYTES;
        }

        @Override
        public void accept(int id, int quantity, int damage, long emc) {
            fingerprint.accept(id, quantity, damage, emc);

            if (quantity != 1 && !chunkHasQuantities) {
                // The quantities are only written for chunks that need them, so this entry starts such a chunk
                flushChunk();
                chunkHasQuantities = true;
            }

            VarInts.writeVarInt(entries, id);
            if (chunkHasQuantities) {
                VarInts.writeVarInt(entries, quantity);
            }
            VarInts.writeVarInt(entries, damage);
            VarInts.writeVarLong(entries, emc);
            chunkCount++;

            if (entries.readableBytes() + MAX_ENTRY_BYTES > maxEntryBytes) {
                flushChunk();
            }
        }

        private void flushChunk() {
            if (chunkCount > 0) {
                addChunk();
            }
            chunkHasQuantities = false;
        }

        private void addChunk() {
            ByteBuf chunk = Unpooled.buffer(MAX_HEADER_BYTES + entries.readableBytes());
            chunk.writeByte(chunkHasQuantities ? FLAG_QUANTITIES : 0);
            VarInts.writeVarInt(chunk, chunkCount);
            chunk.writeBytes(entries);
            byte[] bytes = new byte[chunk.readableBytes()];
            chunk.readBytes(bytes);
            chunks.add(bytes);

            entries.clear();
            chunkCount = 0;
        }

        /**
         * @return The chunks of everything accepted, at least one (an empty map still has to replace the
         *         receiver's). The first one is flagged {@link #FLAG_FIRST}, the last one {@link #FLAG_LAST}.
         */
        public byte[][] finish() {
            if (chunkCount > 0 || chunks.isEmpty()) {
                addChunk();
            }
            chunks.get(0)[0] |= FLAG_FIRST;
            chunks.get(chunks.size() - 1)[0] |= FLAG_LAST;
            return chunks.toArray(new byte[0][]);
        }

        /** @return The {@link EmcSyncCodec#fingerprint} of everything accepted so far. */
        public long fingerprint() {
            return fingerprint.value();
        }
    }

    private static final class Fingerprint implements EntrySink {

        private static final long MULTIPLIER = 0x9E3779B97F4A7C15L;

        private long hash;
        private int count;

        @Override
        public void accept(int id, int quantity, int damage, long emc) {
            hash = mix(hash, id);
            hash = mix(hash, quantity);
            hash = mix(hash, damage);
            hash = mix(hash, emc);
            count++;
        }

        private static long mix(long hash, long value) {
            hash = (Long.rotateLeft(hash, 5) ^ value) * MULTIPLIER;
            return hash ^ (hash >>> 29);
        }

        long value() {
            return mix(hash, count);
        }
    }
}
