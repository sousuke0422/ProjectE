package moze_intel.projecte.gameObjs.items;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.item.IAlchBagItem;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.gameObjs.container.AlchBagContainer;
import moze_intel.projecte.gameObjs.container.AlchBagInventory;
import moze_intel.projecte.playerData.AlchemicalBags;
import moze_intel.projecte.utils.AchievementHandler;
import moze_intel.projecte.utils.Constants;

public class AlchemicalBag extends ItemPE {

    private final String[] colors = new String[] { "white", "orange", "magenta", "lightBlue", "yellow", "lime", "pink",
        "gray", "silver", "cyan", "purple", "blue", "brown", "green", "red", "black" };

    // MC Lang files have these unlocalized names mapped to raw color names
    private final String[] unlocalizedColors = new String[] { "item.fireworksCharge.white",
        "item.fireworksCharge.orange", "item.fireworksCharge.magenta", "item.fireworksCharge.lightBlue",
        "item.fireworksCharge.yellow", "item.fireworksCharge.lime", "item.fireworksCharge.pink",
        "item.fireworksCharge.gray", "item.fireworksCharge.silver", "item.fireworksCharge.cyan",
        "item.fireworksCharge.purple", "item.fireworksCharge.blue", "item.fireworksCharge.brown",
        "item.fireworksCharge.green", "item.fireworksCharge.red", "item.fireworksCharge.black" };

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public AlchemicalBag() {
        this.setUnlocalizedName("alchemical_bag");
        this.hasSubtypes = true;
        this.setMaxStackSize(1);
        this.setMaxDamage(0);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            player.openGui(
                PECore.instance,
                Constants.ALCH_BAG_GUI,
                world,
                (int) player.posX,
                (int) player.posY,
                (int) player.posZ);
        }

        return stack;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int par4, boolean par5) {
        if (!(entity instanceof EntityPlayer)) {
            return;
        }

        EntityPlayer player = (EntityPlayer) entity;
        byte color = (byte) stack.getItemDamage();
        AlchBagInventory openBag = player.openContainer instanceof AlchBagContainer
            ? ((AlchBagContainer) player.openContainer).inventory
            : null;
        // Every carried bag gets this call, but each color's inventory must only be ticked once.
        BagTicking.Target target = BagTicking.decide(
            isFirstBagOfColor(player, stack, color),
            openBag != null,
            openBag != null ? openBag.getBagColor() : 0,
            color);

        if (target == BagTicking.Target.NONE) {
            return;
        }

        if (target == BagTicking.Target.OPEN_CONTAINER) {
            ItemStack[] openContainerInv = openBag.getInventory();
            for (int i = 0; i < openContainerInv.length; i++) // Do not use foreach - to avoid desync
            {
                ItemStack current = openContainerInv[i];
                if (current != null && current.getItem() instanceof IAlchBagItem) {
                    ((IAlchBagItem) current.getItem()).updateInAlchBag(openContainerInv, player, current);
                }
            }
            // Do not AlchemicalBags.set/syncPartial here - vanilla handles it because it's the open container
        } else {
            // The stored array itself, not a copy: this runs every tick for every bag color carried, and whatever
            // the items change is written straight into the bag, so there is nothing to write back. This is never
            // the color of an open bag GUI, which works on its own copy.
            ItemStack[] inv = AlchemicalBags.getLive(player, color);
            boolean hasChanged = false;
            for (int i = 0; i < inv.length; i++) // Do not use foreach - to avoid desync
            {
                ItemStack current = inv[i];
                if (current != null && current.getItem() instanceof IAlchBagItem) {
                    hasChanged |= ((IAlchBagItem) current.getItem()).updateInAlchBag(inv, player, current);
                }
            }

            if (!player.worldObj.isRemote) {
                // Also sends what item pickups put into the bag since the last tick.
                hasChanged |= AlchemicalBags.pollSyncNeeded(player, stack.getItemDamage());

                if (hasChanged) {
                    AlchemicalBags.syncPartial(player, stack.getItemDamage());
                }
            }
        }
    }

    /**
     * @return Whether {@code stack} is the first bag of its color in the player's main inventory. All bags of a color
     *         share one inventory, so only that bag ticks it. A bag that is ticked from somewhere else (not in the
     *         main inventory) counts as first only if the main inventory holds no bag of its color.
     */
    private static boolean isFirstBagOfColor(EntityPlayer player, ItemStack stack, byte color) {
        for (ItemStack other : player.inventory.mainInventory) {
            if (other != null && other.getItem() == stack.getItem() && (byte) other.getItemDamage() == color) {
                return other == stack;
            }
        }

        return true;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 1;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        String name = super.getItemStackDisplayName(stack);
        int i = stack.getItemDamage();

        if (stack.getItemDamage() > 15) {
            return name + " (" + StatCollector.translateToLocal("pe.debug.metainvalid.name") + ")";
        }

        String color = " (" + StatCollector.translateToLocal(unlocalizedColors[i]) + ")";
        return name + color;
    }

    @Override
    public void onCreated(ItemStack stack, World world, EntityPlayer player) {
        super.onCreated(stack, world, player);

        if (!world.isRemote) {
            player.addStat(AchievementHandler.ALCH_BAG, 1);
        }
    }

    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs cTab, List list) {
        for (int i = 0; i < 16; ++i) list.add(new ItemStack(item, 1, i));
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int par1) {
        return icons[MathHelper.clamp_int(par1, 0, 15)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        icons = new IIcon[16];

        for (int i = 0; i < 16; i++) {
            icons[i] = register.registerIcon(this.getTexture("alchemy_bags", colors[i]));
        }
    }

    public static ItemStack getFirstBagWithSuctionItem(EntityPlayer player, ItemStack[] inventory) {
        for (ItemStack stack : inventory) {
            if (stack == null) {
                continue;
            }

            if (stack.getItem() == ObjHandler.alchBag) {
                // Read only, so the stored array can be scanned without copying it.
                if (containsSuctionItem(AlchemicalBags.getLive(player, ((byte) stack.getItemDamage())))) {
                    return stack;
                }
            }
        }

        return null;
    }

    /**
     * @return Whether the bag holds an active Black Hole Band or Void Ring.
     */
    private static boolean containsSuctionItem(ItemStack[] inv) {
        for (ItemStack stack : inv) {
            if (stack != null && stack.getItemDamage() == 1
                && (stack.getItem() == ObjHandler.blackHole || stack.getItem() == ObjHandler.voidRing)) {
                return true;
            }
        }

        return false;
    }
}
