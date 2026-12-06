package moze_intel.projecte.events;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.oredict.OreDictionary;

import com.google.common.math.LongMath;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import moze_intel.projecte.api.item.IItemEmc;
import moze_intel.projecte.api.item.IPedestalItem;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.gameObjs.gui.GUIPedestal;
import moze_intel.projecte.utils.Constants;
import moze_intel.projecte.utils.EMCHelper;

@SideOnly(Side.CLIENT)
public class ToolTipEvent {

    @SubscribeEvent
    public void tTipEvent(ItemTooltipEvent event) {
        ItemStack current = event.itemStack;

        if (current == null) {
            return;
        }

        Item currentItem = current.getItem();
        Block currentBlock = Block.getBlockFromItem(currentItem);

        if (currentBlock == ObjHandler.dmPedestal) {
            event.toolTip.add(StatCollector.translateToLocal("pe.pedestal.tooltip1"));
            event.toolTip.add(StatCollector.translateToLocal("pe.pedestal.tooltip2"));
        }

        if (currentItem == ObjHandler.manual) {
            event.toolTip.add(StatCollector.translateToLocal("pe.manual.tooltip1"));
        }

        if (ProjectEConfig.showPedestalTooltip && currentItem instanceof IPedestalItem
            && (!ProjectEConfig.showPedestalTooltipInGUI
                || Minecraft.getMinecraft().currentScreen instanceof GUIPedestal)) {
            event.toolTip
                .add(EnumChatFormatting.DARK_PURPLE + StatCollector.translateToLocal("pe.pedestal.on_pedestal") + " ");
            List<String> description = ((IPedestalItem) currentItem).getPedestalDescription();
            if (description.isEmpty()) {
                event.toolTip.add(IPedestalItem.TOOLTIPDISABLED);
            } else {
                event.toolTip.addAll(description);
            }
        }
        if (ProjectEConfig.showUnlocalizedNames) {
            event.toolTip.add("UN: " + Item.itemRegistry.getNameForObject(currentItem));
        }

        if (ProjectEConfig.showODNames) {
            for (int id : OreDictionary.getOreIDs(current)) {
                event.toolTip.add("OD: " + OreDictionary.getOreName(id));
            }
            if (currentBlock instanceof BlockFluidBase) {
                event.toolTip.add(
                    "Fluid: " + ((BlockFluidBase) currentBlock).getFluid()
                        .getName());
            }
        }

        if (ProjectEConfig.showEMCTooltip) {
            Long emcValue = EMCHelper.getEmcValueIfPresent(current);

            if (emcValue != null) {
                long value = emcValue;

                event.toolTip.add(
                    EnumChatFormatting.YELLOW + StatCollector.translateToLocal("pe.emc.emc_tooltip_prefix")
                        + " "
                        + EnumChatFormatting.WHITE
                        + String.format("%,d", value));

                if (current.stackSize > 1) {
                    long total;
                    try {
                        total = LongMath.checkedMultiply(value, current.stackSize);
                        if (total < 0 || total <= value) {
                            event.toolTip.add(
                                EnumChatFormatting.YELLOW + I18n.format("pe.emc.stackemc_tooltip_prefix")
                                    + " "
                                    + EnumChatFormatting.OBFUSCATED
                                    + I18n.format("pe.emc.too_much"));
                        } else {
                            event.toolTip.add(
                                EnumChatFormatting.YELLOW + I18n.format("pe.emc.stackemc_tooltip_prefix")
                                    + " "
                                    + EnumChatFormatting.WHITE
                                    + Constants.EMC_FORMATTER.format(total)
                                    + EnumChatFormatting.BLUE
                                    + EMCHelper.getEmcSellString(value, current.stackSize));
                        }
                    } catch (ArithmeticException e) {
                        // total = Long.MAX_VALUE;
                        // }
                        // if (total < 0 || total <= value || total > Constants.TILE_MAX_EMC)
                        // {
                        event.toolTip.add(
                            EnumChatFormatting.YELLOW + StatCollector.translateToLocal("pe.emc.stackemc_tooltip_prefix")
                                + " "
                                + EnumChatFormatting.OBFUSCATED
                                + StatCollector.translateToLocal("pe.emc.too_much"));
                    } /*
                       * else { event.toolTip.add(EnumChatFormatting.YELLOW +
                       * StatCollector.translateToLocal("pe.emc.stackemc_tooltip_prefix") + " " +
                       * EnumChatFormatting.WHITE + String.format("%,d", value * current.stackSize)); }
                       */

                }
            }
        }

        if (ProjectEConfig.showStatTooltip) {
            // The unit strings are only translated for a block that shows them.
            if (currentBlock == ObjHandler.energyCollector) {
                addStatTooltip(
                    event.toolTip,
                    "pe.emc.maxgenrate_tooltip",
                    Constants.COLLECTOR_MK1_GEN,
                    Constants.COLLECTOR_MK1_MAX);
            }

            if (currentBlock == ObjHandler.collectorMK2) {
                addStatTooltip(
                    event.toolTip,
                    "pe.emc.maxgenrate_tooltip",
                    Constants.COLLECTOR_MK2_GEN,
                    Constants.COLLECTOR_MK2_MAX);
            }

            if (currentBlock == ObjHandler.collectorMK3) {
                addStatTooltip(
                    event.toolTip,
                    "pe.emc.maxgenrate_tooltip",
                    Constants.COLLECTOR_MK3_GEN,
                    Constants.COLLECTOR_MK3_MAX);
            }

            if (currentBlock == ObjHandler.relay) {
                addStatTooltip(
                    event.toolTip,
                    "pe.emc.maxoutrate_tooltip",
                    Constants.RELAY_MK1_OUTPUT,
                    Constants.RELAY_MK1_MAX);
            }

            if (currentBlock == ObjHandler.relayMK2) {
                addStatTooltip(
                    event.toolTip,
                    "pe.emc.maxoutrate_tooltip",
                    Constants.RELAY_MK2_OUTPUT,
                    Constants.RELAY_MK2_MAX);
            }

            if (currentBlock == ObjHandler.relayMK3) {
                addStatTooltip(
                    event.toolTip,
                    "pe.emc.maxoutrate_tooltip",
                    Constants.RELAY_MK3_OUTPUT,
                    Constants.RELAY_MK3_MAX);
            }
        }
        if (current.hasTagCompound()) {
            if (current.stackTagCompound.getBoolean("ProjectEBlock")) {
                event.toolTip.add(EnumChatFormatting.GREEN + StatCollector.translateToLocal("pe.misc.wrenched_block"));

                double blockEmc = current.stackTagCompound.getDouble("EMC");

                if (blockEmc > 0) {
                    event.toolTip.add(
                        EnumChatFormatting.YELLOW + String.format(
                            StatCollector.translateToLocal("pe.emc.storedemc_tooltip") + " "
                                + EnumChatFormatting.RESET
                                + "%,d",
                            (int) blockEmc));
                }
            }

            boolean hasStoredEmcTag = current.stackTagCompound.hasKey("StoredEMC");

            if (hasStoredEmcTag || currentItem instanceof IItemEmc) {
                double value;
                if (hasStoredEmcTag) {
                    value = current.stackTagCompound.getDouble("StoredEMC");
                } else {
                    value = ((IItemEmc) currentItem).getStoredEmc(current);
                }

                event.toolTip.add(
                    EnumChatFormatting.YELLOW + StatCollector.translateToLocal("pe.emc.storedemc_tooltip")
                        + " "
                        + EnumChatFormatting.RESET
                        + Constants.EMC_FORMATTER.format(value));
            }

            if (current.stackTagCompound.hasKey("StoredXP")) {
                event.toolTip
                    .add(
                        String
                            .format(
                                EnumChatFormatting.DARK_GREEN + StatCollector.translateToLocal(
                                    "pe.misc.storedxp_tooltip") + " " + EnumChatFormatting.GREEN + "%,d",
                                current.stackTagCompound.getInteger("StoredXP")));
            }
        }
    }

    /**
     * Adds the rate and storage lines of a collector or relay.
     */
    private static void addStatTooltip(List<String> toolTip, String rateKey, int rate, int max) {
        toolTip.add(
            EnumChatFormatting.DARK_PURPLE + String.format(
                StatCollector.translateToLocal(rateKey) + EnumChatFormatting.BLUE
                    + " %d "
                    + StatCollector.translateToLocal("pe.emc.rate"),
                rate));
        toolTip.add(
            EnumChatFormatting.DARK_PURPLE + String.format(
                StatCollector.translateToLocal("pe.emc.maxstorage_tooltip") + EnumChatFormatting.BLUE
                    + " %d "
                    + StatCollector.translateToLocal("pe.emc.name"),
                max));
    }
}
