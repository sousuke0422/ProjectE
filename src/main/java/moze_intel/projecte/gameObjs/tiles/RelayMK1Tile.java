package moze_intel.projecte.gameObjs.tiles;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.ForgeDirection;

import moze_intel.projecte.api.item.IItemEmc;
import moze_intel.projecte.api.tile.IEmcAcceptor;
import moze_intel.projecte.api.tile.IEmcProvider;
import moze_intel.projecte.utils.Constants;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.ItemHelper;

public class RelayMK1Tile extends TileEmc implements IInventory, ISidedInventory, IEmcAcceptor, IEmcProvider {

    private ItemStack[] inventory;
    private final int[] accessibleSlots;
    private int invBufferSize;
    private final int chargeRate;
    public int displayEmc;
    public double displayChargingEmc;
    public double displayRawEmc;
    private InventorySettleTracker sortTracker;

    public RelayMK1Tile() {
        super(Constants.RELAY_MK1_MAX);
        chargeRate = Constants.RELAY_MK1_OUTPUT;
        inventory = new ItemStack[8];
        invBufferSize = 6;
        accessibleSlots = buildAccessibleSlots(inventory.length);
    }

    public RelayMK1Tile(int sizeInv, int maxEmc, int chargeRate) {
        super(maxEmc);
        this.chargeRate = chargeRate;
        inventory = new ItemStack[sizeInv + 2];
        invBufferSize = sizeInv;
        accessibleSlots = buildAccessibleSlots(inventory.length);
    }

    private static int[] buildAccessibleSlots(int invLength) {
        int[] indexes = new int[invLength - 2];
        for (int i = 0; i < indexes.length; i++) {
            indexes[i] = i + 1;
        }
        return indexes;
    }

    public void refreshDisplayValues() {
        displayEmc = (int) this.getStoredEmc();
        displayChargingEmc = getChargingEMC();
        displayRawEmc = getRawEmc();
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            return;
        }

        sendEmc();
        sortInventoryIfNeeded();

        ItemStack stack = inventory[0];

        if (stack != null && !this.hasMaxedEmc()) {
            if (stack.getItem() instanceof IItemEmc) {
                IItemEmc itemEmc = ((IItemEmc) stack.getItem());
                double emcVal = itemEmc.getStoredEmc(stack);

                if (emcVal > chargeRate) {
                    emcVal = chargeRate;
                }

                if (emcVal > 0 && this.getStoredEmc() + emcVal <= this.getMaximumEmc()) {
                    this.addEMC(emcVal);
                    itemEmc.extractEmc(stack, emcVal);

                    // The charge lives in the tag, which is rewritten in place. That can only matter to the sort
                    // if the item stacks, as the sort never compares a full stack with anything.
                    if (sortTracker != null && stack.getMaxStackSize() > 1) {
                        sortTracker.invalidate();
                    }
                }
            } else {
                long emcVal = EMCHelper.getEmcValue(stack);

                if (emcVal > 0 && (this.getStoredEmc() + emcVal) <= this.getMaximumEmc()) {
                    this.addEMC(emcVal);
                    decrStackSize(0, 1);
                }
            }
        }

        ItemStack chargeable = inventory[getSizeInventory() - 1];

