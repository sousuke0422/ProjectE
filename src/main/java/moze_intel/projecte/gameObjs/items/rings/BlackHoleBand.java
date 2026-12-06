package moze_intel.projecte.gameObjs.items.rings;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.google.common.collect.Lists;

import baubles.api.BaubleType;
import baubles.api.IBauble;
import cpw.mods.fml.common.Optional;
import moze_intel.projecte.api.item.IAlchBagItem;
import moze_intel.projecte.api.item.IAlchChestItem;
import moze_intel.projecte.api.item.IPedestalItem;
import moze_intel.projecte.gameObjs.entity.EntityLootBall;
import moze_intel.projecte.gameObjs.tiles.AlchChestTile;
import moze_intel.projecte.gameObjs.tiles.DMPedestalTile;
import moze_intel.projecte.utils.ItemHelper;
import moze_intel.projecte.utils.WorldHelper;

@Optional.Interface(iface = "baubles.api.IBauble", modid = "Baubles")
public class BlackHoleBand extends RingToggle implements IAlchBagItem, IAlchChestItem, IBauble, IPedestalItem {

    /** Dropped items and loot balls, so one entity search finds both. */
    private static final IEntitySelector SUCKABLE = entity -> entity instanceof EntityItem
        || entity instanceof EntityLootBall;

    public BlackHoleBand() {
        super("black_hole");
        this.setNoRepair();
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            changeMode(player, stack);
        }

        return stack;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int par4, boolean par5) {
        if (stack.getItemDamage() != 1 || !(entity instanceof EntityPlayer)) {
            return;
        }

        EntityPlayer player = (EntityPlayer) entity;
        AxisAlignedBB bBox = player.boundingBox.expand(7, 7, 7);
        List<Entity> list = world.selectEntitiesWithinAABB(Entity.class, bBox, SUCKABLE);

        for (Entity e : list) {
            // Items are only pulled if they fit into the inventory, loot balls always.
            if (e instanceof EntityLootBall
                || ItemHelper.hasSpace(player.inventory.mainInventory, ((EntityItem) e).getEntityItem())) {
                WorldHelper.gravitateEntityTowards(e, player.posX, player.posY, player.posZ);
            }
        }
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public BaubleType getBaubleType(ItemStack itemstack) {
        return BaubleType.RING;
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public void onWornTick(ItemStack stack, EntityLivingBase player) {
        this.onUpdate(stack, player.worldObj, player, 0, false);
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public void onEquipped(ItemStack itemstack, EntityLivingBase player) {}

    @Override
    @Optional.Method(modid = "Baubles")
    public void onUnequipped(ItemStack itemstack, EntityLivingBase player) {}

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canEquip(ItemStack itemstack, EntityLivingBase player) {
        return true;
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canUnequip(ItemStack itemstack, EntityLivingBase player) {
        return true;
    }

    @Override
    public void updateInPedestal(World world, int x, int y, int z) {
        DMPedestalTile tile = ((DMPedestalTile) world.getTileEntity(x, y, z));
        if (tile != null) {
            List<EntityItem> list = world.getEntitiesWithinAABB(EntityItem.class, tile.getEffectBounds());
            for (EntityItem item : list) {
                WorldHelper.gravitateEntityTowards(item, x + 0.5, y + 0.5, z + 0.5);
                if (!world.isRemote && item.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) < 1.21 && !item.isDead) {
                    suckDumpItem(item, tile);
                }
            }
        }
    }

    private void suckDumpItem(EntityItem item, DMPedestalTile tile) {
        List<TileEntity> list = WorldHelper.getAdjacentTileEntities(tile.getWorldObj(), tile);
        for (TileEntity tileEntity : list) {
            if (tileEntity instanceof IInventory) {
                IInventory inv = ((IInventory) tileEntity);
                ItemStack result = ItemHelper.pushStackInInv(inv, item.getEntityItem());
                if (result != null) {
                    item.setEntityItemStack(result);
                } else {
                    item.setDead();
                    break;
                }
            }
        }
    }

    @Override
    public List<String> getPedestalDescription() {
        return Lists.newArrayList(
            EnumChatFormatting.BLUE + StatCollector.translateToLocal("pe.bhb.pedestal1"),
            EnumChatFormatting.BLUE + StatCollector.translateToLocal("pe.bhb.pedestal2"));
    }

    @Override
    public void updateInAlchChest(World world, int x, int y, int z, ItemStack stack) {
        AlchChestTile tile = ((AlchChestTile) world.getTileEntity(x, y, z));
        if (stack.getItemDamage() == 1) {
            AxisAlignedBB aabb = AxisAlignedBB.getBoundingBox(
                tile.xCoord - 5,
                tile.yCoord - 5,
                tile.zCoord - 5,
                tile.xCoord + 5,
                tile.yCoord + 5,
                tile.zCoord + 5);
            double centeredX = tile.xCoord + 0.5;
            double centeredY = tile.yCoord + 0.5;
            double centeredZ = tile.zCoord + 0.5;

            List<Entity> list = tile.getWorldObj()
                .selectEntitiesWithinAABB(Entity.class, aabb, SUCKABLE);
            // Loot balls are put into the chest after all items, as when they were searched for separately.
            List<EntityLootBall> balls = null;

            for (Entity entity : list) {
                if (entity instanceof EntityLootBall) {
                    if (balls == null) {
                        balls = new ArrayList<>();
                    }
                    balls.add((EntityLootBall) entity);
                    continue;
                }

                EntityItem e = (EntityItem) entity;
                WorldHelper.gravitateEntityTowards(e, centeredX, centeredY, centeredZ);
                if (!e.worldObj.isRemote && !e.isDead && e.getDistanceSq(centeredX, centeredY, centeredZ) < 1.21) {
                    ItemStack result = ItemHelper.pushStackInInv(tile, e.getEntityItem());
                    if (result != null) {
                        e.setEntityItemStack(result);
                    } else {
                        e.setDead();
                    }
                }
            }

            if (balls != null) {
                for (EntityLootBall e : balls) {
                    WorldHelper.gravitateEntityTowards(e, centeredX, centeredY, centeredZ);
                    if (!e.worldObj.isRemote && !e.isDead && e.getDistanceSq(centeredX, centeredY, centeredZ) < 1.21) {
                        ItemHelper.pushLootBallInInv(tile, e);
                    }
                }
            }
        }
    }

    @Override
    public boolean updateInAlchBag(ItemStack[] inv, EntityPlayer player, ItemStack stack) {
        if (stack.getItemDamage() == 1) {

            List<Entity> list = player.worldObj
                .selectEntitiesWithinAABB(Entity.class, player.boundingBox.expand(5, 5, 5), SUCKABLE);

            for (Entity e : list) {
                WorldHelper.gravitateEntityTowards(e, player.posX, player.posY, player.posZ);
            }
        }
        return false;
    }
}
