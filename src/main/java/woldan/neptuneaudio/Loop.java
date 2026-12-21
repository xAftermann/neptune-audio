/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
//? if >=1.19
import net.minecraft.util.RandomSource;
//? end

/** A sound whose volume and place glide. Uses a channel only while it can be heard. */
final class Loop {
    private static final float SILENT = 0.004F;
    private static final int RETRY_TICKS = 40;

    private final SoundEvent event;
    private final SoundSource source;
    private final boolean placed;
    private final boolean endless;
    private final float step;
    private Voice voice;
    private float goal;
    private float tone = 1.0F;
    private double goalX;
    private double goalY;
    private double goalZ;
    private int wait;

    /** step is the share of the way to the wanted volume that one tick goes. */
    Loop(String path, SoundSource source, boolean placed, boolean endless, float step) {
        this.event = Sounds.event(path);
        this.source = source;
        this.placed = placed;
        this.endless = endless;
        this.step = step;
    }

    /** Call this every tick, 0 lets the sound fade out. */
    void aim(float volume) {
        goal = Num.clamp(volume, 0.0F, 1.0F);
        if (wait > 0) {
            wait--;
        }
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        // A change of world or sound device ends every sound, this starts the loop again
        if (voice != null && (voice.isStopped() || wait == 0 && !sounds.isActive(voice))) {
            voice = null;
        }
        if (voice == null && endless && goal > SILENT && wait == 0) {
            start(0.0F);
        }
    }

    /** The same with a pitch that glides as well, 1 plays the sound as it is. */
    void aim(float volume, float pitch) {
        tone = Num.clamp(pitch, 0.5F, 2.0F);
        aim(volume);
    }

    /** Starts a sound that ends by itself. */
    void once(float volume) {
        goal = Num.clamp(volume, 0.0F, 1.0F);
        if (goal > SILENT) {
            start(goal);
        }
    }

    void move(double x, double y, double z) {
        goalX = x;
        goalY = y;
        goalZ = z;
    }

    private void start(float volume) {
        voice = new Voice(volume);
        wait = RETRY_TICKS;
        Minecraft.getInstance().getSoundManager().play(voice);
    }

    private final class Voice extends AbstractTickableSoundInstance {
        private Voice(float loud) {
            //? if >=1.19
            super(event, Loop.this.source, RandomSource.create());
            //? else
            //~ super(event, Loop.this.source);
            //? end
            this.volume = loud;
            this.pitch = tone;
            this.looping = endless;
            this.relative = !placed;
            this.attenuation = placed ? SoundInstance.Attenuation.LINEAR : SoundInstance.Attenuation.NONE;
            if (placed) {
                move(goalX, goalY, goalZ);
            }
        }

        /** Before 1.16 the place of a sound was kept in floats. */
        private void move(double toX, double toY, double toZ) {
            //? if >=1.16
            x = toX;
            y = toY;
            z = toZ;
            //? else
            //~ x = (float) toX;
            //~ y = (float) toY;
            //~ z = (float) toZ;
            //? end
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            volume = Num.lerp(step, volume, goal);
            pitch = Num.lerp(step, pitch, tone);
            if (placed) {
                move(Num.lerp(0.2, x, goalX), Num.lerp(0.2, y, goalY), Num.lerp(0.2, z, goalZ));
            }
            // Replaced by a newer voice, or too quiet to hear
            if (voice != this || goal <= SILENT && volume <= SILENT) {
                //? if >=1.16
                stop();
                //? else
                //~ stopped = true;
                //? end
            }
        }
    }
}