        if (chargeable != null && this.getStoredEmc() > 0 && chargeable.getItem() instanceof IItemEmc) {
            chargeItem(chargeable);
        }
    }

    private void sendEmc() {
        if (this.getStoredEmc() == 0) return;

        if (this.getStoredEmc() <= chargeRate) {
            this.sendToAllAcceptors(this.getStoredEmc());
        } else {
            this.sendToAllAcceptors(chargeRate);
        }
    }

    /**
     * Sorts unless the last sort moved nothing and the inventory is still as that sort left it. The scan sees every
     * way a slot can change (the IInventory methods, direct writes, stack sizes changed in place by hoppers and
     * containers, a reload from NBT) because it looks at the slots themselves instead of relying on being told.
     */
    private void sortInventoryIfNeeded() {
        if (sortTracker == null) {
            sortTracker = new InventorySettleTracker(inventory.length);
        }

        scanInventory(sortTracker, inventory);
        if (!sortTracker.endScanBeforePass()) {
            return;
        }

        sortInventory();

        scanInventory(sortTracker, inventory);
        sortTracker.endScanAfterPass();
    }

    @Override
    public void markDirty() {
        super.markDirty();
        // Whoever changed a stack's tag in place is expected to call this; a scan cannot see such a change.
        if (sortTracker != null) {
            sortTracker.invalidate();
        }
    }

    private void sortInventory() {
        for (int i = 1; i <= invBufferSize; i++) {
            ItemStack current = getStackInSlot(i);

            if (current == null) {
                continue;
            }

            int nextIndex = i < invBufferSize ? i + 1 : 0;

            ItemStack following = inventory[nextIndex];

            if (following == null) {
                inventory[nextIndex] = current;
                decrStackSize(i, current.stackSize);
            } else if (following.stackSize < following.getMaxStackSize()
                && ItemHelper.areItemStacksEqual(current, following)) {
                    int missingForFullStack = following.getMaxStackSize() - following.stackSize;

                    if (current.stackSize <= missingForFullStack) {
                        inventory[nextIndex].stackSize += current.stackSize;
                        inventory[i] = null;
                    } else {
                        inventory[nextIndex].stackSize += missingForFullStack;
                        decrStackSize(i, missingForFullStack);
                    }
                }
        }
    }

    private void chargeItem(ItemStack chargeable) {
        IItemEmc itemEmc = ((IItemEmc) chargeable.getItem());
        double starEmc = itemEmc.getStoredEmc(chargeable);
        double maxStarEmc = itemEmc.getMaximumEmc(chargeable);
        double toSend = this.getStoredEmc() < chargeRate ? this.getStoredEmc() : chargeRate;

        if ((starEmc + toSend) <= maxStarEmc) {
            itemEmc.addEmc(chargeable, toSend);
            this.removeEMC(toSend);
        } else {
            toSend = maxStarEmc - starEmc;
            itemEmc.addEmc(chargeable, toSend);
            this.removeEMC(toSend);
        }
    }

    public int getEmcScaled(int i) {
        return (int) Math.round(displayEmc * i / this.getMaximumEmc());
    }

    private double getChargingEMC() {
        int index = getSizeInventory() - 1;
        if (inventory[index] != null && inventory[index].getItem() instanceof IItemEmc) {
            return ((IItemEmc) inventory[index].getItem()).getStoredEmc(inventory[index]);
        }

        return 0;
    }

    public int getChargingEMCScaled(int i) {
        int index = getSizeInventory() - 1;
        if (inventory[index] != null && inventory[index].getItem() instanceof IItemEmc) {
            return ((int) Math.round(
                displayChargingEmc * i / ((IItemEmc) inventory[index].getItem()).getMaximumEmc(inventory[index])));
        }

        return 0;
    }

    private double getRawEmc() {
        if (inventory[0] == null) {
            return 0;
        }

        if (inventory[0].getItem() instanceof IItemEmc) {
            return ((IItemEmc) inventory[0].getItem()).getStoredEmc(inventory[0]);
        }

        return EMCHelper.getEmcValue(inventory[0]) * inventory[0].stackSize;
    }

    public int getRawEmcScaled(int i) {
        if (inventory[0] == null) {
            return 0;
        }

        if (inventory[0].getItem() instanceof IItemEmc) {
            return (int) Math
                .round(displayRawEmc * i / ((IItemEmc) inventory[0].getItem()).getMaximumEmc(inventory[0]));
        }

        long emc = EMCHelper.getEmcValue(inventory[0]);

        return MathHelper.floor_double(displayRawEmc * i / (emc * inventory[0].getMaxStackSize()));
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);

        NBTTagList list = nbt.getTagList("Items", 10);
        inventory = new ItemStack[getSizeInventory()];
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound subNBT = list.getCompoundTagAt(i);
            byte slot = subNBT.getByte("Slot");
            if (slot >= 0 && slot < getSizeInventory()) inventory[slot] = ItemStack.loadItemStackFromNBT(subNBT);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);

        NBTTagList list = new NBTTagList();
        for (int i = 0; i < getSizeInventory(); i++) {
            if (inventory[i] == null) continue;
            NBTTagCompound subNBT = new NBTTagCompound();
            subNBT.setByte("Slot", (byte) i);
            inventory[i].writeToNBT(subNBT);
            list.appendTag(subNBT);
        }
        nbt.setTag("Items", list);
    }

    @Override
    public int getSizeInventory() {
        return inventory.length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inventory[slot];
    }

    @Override
    public ItemStack decrStackSize(int slot, int qty) {
        ItemStack stack = inventory[slot];
        if (stack != null) {
            if (stack.stackSize <= qty) inventory[slot] = null;
            else {
                stack = stack.splitStack(qty);
                if (stack.stackSize == 0) inventory[slot] = null;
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
        if (stack != null && stack.stackSize > this.getInventoryStackLimit())
            stack.stackSize = this.getInventoryStackLimit();
        this.markDirty();
    }

    @Override
    public String getInventoryName() {
        return "pe.relay.mk1";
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
        return this.worldObj.getTileEntity(this.xCoord, this.yCoord, this.zCoord) != this ? false
            : var1.getDistanceSq((double) this.xCoord + 0.5D, (double) this.yCoord + 0.5D, (double) this.zCoord + 0.5D)
                <= 64.0D;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return accessibleSlots;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return EMCHelper.doesItemHaveEmc(stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    public double acceptEMC(ForgeDirection side, double toAccept) {
        if (side == null || side == ForgeDirection.UNKNOWN || getCachedNeighbor(side) instanceof RelayMK1Tile) {
            return 0; // Do not accept from other relays - avoid infinite loop / thrashing
        } else {
            double toAdd = Math.min(maximumEMC - currentEMC, toAccept);
            currentEMC += toAdd;
            return toAdd;
        }
    }

    @Override
    public double provideEMC(ForgeDirection side, double toExtract) {
        double toRemove = Math.min(currentEMC, toExtract);
        currentEMC -= toRemove;
        return toRemove;
    }
}
