package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import moze_intel.projecte.emc.SimpleStack;

/**
 * The whitelist is static, so every test uses item ids of its own.
 */
class NBTWhitelistTest {

    @Test
    void lookupIgnoresQuantityOfQueriedStack() {
        assertTrue(NBTWhitelist.registerKey(new SimpleStack(31001, 1, 0)));

        assertTrue(NBTWhitelist.containsKey(new SimpleStack(31001, 1, 0)));
        assertTrue(NBTWhitelist.containsKey(new SimpleStack(31001, 0, 0)));
        assertTrue(NBTWhitelist.containsKey(new SimpleStack(31001, 2, 0)));
        assertTrue(NBTWhitelist.containsKey(new SimpleStack(31001, 64, 0)));
    }

    @Test
    void lookupIgnoresDamageOfQueriedStack() {
        assertTrue(NBTWhitelist.registerKey(new SimpleStack(31002, 1, 3)));

        assertTrue(NBTWhitelist.containsKey(new SimpleStack(31002, 1, 0)));
        assertTrue(NBTWhitelist.containsKey(new SimpleStack(31002, 1, 3)));
        assertTrue(NBTWhitelist.containsKey(new SimpleStack(31002, 5, Short.MAX_VALUE)));
    }

    @Test
    void registrationIgnoresQuantityOfRegisteredStack() {
        assertTrue(NBTWhitelist.registerKey(new SimpleStack(31003, 16, 0)));

        assertTrue(NBTWhitelist.containsKey(new SimpleStack(31003, 1, 0)));
        assertFalse(NBTWhitelist.registerKey(new SimpleStack(31003, 1, 0)));
        assertFalse(NBTWhitelist.registerKey(new SimpleStack(31003, 64, 7)));
    }

    @Test
    void registrationDoesNotModifyTheGivenStack() {
        SimpleStack given = new SimpleStack(31004, 16, 5);
        assertTrue(NBTWhitelist.registerKey(given));

        assertTrue(given.qnty == 16 && given.damage == 5);
    }

    @Test
    void unregisteredAndInvalidStacksDoNotMatch() {
        assertFalse(NBTWhitelist.containsKey(new SimpleStack(31005, 1, 0)));
        assertFalse(NBTWhitelist.registerKey(new SimpleStack(-1, 1, 0)));
        assertFalse(NBTWhitelist.containsKey(new SimpleStack(-1, 1, 0)));
    }
}
