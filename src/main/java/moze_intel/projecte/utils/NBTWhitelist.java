package moze_intel.projecte.utils;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import moze_intel.projecte.emc.SimpleStack;

public final class NBTWhitelist {

    // Every entry has quantity 1 and wildcard damage, so SimpleStack.equals is consistent with its id-only hashCode
    // within this set.
    private static final Set<SimpleStack> WHITELIST = new HashSet<>();

    public static boolean register(ItemStack stack) {
        return registerKey(new SimpleStack(stack));
    }

    public static boolean shouldDupeWithNBT(ItemStack stack) {
        return containsKey(new SimpleStack(stack));
    }

    /**
     * Registers the item of the given stack, whatever its quantity and damage.
     */
    static boolean registerKey(SimpleStack s) {
        if (!s.isValid()) {
            return false;
        }

        return WHITELIST.add(toKey(s));
    }

    /**
     * The whitelist is per item: neither the damage nor the quantity of the queried stack matters.
     */
    static boolean containsKey(SimpleStack s) {
        if (!s.isValid()) {
            return false;
        }

        return WHITELIST.contains(toKey(s));
    }

    // SimpleStack.equals compares the quantity even for wildcard damage, so both entries and queries are normalised
    // to quantity 1. Without that a stack of any other size would never match its entry.
    private static SimpleStack toKey(SimpleStack s) {
        return new SimpleStack(s.id, 1, OreDictionary.WILDCARD_VALUE);
    }
}
