package moze_intel.projecte.handlers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class PlayerChecksTest {

    @Test
    void fueledRingsContributeOneFlightPermissionForTheCurrentTick() {
        UUID player = UUID.randomUUID();
        UUID playerWithoutFuel = UUID.randomUUID();

        PlayerChecks.recordFueledSwrg(player);
        PlayerChecks.recordFueledSwrg(player);

        assertFalse(PlayerChecks.consumeFueledSwrg(playerWithoutFuel));
        assertTrue(PlayerChecks.consumeFueledSwrg(player));
        assertFalse(PlayerChecks.consumeFueledSwrg(player));
    }
}
