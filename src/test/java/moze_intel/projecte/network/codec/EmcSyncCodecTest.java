package moze_intel.projecte.network.codec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class EmcSyncCodecTest {

    /** A list of entries (id, quantity, damage, EMC) that can be encoded and compared. */
    private static final class Entries implements EmcSyncCodec.EntrySource, EmcSyncCodec.EntrySink {

        final List<long[]> list = new ArrayList<>();

        Entries add(int id, int quantity, int damage, long emc) {
            list.add(new long[] { id, quantity, damage, emc });
            return this;
        }

        @Override
        public void accept(int id, int quantity, int damage, long emc) {
            add(id, quantity, damage, emc);
        }

        @Override
        public void forEach(EmcSyncCodec.EntrySink sink) {
            for (long[] e : list) {
                sink.accept((int) e[0], (int) e[1], (int) e[2], e[3]);
            }
        }

        void assertSameAs(Entries other) {
            assertEquals(other.list.size(), list.size());
            for (int i = 0; i < list.size(); i++) {
                assertTrue(
                    Arrays.equals(other.list.get(i), list.get(i)),
                    "entry " + i
                        + ": "
                        + Arrays.toString(other.list.get(i))
                        + " became "
                        + Arrays.toString(list.get(i)));
            }
        }
    }

    /** What a modded EMC map looks like: ids up to some thousands, mostly damage 0, quantity always 1. */
    private static Entries typicalMap(int size, long seed) {
        Random rand = new Random(seed);
        Entries entries = new Entries();
        for (int i = 0; i < size; i++) {
            int id = 1 + rand.nextInt(12000);
            int damage = rand.nextInt(4) == 0 ? rand.nextInt(rand.nextBoolean() ? 16 : 32767) : 0;
            long emc = 1 + (long) Math.pow(10, rand.nextDouble() * 9);
            entries.add(id, 1, damage, emc);
        }
        return entries;
    }

    /** Decodes the chunks like the client applies them and checks the flags on the way. */
    private static Entries decodeAll(byte[][] chunks) {
        Entries decoded = new Entries();
        for (int i = 0; i < chunks.length; i++) {
            ByteBuf buf = Unpooled.wrappedBuffer(chunks[i]);
            EmcSyncCodec.Chunk chunk = EmcSyncCodec.decode(buf);
            assertEquals(0, buf.readableBytes(), "chunk " + i + " was not read to its end");
            assertEquals(i == 0, chunk.isFirst(), "first flag of chunk " + i);
            assertEquals(i == chunks.length - 1, chunk.isLast(), "last flag of chunk " + i);
            chunk.forEach(decoded);
        }
        return decoded;
    }

    private static int totalBytes(byte[][] chunks) {
        int total = 0;
        for (byte[] chunk : chunks) {
            total += chunk.length;
        }
        return total;
    }

    @Test
    void typicalMapRoundTripsInOrder() {
        Entries entries = typicalMap(50_000, 1L);
        byte[][] chunks = EmcSyncCodec.encode(entries, EmcSyncCodec.DEFAULT_CHUNK_BYTES);
        decodeAll(chunks).assertSameAs(entries);
    }

    @Test
    void extremeValuesRoundTrip() {
        Entries entries = new Entries().add(0, 1, 0, 0)
            .add(Integer.MAX_VALUE, 1, Integer.MAX_VALUE, Long.MAX_VALUE)
            .add(Integer.MIN_VALUE, 1, Integer.MIN_VALUE, Long.MIN_VALUE)
            .add(-1, 1, -1, -1)
            .add(4095, 1, 32767, 1L << 40);
        decodeAll(EmcSyncCodec.encode(entries, EmcSyncCodec.DEFAULT_CHUNK_BYTES)).assertSameAs(entries);
    }

    @Test
    void quantitiesOtherThanOneAreKept() {
        Entries entries = new Entries().add(1, 1, 0, 10)
            .add(2, 1, 0, 20)
            .add(3, 64, 5, 30)
            .add(4, 1, 0, 40)
            .add(5, 0, 0, 50)
            .add(6, -3, 0, 60);
        byte[][] chunks = EmcSyncCodec.encode(entries, EmcSyncCodec.DEFAULT_CHUNK_BYTES);
        decodeAll(chunks).assertSameAs(entries);

        // The entries before the first other quantity do not pay for it
        assertEquals(2, chunks.length);
        assertEquals(0, chunks[0][0] & EmcSyncCodec.FLAG_QUANTITIES);
        assertNotEquals(0, chunks[1][0] & EmcSyncCodec.FLAG_QUANTITIES);
    }

    @Test
    void quantityInTheFirstEntryNeedsNoExtraChunk() {
        Entries entries = new Entries().add(3, 64, 5, 30)
            .add(4, 1, 0, 40);
        byte[][] chunks = EmcSyncCodec.encode(entries, EmcSyncCodec.DEFAULT_CHUNK_BYTES);
        assertEquals(1, chunks.length);
        decodeAll(chunks).assertSameAs(entries);
    }

    @Test
    void emptyMapStillGivesOneChunkThatReplacesTheMap() {
        byte[][] chunks = EmcSyncCodec.encode(new Entries(), EmcSyncCodec.DEFAULT_CHUNK_BYTES);
        assertEquals(1, chunks.length);
        EmcSyncCodec.Chunk chunk = EmcSyncCodec.decode(Unpooled.wrappedBuffer(chunks[0]));
        assertTrue(chunk.isFirst());
        assertTrue(chunk.isLast());
        assertEquals(0, chunk.size());
    }

    @Test
    void chunksStayBelowTheLimitAndOnlyTheEndsAreFlagged() {
        Entries entries = typicalMap(20_000, 2L);
        // Worst case entries as well, they must not push a chunk over the limit either
        for (int i = 0; i < 500; i++) {
            entries.add(-i - 1, -5, -7, Long.MIN_VALUE + i);
        }

        for (int limit : new int[] { EmcSyncCodec.MAX_HEADER_BYTES + EmcSyncCodec.MAX_ENTRY_BYTES, 64, 1000,
            EmcSyncCodec.DEFAULT_CHUNK_BYTES }) {
            byte[][] chunks = EmcSyncCodec.encode(entries, limit);
            for (byte[] chunk : chunks) {
                assertTrue(chunk.length <= limit, chunk.length + " bytes with a limit of " + limit);
            }
            decodeAll(chunks).assertSameAs(entries);
        }

        assertTrue(EmcSyncCodec.encode(entries, 1000).length > 1);
    }

    @Test
    void defaultChunkFitsIntoACustomPayload() {
        // S3FPacketCustomPayload (server to client) takes 2097050 bytes, C17PacketCustomPayload 32767. The message
        // discriminator of the channel is one more byte.
        assertTrue(EmcSyncCodec.DEFAULT_CHUNK_BYTES + 1 <= 32767);
    }

    @Test
    void tooSmallChunkSizeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new EmcSyncCodec.Encoder(10));
    }

    @Test
    void chunkThatClaimsMoreEntriesThanItHasIsRejected() {
        ByteBuf buf = Unpooled.buffer();
        buf.writeByte(EmcSyncCodec.FLAG_FIRST);
        VarInts.writeVarInt(buf, Integer.MAX_VALUE);
        buf.writeByte(1);
        assertThrows(IllegalArgumentException.class, () -> EmcSyncCodec.decode(buf));
    }

    @Test
    void fingerprintSeesEveryKindOfChange() {
        Entries base = new Entries().add(1, 1, 0, 10)
            .add(2, 1, 3, 20)
            .add(3, 1, 0, 30);
        long fingerprint = EmcSyncCodec.fingerprint(base);
        assertEquals(
            fingerprint,
            EmcSyncCodec.fingerprint(
                new Entries().add(1, 1, 0, 10)
                    .add(2, 1, 3, 20)
                    .add(3, 1, 0, 30)));

        // Another value
        assertNotEquals(
            fingerprint,
            EmcSyncCodec.fingerprint(
                new Entries().add(1, 1, 0, 10)
                    .add(2, 1, 3, 21)
                    .add(3, 1, 0, 30)));
        // Another damage
        assertNotEquals(
            fingerprint,
            EmcSyncCodec.fingerprint(
                new Entries().add(1, 1, 0, 10)
                    .add(2, 1, 4, 20)
                    .add(3, 1, 0, 30)));
        // Another quantity
        assertNotEquals(
            fingerprint,
            EmcSyncCodec.fingerprint(
                new Entries().add(1, 1, 0, 10)
                    .add(2, 2, 3, 20)
                    .add(3, 1, 0, 30)));
        // Another item, same size
        assertNotEquals(
            fingerprint,
            EmcSyncCodec.fingerprint(
                new Entries().add(1, 1, 0, 10)
                    .add(2, 1, 3, 20)
                    .add(4, 1, 0, 30)));
        // Another order
        assertNotEquals(
            fingerprint,
            EmcSyncCodec.fingerprint(
                new Entries().add(2, 1, 3, 20)
                    .add(1, 1, 0, 10)
                    .add(3, 1, 0, 30)));
        // One entry less, one more
        assertNotEquals(
            fingerprint,
            EmcSyncCodec.fingerprint(
                new Entries().add(1, 1, 0, 10)
                    .add(2, 1, 3, 20)));
        assertNotEquals(fingerprint, EmcSyncCodec.fingerprint(base.add(0, 0, 0, 0)));
    }

    @Test
    void encoderFingerprintIsTheOneOfItsEntries() {
        Entries entries = typicalMap(1000, 3L);
        EmcSyncCodec.Encoder encoder = new EmcSyncCodec.Encoder(EmcSyncCodec.DEFAULT_CHUNK_BYTES);
        entries.forEach(encoder);
        assertEquals(EmcSyncCodec.fingerprint(entries), encoder.fingerprint());
    }

    /**
     * The numbers behind the change. The old packet had 8 bytes of header and four longs per entry, 256 entries per
     * packet.
     */
    @Test
    void typicalMapTakesAFractionOfTheOldSize() {
        int size = 50_000;
        Entries entries = typicalMap(size, 4L);
        byte[][] chunks = EmcSyncCodec.encode(entries, EmcSyncCodec.DEFAULT_CHUNK_BYTES);

        int oldPackets = (size + 255) / 256;
        long oldBytes = 32L * size + 8L * oldPackets;
        int newBytes = totalBytes(chunks);
        double bytesPerEntry = (double) newBytes / size;

        System.out.printf(
            "EMC sync of %d entries: old %d bytes in %d packets (32.00 bytes/entry), "
                + "new %d bytes in %d packets (%.2f bytes/entry)%n",
            size,
            oldBytes,
            oldPackets,
            newBytes,
            chunks.length,
            bytesPerEntry);

        assertTrue(bytesPerEntry < 8, "bytes per entry: " + bytesPerEntry);
        assertTrue(chunks.length * 20 < oldPackets, "packets: " + chunks.length);
    }

    @Test
    void cacheEncodesOnceWhileTheMapStaysTheSame() {
        Entries entries = typicalMap(5000, 5L);
        EmcPacketCache cache = new EmcPacketCache(EmcSyncCodec.DEFAULT_CHUNK_BYTES);

        byte[][] chunks = cache.get(entries);
        assertSame(chunks, cache.get(entries));
        assertSame(chunks, cache.get(entries));
        assertEquals(1, cache.getEncodeCount());
        decodeAll(chunks).assertSameAs(entries);

        // The same entries in another map object (the client replaces the shared map in SP)
        Entries copy = new Entries();
        entries.forEach(copy);
        assertSame(chunks, cache.get(copy));
        assertEquals(1, cache.getEncodeCount());
    }

    @Test
    void cacheNoticesChangesNobodyAnnounced() {
        Entries entries = typicalMap(5000, 6L);
        EmcPacketCache cache = new EmcPacketCache(EmcSyncCodec.DEFAULT_CHUNK_BYTES);
        byte[][] chunks = cache.get(entries);

        // A value replaced in place: same size, same keys
        entries.list.get(1234)[3]++;
        byte[][] changed = cache.get(entries);
        assertFalse(changed == chunks);
        assertEquals(2, cache.getEncodeCount());
        decodeAll(changed).assertSameAs(entries);

        // One entry removed and another one added: same size
        entries.list.remove(10);
        entries.add(31999, 1, 7, 42);
        decodeAll(cache.get(entries)).assertSameAs(entries);
        assertEquals(3, cache.getEncodeCount());

        // Emptied
        entries.list.clear();
        decodeAll(cache.get(entries)).assertSameAs(entries);
        assertEquals(4, cache.getEncodeCount());
        assertSame(cache.get(entries), cache.get(entries));
        assertEquals(4, cache.getEncodeCount());
    }

    @Test
    void clearedCacheEncodesAgain() {
        Entries entries = typicalMap(100, 7L);
        EmcPacketCache cache = new EmcPacketCache(EmcSyncCodec.DEFAULT_CHUNK_BYTES);
        cache.get(entries);
        cache.clear();
        decodeAll(cache.get(entries)).assertSameAs(entries);
        assertEquals(2, cache.getEncodeCount());
    }
}
