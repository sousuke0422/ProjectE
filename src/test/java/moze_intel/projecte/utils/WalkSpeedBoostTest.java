package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import moze_intel.projecte.utils.WalkSpeedBoost.Action;

class WalkSpeedBoostTest {

    private static final float DEFAULT = Constants.PLAYER_WALK_SPEED;
    private static final float BOOST = WalkSpeedBoost.BOOST_SPEED;

    /** A player as WalkSpeedBoosts sees it: the walk speed and the remembered pre-boost speed, if any. */
    private static final class Player {

        float speed = DEFAULT;
        boolean applied;
        float remembered;
        int writes;

        Action tick(boolean wanted) {
            Action action = WalkSpeedBoost.decide(wanted, applied, speed);
            switch (action) {
                case APPLY:
                    remembered = speed;
                    applied = true;
                    speed = BOOST;
                    writes++;
                    break;
                case RESTORE:
                    speed = WalkSpeedBoost.restoreSpeed(remembered);
                    applied = false;
                    writes++;
                    break;
                case FORGET:
                    applied = false;
                    break;
                default:
                    break;
            }
            return action;
        }
    }

    @Test
    void boostIsAppliedOnceAndKeptWithoutFurtherWrites() {
        Player player = new Player();
        assertEquals(Action.APPLY, player.tick(true));
        for (int i = 0; i < 20; i++) {
            assertEquals(Action.NONE, player.tick(true));
        }
        assertEquals(BOOST, player.speed);
        assertEquals(1, player.writes);
    }

    @Test
    void boostIsRemovedOnceNothingWantsIt() {
        Player player = new Player();
        player.tick(true);
        assertEquals(Action.RESTORE, player.tick(false));
        assertEquals(DEFAULT, player.speed);
        assertFalse(player.applied);
        assertEquals(Action.NONE, player.tick(false));
        assertEquals(2, player.writes);
    }

    @Test
    void unboostedPlayerIsNeverTouched() {
        Player player = new Player();
        player.speed = 0.17F;
        for (int i = 0; i < 20; i++) {
            assertEquals(Action.NONE, player.tick(false));
        }
        assertEquals(0.17F, player.speed);
        assertEquals(0, player.writes);
    }

    @Test
    void foreignSpeedBelowTheBoostComesBackAfterTheBoost() {
        Player player = new Player();
        player.speed = 0.17F;
        player.tick(true);
        assertEquals(BOOST, player.speed);
        player.tick(false);
        assertEquals(0.17F, player.speed);
    }

    @Test
    void foreignSpeedAtOrAboveTheBoostIsNotOurs() {
        for (float foreign : new float[] { BOOST, 0.4F }) {
            Player player = new Player();
            player.speed = foreign;
            assertEquals(Action.NONE, player.tick(true));
            assertFalse(player.applied);
            assertEquals(Action.NONE, player.tick(false));
            assertEquals(foreign, player.speed);
            assertEquals(0, player.writes);
        }
    }

    @Test
    void speedRaisedBySomebodyElseDuringTheBoostIsKept() {
        Player player = new Player();
        player.tick(true);
        player.speed = 0.4F;
        assertEquals(Action.FORGET, player.tick(true));
        assertEquals(Action.NONE, player.tick(false));
        assertEquals(0.4F, player.speed);
    }

    @Test
    void speedChangedBySomebodyElseAfterTheBoostEndedIsKept() {
        for (float foreign : new float[] { 0.05F, DEFAULT, 0.4F }) {
            Player player = new Player();
            player.speed = 0.17F;
            player.tick(true);
            player.speed = foreign;
            assertEquals(Action.FORGET, player.tick(false));
            assertEquals(foreign, player.speed);
            assertFalse(player.applied);
        }
    }

    @Test
    void speedLoweredBySomebodyElseDuringTheBoostBecomesTheOneToRestore() {
        Player player = new Player();
        player.tick(true);
        player.speed = 0.05F;
        assertEquals(Action.APPLY, player.tick(true));
        assertEquals(BOOST, player.speed);
        assertEquals(Action.RESTORE, player.tick(false));
        assertEquals(0.05F, player.speed);
    }

    @Test
    void boostSurvivingASaveIsUndoneWithoutAnAmulet() {
        // Logged out (or crashed) while boosted: speed and record come back together, no amulet needed to undo
        Player player = new Player();
        player.speed = BOOST;
        player.applied = true;
        player.remembered = DEFAULT;
        assertEquals(Action.RESTORE, player.tick(false));
        assertEquals(DEFAULT, player.speed);
    }

    @Test
    void replacedPlayerEntityStartsClean() {
        // Respawn: fresh abilities and no record
        Player player = new Player();
        assertEquals(Action.NONE, player.tick(false));
        assertEquals(DEFAULT, player.speed);
    }

    @Test
    void restoreSpeedFallsBackToTheDefaultForValuesThatCannotBePreBoostSpeeds() {
        assertEquals(0.17F, WalkSpeedBoost.restoreSpeed(0.17F));
        assertEquals(0.0F, WalkSpeedBoost.restoreSpeed(0.0F));
        assertEquals(DEFAULT, WalkSpeedBoost.restoreSpeed(BOOST));
        assertEquals(DEFAULT, WalkSpeedBoost.restoreSpeed(1.0F));
        assertEquals(DEFAULT, WalkSpeedBoost.restoreSpeed(-0.1F));
        assertEquals(DEFAULT, WalkSpeedBoost.restoreSpeed(Float.NaN));
        assertTrue(WalkSpeedBoost.restoreSpeed(DEFAULT) < BOOST);
    }
}
