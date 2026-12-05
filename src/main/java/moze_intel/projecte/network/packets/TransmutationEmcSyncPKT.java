package moze_intel.projecte.network.packets;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.gameObjs.gui.GUITransmutation;

public class TransmutationEmcSyncPKT implements IMessage {

    private double emc;

    public TransmutationEmcSyncPKT() {}

    public TransmutationEmcSyncPKT(double emc) {
        this.emc = emc;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        emc = buf.readDouble();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeDouble(emc);
    }

    public static class Handler implements IMessageHandler<TransmutationEmcSyncPKT, IMessage> {

        @Override
        public IMessage onMessage(TransmutationEmcSyncPKT pkt, MessageContext ctx) {
            if (Minecraft.getMinecraft().thePlayer == null) {
                return null;
            }
            double emc = pkt.emc;
            TransmutationInventory updated = null;
            // Update the GUI on screen (in SP it can differ from openContainer)
            if (Minecraft.getMinecraft().currentScreen instanceof GUITransmutation) {
                GUITransmutation gui = (GUITransmutation) Minecraft.getMinecraft().currentScreen;
                gui.setEmcFromSync(emc);
                updated = gui.getTransmutationInventory();
            }
            // Update openContainer as well (slot clicks etc. read it), unless it is the inventory the GUI just updated
            if (Minecraft.getMinecraft().thePlayer.openContainer instanceof TransmutationContainer) {
                TransmutationContainer container = (TransmutationContainer) Minecraft
                    .getMinecraft().thePlayer.openContainer;
                if (container.transmutationInventory != updated) {
                    container.transmutationInventory.emc = emc;
                    container.transmutationInventory.updateOutputs(true);
                }
            }
            return null;
        }
    }
}
