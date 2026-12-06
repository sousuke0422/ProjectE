package moze_intel.projecte.handlers;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import moze_intel.projecte.gameObjs.items.IWalkSpeedBooster;
import moze_intel.projecte.utils.PlayerHelper;
import moze_intel.projecte.utils.WalkSpeedBoost;

/**
 * Applies the walk speed boost of the liquid walking amulets once per player and tick, for all amulets together, so
 * that two amulets cannot fight over the speed and a boost is undone only by the code that applied it.
 * <p>
 * The only per-player state is the walk speed from before the boost. It lives in the player's entity data, next to the
 * boosted speed that vanilla saves with the player abilities: both survive a logout or a crash together and both are
 * dropped together when the player entity is replaced on respawn, so there is nothing to clean up.
 */
public final class WalkSpeedBoosts {

    /** Entity data key holding the walk speed from before the boost; present while the boost is ours. */
    private static final String PREVIOUS_SPEED_KEY = "projecte_walk_speed_before_boost";

    private WalkSpeedBoosts() {}

    public static void update(EntityPlayerMP player) {
        NBTTagCompound data = player.getEntityData();
        boolean applied = data.hasKey(PREVIOUS_SPEED_KEY);
        float current = player.capabilities.getWalkSpeed();

        // Without a boost of ours to undo, a speed that is high enough already needs no inventory scan
        if (!applied && current >= WalkSpeedBoost.BOOST_SPEED) {
            return;
        }

        switch (WalkSpeedBoost.decide(wantsBoost(player), applied, current)) {
            case APPLY:
                data.setFloat(PREVIOUS_SPEED_KEY, current);
                PlayerHelper.setPlayerWalkSpeed(player, WalkSpeedBoost.BOOST_SPEED);
                break;
            case RESTORE:
                PlayerHelper.setPlayerWalkSpeed(player, WalkSpeedBoost.restoreSpeed(data.getFloat(PREVIOUS_SPEED_KEY)));
                data.removeTag(PREVIOUS_SPEED_KEY);
                break;
            case FORGET:
                data.removeTag(PREVIOUS_SPEED_KEY);
                break;
            default:
                break;
        }
    }

    private static boolean wantsBoost(EntityPlayerMP player) {
        for (int i = 0; i <= 8; i++) {
            if (wantsBoost(player.inventory.mainInventory[i], player)) {
                return true;
            }
        }

        IInventory baubles = PlayerHelper.getBaubles(player);
        if (baubles != null) {
            for (int i = 0; i < baubles.getSizeInventory(); i++) {
                if (wantsBoost(baubles.getStackInSlot(i), player)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean wantsBoost(ItemStack stack, EntityPlayerMP player) {
        return stack != null && stack.getItem() instanceof IWalkSpeedBooster
            && ((IWalkSpeedBooster) stack.getItem()).wantsWalkSpeedBoost(stack, player);
    }
}
