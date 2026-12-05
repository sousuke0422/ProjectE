package moze_intel.projecte.gameObjs.items;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.item.IExtraFunction;
import moze_intel.projecte.utils.Constants;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.EmcLedger;
import moze_intel.projecte.utils.PlayerHelper;

public class MercurialEye extends ItemMode implements IExtraFunction {

    public MercurialEye() {
        super("mercurial_eye", (byte) 4, new String[] { "Normal", "Transmutation" });
        this.setNoRepair();
    }

    final private int NORMAL_MODE = 0;
    final private int TRANSMUTATION_MODE = 1;

    final private double WALL_MODE = Math.sin(Math.toRadians(45));

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            MovingObjectPosition mop = this.getMovingObjectPositionFromPlayer(world, player, false);

            if (mop == null || mop.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
                return stack;
            }

            ItemStack[] inventory = getInventory(stack);

            if (inventory[0] == null || inventory[1] == null) {
                return stack;
            }

            Block newBlock = Block.getBlockFromItem(inventory[1].getItem());

            if (newBlock == Blocks.air) {
                return stack;
            }

            int newMeta = inventory[1].getItemDamage();

            double kleinEmc = ItemPE.getEmc(inventory[0]);
            long reqEmc = EMCHelper.getEmcValue(inventory[1]);

            byte charge = getCharge(stack);
            byte mode = this.getMode(stack);

            int facing = MathHelper.floor_double((double) ((player.rotationYaw * 4F) / 360F) + 0.5D) & 3;
            ForgeDirection dir = ForgeDirection.getOrientation(mop.sideHit);
            Vec3 look = player.getLookVec();

            AxisAlignedBB box = AxisAlignedBB
                .getBoundingBox(mop.blockX, mop.blockY, mop.blockZ, mop.blockX, mop.blockY, mop.blockZ);

            int dX = 0, dY = 0, dZ = 0;

            boolean lookingDown = look.yCoord >= -1 && look.yCoord <= -WALL_MODE;
            boolean lookingUp = look.yCoord <= 1 && look.yCoord >= WALL_MODE;

            boolean lookingAlongZ = facing == 0 || facing == 2;

            switch (dir) {
                case UP:
                    if (lookingDown || mode == TRANSMUTATION_MODE) {
                        box = box.expand(charge, 0, charge);
                        dY = 1;
                    } else if (lookingAlongZ) box = box.expand(charge, charge * 2, 0)
                        .offset(0, charge, 0);
                    else box = box.expand(0, charge * 2, charge)
                        .offset(0, charge, 0);

                    break;

                case DOWN:
                    if (lookingUp || mode == TRANSMUTATION_MODE) {
                        box = box.expand(charge, 0, charge);
                        dY = -1;

                    } else if (lookingAlongZ) box = box.expand(charge, charge * 2, 0)
                        .offset(0, -charge, 0);
                    else box = box.expand(0, charge * 2, charge)
                        .offset(0, -charge, 0);

                    break;

                case EAST:
                    box = box.expand(0, charge, charge);
                    dX = 1;
                    break;

                case WEST:
                    box = box.expand(0, charge, charge);
                    dX = -1;
                    break;

                case SOUTH:
                    box = box.expand(charge, charge, 0);
                    dZ = 1;
                    break;

                case NORTH:
                    box = box.expand(charge, charge, 0);
                    dZ = -1;
                    break;
            }

            if (NORMAL_MODE == mode) box = box.offset(dX, dY, dZ);

