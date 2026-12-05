package moze_intel.projecte.gameObjs.items.rings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VoidRingCooldownTest {

    @Test
    void countsDownToZeroAfterTeleport() {
        byte cooldown = VoidRingCooldown.AFTER_TELEPORT;

        for (int tick = 0; tick < 9; tick++) {
            cooldown = VoidRingCooldown.afterTick(cooldown, true);
            assertTrue(VoidRingCooldown.blocksTeleport(cooldown), "still blocked after tick " + (tick + 1));
        }

        cooldown = VoidRingCooldown.afterTick(cooldown, true);
        assertEquals(0, cooldown);
        assertFalse(VoidRingCooldown.blocksTeleport(cooldown));
    }

    @Test
    void staysAtZeroOnceRunOut() {
        byte cooldown = 0;

        for (int tick = 0; tick < 1000; tick++) {
            cooldown = VoidRingCooldown.afterTick(cooldown, true);
            assertEquals(0, cooldown);
        }
    }

    @Test
    void leavesNegativeValuesOfOldRingsAlone() {
        assertEquals(-57, VoidRingCooldown.afterTick((byte) -57, true));
        assertEquals(Byte.MIN_VALUE, VoidRingCooldown.afterTick(Byte.MIN_VALUE, true));
        assertFalse(VoidRingCooldown.blocksTeleport(Byte.MIN_VALUE));
    }

    @Test
    void countsDownWrappedValuesOfOldRings() {
        assertEquals(126, VoidRingCooldown.afterTick(Byte.MAX_VALUE, true));
    }

    @Test
    void oldBehaviourMatchesStopAtZeroWhilePositive() {
        for (int value = 1; value <= Byte.MAX_VALUE; value++) {
            assertEquals(
                VoidRingCooldown.afterTick((byte) value, true),
                VoidRingCooldown.afterTick((byte) value, false));
        }
    }

    @Test
    void oldBehaviourWrapsAndBlocksAgain() {
        assertEquals(-1, VoidRingCooldown.afterTick((byte) 0, false));
        assertEquals(Byte.MAX_VALUE, VoidRingCooldown.afterTick(Byte.MIN_VALUE, false));

        // One full cycle of the old behaviour: 256 ticks, 127 of them with the teleport blocked.
        byte cooldown = 0;
        int blocked = 0;
        int ticks = 0;

        do {
            cooldown = VoidRingCooldown.afterTick(cooldown, false);
            ticks++;
            if (VoidRingCooldown.blocksTeleport(cooldown)) {
                blocked++;
            }
        } while (cooldown != 0);

        assertEquals(256, ticks);
        assertEquals(127, blocked);
    }
}
