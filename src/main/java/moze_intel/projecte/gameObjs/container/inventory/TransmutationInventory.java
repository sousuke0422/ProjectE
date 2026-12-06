package moze_intel.projecte.gameObjs.container.inventory;

import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.google.common.collect.Lists;

import moze_intel.projecte.emc.FuelMapper;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.handlers.EmcSyncThrottler;
import moze_intel.projecte.playerData.Transmutation;
import moze_intel.projecte.utils.Constants;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.ItemHelper;
import moze_intel.projecte.utils.ItemSearchHelper;
import moze_intel.projecte.utils.NBTWhitelist;

public class TransmutationInventory implements IInventory {

    public double emc;
    private EntityPlayer player = null;
    private static final int LOCK_INDEX = 8;
    private static final int[] MATTER_INDEXES = new int[] { 12, 11, 13, 10, 14, 21, 15, 20, 16, 19, 17, 18 };
    private static final int[] FUEL_INDEXES = new int[] { 22, 23, 24, 25 };
    private ItemStack[] inventory = new ItemStack[27];
    public int learnFlag = 0;
    public int unlearnFlag = 0;
    public String filter = "";
    public int searchpage = 0;
    public List<ItemStack> knowledge = Lists.newArrayList();
    /** The EMC the output slots were last filled for, NaN if they never were. */
    private double outputsEmc = Double.NaN;

    public TransmutationInventory(EntityPlayer player) {
        this.player = player;
    }

    public void handleKnowledge(ItemStack stack) {
        if (stack.stackSize > 1) {
            stack.stackSize = 1;
        }

        if (!stack.getHasSubtypes() && stack.getMaxDamage() != 0 && stack.getItemDamage() != 0) {
            stack.setItemDamage(0);
        }

        if (!Transmutation.hasKnowledgeForStack(stack, player)) {
            learnFlag = 300;

            if (stack.getItem() == ObjHandler.tome) {
                Transmutation.setFullKnowledge(player);
            } else {
                if (stack.hasTagCompound() && !NBTWhitelist.shouldDupeWithNBT(stack)) {
                    stack.stackTagCompound = null;
                }

                Transmutation.addKnowledge(stack, player);
            }

            if (!player.worldObj.isRemote) {
                Transmutation.sync(player);
            }
        }

        updateOutputs();
    }

    public void handleUnlearn(ItemStack stack) {
        if (stack.stackSize > 1) {
            stack.stackSize = 1;
        }

        if (!stack.getHasSubtypes() && stack.getMaxDamage() != 0 && stack.getItemDamage() != 0) {
            stack.setItemDamage(0);
        }

        if (Transmutation.hasKnowledgeForStack(stack, player)) {
            unlearnFlag = 300;

            if (stack.hasTagCompound() && !NBTWhitelist.shouldDupeWithNBT(stack)) {
                stack.stackTagCompound = null;
            }

            Transmutation.removeKnowledge(stack, player);

            if (!player.worldObj.isRemote) {
                Transmutation.sync(player);
            }
        }

        updateOutputs();
    }

    public void checkForUpdates() {
        long matterEmc = EMCHelper.getEmcValue(inventory[MATTER_INDEXES[0]]);
        long fuelEmc = EMCHelper.getEmcValue(inventory[FUEL_INDEXES[0]]);

        long maxEmc = matterEmc > fuelEmc ? matterEmc : fuelEmc;

        if (maxEmc > emc) {
            updateOutputs();
        }
    }

    public void updateOutputs() {
        updateOutputs(false);
    }

    /**
     * Client side: takes over the EMC the server sent. The server repeats the value while the table is open, so the
     * output slots are only filled again if they were not filled for exactly this EMC yet.
     */
    public void setEmcFromSync(double emc) {
        if (this.emc == emc && outputsEmc == emc) {
            return;
        }

        this.emc = emc;
        updateOutputs(true);
    }