            if (box != null) {
                // The Klein Star lives in the NBT of the eye: read its EMC once, keep count while blocks are placed
                // and write it back once, also when placing fails with an exception midway.
                NBTTagCompound kleinSlot = getKleinSlot(stack);
                NBTTagCompound kleinTag = kleinSlot == null ? null : kleinSlot.getCompoundTag("tag");
                EmcLedger ledger = new EmcLedger(kleinTag == null ? 0 : kleinTag.getDouble("StoredEMC"));
                ItemStack kleinStar = null;

                try {
                    for (int x = (int) box.minX; x <= (int) box.maxX; x++) {
                        for (int y = (int) box.minY; y <= (int) box.maxY; y++) {
                            for (int z = (int) box.minZ; z <= (int) box.maxZ; z++) {
                                Block oldBlock = world.getBlock(x, y, z);
                                int oldMeta = oldBlock.getDamageValue(world, x, y, z);

                                if (mode == NORMAL_MODE && oldBlock == Blocks.air) {
                                    if (kleinEmc < reqEmc) break;
                                    if (PlayerHelper
                                        .checkedPlaceBlock(((EntityPlayerMP) player), x, y, z, newBlock, newMeta)) {
                                        ledger.remove(reqEmc);
                                        kleinEmc -= reqEmc;
                                    }
                                } else if (mode == TRANSMUTATION_MODE) {
                                    if ((oldBlock == newBlock && oldMeta == newMeta) || oldBlock == Blocks.air
                                        || world.getTileEntity(x, y, z) != null
                                        || !EMCHelper.doesItemHaveEmc(new ItemStack(oldBlock, 1, oldMeta))) {
                                        continue;
                                    }

                                    long emc = EMCHelper.getEmcValue(new ItemStack(oldBlock, 1, oldMeta));

                                    if (emc > reqEmc) {
                                        if (PlayerHelper.checkedReplaceBlock(
                                            ((EntityPlayerMP) player),
                                            x,
                                            y,
                                            z,
                                            newBlock,
                                            newMeta)) {
                                            long difference = emc - reqEmc;
                                            kleinEmc += MathHelper
                                                .clamp_double(kleinEmc, 0, EMCHelper.getKleinStarMaxEmc(inventory[0]));

                                            if (kleinSlot != null) {
                                                if (kleinStar == null) {
                                                    kleinStar = ItemStack.loadItemStackFromNBT(kleinSlot);
                                                }

                                                ledger.add(difference, EMCHelper.getKleinStarMaxEmc(kleinStar));
                                            }
                                        }
                                    } else if (emc < reqEmc) {
                                        long difference = reqEmc - emc;

                                        if (kleinEmc >= difference) {
                                            if (PlayerHelper.checkedReplaceBlock(
                                                ((EntityPlayerMP) player),
                                                x,
                                                y,
                                                z,
                                                newBlock,
                                                newMeta)) {
                                                kleinEmc -= difference;
                                                ledger.remove(difference);
                                            }
                                        }
                                    } else {
                                        PlayerHelper
                                            .checkedReplaceBlock(((EntityPlayerMP) player), x, y, z, newBlock, newMeta);
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    if (kleinTag != null && ledger.hasChanged()) {
                        kleinTag.setDouble("StoredEMC", ledger.getStored());
                    }
                }

                player.worldObj.playSoundAtEntity(
                    player,
                    "projecte:item.pepower",
                    1.0F,
                    0.80F + ((0.20F / (float) numCharges) * charge));
            }
        }

        return stack;
    }

    /**
     * The NBT of the first item in the Klein Star slot of the eye, or null if the slot is empty.
     */
    private NBTTagCompound getKleinSlot(ItemStack eye) {
        NBTTagList list = eye.stackTagCompound.getTagList("Items", NBT.TAG_COMPOUND);

        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound nbt = list.getCompoundTagAt(i);

            if (nbt.getByte("Slot") == 0) {
                return nbt;
            }
        }

        return null;
    }

    private ItemStack[] getInventory(ItemStack eye) {
        ItemStack[] result = new ItemStack[2];

        if (eye.hasTagCompound()) {
            NBTTagList list = eye.stackTagCompound.getTagList("Items", NBT.TAG_COMPOUND);

            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound nbt = list.getCompoundTagAt(i);
                result[nbt.getByte("Slot")] = ItemStack.loadItemStackFromNBT(nbt);
            }
        }

        return result;
    }

    @Override
    public void doExtraFunction(ItemStack stack, EntityPlayer player) {
        player.openGui(
            PECore.instance,
            Constants.MERCURIAL_GUI,
            player.worldObj,
            (int) player.posX,
            (int) player.posY,
            (int) player.posZ);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 1;
    }

    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        this.itemIcon = register.registerIcon(this.getTexture("mercurial_eye"));
    }
}
