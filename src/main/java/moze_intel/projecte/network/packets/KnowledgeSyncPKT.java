package moze_intel.projecte.network.packets;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.gameObjs.gui.GUITransmutation;
import moze_intel.projecte.utils.PELogger;

public class KnowledgeSyncPKT implements IMessage {

    private NBTTagCompound nbt;

    public KnowledgeSyncPKT() {}

    public KnowledgeSyncPKT(NBTTagCompound nbt) {
        this.nbt = nbt;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        nbt = ByteBufUtils.readTag(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeTag(buf, nbt);
    }

    public static class Handler implements IMessageHandler<KnowledgeSyncPKT, IMessage> {

        @Override
        public IMessage onMessage(final KnowledgeSyncPKT message, MessageContext ctx) {
            PECore.proxy.getClientTransmutationProps()
                .readFromPacket(message.nbt);
            PELogger.logDebug("** RECEIVED TRANSMUTATION DATA CLIENTSIDE **");

            // アドオン等が外部からEMCを追加した場合、錬成盤を開いていれば表示を同期
            TransmutationInventory updated = null;
            if (Minecraft.getMinecraft().thePlayer != null
                && Minecraft.getMinecraft().thePlayer.openContainer instanceof TransmutationContainer) {
                double emc = message.nbt.getDouble("transmutationEmc");
                TransmutationContainer container = (TransmutationContainer) Minecraft
                    .getMinecraft().thePlayer.openContainer;
                container.transmutationInventory.emc = emc;
                container.transmutationInventory.updateOutputs(true);
                updated = container.transmutationInventory;
            }
            // The knowledge changed, so a GUI showing another inventory needs its outputs filled again as well
            GUITransmutation.refreshOpenOutputs(updated);

            return null;
        }
    }
}
