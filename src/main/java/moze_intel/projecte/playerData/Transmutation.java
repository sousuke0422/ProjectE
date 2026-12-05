package moze_intel.projecte.playerData;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import com.google.common.collect.Lists;

import moze_intel.projecte.api.event.PlayerKnowledgeChangeEvent;
import moze_intel.projecte.emc.EMCMapper;
import moze_intel.projecte.emc.SimpleStack;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.handlers.EmcSyncThrottler;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.KnowledgeSyncPKT;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.ItemHelper;
import moze_intel.projecte.utils.PELogger;

public final class Transmutation {

    private static final List<ItemStack> CACHED_TOME_KNOWLEDGE = Lists.newArrayList();

    public static void clearCache() {
        CACHED_TOME_KNOWLEDGE.clear();
    }

    public static void cacheFullKnowledge() {
        for (SimpleStack stack : EMCMapper.emc.keySet()) {
            if (!stack.isValid()) {
                continue;
            }

            try {
                ItemStack s = stack.toItemStack();
                s.stackSize = 1;

                // Apparently items can still not have EMC if they are in the EMC map.
                if (EMCHelper.doesItemHaveEmc(s) && EMCHelper.getEmcValue(s) > 0
                    && !ItemHelper.containsItemStack(CACHED_TOME_KNOWLEDGE, s)) {
                    CACHED_TOME_KNOWLEDGE.add(s);
                }
            } catch (Exception e) {
                PELogger.logInfo("Failed to cache knowledge for " + stack + ": " + e.toString());
            }
        }
    }

    public static List<ItemStack> getKnowledge(EntityPlayer player) {
        TransmutationProps data = TransmutationProps.getDataFor(player);

        return data.getKnowledge();
    }

    public static void addKnowledge(ItemStack stack, EntityPlayer player) {
        TransmutationProps data = TransmutationProps.getDataFor(player);
        if (!hasKnowledgeForStack(stack, player)) {
            data.getKnowledge()
                .add(stack);
            data.markKnowledgeChanged();
            if (!player.worldObj.isRemote) {
                MinecraftForge.EVENT_BUS.post(new PlayerKnowledgeChangeEvent(player));
            }
        }
    }

    public static void removeKnowledge(ItemStack stack, EntityPlayer player) {
        TransmutationProps data = TransmutationProps.getDataFor(player);
        if (hasKnowledgeForStack(stack, player)) {
            Iterator<ItemStack> iter = data.getKnowledge()
                .iterator();

            while (iter.hasNext()) {
                if (ItemStack.areItemStacksEqual(stack, iter.next())) {
                    iter.remove();
                    if (!player.worldObj.isRemote) {
                        MinecraftForge.EVENT_BUS.post(new PlayerKnowledgeChangeEvent(player));
                    }
                    break;
                }
            }
        }
    }

    public static void setInputsAndLocks(ItemStack[] stacks, EntityPlayer player) {
        TransmutationProps data = TransmutationProps.getDataFor(player);
        data.setInputLocks(stacks);
    }

    public static ItemStack[] getInputsAndLock(EntityPlayer player) {
        ItemStack[] locks = TransmutationProps.getDataFor(player)
            .getInputLocks();
        return Arrays.copyOf(locks, locks.length);
    }

    public static boolean hasKnowledgeForStack(ItemStack stack, EntityPlayer player) {
        TransmutationProps data = TransmutationProps.getDataFor(player);
        for (ItemStack s : data.getKnowledge()) {
            if (ItemHelper.basicAreStacksEqual(s, stack)) {
                return true;
            }
        }
        return false;
    }

    public static void setFullKnowledge(EntityPlayer player) {
        TransmutationProps.getDataFor(player)
            .getKnowledge()
            .clear();
        TransmutationProps.getDataFor(player)
            .getKnowledge()
            .addAll(CACHED_TOME_KNOWLEDGE);
        // The cache can hold items that lost their EMC in a later remap.
        TransmutationProps.getDataFor(player)
            .markKnowledgeChanged();
        if (!player.worldObj.isRemote) {
            MinecraftForge.EVENT_BUS.post(new PlayerKnowledgeChangeEvent(player));
        }
    }

    public static void clearKnowledge(EntityPlayer player) {
        TransmutationProps data = TransmutationProps.getDataFor(player);
        data.getKnowledge()
            .clear();
        if (!player.worldObj.isRemote) {
            MinecraftForge.EVENT_BUS.post(new PlayerKnowledgeChangeEvent(player));
        }
    }

    public static double getEmc(EntityPlayer player) {
        return TransmutationProps.getDataFor(player)
            .getTransmutationEmc();
    }

    public static void setEmc(EntityPlayer player, double emc) {
        TransmutationProps.getDataFor(player)
            .setTransmutationEmc(emc);

        // アドオン等が外部からEMCを追加した場合、錬成盤を開いていれば表示を同期
        if (!player.worldObj.isRemote && player.openContainer instanceof TransmutationContainer) {
            TransmutationContainer container = (TransmutationContainer) player.openContainer;
            container.transmutationInventory.emc = emc;
            EmcSyncThrottler.requestSync((EntityPlayerMP) player, emc);
        }
    }

    public static void sync(EntityPlayer player) {
        TransmutationProps data = TransmutationProps.getDataFor(player);
        PacketHandler.sendTo(new KnowledgeSyncPKT(data.saveForPacket()), (EntityPlayerMP) player);
        PELogger.logDebug("** SENT TRANSMUTATION DATA **");

        // The client puts the EMC of this packet into its open table, but the stored EMC is only brought up to date
        // when the table closes. Send the EMC of the open table again, so the client does not keep the old value.
        if (player.openContainer instanceof TransmutationContainer) {
            double tableEmc = ((TransmutationContainer) player.openContainer).transmutationInventory.emc;
            if (tableEmc != data.getTransmutationEmc()) {
                EmcSyncThrottler.requestResync((EntityPlayerMP) player, tableEmc);
            }
        }
    }
}
