/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;

/** Waves and wind near wide open water, dull behind walls, a deep hum below the surface. */
final class SeaAmbience {
    private static final int[] RINGS = {3, 9, 16, 26, 38, 54};
    private static final int SIDES = 8;
    private static final int POINTS = RINGS.length * SIDES;
    private static final int PER_TICK = 3;
    private static final int RAYS = 9;
    private static final double RAY_LENGTH = 20.0;
    // AmbientSounds has quiet sea loops of its own, both together would be too much
    private static final float SHARE = Platform.loaded("ambientsounds") ? 0.65F : 1.0F;

    private static final Loop OPEN = loop("sea.open");
    private static final Loop MUFFLED = loop("sea.muffled");
    private static final Loop STORM = loop("sea.storm");
    private static final Loop DEEP = loop("sea.deep");

    private static final float[] WATER = new float[POINTS];
    private static final float[] HEIGHT = new float[POINTS];
    private static final boolean[] FREE = new boolean[RAYS];
    private static Level world;
    private static int point;
    private static int ray;
    private static float sea;
    private static float open;

    private SeaAmbience() {
    }

    private static Loop loop(String path) {
        return new Loop(path, SoundSource.AMBIENT, false, true, 0.05F);
    }

    static void tick(Minecraft game) {
        if (game.level != world) {
            world = game.level;
            Arrays.fill(WATER, 0.0F);
            Arrays.fill(FREE, false);
            sea = 0.0F;
            open = 0.0F;
        }
        if (world == null || game.isPaused()) {
            return;
        }
                if (!Config.Toggle.SEA.on() || !Compat.cameraReady()) {
            mix(0.0F, 0.0F, 0.0F, 0.0F);
            return;
        }
        Vec3 ear = Compat.eye();
        for (int i = 0; i < PER_TICK; i++) {
            sample(ear);
        }
        look(ear);
        hear(ear, Compat.eyeInWater());
    }

    /** Looks at one column of the rings around the listener. */
    private static void sample(Vec3 ear) {
        int i = point;
        point = (point + 1) % POINTS;
        int ring = i / SIDES;
        // Every second ring is turned by half a step
        double turn = Num.TWO_PI * (i % SIDES + 0.5 * (ring % 2)) / SIDES;
        int x = Num.floor(ear.x + Math.cos(turn) * RINGS[ring]);
        int z = Num.floor(ear.z + Math.sin(turn) * RINGS[ring]);
        WATER[i] = 0.0F;
        if (!world.hasChunk(x >> 4, z >> 4)) {
            return;
        }
        BlockPos top = new BlockPos(x, world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        if (!world.getFluidState(top).is(FluidTags.WATER)) {
            return;
        }
        WATER[i] = Compat.shore(world, top);
        HEIGHT[i] = top.getY() + 1;
    }

    /** One ray per tick finds out how much of the sky and the horizon is free. */
    private static void look(Vec3 ear) {
        int i = ray;
        ray = (ray + 1) % RAYS;
        double turn = Num.TWO_PI * i / (RAYS - 1);
        Vec3 way = i == RAYS - 1 ? new Vec3(0.0, 1.0, 0.0)
                : new Vec3(Math.cos(turn), 0.45, Math.sin(turn)).normalize();
        Entity player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ClipContext clip = new ClipContext(ear, ear.add(way.scale(RAY_LENGTH)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player);
        FREE[i] = world.clip(clip).getType() == HitResult.Type.MISS;
    }

    private static void hear(Vec3 ear, boolean submerged) {
        float sum = 0.0F;
        float most = 0.0F;
        float height = 0.0F;
        for (int i = 0; i < POINTS; i++) {
            float near = 1.0F - 0.75F * RINGS[i / SIDES] / RINGS[RINGS.length - 1];
            most += near;
            sum += near * WATER[i];
            height += near * WATER[i] * HEIGHT[i];
        }
        float wide = smooth(0.16F, 0.46F, sum / most);
        float away = sum > 0.0F ? (float) Math.abs(ear.y - height / sum) : 0.0F;
        sea = Num.lerp(0.05F, sea, wide * Num.clamp(1.15F - away / 45.0F, 0.0F, 1.0F));

        int free = 0;
        for (boolean hit : FREE) {
            free += hit ? 1 : 0;
        }
        float sky = world.getBrightness(LightLayer.SKY, Compat.pos(ear)) / 15.0F;
        // A window lets a part through, solid rock around the listener nothing
        open = Num.lerp(0.08F, open, 0.45F * sky * sky + 0.55F * free / RAYS * Math.min(1.0F, 2.0F * sky));

        float storm = world.getRainLevel(1.0F) * (0.55F + 0.45F * world.getThunderLevel(1.0F));
        float clear = smooth(0.1F, 0.9F, open);
        float buried = sky > 0.0F ? 1.0F : 0.6F;
        if (submerged) {
            mix(0.0F, 0.12F * sea, 0.0F, 0.75F * sea);
        } else {
            mix(0.6F * sea * clear * (1.0F - 0.5F * storm), (0.5F + 0.3F * storm) * sea * (1.0F - clear) * buried,
                    0.75F * sea * clear * storm, 0.0F);
        }
    }

    private static void mix(float clear, float dull, float storm, float deep) {
        float loud = SHARE * Config.Dial.SEA.get();
        OPEN.aim(clear * loud);
        MUFFLED.aim(dull * loud);
        STORM.aim(storm * loud);
        DEEP.aim(deep * loud);
    }

    private static float smooth(float from, float to, float x) {
        float t = Num.clamp((x - from) / (to - from), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
