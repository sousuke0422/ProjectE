package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.block.Block;

import org.junit.jupiter.api.Test;

class MetaBlockHashTest {

    @Test
    void hashIgnoresMetaSoEqualBlocksShareABucket() {
        // equals accepts different metas with the same dropped damage, so the hash may only depend on the block
        assertEquals(new MetaBlock((Block) null, 0).hashCode(), new MetaBlock((Block) null, 7).hashCode());
    }

    @Test
    void nullBlockHashesWithoutThrowing() {
        assertEquals(0, new MetaBlock((Block) null).hashCode());
    }
}
