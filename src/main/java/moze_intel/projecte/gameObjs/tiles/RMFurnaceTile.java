package moze_intel.projecte.gameObjs.tiles;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.Facing;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import moze_intel.projecte.api.item.IItemEmc;
import moze_intel.projecte.api.tile.IEmcAcceptor;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.gameObjs.blocks.MatterFurnace;
import moze_intel.projecte.utils.ItemHelper;

public class RMFurnaceTile extends TileEmc implements IInventory, ISidedInventory, IEmcAcceptor {

    private static final int LEGACY_MAX_EMC = 64;
    private static final int BUFFERED_MAX_EMC = 1024;
    private static final int[] SLOTS_BOTTOM = new int[] { 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26 };
    private static final int[] SLOTS_TOP = new int[] { 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 15, 16, 17, 18, 19, 20,
        21, 22, 23, 24, 25, 26 };
    private static final int[] SLOTS_SIDES = new int[] { 0, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26 };
    private static final int[] SLOTS_EMPTY = new int[] {};

    private final float EMC_CONSUMPTION = 1.6f;
    public ItemStack[] inventory = new ItemStack[27];
    public int outputSlot = 14;
    public int[] inputStorage = new int[] { 2, 13 };
    public int[] outputStorage = new int[] { 15, 26 };
    public int ticksBeforeSmelt = 3;
    public int efficiencyBonus = 4;
    public int furnaceBurnTime;
    public int currentItemBurnTime;
    public int furnaceCookTime;
    private final FurnaceBlockState blockState = new FurnaceBlockState();
    private final LastLookupMemo fuelMemo = new LastLookupMemo();
    private final LastLookupMemo smeltableMemo = new LastLookupMemo();

    public RMFurnaceTile() {
        super(ProjectEConfig.matterFurnaceEmcBuffer ? BUFFERED_MAX_EMC : LEGACY_MAX_EMC);
    }

    @Override
    public void updateEntity() {
        boolean flag = furnaceBurnTime > 0;
        boolean flag1 = false;

        if (furnaceBurnTime > 0) {
            --furnaceBurnTime;
        }

        if (!this.worldObj.isRemote) {
            long currentTick = this.worldObj.getTotalWorldTime();

            if (!blockState.isInitialized()) {
                boolean blockIsLit = false;
                if (furnaceBurnTime == 0 && !flag) {
                    Block currentBlock = worldObj.getBlock(xCoord, yCoord, zCoord);
                    blockIsLit = currentBlock == ObjHandler.rmFurnaceOn || currentBlock == ObjHandler.dmFurnaceOn;
                }
                blockState.initialize(furnaceBurnTime > 0, flag, blockIsLit);
            }

            pullFromInventories();
            pushSmeltStack();

            // Looked up once per tick: nothing below touches the smelting slot or the output slot until smeltItem(),
            // and nothing asks again after that.
            ItemStack smeltResult = findSmeltResult();
            boolean canSmelt = smeltResult != null;

            if (furnaceBurnTime == 0 && canSmelt) {
                if (this.getStoredEmc() < EMC_CONSUMPTION && inventory[0] != null
                    && inventory[0].getItem() instanceof IItemEmc) {
                    IItemEmc itemEmc = (IItemEmc) inventory[0].getItem();
                    if (itemEmc.getStoredEmc(inventory[0]) >= EMC_CONSUMPTION) {
                        itemEmc.extractEmc(inventory[0], EMC_CONSUMPTION);
                        this.addEMC(EMC_CONSUMPTION);
                    }
                }

                if (this.getStoredEmc() >= EMC_CONSUMPTION) {
                    furnaceBurnTime = 1;
                    this.removeEMC(EMC_CONSUMPTION);
                }
            }

            if (furnaceBurnTime == 0 && canSmelt) {
                currentItemBurnTime = furnaceBurnTime = getItemBurnTime(inventory[0]);

                if (furnaceBurnTime > 0) {
                    flag1 = true;

                    if (inventory[0] != null) {
                        --inventory[0].stackSize;

                        if (inventory[0].stackSize == 0) {
                            inventory[0] = inventory[0].getItem()
                                .getContainerItem(inventory[0]);
                        }
                    }
                }
            }

            if (furnaceBurnTime > 0 && canSmelt) {
                ++furnaceCookTime;

                if (furnaceCookTime == ticksBeforeSmelt) {
                    furnaceCookTime = 0;
                    smeltItem(smeltResult);
                    flag1 = true;
                }
            }

            FurnaceBlockState.Transition transition = blockState.update(currentTick, flag, furnaceBurnTime > 0);
            if (transition == FurnaceBlockState.Transition.TURN_ON) {
                Block block = worldObj.getBlock(xCoord, yCoord, zCoord);
                if (block == ObjHandler.rmFurnaceOff || block == ObjHandler.dmFurnaceOff) {
                    flag1 = true;
                    ((MatterFurnace) block).updateFurnaceBlockState(true, worldObj, xCoord, yCoord, zCoord);
                }
            } else if (transition == FurnaceBlockState.Transition.TURN_OFF) {
                Block block = worldObj.getBlock(xCoord, yCoord, zCoord);
                if (block instanceof MatterFurnace) {
                    flag1 = true;
                    ((MatterFurnace) block).updateFurnaceBlockState(false, worldObj, xCoord, yCoord, zCoord);
                }
            }
        }

        if (flag1) {
            markDirty();
        }

        if (!this.worldObj.isRemote) {
            pushOutput();
            pushToInventories();
        }
    }

