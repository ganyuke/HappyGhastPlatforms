// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms.util;

public final class CardinalYaw {
    private static final float[] CARDINAL_YAWS = {0f, 90f, 180f, 270f};

    public static boolean isAligned(float yaw, float toleranceDegrees) {
        float normalized = normalizeYaw(yaw);
        for (float cardinal : CARDINAL_YAWS) {
            if (angularDistance(normalized, cardinal) <= toleranceDegrees) {
                return true;
            }
        }
        return false;
    }

    public static float normalizeYaw(float yaw) {
        float normalized = yaw % 360f;
        if (normalized < 0f) {
            normalized += 360f;
        }
        return normalized;
    }

    private static float angularDistance(float a, float b) {
        float difference = Math.abs(a - b) % 360f;
        return Math.min(difference, 360f - difference);
    }
}
