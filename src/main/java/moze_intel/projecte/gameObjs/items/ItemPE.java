package moze_intel.projecte.gameObjs.items;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.utils.EMCHelper;

public abstract class ItemPE extends Item {

    public ItemPE() {
        this.setCreativeTab(ObjHandler.cTab);
    }

    @Override
    public Item setUnlocalizedName(String message) {
        return super.setUnlocalizedName("pe_" + message);
    }

    public static double getEmc(ItemStack stack) {
        if (stack.stackTagCompound == null) {
            stack.stackTagCompound = new NBTTagCompound();
        }

        return stack.stackTagCompound.getDouble("StoredEMC");
    }

    public static void setEmc(ItemStack stack, double amount) {
        if (stack.stackTagCompound == null) {
            stack.stackTagCompound = new NBTTagCompound();
        }

        stack.stackTagCompound.setDouble("StoredEMC", amount);
    }

    public static void addEmcToStack(ItemStack stack, double amount) {
        setEmc(stack, getEmc(stack) + amount);
    }

    public static void removeEmc(ItemStack stack, double amount) {
        double result = getEmc(stack) - amount;

        if (result < 0) {
            result = 0;
        }

        setEmc(stack, result);
    }

    public static boolean consumeFuel(EntityPlayer player, ItemStack stack, double amount, boolean shouldRemove) {
        if (amount <= 0) {
            return true;
        }

        double current = getEmc(stack);

        if (current < amount) {
            double missing = FuelBatch.missing(current, amount);
            // Creative players get fuel for free, so a batch would only leave unpaid EMC behind in the item.
            double batch = player.capabilities.isCreativeMode ? missing
                : FuelBatch.request(current, amount, ProjectEConfig.fuelBatchEmc);
            double consume = -1;

            if (batch > missing) {
                // Refill the buffer in one go, so the following uses do not search the inventory again.
                consume = EMCHelper.consumePlayerFuel(player, batch);
            }

            if (consume == -1) {
                // No batching, or not enough fuel for a whole batch: take just what this use needs.
                consume = EMCHelper.consumePlayerFuel(player, missing);
            }

            if (consume == -1) {
                return false;
            }

            addEmcToStack(stack, consume);
        }

        if (shouldRemove) {
            removeEmc(stack, amount);
        }

        return true;
    }

    public String getTexture(String name) {
        return ("projecte:" + name);
    }

    public String getTexture(String folder, String name) {
        return ("projecte:" + folder + "/" + name);
    }
}
