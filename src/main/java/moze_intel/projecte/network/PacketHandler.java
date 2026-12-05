package moze_intel.projecte.network;

import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraftforge.common.util.FakePlayer;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import moze_intel.projecte.emc.EMCMapper;
import moze_intel.projecte.emc.SimpleStack;
import moze_intel.projecte.network.codec.EmcPacketCache;
import moze_intel.projecte.network.codec.EmcSyncCodec;
import moze_intel.projecte.network.packets.CheckUpdatePKT;
import moze_intel.projecte.network.packets.CollectorSyncPKT;
import moze_intel.projecte.network.packets.CondenserSyncPKT;
import moze_intel.projecte.network.packets.KeyPressPKT;
import moze_intel.projecte.network.packets.KnowledgeClearPKT;
import moze_intel.projecte.network.packets.KnowledgeSyncPKT;
import moze_intel.projecte.network.packets.OrientationSyncPKT;
import moze_intel.projecte.network.packets.ParticlePKT;
import moze_intel.projecte.network.packets.RelaySyncPKT;
import moze_intel.projecte.network.packets.SearchUpdatePKT;
import moze_intel.projecte.network.packets.SetFlyPKT;
import moze_intel.projecte.network.packets.StepHeightPKT;
import moze_intel.projecte.network.packets.SwingItemPKT;
import moze_intel.projecte.network.packets.SyncBagDataPKT;
import moze_intel.projecte.network.packets.SyncEmcPKT;
import moze_intel.projecte.network.packets.SyncPedestalPKT;
import moze_intel.projecte.network.packets.TransmutationEmcSyncPKT;
import moze_intel.projecte.network.packets.UpdateGemModePKT;
import moze_intel.projecte.utils.PELogger;

public final class PacketHandler {

    private static final SimpleNetworkWrapper HANDLER = NetworkRegistry.INSTANCE.newSimpleChannel("projecte");
    /**
     * The EMC map encoded for {@link SyncEmcPKT}. It checks on every use whether the map still is what it encoded,
     * so no one who changes the map has to tell it.
     */
    private static final EmcPacketCache EMC_CACHE = new EmcPacketCache(EmcSyncCodec.DEFAULT_CHUNK_BYTES);
    private static final EmcSyncCodec.EntrySource EMC_SOURCE = sink -> {
        for (Map.Entry<SimpleStack, Long> entry : EMCMapper.emc.entrySet()) {
            SimpleStack stack = entry.getKey();
            Long value = entry.getValue();

            if (stack != null && value != null) {
                sink.accept(stack.id, stack.qnty, stack.damage, value);
            }
        }
    };

    public static void register() {
        HANDLER.registerMessage(SyncEmcPKT.Handler.class, SyncEmcPKT.class, 0, Side.CLIENT);
        HANDLER.registerMessage(KeyPressPKT.Handler.class, KeyPressPKT.class, 1, Side.SERVER);
        HANDLER.registerMessage(ParticlePKT.Handler.class, ParticlePKT.class, 2, Side.CLIENT);
        HANDLER.registerMessage(SwingItemPKT.Handler.class, SwingItemPKT.class, 3, Side.CLIENT);
        HANDLER.registerMessage(StepHeightPKT.Handler.class, StepHeightPKT.class, 4, Side.CLIENT);
        HANDLER.registerMessage(SetFlyPKT.Handler.class, SetFlyPKT.class, 5, Side.CLIENT);
        HANDLER.registerMessage(KnowledgeSyncPKT.Handler.class, KnowledgeSyncPKT.class, 6, Side.CLIENT);
        HANDLER.registerMessage(CondenserSyncPKT.Handler.class, CondenserSyncPKT.class, 8, Side.CLIENT);
        HANDLER.registerMessage(CollectorSyncPKT.Handler.class, CollectorSyncPKT.class, 9, Side.CLIENT);
        HANDLER.registerMessage(RelaySyncPKT.Handler.class, RelaySyncPKT.class, 10, Side.CLIENT);
        HANDLER.registerMessage(CheckUpdatePKT.Handler.class, CheckUpdatePKT.class, 11, Side.CLIENT);
        HANDLER.registerMessage(SyncBagDataPKT.Handler.class, SyncBagDataPKT.class, 12, Side.CLIENT);
        HANDLER.registerMessage(SearchUpdatePKT.Handler.class, SearchUpdatePKT.class, 13, Side.SERVER);
        HANDLER.registerMessage(KnowledgeClearPKT.Handler.class, KnowledgeClearPKT.class, 14, Side.CLIENT);
        HANDLER.registerMessage(OrientationSyncPKT.Handler.class, OrientationSyncPKT.class, 15, Side.CLIENT);
        HANDLER.registerMessage(UpdateGemModePKT.Handler.class, UpdateGemModePKT.class, 16, Side.SERVER);
        HANDLER.registerMessage(SyncPedestalPKT.Handler.class, SyncPedestalPKT.class, 17, Side.CLIENT);
        HANDLER.registerMessage(TransmutationEmcSyncPKT.Handler.class, TransmutationEmcSyncPKT.class, 18, Side.CLIENT);
    }

    public static Packet getMCPacket(IMessage message) {
        return HANDLER.getPacketFrom(message);
    }

    /**
     * The encoded chunks of the current EMC map. All of them are built before the first one is sent: in SP the
     * client shares the map with the server and replaces it as soon as the first chunk arrives.
     */
    private static byte[][] getEmcChunks() {
        return EMC_CACHE.get(EMC_SOURCE);
    }

    public static void sendFragmentedEmcPacket(EntityPlayerMP player) {
        byte[][] chunks = getEmcChunks();

        for (byte[] chunk : chunks) {
            PacketHandler.sendTo(new SyncEmcPKT(chunk), player);
        }

        PELogger.logInfo("Sent EMC data packets to: " + player.getCommandSenderName());
        PELogger.logDebug("Total packets: " + chunks.length);
    }

    public static void sendFragmentedEmcPacketToAll() {
        byte[][] chunks = getEmcChunks();

        for (byte[] chunk : chunks) {
            PacketHandler.sendToAll(new SyncEmcPKT(chunk));
        }

        PELogger.logInfo("Sent EMC data packets to all players.");
        PELogger.logDebug("Total packets per player: " + chunks.length);
    }

    /**
     * Drops the encoded EMC chunks, they are built again when they are needed the next time.
     */
    public static void clearEmcPacketCache() {
        EMC_CACHE.clear();
    }

    /**
     * Sends a packet to the server.<br>
     * Must be called Client side.
     */
    public static void sendToServer(IMessage msg) {
        HANDLER.sendToServer(msg);
    }

    /**
     * Sends a packet to all the clients.<br>
     * Must be called Server side.
     */
    public static void sendToAll(IMessage msg) {
        HANDLER.sendToAll(msg);
    }

    /**
     * Send a packet to all players around a specific point.<br>
     * Must be called Server side.
     */
    public static void sendToAllAround(IMessage msg, TargetPoint point) {
        HANDLER.sendToAllAround(msg, point);
    }

    /**
     * Send a packet to a specific player.<br>
     * Must be called Server side.
     */
    public static void sendTo(IMessage msg, EntityPlayerMP player) {
        if (!(player instanceof FakePlayer)) {
            HANDLER.sendTo(msg, player);
        }
    }

    /**
     * Send a packet to all the players in the specified dimension.<br>
     * Must be called Server side.
     */
    public static void sendToDimension(IMessage msg, int dimension) {
        HANDLER.sendToDimension(msg, dimension);
    }
}
