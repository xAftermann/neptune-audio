/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The small life of the air around the player: leaves, fireflies, dust, embers, breath in the cold, spray off a boat and
 * drops from the roof of a cave. Each kind has its own small budget, so a crowd never builds up.
 */
final class Atmosphere {
    private static final Random RANDOM = new Random();
    private static final SoundEvent DRIP = Sounds.event("cave.drip");
    private static final double REACH = 14.0;
    private static final double BREATH_REACH = 12.0;
    //? if >=1.18
    private static final double CLOUDS = 192.0;
    //? else
    //~ private static final double CLOUDS = 128.0;
    //? end
    private static final double THIN_AIR = 160.0;
    private static final String[] BREATHERS = {"player", "villager", "wandering_trader", "cow", "mooshroom", "sheep",
        "pig", "horse", "donkey", "mule", "llama", "goat", "wolf", "fox", "polar_bear", "pillager", "vindicator",
        "evoker", "witch", "iron_golem", "camel", "panda", "cat", "ocelot", "rabbit"};

    private static final Map<Integer, Integer> NEXT_BREATH = new HashMap<>();
    private static int dripWait = 40;
    private static int sweep;

    private Atmosphere() {
    }

    static void clear() {
        NEXT_BREATH.clear();
    }

    static void tick(Minecraft game) {
        LocalPlayer player = game.player;
        Level level = game.level;
        if (player == null || level == null || game.isPaused()) {
            return;
        }
        if (Config.Toggle.PARTICLES.on()) {
            air(level, player);
        }
        if (Config.Toggle.BREATH.on()) {
            breath(level);
        }
        if (Config.Toggle.SPRAY.on()) {
            spray(level, player);
        }
        if (Config.Toggle.DRIPS.on()) {
            drips(level, player);
        }
        if (Config.Toggle.ELYTRA.on()) {
            mist(level, player);
        }
    }

    // A few random spots around the player each tick, every spot decides by itself what lives there
    private static void air(Level level, LocalPlayer player) {
        int dimension = Compat.dimension(level);
        int tries = Math.max(Foam.budget(2.0F), 1);
        Vec3 eye = Compat.eye();
        for (int i = 0; i < tries; i++) {
            double x = eye.x + (RANDOM.nextDouble() * 2.0 - 1.0) * REACH;
            double y = eye.y + (RANDOM.nextDouble() * 2.0 - 0.8) * REACH * 0.5;
            double z = eye.z + (RANDOM.nextDouble() * 2.0 - 1.0) * REACH;
            BlockPos pos = Compat.pos(x, y, z);
            if (!level.isEmptyBlock(pos)) {
                continue;
            }
            if (dimension == Compat.NETHER) {
                if (RANDOM.nextInt(4) == 0) {
                    float heat = RANDOM.nextFloat();
                    Foam.dot(x, y, z, RANDOM.nextGaussian() * 0.01, 0.02 + 0.03 * RANDOM.nextDouble(),
                            RANDOM.nextGaussian() * 0.01, 1.0F, 0.35F + 0.3F * heat, 0.08F, 0.12F + 0.1F * heat,
                            50 + RANDOM.nextInt(50));
                }
            } else if (dimension == Compat.END) {
                if (RANDOM.nextInt(5) == 0) {
                    float tint = RANDOM.nextFloat();
                    Foam.dot(x, y, z, RANDOM.nextGaussian() * 0.006, RANDOM.nextGaussian() * 0.004,
                            RANDOM.nextGaussian() * 0.006, 0.55F + 0.25F * tint, 0.3F + 0.1F * tint, 0.95F,
                            0.08F + 0.08F * tint, 80 + RANDOM.nextInt(60));
                }
            } else {
                overworld(level, pos, x, y, z);
            }
        }
    }