    public void updateOutputs(boolean async) {
        if (!this.player.worldObj.isRemote) {
            return;
        }
        outputsEmc = this.emc;

        for (int i : MATTER_INDEXES) {
            inventory[i] = null;
        }

        for (int i : FUEL_INDEXES) {
            inventory[i] = null;
        }

        // Look up the EMC of every known item once, for both the sorting and the filtering below.
        ItemStack[] sorted = Transmutation.getKnowledge(player)
            .toArray(new ItemStack[0]);
        long[] sortedEmc = new long[sorted.length];
        for (int i = 0; i < sorted.length; i++) {
            sortedEmc[i] = EMCHelper.getEmcValue(sorted[i]);
        }
        TransmutationOutputs.sortByEmcDescending(sorted, sortedEmc);

        final ItemSearchHelper searchHelper = ItemSearchHelper.create(filter);
        final ItemStack lockCopy;
        TransmutationOutputs.Filter<ItemStack> outputFilter;

        if (inventory[LOCK_INDEX] != null) {
            final long reqEmc = EMCHelper.getEmcValue(inventory[LOCK_INDEX]);

            if (this.emc < reqEmc) {
                knowledge = Lists.newArrayList(sorted);
                return;
            }

            lockCopy = ItemHelper.getNormalizedStack(inventory[LOCK_INDEX]);

            if (lockCopy.hasTagCompound() && !NBTWhitelist.shouldDupeWithNBT(lockCopy)) {
                lockCopy.setTagCompound(new NBTTagCompound());
            }

            outputFilter = new TransmutationOutputs.Filter<ItemStack>() {

                @Override
                public boolean accepts(ItemStack stack, long stackEmc) {
                    return stackEmc <= reqEmc && !ItemHelper.basicAreStacksEqual(lockCopy, stack)
                        && searchHelper.doesItemMatchFilter(stack);
                }
            };
        } else {
            lockCopy = null;
            final double availableEmc = this.emc;

            outputFilter = new TransmutationOutputs.Filter<ItemStack>() {

                @Override
                public boolean accepts(ItemStack stack, long stackEmc) {
                    return !(availableEmc < stackEmc) && searchHelper.doesItemMatchFilter(stack);
                }
            };
        }

        ItemStack[] matter = new ItemStack[MATTER_INDEXES.length];
        ItemStack[] fuel = new ItemStack[FUEL_INDEXES.length];
        int matterCounter = 0;
        int fuelCounter = 0;

        if (lockCopy != null) {
            if (FuelMapper.isStackFuel(lockCopy)) {
                fuel[fuelCounter++] = lockCopy;
            } else {
                matter[matterCounter++] = lockCopy;
            }
        }

        knowledge = TransmutationOutputs.fill(
            sorted,
            sortedEmc,
            outputFilter,
            FUEL_CHECK,
            searchpage * 12,
            matter,
            matterCounter,
            fuel,
            fuelCounter);

        for (int i = 0; i < matter.length; i++) {
            inventory[MATTER_INDEXES[i]] = matter[i];
        }

        for (int i = 0; i < fuel.length; i++) {
            inventory[FUEL_INDEXES[i]] = fuel[i];
        }
    }

    private static final TransmutationOutputs.FuelCheck<ItemStack> FUEL_CHECK = new TransmutationOutputs.FuelCheck<ItemStack>() {

        @Override
        public boolean isFuel(ItemStack stack) {
            return FuelMapper.isStackFuel(stack);
        }
    };

    public void writeIntoOutputSlot(int slot, ItemStack item) {

        if (EMCHelper.doesItemHaveEmc(item) && EMCHelper.getEmcValue(item) <= this.emc
            && Transmutation.hasKnowledgeForStack(item, player)) {
            inventory[slot] = item;
        } else {
            inventory[slot] = null;
        }
    }

    public List<ItemStack> getOutputSlots() {
        return Arrays.asList(inventory)
            .subList(10, 26);
    }

    @Override
    public int getSizeInventory() {
        return 26;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inventory[slot];
    }

    @Override
    public ItemStack decrStackSize(int slot, int qty) {
        ItemStack stack = inventory[slot];
        if (stack != null) {
            if (stack.stackSize <= qty) {
                inventory[slot] = null;
            } else {
                stack = stack.splitStack(qty);
                if (stack.stackSize == 0) {
                    inventory[slot] = null;
                }
            }
        }
        return stack;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        if (inventory[slot] != null) {
            ItemStack stack = inventory[slot];
            inventory[slot] = null;
            return stack;
        }

        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        inventory[slot] = stack;

        if (stack != null && stack.stackSize > this.getInventoryStackLimit()) {
            stack.stackSize = this.getInventoryStackLimit();
        }

        this.markDirty();
    }

    @Override
    public String getInventoryName() {
        return "item.pe_transmutation_tablet.name";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer var1) {
        return true;
    }

    @Override
    public void openInventory() {
        emc = Transmutation.getEmc(player);
        ItemStack[] inputLocks = Transmutation.getInputsAndLock(player);
        System.arraycopy(inputLocks, 0, inventory, 0, 9);
        if (this.player.worldObj.isRemote) {
            updateOutputs(true);
        }
    }

    @Override
    public void closeInventory() {
        if (!player.worldObj.isRemote) {
            Transmutation.setEmc(player, emc);
            Transmutation.setInputsAndLocks(Arrays.copyOfRange(inventory, 0, 9), player);
            Transmutation.sync(player);
        }
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public void markDirty() {}

    public void addEmc(double value) {
        emc += value;

        if (emc >= Constants.TILE_MAX_EMC || emc < 0) {
            emc = Constants.TILE_MAX_EMC;
        }

        syncEmcToClient();
    }

    public void removeEmc(double value) {
        emc -= value;

        if (emc < 0) {
            emc = 0;
        }

        syncEmcToClient();
    }

    private void syncEmcToClient() {
        if (!player.worldObj.isRemote && player instanceof EntityPlayerMP) {
            EmcSyncThrottler.requestSync((EntityPlayerMP) player, emc);
        }
    }

    public boolean hasMaxedEmc() {
        return emc >= Constants.TILE_MAX_EMC;
    }
}