    public boolean isBurning() {
        return furnaceBurnTime > 0;
    }

    private void pushSmeltStack() {
        ItemStack stack = inventory[1];

        // A full smelting slot takes nothing: the loop would only compare stacks until it finds a matching one.
        if (stack != null && stack.stackSize == stack.getMaxStackSize()) {
            return;
        }

        for (int i = inputStorage[0]; i <= inputStorage[1]; i++) {
            ItemStack slotStack = inventory[i];

            if (slotStack != null && (stack == null || ItemHelper.areItemStacksEqual(slotStack, stack))) {
                if (stack == null) {
                    inventory[1] = slotStack.copy();
                    inventory[i] = null;
                    break;
                }

                int remain = stack.getMaxStackSize() - stack.stackSize;

                if (remain == 0) {
                    break;
                }
                if (slotStack.stackSize <= remain) {
                    inventory[i] = null;
                    inventory[1].stackSize += slotStack.stackSize;
                    break;
                } else {
                    this.decrStackSize(i, remain);
                    inventory[1].stackSize += remain;
                }
            }
        }
    }

    private void pushOutput() {
        ItemStack output = inventory[outputSlot];

        if (output == null) {
            return;
        }

        for (int i = outputStorage[0]; i <= outputStorage[1]; i++) {
            ItemStack stack = inventory[i];

            if (stack == null) {
                inventory[i] = output;
                inventory[outputSlot] = null;
                return;
            } else {
                if (ItemHelper.areItemStacksEqual(output, stack) && stack.stackSize < stack.getMaxStackSize()) {
                    int remain = stack.getMaxStackSize() - stack.stackSize;

                    if (output.stackSize <= remain) {
                        inventory[outputSlot] = null;
                        inventory[i].stackSize += output.stackSize;
                        return;
                    } else {
                        this.decrStackSize(outputSlot, remain);
                        inventory[i].stackSize += remain;
                    }
                }
            }
        }
    }

