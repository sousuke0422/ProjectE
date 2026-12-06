package moze_intel.projecte.utils;

import java.lang.reflect.Field;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.entity.projectile.EntityArrow;

import cpw.mods.fml.relauncher.ReflectionHelper.UnableToAccessFieldException;

/**
 * Helper class for anything that is accessed using reflection. Should only be accessed from other utils. Notice: Please
 * try to keep methods tidy and alphabetically ordered. Thanks!
 */
public final class ReflectionHelper {

    // Mappings. Be sure to have MCP, obf, and SRG name. Not sure if obf name is necessary but doesn't hurt to have it.
    private static final String[] arrowInGroundNames = new String[] { "inGround", "i", "field_70254_i" };
    private static final String[] entityFireImmuneNames = new String[] { "isImmuneToFire", "ae", "field_70178_ae" };
    private static final String[] playerCapaWalkSpeedNames = new String[] { "walkSpeed", "g", "field_75097_g" };

    // Resolved on first use and kept, so the name lookup runs once per field instead of once per call.
    // A failed lookup is not remembered: every call fails the same way.
    private static volatile Field arrowInGroundField;
    private static volatile Field entityFireImmuneField;
    private static volatile Field playerCapaWalkSpeedField;

    protected static boolean getArrowInGround(EntityArrow instance) {
        try {
            Field field = arrowInGroundField;
            if (field == null) {
                field = cpw.mods.fml.relauncher.ReflectionHelper.findField(EntityArrow.class, arrowInGroundNames);
                arrowInGroundField = field;
            }
            return field.getBoolean(instance);
        } catch (Exception e) {
            throw new UnableToAccessFieldException(arrowInGroundNames, e);
        }
    }

    protected static void setEntityFireImmunity(Entity instance, boolean value) {
        try {
            Field field = entityFireImmuneField;
            if (field == null) {
                field = cpw.mods.fml.relauncher.ReflectionHelper.findField(Entity.class, entityFireImmuneNames);
                entityFireImmuneField = field;
            }
            field.setBoolean(instance, value);
        } catch (Exception e) {
            throw new UnableToAccessFieldException(entityFireImmuneNames, e);
        }
    }

    protected static void setPlayerCapabilityWalkspeed(PlayerCapabilities instance, float value) {
        try {
            Field field = playerCapaWalkSpeedField;
            if (field == null) {
                field = cpw.mods.fml.relauncher.ReflectionHelper
                    .findField(PlayerCapabilities.class, playerCapaWalkSpeedNames);
                playerCapaWalkSpeedField = field;
            }
            field.setFloat(instance, value);
        } catch (Exception e) {
            throw new UnableToAccessFieldException(playerCapaWalkSpeedNames, e);
        }
    }
}
