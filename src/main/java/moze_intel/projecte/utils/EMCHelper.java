package moze_intel.projecte.utils;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.google.common.collect.Maps;

import moze_intel.projecte.api.item.IItemEmc;
import moze_intel.projecte.emc.EMCMapper;
import moze_intel.projecte.emc.FuelMapper;
import moze_intel.projecte.emc.SimpleStack;

/**
 * Helper class for EMC. Notice: Please try to keep methods tidy and alphabetically ordered. Thanks!
 */
public final class EMCHelper {

    /**
     * Consumes EMC from fuel items or Klein Stars Any extra EMC is discarded !!! To retain remainder EMC use
     * ItemPE.consumeFuel()
     */
    public static double consumePlayerFuel(EntityPlayer player, double minFuel) {
        if (player.capabilities.isCreativeMode) {
            return minFuel;
        }

        IInventory inv = player.inventory;
        LinkedHashMap<Integer, Integer> map = Maps.newLinkedHashMap();
        boolean metRequirement = false;
        long emcConsumed = 0;

        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);

            if (stack == null) {
                continue;
            } else if (stack.getItem() instanceof IItemEmc) {
                IItemEmc itemEmc = ((IItemEmc) stack.getItem());
                if (itemEmc.getStoredEmc(stack) >= minFuel) {
                    itemEmc.extractEmc(stack, minFuel);
                    player.inventoryContainer.detectAndSendChanges();
                    return minFuel;
                }
            } else if (!metRequirement) {
                if (FuelMapper.isStackFuel(stack)) {
                    long emc = getEmcValue(stack);
                    int toRemove = (int) Math.ceil((minFuel - emcConsumed) / emc);

                    if (stack.stackSize >= toRemove) {
                        map.put(i, toRemove);
                        emcConsumed += emc * toRemove;
                        metRequirement = true;
                    } else {
                        map.put(i, stack.stackSize);
                        emcConsumed += emc * stack.stackSize;

                        if (emcConsumed >= minFuel) {
                            metRequirement = true;
                        }
                    }

                }
            }
        }

        if (metRequirement) {
            for (Map.Entry<Integer, Integer> entry : map.entrySet()) {
                inv.decrStackSize(entry.getKey(), entry.getValue());
            }

            player.inventoryContainer.detectAndSendChanges();
            return emcConsumed;
        }

        return -1;
    }

    public static boolean doesBlockHaveEmc(Block block) {
        if (block == null) {
            return false;
        }

        return doesItemHaveEmc(new ItemStack(block));
    }

    public static boolean doesItemHaveEmc(ItemStack stack) {
        if (stack == null) {
            return false;
        }

        SimpleStack iStack = new SimpleStack(stack);

        if (!iStack.isValid()) {
            return false;
        }

        iStack.qnty = 1;

        if (!stack.getHasSubtypes() && stack.getMaxDamage() != 0) {
            iStack.damage = 0;
        }

        return EMCMapper.emc.containsKey(iStack);
    }

    public static boolean doesItemHaveEmc(Item item) {
        if (item == null) {
            return false;
        }

        return doesItemHaveEmc(new ItemStack(item));
    }

    public static long getEmcValue(Block Block) {
        SimpleStack stack = new SimpleStack(new ItemStack(Block));

        if (stack.isValid() && EMCMapper.mapContains(stack)) {
            return EMCMapper.getEmcValue(stack);
        }

        return 0;
    }

    public static long getEmcValue(Item item) {
        SimpleStack stack = new SimpleStack(new ItemStack(item));

        if (stack.isValid() && EMCMapper.mapContains(stack)) {
            return EMCMapper.getEmcValue(stack);
        }

        return 0;
    }

    /**
     * Does not consider stack size
     */
    public static long getEmcValue(ItemStack stack) {
        if (stack == null) {
            return 0;
        }

        SimpleStack iStack = new SimpleStack(stack);

        if (!iStack.isValid()) {
            return 0;
        }

        iStack.qnty = 1;
        return getEmcValue(stack, iStack, EMCMapper.emc.get(iStack));
    }

    /**
     * Returns what {@link #getEmcValue(ItemStack)} returns when {@link #doesItemHaveEmc(ItemStack)} is true, and null
     * when it is false. Builds the lookup key once instead of once per call.
     */
    public static Long getEmcValueIfPresent(ItemStack stack) {
        if (stack == null) {
            return null;
        }

        SimpleStack iStack = new SimpleStack(stack);

        if (!iStack.isValid()) {
            return null;
        }

        iStack.qnty = 1;
        int damage = iStack.damage;

        if (damage != 0 && !stack.getHasSubtypes() && stack.getMaxDamage() != 0) {
            // doesItemHaveEmc looks at id:0 for damageable items while getEmcValue tries id:damage first, so both
            // lookups are needed here.
            iStack.damage = 0;

            if (!EMCMapper.emc.containsKey(iStack)) {
                return null;
            }

            iStack.damage = damage;
            return getEmcValue(stack, iStack, EMCMapper.emc.get(iStack));
        }

        // Both methods use the same key here. A second lookup is only needed to tell a missing key from a null value.
        Long baseEmc = EMCMapper.emc.get(iStack);

        if (baseEmc == null && !EMCMapper.emc.containsKey(iStack)) {
            return null;
        }

        return getEmcValue(stack, iStack, baseEmc);
    }

    /**
     * @param iStack  the lookup key of stack, with a quantity of 1
     * @param baseEmc the value mapped to iStack, or null
     */
    private static long getEmcValue(ItemStack stack, SimpleStack iStack, Long baseEmc) {
        if (baseEmc == null && !stack.getHasSubtypes() && stack.getMaxDamage() != 0) {
            // We don't have an emc value for id:metadata, so lets check if we have a value for id:0 and apply a damage
            // multiplier based on that emc value.
            iStack.damage = 0;
            baseEmc = EMCMapper.emc.get(iStack);

            if (baseEmc != null) {
                long emc = baseEmc.longValue();

                int relDamage = (stack.getMaxDamage() - stack.getItemDamage());

                if (relDamage <= 0) {
                    // Not Impossible. Don't use durability or enchants for emc calculation if this happens.
                    return emc;
                }

                long result = emc * relDamage;

                if (result <= 0) {
                    // Congratulations, big number is big.
                    return emc;
                }

                result /= stack.getMaxDamage();
                boolean positive = result > 0;
                result += getEnchantEmcBonus(stack);

                // If it was positive and then became negative that means it overflowed
                if (positive && result < 0) {
                    return emc;
                }

                positive = result > 0;

                result += getStoredEMCBonus(stack);

                // if (result > Constants.TILE_MAX_EMC) {
                if (positive && result < 0) {

                    return emc;
                }

                if (result <= 0) {
                    return 1;
                }

                return result;
            }
        } else if (baseEmc != null) {
            return baseEmc.longValue() + getEnchantEmcBonus(stack) + (long) getStoredEMCBonus(stack);
        }

        return 0;
    }

    public static int getEnchantEmcBonus(ItemStack stack) {
        if (stack == null || stack.stackTagCompound == null) {
            return 0;
        }

        int result = 0;

        Map<Integer, Integer> enchants = EnchantmentHelper.getEnchantments(stack);

        if (!enchants.isEmpty()) {
            for (Map.Entry<Integer, Integer> entry : enchants.entrySet()) {
                Enchantment ench = Enchantment.enchantmentsList[entry.getKey()];

                if (ench.getWeight() == 0) {
                    continue;
                }

                result += Constants.ENCH_EMC_BONUS / ench.getWeight() * entry.getValue();
            }
        }

        return result;
    }

    public static int getKleinStarMaxEmc(ItemStack stack) {
        return Constants.MAX_KLEIN_EMC[stack.getItemDamage()];
    }

    public static double getStoredEMCBonus(ItemStack stack) {
        if (stack.stackTagCompound != null && stack.stackTagCompound.hasKey("StoredEMC")) {
            return stack.stackTagCompound.getDouble("StoredEMC");
        }
        return 0;
    }

    public static long getEmcSellValue(ItemStack stack) {
        return getEmcSellValue(EMCHelper.getEmcValue(stack));
    }

    /**
     * @param emcValue the result of {@link #getEmcValue(ItemStack)}
     */
    public static long getEmcSellValue(long emcValue) {
        double originalValue = emcValue;

        if (originalValue == 0) {
            return 0;
        }

        long emc = (long) Math.floor(originalValue * EMCMapper.covalenceLoss);

        if (emc < 1) {
            emc = 1;
        }

        return emc;
    }

    public static String getEmcSellString(ItemStack stack, int stackSize) {
        if (EMCMapper.covalenceLoss == 1.0) {
            return " ";
        }

        long emc = EMCHelper.getEmcSellValue(stack);

        return " (" + Constants.EMC_FORMATTER.format((emc * stackSize)) + ")";
    }

    /**
     * @param emcValue the result of {@link #getEmcValue(ItemStack)} for the stack
     */
    public static String getEmcSellString(long emcValue, int stackSize) {
        if (EMCMapper.covalenceLoss == 1.0) {
            return " ";
        }

        long emc = EMCHelper.getEmcSellValue(emcValue);

        return " (" + Constants.EMC_FORMATTER.format((emc * stackSize)) + ")";
    }
}
