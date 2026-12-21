/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

/** Small sums of our own, the math helpers of the game are not the same in every version. */
final class Num {
    static final double TWO_PI = Math.PI * 2.0;

    private Num() {
    }

    static float clamp(float value, float low, float high) {
        return value < low ? low : Math.min(value, high);
    }

    static double clamp(double value, double low, double high) {
        return value < low ? low : Math.min(value, high);
    }

    static int clamp(int value, int low, int high) {
        return value < low ? low : Math.min(value, high);
    }

    static float lerp(float t, float from, float to) {
        return from + t * (to - from);
    }

    static double lerp(double t, double from, double to) {
        return from + t * (to - from);
    }

    static int floor(double value) {
        int whole = (int) value;
        return value < whole ? whole - 1 : whole;
    }

    /** Base two logarithm of a whole number, rounded down. */
    static int log2(int value) {
        return 31 - Integer.numberOfLeadingZeros(Math.max(value, 1));
    }
}
