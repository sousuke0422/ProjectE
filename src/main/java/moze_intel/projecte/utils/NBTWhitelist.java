package moze_intel.projecte.utils;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import moze_intel.projecte.emc.SimpleStack;

public final class NBTWhitelist {

    // Every entry has quantity 1 and wildcard damage, so SimpleStack.equals is consistent with its id-only hashCode
    // within this set and lookups give the same results as the former linear list search.
    private static final Set<SimpleStack> WHITELIST = new HashSet<>();

    public static boolean register(ItemStack stack) {
        SimpleStack s = new SimpleStack(stack);

        if (!s.isValid()) {
            return false;
        }

        s.qnty = 1;
        s.damage = OreDictionary.WILDCARD_VALUE;

        return WHITELIST.add(s);
    }

    public static boolean shouldDupeWithNBT(ItemStack stack) {
        SimpleStack s = new SimpleStack(stack);

        if (!s.isValid()) {
            return false;
        }

        return WHITELIST.contains(s);
    }
}
