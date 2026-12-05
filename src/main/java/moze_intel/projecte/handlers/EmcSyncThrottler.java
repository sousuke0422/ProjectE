package moze_intel.projecte.handlers;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.TransmutationEmcSyncPKT;

/**
 * Throttles the EMC sync packets of the transmutation table: at most one packet per 500 ms per player (SP and MP),
 * and only when there is a value the client's open table does not have yet.
 */
public final class EmcSyncThrottler {

    private static final int THROTTLE_TICKS = 10; // 500ms (20tps)
    private static final EmcSyncQueue QUEUE = new EmcSyncQueue(THROTTLE_TICKS);

    private static final EmcSyncQueue.Target TARGET = new EmcSyncQueue.Target() {

        @Override
        public Object getOpenTable(String name) {
            EntityPlayerMP player = findPlayer(name);
            if (player != null && player.openContainer instanceof TransmutationContainer) {
                return player.openContainer;
            }
            return null;
        }

        @Override
        public void send(String name, double emc) {
            EntityPlayerMP player = findPlayer(name);
            if (player != null) {
                PacketHandler.sendTo(new TransmutationEmcSyncPKT(emc), player);
            }
        }
    };

    /**
     * Requests an EMC sync. The latest requested value is sent 500 ms after the first request, unless the open table
     * already received exactly that value.
     */
    public static void requestSync(EntityPlayerMP player, double emc) {
        Object openTable = player.openContainer instanceof TransmutationContainer ? player.openContainer : null;
        QUEUE.request(player.getCommandSenderName(), openTable, emc);
    }

    /**
     * Like {@link #requestSync}, but also sends a value the open table already received. For when the client may
     * have replaced that value with another one.
     */
    public static void requestResync(EntityPlayerMP player, double emc) {
        QUEUE.requestResync(player.getCommandSenderName(), emc);
    }

    /**
     * To be called every server tick. Sends the requested values that have waited for 500 ms.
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
