package moze_intel.projecte.handlers;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.TransmutationEmcSyncPKT;

/**
 * Throttles the EMC sync packets of the transmutation table: one packet per 500 ms per player (SP and MP), for as long
 * as the table stays open after its EMC was synced for the first time.
 */
public final class EmcSyncThrottler {

    private static final int THROTTLE_TICKS = 10; // 500ms (20tps)
    private static final EmcSyncQueue QUEUE = new EmcSyncQueue(THROTTLE_TICKS);

    private static final EmcSyncQueue.Target TARGET = new EmcSyncQueue.Target() {

        @Override
        public boolean sendToOpenTable(String name, double emc) {
            EntityPlayerMP player = findPlayer(name);
            if (player != null && player.openContainer instanceof TransmutationContainer) {
                PacketHandler.sendTo(new TransmutationEmcSyncPKT(emc), player);
                return true;
            }
            return false;
        }
    };

    /**
     * Requests an EMC sync. The latest requested value is sent every 500 ms (throttle) while the table is open.
     */
    public static void requestSync(EntityPlayerMP player, double emc) {
        QUEUE.request(player.getCommandSenderName(), emc);
    }

    /**
     * To be called every server tick. Sends the packets whose 500 ms are over.
     */
    public static void tick() {
        if (QUEUE.pendingCount() > 0) {
            QUEUE.tick(TARGET);
        }
    }

    @SuppressWarnings("unchecked")
    private static EntityPlayerMP findPlayer(String name) {
        for (EntityPlayer player : (List<EntityPlayer>) MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) {
            if (name.equals(player.getCommandSenderName())) {
                return (EntityPlayerMP) player;
            }
        }
        return null;
    }

    /**
     * To be called when a player disconnects, forgets everything about that player.
     */
    public static void removePlayer(EntityPlayer player) {
        QUEUE.remove(player.getCommandSenderName());
    }
}
