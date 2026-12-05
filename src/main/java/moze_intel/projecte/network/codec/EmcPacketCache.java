package moze_intel.projecte.network.codec;

/**
 * Keeps the encoded chunks of the EMC map, so they are built once and then reused for every player. Kept free of
 * Minecraft classes.
 * <p>
 * The map is a public field that anyone may change without telling, so the cache does not rely on being told: every
 * {@link #get} walks over the map once and compares its {@link EmcSyncCodec#fingerprint} with the one of the cached
 * chunks. That walk allocates nothing, and any change to the entries, their values or their order is noticed.
 */
public final class EmcPacketCache {

    private final int maxChunkBytes;
    private byte[][] chunks;
    private long fingerprint;
    private int encodeCount;

    public EmcPacketCache(int maxChunkBytes) {
        this.maxChunkBytes = maxChunkBytes;
    }

    /**
     * @return The chunks for the current entries of the source. The arrays are shared, they must not be modified.
     */
    public synchronized byte[][] get(EmcSyncCodec.EntrySource source) {
        if (chunks != null && EmcSyncCodec.fingerprint(source) == fingerprint) {
            return chunks;
        }

        EmcSyncCodec.Encoder encoder = new EmcSyncCodec.Encoder(maxChunkBytes);
        source.forEach(encoder);
        chunks = encoder.finish();
        // The fingerprint of what was encoded, even if the source changed since the comparison above
        fingerprint = encoder.fingerprint();
        encodeCount++;
        return chunks;
    }

    /** Drops the cached chunks. */
    public synchronized void clear() {
        chunks = null;
    }

    /** @return How often the chunks were encoded so far. */
    public synchronized int getEncodeCount() {
        return encodeCount;
    }
}
