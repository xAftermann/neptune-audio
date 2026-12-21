/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import java.util.Random;
//? if >=1.19
import net.minecraft.util.RandomSource;
//? end

/** Plays the sounds of this mod. Only call this from the client thread. */
final class Sounds {
    private static final Random RANDOM = new Random();

    private Sounds() {
    }

    /** Events are played by id and never registered, so the registry of a server still matches. */
    static SoundEvent event(String path) {
        //? if >=1.19.3
        return SoundEvent.createVariableRangeEvent(Compat.id(path));
        //? else
        //~ return new SoundEvent(Compat.id(path));
        //? end
    }

    static void at(SoundEvent event, SoundSource source, float volume, float pitch, double x, double y, double z,
            int delay) {
        float loud = Num.clamp(volume, 0.0F, 1.0F);
        if (loud > 0.0F) {
            //? if >=1.19
            start(new SimpleSoundInstance(event, source, loud, vary(pitch), RandomSource.create(RANDOM.nextLong()),
                    x, y, z), delay);
            //? elif >=1.16
            //~ start(new SimpleSoundInstance(event, source, loud, vary(pitch), x, y, z), delay);
            //? else
            //~ start(new SimpleSoundInstance(event, source, loud, vary(pitch), (float) x, (float) y, (float) z), delay);
            //? end
        }
    }

    /** Sticks to the listener. */
    static void inEar(SoundEvent event, SoundSource source, float volume, float pitch) {
        float loud = Num.clamp(volume, 0.0F, 1.0F);
        if (loud > 0.0F) {
            //? if >=1.19
            start(new SimpleSoundInstance(Compat.id(event), source, loud, vary(pitch),
                    RandomSource.create(RANDOM.nextLong()), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0,
                    true), 0);
            //? elif >=1.16
            //~ start(new SimpleSoundInstance(Compat.id(event), source, loud, vary(pitch), false, 0,
            //~         SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true), 0);
            //? else
            //~ start(new SimpleSoundInstance(Compat.id(event), source, loud, vary(pitch), false, 0,
            //~         SoundInstance.Attenuation.NONE, 0.0F, 0.0F, 0.0F, true), 0);
            //? end
        }
    }

    /** Heard at any distance from where it happens, the caller sets the volume. Thunder and blasts. */
    static SoundInstance far(SoundEvent event, SoundSource source, float volume, float pitch, double x, double y,
            double z) {
        float loud = Num.clamp(volume, 0.0F, 1.0F);
        //? if >=1.19
        return new SimpleSoundInstance(Compat.id(event), source, loud, vary(pitch), RandomSource.create(RANDOM.nextLong()),
                false, 0, SoundInstance.Attenuation.NONE, x, y, z, false);
        //? elif >=1.16
        //~ return new SimpleSoundInstance(Compat.id(event), source, loud, vary(pitch), false, 0,
        //~         SoundInstance.Attenuation.NONE, x, y, z, false);
        //? else
        //~ return new SimpleSoundInstance(Compat.id(event), source, loud, vary(pitch), false, 0,
        //~         SoundInstance.Attenuation.NONE, (float) x, (float) y, (float) z, false);
        //? end
    }

    /** Ticks that a sound needs to cover this many blocks, at 343 blocks a second. */
    static int travel(double blocks) {
        return (int) Math.round(blocks * 20.0 / 343.0);
    }

    /** The volume of an instance is only known once the game picked its file, so nothing here asks for it. */
    static void play(SoundInstance sound, int delay) {
        start(sound, delay);
    }

    private static float vary(float pitch) {
        return Num.clamp(pitch * (0.94F + 0.12F * RANDOM.nextFloat()), 0.5F, 2.0F);
    }

    private static void start(SoundInstance sound, int delay) {
        if (delay > 0) {
            Minecraft.getInstance().getSoundManager().playDelayed(sound, delay);
        } else {
            Minecraft.getInstance().getSoundManager().play(sound);
        }
    }
}