    private void pullFromInventories() {
        TileEntity tile = getCachedNeighbor(ForgeDirection.UP);
        if (tile == null) {
            return;
        }

        if (isInputAndFuelFull()) {
            return;
        }

        // The input storage is inputStorage[0]..inputStorage[1] inclusive everywhere else. The pull loops used to
        // stop one slot short, so the last slot was never filled from above.
        final int inputEnd = SlotMerge
            .pullEndExclusive(inputStorage[1], ProjectEConfig.matterFurnacePullIntoLastInputSlot);
        fuelMemo.clear();
        smeltableMemo.clear();

        if (tile instanceof ISidedInventory) {
            // The bottom side of the tile pulling from (ForgeDirection.DOWN)
            final int side = 0;
            ISidedInventory inv = (ISidedInventory) tile;

            int[] slots = inv.getAccessibleSlotsFromSide(side);

            if (slots.length > 0) {
                for (int i : slots) {
                    ItemStack stack = inv.getStackInSlot(i);

                    if (stack == null) {
                        continue;
                    }

                    if (inv.canExtractItem(i, stack, side)) {
                        boolean inputStorageCanTake = canInputStorageTake(stack, inputEnd);

                        if (!inputStorageCanTake && !canSlotTake(inventory[0], stack)) {
                            // Neither the fuel slot nor the input storage would change; skip the lookups.
                            continue;
                        }

                        if (isFuelForPull(stack)) {
                            if (inventory[0] == null) {
                                inventory[0] = stack;
                                inv.setInventorySlotContents(i, null);
                                break;
                            } else if (ItemHelper.areItemStacksEqual(stack, inventory[0])) {
                                int remain = inventory[0].getMaxStackSize() - inventory[0].stackSize;

                                if (stack.stackSize <= remain) {
                                    inventory[0].stackSize += stack.stackSize;
                                    inv.setInventorySlotContents(i, null);
                                    break;
                                } else {
                                    inventory[0].stackSize += remain;
                                    stack.stackSize -= remain;
                                }
                            }

                            continue;
                        }

                        if (!inputStorageCanTake) {
                            // The loop below would not move anything.
                            continue;
                        }

                        // Same rule as for a plain inventory below: only fuel and smeltable items are pulled.
                        if (ProjectEConfig.matterFurnacePullOnlySmeltable && !isSmeltableForPull(stack)) {
                            continue;
                        }

                        for (int j = inputStorage[0]; j < inputEnd; j++) {
                            ItemStack otherStack = inventory[j];

                            if (otherStack == null) {
                                inventory[j] = stack;
                                inv.setInventorySlotContents(i, null);
                                break;
                            } else if (ItemHelper.areItemStacksEqual(stack, otherStack)) {
                                int remain = otherStack.getMaxStackSize() - otherStack.stackSize;

                                if (stack.stackSize <= remain) {
                                    inventory[j].stackSize += stack.stackSize;
                                    inv.setInventorySlotContents(i, null);
                                    break;
                                } else {
                                    inventory[j].stackSize += remain;
                                    stack.stackSize -= remain;
                                }
                            }
                        }
                    }
                }
            }
        } else if (tile instanceof IInventory) {
            IInventory inv = (IInventory) tile;

            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);

                if (stack == null) {
                    continue;
                }

                // The fuel and recipe lookups below are the expensive part. Both are skipped for a stack that
                // could not go anywhere whatever they answer, which is the usual case once the furnace is stocked.
                boolean inputStorageCanTake = canInputStorageTake(stack, inputEnd);

                if (!inputStorageCanTake && !canSlotTake(inventory[0], stack)) {
                    continue;
                }

                if (isFuelForPull(stack)) {
                    if (inventory[0] == null) {
                        inventory[0] = stack;
                        inv.setInventorySlotContents(i, null);
                        break;
                    } else if (ItemHelper.areItemStacksEqual(stack, inventory[0])) {
                        int remain = inventory[0].getMaxStackSize() - inventory[0].stackSize;

                        if (stack.stackSize <= remain) {
                            inventory[0].stackSize += stack.stackSize;
                            inv.setInventorySlotContents(i, null);
                            break;
                        } else {
                            inventory[0].stackSize += remain;
                            stack.stackSize -= remain;
                        }
                    }

                    continue;
                } else if (!inputStorageCanTake || !isSmeltableForPull(stack)) {
                    continue;
                }

                for (int j = inputStorage[0]; j < inputEnd; j++) {
                    ItemStack otherStack = inventory[j];

                    if (otherStack == null) {
                        inventory[j] = stack;
                        inv.setInventorySlotContents(i, null);
                        break;
                    } else if (ItemHelper.areItemStacksEqual(stack, otherStack)) {
                        int remain = otherStack.getMaxStackSize() - otherStack.stackSize;

                        if (stack.stackSize <= remain) {
                            inventory[j].stackSize += stack.stackSize;
                            inv.setInventorySlotContents(i, null);
                            break;
                        } else {
                            inventory[j].stackSize += remain;
                            stack.stackSize -= remain;
                        }
                    }
                }
            }
        }
    }

    /**
     * @return whether the merge that {@link #pullFromInventories()} performs on a slot would change that slot or the
     *         incoming stack. False means the merge is a no-op.
     */
    private static boolean canSlotTake(ItemStack slotStack, ItemStack incoming) {
        if (slotStack == null) {
            return true;
        }
        return SlotMerge
            .sameItemMergeChangesAnything(slotStack.getMaxStackSize() - slotStack.stackSize, incoming.stackSize)
            && ItemHelper.areItemStacksEqual(incoming, slotStack);
    }

    /**
     * Fuel check for the pull loops. Stacks without a tag are remembered by item and damage for the rest of the pull,
     * so a source full of one item costs one lookup instead of one per slot. Stacks with a tag are always looked up,
     * as a fuel handler may read the tag.
     */
    private boolean isFuelForPull(ItemStack stack) {
        if (stack.getItem() instanceof IItemEmc) {
            return true;
        }
        if (stack.stackTagCompound != null) {
            return TileEntityFurnace.isItemFuel(stack);
        }
        int damage = stack.getItemDamage();
        if (!fuelMemo.holds(stack.getItem(), damage)) {
            fuelMemo.store(stack.getItem(), damage, TileEntityFurnace.isItemFuel(stack));
        }
        return fuelMemo.value();
    }

    /** Recipe check for the pull loops, remembered the same way as {@link #isFuelForPull(ItemStack)}. */
    private boolean isSmeltableForPull(ItemStack stack) {
        if (stack.stackTagCompound != null) {
            return FurnaceRecipes.smelting()
                .getSmeltingResult(stack) != null;
        }
        int damage = stack.getItemDamage();
        if (!smeltableMemo.holds(stack.getItem(), damage)) {
            smeltableMemo.store(
                stack.getItem(),
                damage,
                FurnaceRecipes.smelting()
                    .getSmeltingResult(stack) != null);
        }
        return smeltableMemo.value();
    }

    /** Covers exactly the slots the pull loops try: inputStorage[0] up to, but not including, {@code inputEnd}. */
    private boolean canInputStorageTake(ItemStack incoming, int inputEnd) {
        for (int j = inputStorage[0]; j < inputEnd; j++) {
            if (canSlotTake(inventory[j], incoming)) {
                return true;
            }
        }
        return false;
    }

    private boolean isInputAndFuelFull() {
        ItemStack fuel = inventory[0];
        if (fuel == null || fuel.stackSize < fuel.getMaxStackSize()) {
            return false;
        }
        for (int j = inputStorage[0]; j <= inputStorage[1]; j++) {
            ItemStack s = inventory[j];
            if (s == null || s.stackSize < s.getMaxStackSize()) {
                return false;
            }
        }
        return true;
    }

    private void pushToInventories() {
        boolean hasOutput = false;
        for (int j = outputStorage[0]; j <= outputStorage[1]; j++) {
            if (inventory[j] != null) {
                hasOutput = true;
                break;
            }
        }
        if (!hasOutput) {
            return;
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            // Only push to Inventories on the same level or below the RMFurnace.
            if (dir.offsetY > 0) {
                continue;
            }

            TileEntity tile = getCachedNeighbor(dir);

            if (tile == null) {
                continue;
            }

            if (tile instanceof ISidedInventory) {
                ISidedInventory inv = (ISidedInventory) tile;

                int[] slots = inv.getAccessibleSlotsFromSide(ForgeDirection.OPPOSITES[dir.ordinal()]);

                if (slots.length > 0) {
                    for (int j = outputStorage[0]; j < outputStorage[1]; j++) {
                        ItemStack stack = inventory[j];

                        if (stack == null) {
                            continue;
                        }

                        for (int k : slots) {
                            if (inv.canInsertItem(k, stack, Facing.oppositeSide[dir.ordinal()])) {
                                ItemStack otherStack = inv.getStackInSlot(k);

                                if (otherStack == null) {
                                    inv.setInventorySlotContents(k, stack);
                                    inventory[j] = null;
                                    break;
                                } else if (ItemHelper.areItemStacksEqual(stack, otherStack)) {
                                    int remain = otherStack.getMaxStackSize() - otherStack.stackSize;

                                    if (stack.stackSize <= remain) {
                                        otherStack.stackSize += stack.stackSize;
                                        inventory[j] = null;
                                        break;
                                    } else {
                                        otherStack.stackSize += remain;
                                        inventory[j].stackSize -= remain;
                                    }
                                }
                            }
                        }
                    }

                }
            } else if (tile instanceof IInventory) {
                for (int j = outputStorage[0]; j <= outputStorage[1]; j++) {
                    ItemStack stack = inventory[j];

                    if (stack != null) {
                        ItemStack result = ItemHelper.pushStackInInv((IInventory) tile, stack);

                        if (result == null) {
                            inventory[j] = null;
                            break;
                        } else {
                            inventory[j].stackSize = result.stackSize;
                        }
                    }
                }
            }
        }
    }

    /** @param recipeResult what {@link #findSmeltResult()} returned this tick; it is not modified */
    private void smeltItem(ItemStack recipeResult) {
        ItemStack toSmelt = inventory[1];
        ItemStack smeltResult = recipeResult.copy();
        ItemStack currentSmelted = getStackInSlot(outputSlot);

        if (ItemHelper.getOreDictionaryName(toSmelt)
            .startsWith("ore")) {
            smeltResult.stackSize *= 2;
        }

        if (currentSmelted == null) {
            setInventorySlotContents(outputSlot, smeltResult);
        } else {
            currentSmelted.stackSize += smeltResult.stackSize;
        }

        decrStackSize(1, 1);
    }

    private boolean canSmelt() {
        return findSmeltResult() != null;
    }

    /**
     * @return the recipe result for the stack in the smelting slot if it can be smelted into the output slot right
     *         now, otherwise null. This is the recipe's own stack: copy it before changing it.
     */
    private ItemStack findSmeltResult() {
        ItemStack toSmelt = inventory[1];

        if (toSmelt == null) {
            return null;
        }

        ItemStack smeltResult = FurnaceRecipes.smelting()
            .getSmeltingResult(toSmelt);
        if (smeltResult == null) {
            return null;
        }

        ItemStack currentSmelted = getStackInSlot(outputSlot);

        if (currentSmelted == null) {
            return smeltResult;
        }
        if (!smeltResult.isItemEqual(currentSmelted)) {
            return null;
        }

        int result = currentSmelted.stackSize + smeltResult.stackSize;
        return result <= currentSmelted.getMaxStackSize() ? smeltResult : null;
    }

    private int getItemBurnTime(ItemStack stack) {
        int val = TileEntityFurnace.getItemBurnTime(stack);
        return (val * ticksBeforeSmelt) / 200 * efficiencyBonus;
    }

    @SideOnly(Side.CLIENT)
    public int getCookProgressScaled(int value) {
        return (furnaceCookTime + (isBurning() && canSmelt() ? 1 : 0)) * value / ticksBeforeSmelt;
    }

    @SideOnly(Side.CLIENT)
    public int getBurnTimeRemainingScaled(int value) {
        if (this.currentItemBurnTime == 0) this.currentItemBurnTime = ticksBeforeSmelt;

        return furnaceBurnTime * value / currentItemBurnTime;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        furnaceBurnTime = nbt.getShort("BurnTime");
        furnaceCookTime = nbt.getShort("CookTime");
        currentItemBurnTime = getItemBurnTime(inventory[0]);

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
        nbt.setShort("BurnTime", (short) furnaceBurnTime);
        nbt.setShort("CookTime", (short) furnaceCookTime);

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
        return 27;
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
        if (stack != null && stack.stackSize > this.getInventoryStackLimit())
            stack.stackSize = this.getInventoryStackLimit();
        this.markDirty();
    }

    @Override
    public String getInventoryName() {
        return "pe.rmfurnace.shortname";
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
    public void openInventory() {

    }

    @Override
    public void closeInventory() {

    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (stack == null) {
            return false;
        }

        if (slot == 0) {
            return TileEntityFurnace.isItemFuel(stack) || stack.getItem() instanceof IItemEmc;
        } else if (slot >= 1 && slot <= 13) {
            return FurnaceRecipes.smelting()
                .getSmeltingResult(stack) != null;
        }

        return false;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        switch (side) {
            case 0:
                return SLOTS_BOTTOM; // Outputs accessible from bottom
            case 1:
                return SLOTS_TOP; // Inputs accessible from top
            case 2: // Fall through
            case 3:
            case 4:
            case 5:
                return SLOTS_SIDES; // Fuel and output accessible from all sides
            default:
                return SLOTS_EMPTY;
        }
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        if (side == 0) {
            return false;
        }

        if (side == 1) {
            return slot <= inputStorage[1] && slot >= inputStorage[0];
        } else {
            return slot == 0;
        }
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot >= outputStorage[0];
    }

    @Override
    public double acceptEMC(ForgeDirection side, double toAccept) {
        double cap = ProjectEConfig.matterFurnaceEmcBuffer ? this.getMaximumEmc() : EMC_CONSUMPTION;
        if (this.getStoredEmc() < cap) {
            double needed = cap - this.getStoredEmc();
            double accept = Math.min(needed, toAccept);
            this.addEMC(accept);
            return accept;
        }
        return 0;
    }
}