    private static void overworld(Level level, BlockPos pos, double x, double y, double z) {
        int sky = level.getBrightness(LightLayer.SKY, pos);
        boolean wet = level.isRaining();
        // Leaves let go of a leaf now and then, more of them in the wind of a storm
        BlockState above = level.getBlockState(pos.above());
        if (leaves(above) && RANDOM.nextInt(wet ? 3 : 8) == 0) {
            Particle leaf = Foam.any(new BlockParticleOption(ParticleTypes.FALLING_DUST, above), x, pos.getY() + 0.9, z);
            if (leaf != null) {
                Compat.speed(leaf, RANDOM.nextGaussian() * 0.02, -0.01, RANDOM.nextGaussian() * 0.02);
                leaf.setLifetime(80 + RANDOM.nextInt(60));
            }
            return;
        }
        if (sky < 10) {
            return;
        }
        BlockState ground = level.getBlockState(groundBelow(level, pos));
        String name = Compat.name(ground);
        // Fireflies on clear nights over grass near trees and over the edges of swamps
        boolean night = level.getSkyDarken() >= 8;
        if (night && !wet && (name.equals("grass_block") || name.equals("moss_block") || name.equals("lily_pad")
                || name.equals("water") && near(level, pos, "lily_pad")) && near(level, pos, "_leaves")
                && RANDOM.nextInt(6) == 0) {
            Foam.dot(x, Math.min(y, groundBelow(level, pos).getY() + 1.0 + 2.5 * RANDOM.nextDouble()), z,
                    RANDOM.nextGaussian() * 0.008, RANDOM.nextGaussian() * 0.004, RANDOM.nextGaussian() * 0.008, 0.75F,
                    1.0F, 0.35F, 0.07F + 0.05F * RANDOM.nextFloat(), 40 + RANDOM.nextInt(40));
            return;
        }
        // Dry sand in the open, the wind lifts a little of it
        if ((name.equals("sand") || name.equals("red_sand")) && !wet && Compat.weather(level, pos) == 0
                && RANDOM.nextInt(3) == 0) {
            Particle dust = Foam.any(new BlockParticleOption(ParticleTypes.FALLING_DUST, ground), x, y, z);
            if (dust != null) {
                Compat.speed(dust, 0.06 + 0.04 * RANDOM.nextDouble(), 0.0, 0.02 * RANDOM.nextGaussian());
                dust.setLifetime(30 + RANDOM.nextInt(30));
            }
        }
    }

    private static boolean leaves(BlockState state) {
        return Compat.name(state).endsWith("_leaves");
    }

