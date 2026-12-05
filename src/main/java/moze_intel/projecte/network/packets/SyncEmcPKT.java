package moze_intel.projecte.network.packets;

import com.google.common.collect.Maps;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import moze_intel.projecte.emc.EMCMapper;
import moze_intel.projecte.emc.FuelMapper;
import moze_intel.projecte.emc.SimpleStack;
import moze_intel.projecte.gameObjs.gui.GUITransmutation;
import moze_intel.projecte.network.codec.EmcSyncCodec;
import moze_intel.projecte.playerData.Transmutation;
import moze_intel.projecte.utils.PELogger;

/**
 * One chunk of the EMC map, see {@link EmcSyncCodec} for the format.
 */
public class SyncEmcPKT implements IMessage {

    /** Sending side: the encoded chunk. It is shared between all packets of all players and never modified. */
    private byte[] encoded;
    /** Receiving side */
    private EmcSyncCodec.Chunk chunk;

    public SyncEmcPKT() {}

    /**
     * @param encodedChunk A chunk from {@link EmcSyncCodec}, it is written as it is.
     */
    public SyncEmcPKT(byte[] encodedChunk) {
        this.encoded = encodedChunk;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        chunk = EmcSyncCodec.decode(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBytes(encoded);
    }

    public static class Handler implements IMessageHandler<SyncEmcPKT, IMessage> {

        @Override
        public IMessage onMessage(final SyncEmcPKT pkt, MessageContext ctx) {
            if (pkt.chunk.isFirst()) {
                PELogger.logInfo("Receiving EMC data from server.");

                EMCMapper.emc.clear();
                EMCMapper.emc = Maps.newLinkedHashMap();
            }

            pkt.chunk.forEach((id, quantity, damage, emc) -> {
                SimpleStack stack = new SimpleStack(id, quantity, damage);

                if (stack.isValid()) {
                    EMCMapper.emc.put(stack, emc);
                }
            });

            // Every packet changes which items have EMC, also while the map is only partly received.
            EMCMapper.markChanged();

            if (pkt.chunk.isLast()) {
                PELogger.logInfo("Received all packets!");

                Transmutation.cacheFullKnowledge();
                FuelMapper.loadMap();
                // What an open transmutation table can show depends on the EMC values
                GUITransmutation.refreshOpenOutputs(null);
            }
            return null;
        }
    }

    public static class EmcPKTInfo {

        private int id, damage;
        private long emc;

        @Deprecated
        public EmcPKTInfo(int id, int damage, long emc) {
            this.id = id;
            this.damage = damage;
            this.emc = emc;
        }

        @Deprecated
        public int getDamage() {
            return damage;
        }

        @Deprecated
        public int getId() {
            return id;
        }

        @Deprecated
        public long getEmc() {
            return emc;
        }
    }
}
