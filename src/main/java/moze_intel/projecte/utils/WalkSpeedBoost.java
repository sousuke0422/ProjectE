package moze_intel.projecte.utils;

/**
 * Decides what to do with a player's walk speed for the liquid walking boost of the amulets. Free of Minecraft classes
 * so it can be unit tested; {@link moze_intel.projecte.handlers.WalkSpeedBoosts} applies the result.
 * <p>
 * The boost is owned: it is only undone when we applied it and the speed still is the one we set, so walk speeds set by
 * other mods or items are left alone.
 */
public final class WalkSpeedBoost {

    /** Walk speed while walking on the liquid of an amulet. */
    public static final float BOOST_SPEED = 0.25F;

    public enum Action {
        /** Leave the walk speed and the ownership record as they are. */
        NONE,
        /** Remember the current walk speed, then set {@link #BOOST_SPEED}. */
        APPLY,
        /** Set the remembered walk speed again and drop the ownership record. */
        RESTORE,
        /** Somebody else changed the walk speed since we boosted it: drop the ownership record, keep the speed. */
        FORGET
    }

    private WalkSpeedBoost() {}

    /**
     * @param wanted  Whether at least one amulet currently asks for the boost
     * @param applied Whether we boosted this player and have not undone or forgotten it yet
     * @param current The player's current walk speed
     */
    public static Action decide(boolean wanted, boolean applied, float current) {
        if (wanted) {
            if (current < BOOST_SPEED) {
                // Also taken while applied: somebody lowered the speed under us, their value is the one to restore.
                return Action.APPLY;
            }
            return applied && current != BOOST_SPEED ? Action.FORGET : Action.NONE;
        }

        if (!applied) {
            return Action.NONE;
        }
        return current == BOOST_SPEED ? Action.RESTORE : Action.FORGET;
    }

    /**
     * @param remembered The walk speed remembered when the boost was applied
     * @return The walk speed to go back to; the default one if the remembered value cannot be a pre-boost speed
     */
    public static float restoreSpeed(float remembered) {
        return remembered >= 0.0F && remembered < BOOST_SPEED ? remembered : Constants.PLAYER_WALK_SPEED;
    }
}
