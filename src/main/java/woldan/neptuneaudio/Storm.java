/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Bolts and blasts, found by their sounds, so it works the same on every server and with every mod that strikes.
 * Light comes at once, the sound of the game is held back for as long as it needs to travel to the ear.
 */
final class Storm {
    private static final SoundEvent CRACK = Sounds.event("storm.crack");
    private static final SoundEvent THUMP = Sounds.event("storm.thump");
    private static final SoundEvent RUMBLE = Sounds.event("storm.rumble");
    private static final SoundEvent BLAST_NEAR = Sounds.event("blast.near");
    private static final SoundEvent BLAST_FAR = Sounds.event("blast.far");
    private static final SoundEvent SHIELD = Sounds.event("combat.shield");

    // 0.3 to 2 seconds, nearer bolts still wait a moment so that the flash comes first
    private static final int LEAST_WAIT = 6;
    private static final int MOST_WAIT = 40;
    private static final double NEAR = 40.0;
    private static final double SPARKS = 96.0;

    /** Sounds of the game that this class held back and plays again, they pass the swap untouched. */
    private static final Set<SoundInstance> AGAIN = Collections.newSetFromMap(new IdentityHashMap<>());
    private static long lastBolt;

    private Storm() {
    }

    static boolean again(SoundInstance sound) {
        return AGAIN.remove(sound);
    }

    static void clear() {
        AGAIN.clear();
    }

    private static int wait(double distance) {
        return Math.max(LEAST_WAIT, Math.min(Sounds.travel(distance), MOST_WAIT));
    }

    private static void later(SoundInstance sound, int delay) {
        if (AGAIN.size() > 64) {
            AGAIN.clear();
        }
        AGAIN.add(sound);
        Sounds.play(sound, delay);
    }

    /** The thunder or the crack of a bolt. True when this class plays it later itself. */
    static boolean bolt(SoundInstance sound, boolean thunder) {
        Vec3 at = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        double distance = at.distanceTo(Compat.eye());
        // Thunder and crack come in the same tick, the light and the own layers only once
        long now = System.nanoTime();
        if (thunder || now - lastBolt > 200_000_000L) {
            if (now - lastBolt > 200_000_000L) {
                strike(at, distance);
            }
            lastBolt = now;
        }
        if (!Config.Toggle.THUNDER_DELAY.on()) {
            return false;
        }
        later(sound, wait(distance));
        return true;
    }

    private static void strike(Vec3 at, double distance) {
        Glow.bolt(at.x, at.y, at.z);
        int delay = Config.Toggle.THUNDER_DELAY.on() ? wait(distance) : 0;
        if (Config.Toggle.LIGHTNING.on()) {
            float loud = Config.Dial.STORM.get();
            float near = Shake.near(distance, NEAR * 2.0);
            if (near > 0.0F) {
                Sounds.play(Sounds.far(CRACK, SoundSource.WEATHER, 0.9F * near * near * loud, 1.0F, at.x, at.y, at.z), delay);
                Sounds.play(Sounds.far(THUMP, SoundSource.WEATHER, 0.8F * near * loud, 1.0F, at.x, at.y, at.z), delay);
            }
            // Far away only the deep part is left, the walls of the valley stretch it
            float far = Math.min((float) (distance / NEAR), 1.0F) * (float) Math.max(1.0 - distance / 600.0, 0.15);
            Sounds.play(Sounds.far(RUMBLE, SoundSource.WEATHER, 0.75F * far * loud, 0.9F, at.x, at.y, at.z), delay + 2);
            if (distance < SPARKS) {
                Foam.electric(at.x, at.y, at.z);
            }
        }
        Shake.add(0.85F * Shake.near(distance, NEAR * 1.5), delay);
    }

    /** A blast of TNT, a creeper, an end crystal, a bed in the Nether, anything that sounds like one. */
    static boolean blast(SoundInstance sound) {
        Vec3 at = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        double distance = at.distanceTo(Compat.eye());
        int delay = Config.Toggle.THUNDER_DELAY.on() ? Math.min(Sounds.travel(distance), MOST_WAIT) : 0;
        if (Config.Toggle.EXPLOSIONS.on()) {
            Glow.ring(at.x, at.y, at.z, 1.0F);
            if (distance < 64.0) {
                Foam.embers(at.x, at.y, at.z, 1.0F);
            }
            float loud = Config.Dial.STORM.get();
            float near = Shake.near(distance, 48.0);
            if (near > 0.0F) {
                Sounds.play(Sounds.far(BLAST_NEAR, SoundSource.BLOCKS, 0.85F * near * loud, 1.0F, at.x, at.y, at.z), delay);
            }
            // The echo comes back from far away, so it stays a little after the blast itself
            float far = Math.min((float) (distance / 24.0), 1.0F) * (float) Math.max(1.0 - distance / 256.0, 0.0);
            Sounds.play(Sounds.far(BLAST_FAR, SoundSource.BLOCKS, 0.7F * far * loud, 1.0F, at.x, at.y, at.z), delay + 4);
        }
        Shake.add(0.75F * Shake.near(distance, 32.0), delay);
        if (delay <= 0) {
            return false;
        }
        later(sound, delay);
        return true;
    }

    /** A blow that a shield took, the game sound stays and a heavier layer goes under it. */
    static void shield(SoundInstance sound) {
        if (Config.Toggle.COMBAT.on()) {
            Sounds.at(SHIELD, SoundSource.PLAYERS, 0.8F * Config.Dial.COMBAT.get(), 1.0F, sound.getX(), sound.getY(),
                    sound.getZ(), 0);
        }
    }

    /** The dragon and the warden, felt in the chest. */
    static void roar(SoundInstance sound, float strength, double reach) {
        double distance = new Vec3(sound.getX(), sound.getY(), sound.getZ()).distanceTo(Compat.eye());
        Shake.add(strength * Shake.near(distance, reach), 0);
    }
}
