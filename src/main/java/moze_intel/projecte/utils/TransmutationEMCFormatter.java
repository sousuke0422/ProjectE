package moze_intel.projecte.utils;

import net.minecraft.client.resources.I18n;

public class TransmutationEMCFormatter {

    private static final double[] MAGNITUDES = { 1e12, 1e15, 1e18 };

    public static String EMCFormat(long EMC) {
        String postFix = "";
        double magnitude = 1;

        for (int i = MAGNITUDES.length - 1; i >= 0; i--) {
            double testMag = MAGNITUDES[i];
            if (EMC >= testMag) {
                magnitude = testMag;
                postFix = I18n.format("pe.emc.postfix." + i);
                break;
            }
        }

        return Constants.SINGLE_DP_EMC_FORMATTER.format(EMC / magnitude) + " " + postFix;
    }
}
