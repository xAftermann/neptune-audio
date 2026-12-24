/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import java.util.UUID;

/**
 * Gives every animal a number of its own that Neptune Shader can read, so no two of a kind have the same coat.
 * The number goes into the light of the entity, into the bits between the light levels. The game and other packs only
 * read the levels, so nothing else changes. Nothing is sent anywhere.
 */
public final class Variety {
    /** Bits of the packed light that vanilla leaves empty, block light in the low half and sky light in the high one. */
    private static final int SPARE = 0x000F000F;

    private Variety() {
    }

    /** The same animal always gets the same number. Light that already uses the spare bits stays as it is. */
    public static int mark(int light, UUID id) {
        if ((light & SPARE) != 0 || !Config.Toggle.VARIETY.on()) {
            return light;
        }
        long bits = id.getMostSignificantBits() * 31 + id.getLeastSignificantBits();
        int number = (int) ((bits * 0x9E3779B97F4A7C15L) >>> 58);
        // The 8 in the sky half tells the shader that a number is there
        return light | (number & 15) | (8 + (number >> 4)) << 16;
    }
}
