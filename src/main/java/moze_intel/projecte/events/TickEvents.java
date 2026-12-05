package moze_intel.projecte.events;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import moze_intel.projecte.handlers.EmcSyncThrottler;
import moze_intel.projecte.handlers.PlayerChecks;
import moze_intel.projecte.handlers.PlayerTimers;
import moze_intel.projecte.handlers.WalkSpeedBoosts;

public class TickEvents {

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            PlayerTimers.update();
            EmcSyncThrottler.tick();
        }
    }

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.side == Side.SERVER) {
            PlayerChecks.update(((EntityPlayerMP) event.player));
            WalkSpeedBoosts.update(((EntityPlayerMP) event.player));
        }
    }
}
