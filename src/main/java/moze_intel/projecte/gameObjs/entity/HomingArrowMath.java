package moze_intel.projecte.gameObjs.entity;

import java.util.List;

/**
 * The pure parts of {@link EntityHomingArrow}: the steering rotation and the choice of the nearest candidate. Kept free
 * of Minecraft classes so that they can be tested on their own.
 */
final class HomingArrowMath {

    /** Below this axis length javax.vecmath's Matrix4d.set(AxisAngle4d) gives the identity rotation. */
    private static final double EPS = 1.0E-10;

    /** Squared distance to a candidate. */
    interface DistanceSq<T> {

        double of(T candidate);
    }

    private HomingArrowMath() {}

    /**
     * Rotates the motion vector towards the look vector, by the angle between them clamped to a quarter turn, about
     * their normalised cross product.
     * <p>
     * This is the same arithmetic, operation for operation, as the javax.vecmath calls it replaces (Vector3d.angle,
     * cross and normalize, Matrix4d.set(AxisAngle4d) and Matrix4d.transform), so the result is the same bit for bit
     * wherever Math.sin and Math.cos return the same bits (a Java 8 JVM can differ in their last bit between
     * interpreted and compiled code, which affected the vecmath version just as much). That includes the degenerate
     * cases: parallel, opposite or zero vectors have no rotation axis and give NaN in all
     * three components.
     *
     * @param out receives the rotated vector as x, y, z
     */
    static void steer(double motionX, double motionY, double motionZ, double lookX, double lookY, double lookZ,
        double[] out) {
        // Find the angle between the direct vec and arrow vec, and then clamp it so it arcs a bit
        double cosAngle = (motionX * lookX + motionY * lookY + motionZ * lookZ)
            / (Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ)
                * Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ));
        if (cosAngle < -1.0) {
            cosAngle = -1.0;
        }
        if (cosAngle > 1.0) {
            cosAngle = 1.0;
        }
        double theta = wrap180Radian(Math.acos(cosAngle));
        theta = clampAbs(theta, Math.PI / 2); // Dividing by higher numbers kills accuracy

        // Find the cross product to determine the axis of rotation
        double crossX = motionY * lookZ - motionZ * lookY;
        double crossY = lookX * motionZ - lookZ * motionX;
        double crossZ = motionX * lookY - motionY * lookX;
        double norm = 1.0 / Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ);
        crossX *= norm;
        crossY *= norm;
        crossZ *= norm;

        // Create the rotation using the axis and our angle. The axis is normalised a second time, as the matrix did.
        double mag = Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ);
        if (mag < EPS) {
            // Identity rotation
            out[0] = 1.0 * motionX + 0.0 * motionY + 0.0 * motionZ;
            out[1] = 0.0 * motionX + 1.0 * motionY + 0.0 * motionZ;
            out[2] = 0.0 * motionX + 0.0 * motionY + 1.0 * motionZ;
            return;
        }

        mag = 1.0 / mag;
        double ax = crossX * mag;
        double ay = crossY * mag;
        double az = crossZ * mag;

        double sinTheta = Math.sin(theta);
        double cosTheta = Math.cos(theta);
        double t = 1.0 - cosTheta;

        double xz = ax * az;
        double xy = ax * ay;
        double yz = ay * az;

        double m00 = t * ax * ax + cosTheta;
        double m01 = t * xy - sinTheta * az;
        double m02 = t * xz + sinTheta * ay;

        double m10 = t * xy + sinTheta * az;
        double m11 = t * ay * ay + cosTheta;
        double m12 = t * yz - sinTheta * ax;

        double m20 = t * xz - sinTheta * ay;
        double m21 = t * yz + sinTheta * ax;
        double m22 = t * az * az + cosTheta;

        // Adjust the vector
        out[0] = m00 * motionX + m01 * motionY + m02 * motionZ;
        out[1] = m10 * motionX + m11 * motionY + m12 * motionZ;
        out[2] = m20 * motionX + m21 * motionY + m22 * motionZ;
    }

    /**
     * The candidate with the smallest squared distance, or null if there are none. Among equally near candidates the
     * first in list order wins, which is what a stable sort by distance puts first.
     */
    static <T> T nearest(List<T> candidates, DistanceSq<? super T> distanceSq) {
        T nearest = null;
        double nearestDist = 0.0;
        for (int i = 0, size = candidates.size(); i < size; i++) {
            T candidate = candidates.get(i);
            double dist = distanceSq.of(candidate);
            if (i == 0 || dist < nearestDist) {
                nearest = candidate;
                nearestDist = dist;
            }
        }
        return nearest;
    }

    static double wrap180Radian(double radian) {
        radian %= 2 * Math.PI;

        while (radian >= Math.PI) {
            radian -= 2 * Math.PI;
        }

        while (radian < -Math.PI) {
            radian += 2 * Math.PI;
        }

        return radian;
    }

    static double clampAbs(double param, double maxMagnitude) {
        if (Math.abs(param) > maxMagnitude) {
            // System.out.println("CLAMPED");
            if (param < 0) {
                param = -Math.abs(maxMagnitude);
            } else {
                param = Math.abs(maxMagnitude);
            }
        }

        return param;
    }
}