    // Looks at a few blocks to the sides and above for a name that ends or is like this
    private static boolean near(Level level, BlockPos pos, String part) {
        for (int i = 0; i < 6; i++) {
            BlockPos look = pos.offset(RANDOM.nextInt(9) - 4, RANDOM.nextInt(7) - 1, RANDOM.nextInt(9) - 4);
            if (Compat.name(level.getBlockState(look)).endsWith(part)) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos groundBelow(Level level, BlockPos pos) {
        BlockPos at = pos;
        for (int i = 0; i < 6 && level.isEmptyBlock(at); i++) {
            at = at.below();
        }
        return at;
    }

    // Each breather breathes out every two to three seconds, only in the cold and in the thin air of the peaks
    private static void breath(Level level) {
        if (Compat.dimension(level) != Compat.OVERWORLD || ++sweep % 2 != 0) {
            return;
        }
        Vec3 eye = Compat.eye();
        int now = sweep;
        for (Entity entity : Compat.entities()) {
            if (!(entity instanceof LivingEntity) || entity.isInvisible() || !breathes(entity)) {
                continue;
            }
            double ex = Compat.x(entity);
            double ey = Compat.eyeY(entity);
            double ez = Compat.z(entity);
            if (eye.distanceToSqr(ex, ey, ez) > BREATH_REACH * BREATH_REACH || entity.isUnderWater()) {
                continue;
            }
            Integer next = NEXT_BREATH.get(entity.getId());
            if (next != null && next > now) {
                continue;
            }
            NEXT_BREATH.put(entity.getId(), now + 40 + RANDOM.nextInt(24));
            if (next == null || !(ey > THIN_AIR || Compat.weather(level, Compat.pos(ex, ey, ez)) == 2)) {
                continue;
            }
            Vec3 look = entity.getLookAngle();
            // In front of the own face it has to start a little further out, or the camera is inside the puff
            double out = entity == Minecraft.getInstance().player ? 0.45 : 0.3;
            int puffs = Math.max(Foam.budget(3.0F), 1);
            for (int i = 0; i < puffs; i++) {
                Foam.puff(ex + look.x * out, ey - 0.12 + look.y * out, ez + look.z * out,
                        look.x * 0.03 + RANDOM.nextGaussian() * 0.004, 0.006, look.z * 0.03 + RANDOM.nextGaussian() * 0.004,
                        0.95F, 0.97F, 1.0F, 0.18F, 14 + RANDOM.nextInt(8));
            }
        }
        if (NEXT_BREATH.size() > 256) {
            NEXT_BREATH.clear();
        }
    }

    private static boolean breathes(Entity entity) {
        String name = Compat.name(entity);
        for (String one : BREATHERS) {
            if (one.equals(name)) {
                return true;
            }
        }
        return false;
    }

    // Water thrown off both sides of the bow of a boat that moves fast
    private static void spray(Level level, LocalPlayer player) {
        Entity boat = player.getVehicle();
        if (boat == null || !Compat.name(boat).contains("boat") && !Compat.name(boat).contains("raft")) {
            return;
        }
        Vec3 move = boat.getDeltaMovement();
        double speed = Math.sqrt(move.x * move.x + move.z * move.z);
        BlockPos under = Compat.pos(Compat.x(boat), Compat.y(boat) - 0.2, Compat.z(boat));
        if (speed < 0.22 || !level.getFluidState(under).isSource() && level.getFluidState(under).isEmpty()) {
            return;
        }
        double fx = move.x / speed;
        double fz = move.z / speed;
        double bowX = Compat.x(boat) + fx * 1.3;
        double bowZ = Compat.z(boat) + fz * 1.3;
        double y = Compat.y(boat) + 0.15;
        int drops = Math.max(Foam.budget((float) (speed * 10.0)), 1);
        for (int i = 0; i < drops; i++) {
            double side = RANDOM.nextBoolean() ? 1.0 : -1.0;
            double out = 0.12 + 0.18 * RANDOM.nextDouble();
            Foam.spray(bowX - fz * side * 0.5, y, bowZ + fx * side * 0.5, -fz * side * out + move.x * 0.4,
                    0.1 + 0.15 * RANDOM.nextDouble(), fx * side * out + move.z * 0.4);
        }
    }

    // Deep in the ground a drop hangs under the roof, falls, and the cave answers
    private static void drips(Level level, LocalPlayer player) {
        if (--dripWait > 0) {
            return;
        }
        dripWait = 25 + RANDOM.nextInt(60);
        Vec3 eye = Compat.eye();
        BlockPos ear = Compat.pos(eye);
        if (level.getBrightness(LightLayer.SKY, ear) > 3 || Compat.dimension(level) == Compat.END) {
            return;
        }
        BlockPos start = ear.offset(RANDOM.nextInt(17) - 8, 0, RANDOM.nextInt(17) - 8);
        BlockPos roof = null;
        for (int i = 0; i < 14; i++) {
            BlockPos up = start.above(i);
            if (!level.isEmptyBlock(up)) {
                roof = up;
                break;
            }
        }
        if (roof == null || !Compat.solid(level, roof) || roof.equals(start)) {
            return;
        }
        BlockPos floor = roof.below();
        int fall = 0;
        while (fall < 24 && level.isEmptyBlock(floor.below())) {
            floor = floor.below();
            fall++;
        }
        double x = roof.getX() + 0.2 + 0.6 * RANDOM.nextDouble();
        double z = roof.getZ() + 0.2 + 0.6 * RANDOM.nextDouble();
        Particle drop = Foam.any(Compat.dimension(level) == Compat.NETHER ? ParticleTypes.DRIPPING_LAVA
                : ParticleTypes.DRIPPING_WATER, x, roof.getY() - 0.05, z);
        if (drop == null || Compat.dimension(level) == Compat.NETHER) {
            return;
        }
        // A drop hangs for about two seconds, then falls under gravity
        int hang = 40;
        int falling = (int) Math.round(Math.sqrt(2.0 * (fall + 1) / 9.81) * 20.0);
        float pitch = 0.85F + 0.35F * RANDOM.nextFloat();
        Sounds.at(DRIP, SoundSource.AMBIENT, 0.55F, pitch, x, floor.getY(), z, hang + falling);
    }

    // Flying through the height of the clouds wets the view
    private static void mist(Level level, LocalPlayer player) {
        if (!player.isFallFlying() || Compat.dimension(level) != Compat.OVERWORLD) {
            return;
        }
        double y = Compat.y(player);
        double speed = player.getDeltaMovement().length();
        if (Math.abs(y - CLOUDS - 2.0) > 4.0 || speed < 0.6) {
            return;
        }
        Vec3 move = player.getDeltaMovement().normalize();
        int puffs = Math.max(Foam.budget(4.0F), 1);
        for (int i = 0; i < puffs; i++) {
            double ahead = 3.0 + 4.0 * RANDOM.nextDouble();
            Foam.puff(Compat.x(player) + move.x * ahead + RANDOM.nextGaussian() * 1.5,
                    Compat.eyeY(player) + move.y * ahead + RANDOM.nextGaussian() * 1.0,
                    Compat.z(player) + move.z * ahead + RANDOM.nextGaussian() * 1.5, 0.0, 0.0, 0.0, 1.0F, 1.0F, 1.0F,
                    1.2F + RANDOM.nextFloat(), 10 + RANDOM.nextInt(8));
        }
    }
}
