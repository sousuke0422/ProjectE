package moze_intel.projecte.playerData;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.SyncBagDataPKT;
import moze_intel.projecte.utils.PELogger;

public final class AlchemicalBags {

    public static ItemStack[] get(EntityPlayer player, byte color) {
        return AlchBagProps.getDataFor(player)
            .getInv(color);
    }

    /**
     * The stored slot array itself instead of a copy: writes take effect without {@link #set}. Meant for per-tick
     * code. Do not keep the reference, and do not use it while the bag's container is open (the container works on
     * its own copy and writes that back when it closes).
     */
    public static ItemStack[] getLive(EntityPlayer player, byte color) {
        return AlchBagProps.getDataFor(player)
            .getLiveInv(color);
    }

    /**
     * Requests a {@link #syncPartial} for the bag on the next tick of a bag item of that color. Use this instead of
     * syncing directly where many changes can happen in one tick (item pickup), since every sync sends the whole bag.
     */
    public static void markSyncNeeded(EntityPlayer player, int color) {
        AlchBagProps.getDataFor(player)
            .markSyncNeeded(color);
    }

    /**
     * @return Whether a sync was requested through {@link #markSyncNeeded}. Clears the request.
     */
    public static boolean pollSyncNeeded(EntityPlayer player, int color) {
        return AlchBagProps.getDataFor(player)
            .pollSyncNeeded(color);
    }

    public static void set(EntityPlayer player, byte color, ItemStack[] inv) {
        AlchBagProps.getDataFor(player)
            .setInv(color, inv);
    }

    public static void syncFull(EntityPlayer player) {
        PacketHandler.sendTo(
            new SyncBagDataPKT(
                AlchBagProps.getDataFor(player)
                    .saveForPacket()),
            (EntityPlayerMP) player);
        PELogger.logDebug("** SENT FULL BAG DATA **");
    }

    public static void syncPartial(EntityPlayer player, int color) {
        PacketHandler.sendTo(
            new SyncBagDataPKT(
                AlchBagProps.getDataFor(player)
                    .saveForPartialPacket(color)),
            (EntityPlayerMP) player);
        PELogger.logDebug("** SENT PARTIAL BAG DATA **");
    }
}
