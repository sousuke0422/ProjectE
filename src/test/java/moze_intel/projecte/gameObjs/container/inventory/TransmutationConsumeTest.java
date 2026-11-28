package moze_intel.projecte.gameObjs.container.inventory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TransmutationConsumeTest {

    @Test
    void acceptsItemWithEmc() {
        assertTrue(TransmutationConsume.accepts(true, false));
    }

    @Test
    void acceptsTome() {
        assertTrue(TransmutationConsume.accepts(false, true));
    }

    @Test
    void acceptsTomeWithEmc() {
        assertTrue(TransmutationConsume.accepts(true, true));
    }

    @Test
    void refusesItemWithoutEmc() {
        assertFalse(TransmutationConsume.accepts(false, false));
    }
}
