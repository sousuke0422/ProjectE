package moze_intel.projecte.gameObjs.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.gtnewhorizons.liquidlogged.api.IFluidHolder;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import moze_intel.projecte.PECore;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.gameObjs.tiles.TileEmc;
import moze_intel.projecte.utils.Constants;

/**
 * The Transmutation Table: a quarter block thick, lying against the face it was placed on. With LiquidLogged installed
 * it can hold water, like a slab.
 * <p>
 * The metadata says which way the top points. 0 is up, as tables placed before they could be put on walls and
 * ceilings have it; 1 is down and 2 to 5 are north, south, west and east as in {@link ForgeDirection}.
 */
@Optional.Interface(iface = "com.gtnewhorizons.liquidlogged.api.IFluidHolder", modid = "liquidlogged")
public class TransmutationStone extends Block implements IFluidHolder {

    private static final float THICKNESS = 0.25F;

    @SideOnly(Side.CLIENT)
    private IIcon[] icon;

    /**
     * @return the direction the top of a table with this metadata points to
     */
    public static ForgeDirection getFacing(int meta) {
        switch (meta) {
            case 1:
                return ForgeDirection.DOWN;
            case 2:
            case 3:
            case 4:
            case 5:
                return ForgeDirection.getOrientation(meta);
            default:
                return ForgeDirection.UP;
        }
    }

    /**
     * @return the metadata of a table whose top points to the given direction
     */
    public static int getMeta(ForgeDirection facing) {
        switch (facing) {
            case DOWN:
                return 1;
            case NORTH:
            case SOUTH:
            case WEST:
            case EAST:
                return facing.ordinal();
            default:
                return 0;
        }
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ, int meta) {
        // The clicked side of the neighbour is the direction the top points to
        return ProjectEConfig.transmutationTableAnyFace ? getMeta(ForgeDirection.getOrientation(side)) : 0;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        setBounds(getFacing(world.getBlockMetadata(x, y, z)));
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBounds(ForgeDirection.UP);
    }

    private void setBounds(ForgeDirection facing) {
        float far = 1 - THICKNESS;
        switch (facing) {
            case DOWN:
                setBlockBounds(0, far, 0, 1, 1, 1);
                break;
            case NORTH:
                setBlockBounds(0, 0, far, 1, 1, 1);
                break;
            case SOUTH:
                setBlockBounds(0, 0, 0, 1, 1, THICKNESS);
                break;
            case WEST:
                setBlockBounds(far, 0, 0, 1, 1, 1);
                break;
            case EAST:
                setBlockBounds(0, 0, 0, THICKNESS, 1, 1);
                break;
            default:
                setBlockBounds(0, 0, 0, 1, THICKNESS, 1);
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getSelectedBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World world, int x, int y, int z, Vec3 start, Vec3 end) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.collisionRayTrace(world, x, y, z, start, end);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return true;
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    public TransmutationStone() {
        super(Material.rock);
        this.setCreativeTab(ObjHandler.cTab);
        this.setBlockName("pe_transmutation_stone");
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.25F, 1.0F);
        this.setHardness(10.0f);
    }

    @Override
    public Item getItemDropped(int par1, Random random, int par2) {
        return Item.getItemFromBlock(ObjHandler.transmuteStone);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!world.isRemote) {
            player.openGui(PECore.instance, Constants.TRANSMUTATION_GUI, world, x, y, z);
        }
        return true;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase entLiving, ItemStack stack) {
        TileEntity tile = world.getTileEntity(x, y, z);

        if (stack.hasTagCompound() && stack.stackTagCompound.getBoolean("ProjectEBlock") && tile instanceof TileEmc) {
            stack.stackTagCompound.setInteger("x", x);
            stack.stackTagCompound.setInteger("y", y);
            stack.stackTagCompound.setInteger("z", z);

            tile.readFromNBT(stack.stackTagCompound);
        }
    }

    @Override
    public boolean canHoldFluid(IBlockAccess world, int x, int y, int z, int meta, Fluid fluid) {
        return ProjectEConfig.waterloggableBlocks && fluid == FluidRegistry.WATER;
    }

    @Override
    public boolean isFluidPassable(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        // The table covers the whole face it lies against
        return side != getFacing(world.getBlockMetadata(x, y, z)).getOpposite();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        ForgeDirection facing = getFacing(meta);
        if (side == facing.ordinal()) {
            return icon[1];
        }
        if (side == facing.getOpposite()
            .ordinal()) {
            return icon[0];
        }
        return icon[2];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        icon = new IIcon[3];
        icon[0] = register.registerIcon("projecte:transmutation_stone/bottom");
        icon[1] = register.registerIcon("projecte:transmutation_stone/top");
        icon[2] = register.registerIcon("projecte:transmutation_stone/side");
    }

}
