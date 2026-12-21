/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Puts own sounds in the place of a few sounds of the game. */
public final class SoundSwap {
    private static final SoundEvent STRIKE = Sounds.event("fire.strike");
    private static final SoundEvent WHOOSH = Sounds.event("fire.whoosh");
    private static final SoundEvent TRAVEL = Sounds.event("portal.travel");

    private SoundSwap() {
    }

    /** Client thread, before the game looks at the sound. True drops the sound of the game. */
    public static boolean replace(SoundInstance sound) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null || !"minecraft".equals(Compat.namespace(sound))) {
            return false;
        }
        if (Storm.again(sound)) {
            return false;
        }
        String path = Compat.path(sound);
        switch (path) {
            case "entity.lightning_bolt.thunder":
                return Storm.bolt(sound, true);
            case "entity.lightning_bolt.impact":
                return Storm.bolt(sound, false);
            case "entity.generic.explode":
                return Storm.blast(sound);
            case "item.shield.block":
                Storm.shield(sound);
                return false;
            case "entity.ender_dragon.growl":
                Storm.roar(sound, 0.45F, 160.0);
                return false;
            case "entity.warden.attack_impact":
                Storm.roar(sound, 0.5F, 12.0);
                return false;
            case "entity.warden.sonic_boom":
                Storm.roar(sound, 0.7F, 24.0);
                return false;
            case "item.flintandsteel.use":
                if (!Config.Toggle.FLINT.on()) {
                    return false;
                }
                strike(game, sound);
                return true;
            case "block.portal.ambient":
                return Config.Toggle.PORTAL.on();
            case "block.portal.trigger":
                if (!Config.Toggle.PORTAL.on()) {
                    return false;
                }
                Nearby.enter();
                return true;
            case "block.portal.travel":
                if (!Config.Toggle.PORTAL.on()) {
                    return false;
                }
                Sounds.inEar(TRAVEL, SoundSource.BLOCKS, 0.6F * Config.Dial.PORTAL.get(), 1.0F);
                return true;
            default:
                return Config.Toggle.DAMAGE.on() && HurtSounds.replace(game.player, sound, path);
        }
    }

    private static void strike(Minecraft game, SoundInstance sound) {
        double x = sound.getX();
        double y = sound.getY();
        double z = sound.getZ();
        float loud = Config.Dial.FIRE.get();
        Sounds.at(STRIKE, SoundSource.BLOCKS, 0.85F * loud, 1.0F, x, y, z, 0);
        Sounds.at(WHOOSH, SoundSource.BLOCKS, 0.75F * loud, 1.0F, x, y, z, 2);

        // The sound sits in the middle of the new flame, the own hand struck the face that the crosshair is on
        Vec3 spot = new Vec3(x, y - 0.42, z);
        HitResult aim = game.hitResult;
        if (aim != null && aim.getType() != HitResult.Type.MISS && aim.getLocation().distanceToSqr(x, y, z) < 1.2) {
            spot = aim.getLocation();
        }
        Foam.sparks(game.level, spot.x, spot.y + 0.04, spot.z);
    }
}
