package moze_intel.projecte.gameObjs.items;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/**
 * Internal interface for WalkSpeedBoosts.
 */
public interface IWalkSpeedBooster {

    /**
     * @return If this stack, held in the hotbar or worn as a bauble, currently wants the bearer's walk speed boosted
     */
    boolean wantsWalkSpeedBoost(ItemStack stack, EntityPlayer player);
}
