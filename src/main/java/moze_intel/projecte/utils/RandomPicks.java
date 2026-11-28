package moze_intel.projecte.utils;

import java.util.Random;

/**
 * How many positions a random ring effect touches per call. Kept free of game classes so it can be unit tested.
 */
public final class RandomPicks {

    /** The random ring effects touch each block position once in this many calls on average. */
    public static final int ODDS = 128;

    private RandomPicks() {}

    /**
     * How many positions to pick out of {@code positions} so that each one comes up once in {@link #ODDS} calls on
     * average. The whole part of {@code positions / ODDS} is always picked, the rest decides one more pick by chance.
     */
    public static int count(Random rand, int positions) {
        int picks = positions / ODDS;
        if (rand.nextInt(ODDS) < positions % ODDS) {
            picks++;
        }
        return picks;
    }
}
