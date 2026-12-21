/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

//? if >=1.15
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
//? end
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.client.player.AbstractClientPlayer;
//? if >=1.15
//? if >=26.1
//~ import net.minecraft.client.renderer.SubmitNodeCollector;
//~ import net.minecraft.client.renderer.rendertype.RenderTypes;
//? elif >=1.21.11
//~ import net.minecraft.client.renderer.MultiBufferSource;
//~ import net.minecraft.client.renderer.rendertype.RenderType;
//~ import net.minecraft.client.renderer.rendertype.RenderTypes;
//? else
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
//? end
//? end
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if >=1.21.11
//~ import net.minecraft.resources.Identifier;
//? else
import net.minecraft.resources.ResourceLocation;
//? end
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Prints in sand, snow and mud that only this client sees. They darken the ground like block cracks do, so the light
 * and the shadows of a shader pack stay right.
 */
public final class Footprints {
    private static final int MOST = 128;
    private static final double RANGE = 24.0;
    private static final double LENGTH = 0.36;
    private static final double WIDTH = 0.18;
    private static final double APART = 0.12;
    private static final double LIFT = 0.003;
    private static final int CHECK_TICKS = 10;
    private static final float QUICK = 14.0F;

    // The atlas holds the print sixteen times, weaker from left to right. This blend knows no transparency.
    private static final int STAGES = 16;
    /** Ground that keeps a print, by name, some of it is not in the older versions. */
    private static final java.util.Set<String> SOFT = new java.util.HashSet<>(java.util.Arrays.asList(
            "sand", "red_sand", "suspicious_sand", "snow", "snow_block", "powder_snow", "mud"));
    private static final int FULL_BRIGHT = 0xF000F0;
    //? if >=1.21.11
    //~ private static final Identifier ATLAS = Compat.id("textures/footprints.png");
    //? else
    private static final ResourceLocation ATLAS = Compat.id("textures/footprints.png");
    //? end

    private static final Print[] PRINTS = new Print[MOST];
    private static final Map<Integer, Walk> WALKS = new HashMap<>();
    private static Level world;
    private static int next;
    private static int ticks;

    private static final class Walk {
        private Vec3 last;
        private double way;
        private double fall;
        private boolean left;
        private boolean ground;
        private boolean seen;
    }

    /** Corner points as x, z, u, v around the middle of the print, already cut at the edge of the ground. */
    private static final class Print {
        private final Vec3 at;
        private final BlockPos block;
        private final double[][][] pieces;
        private float age;
        private float pace = 1.0F;

        private Print(Vec3 at, BlockPos block, double[][][] pieces) {
            this.at = at;
            this.block = block;
            this.pieces = pieces;
        }
    }

    private Footprints() {
    }

    static void tick(Minecraft game) {
        //? if <1.15
        //~ if (game != null) {
        //~     return; // 1.14 still draws with the old fixed pipeline, prints are left out there
        //~ }
        //? end
        if (game.level != world || !Config.Toggle.FOOTPRINTS.on()) {
            clear();
            world = game.level;
        }
        if (world == null || game.isPaused() || !Config.Toggle.FOOTPRINTS.on()) {
            return;
        }
        ticks++;
        Vec3 eye = Compat.eye();
        for (AbstractClientPlayer player : Compat.players()) {
            if (player.distanceToSqr(eye) < RANGE * RANGE) {
                follow(player);
            }
        }
        WALKS.values().removeIf(w -> !w.seen);
        WALKS.values().forEach(w -> w.seen = false);
        age();
    }

    private static void clear() {
        WALKS.clear();
        Arrays.fill(PRINTS, null);
        next = 0;
    }

    private static void follow(AbstractClientPlayer player) {
        Vec3 pos = player.position();
        Walk walk = WALKS.computeIfAbsent(player.getId(), id -> new Walk());
        walk.seen = true;
        Vec3 last = walk.last == null ? pos : walk.last;
        walk.last = pos;
        boolean ground = Compat.onGround(player) && !player.isPassenger() && !player.isSpectator() && !player.isInvisible();
        double step = Math.hypot(pos.x - last.x, pos.z - last.z);
        if (!ground || step > 2.0) {
            walk.fall = Math.max(walk.fall, last.y - pos.y);
            walk.ground = false;
            walk.way = 0.0;
            return;
        }
        if (!walk.ground && walk.fall > 0.35) {
            stamp(player, pos, true);
            stamp(player, pos, false);
        }
        walk.ground = true;
        walk.fall = 0.0;
        walk.way += step;
        double stride = Compat.sneaking(player) ? 0.5 : player.isSprinting() ? 1.05 : 0.75;
        if (walk.way >= stride) {
            walk.way = 0.0;
            walk.left = !walk.left;
            stamp(player, pos, walk.left);
        }
    }

    private static void stamp(AbstractClientPlayer player, Vec3 pos, boolean left) {
        double yaw = Math.toRadians(player.yBodyRot + (left ? -5.0 : 5.0));
        // Minecraft looks along +z at yaw 0, +x is to the left
        double aheadX = -Math.sin(yaw);
        double aheadZ = Math.cos(yaw);
        double leftX = aheadZ;
        double leftZ = -aheadX;
        double side = left ? APART : -APART;
        double x = pos.x + leftX * side;
        double z = pos.z + leftZ * side;

        BlockPos block = ground(x, pos.y, z);
        double top = block == null ? Double.NaN : top(block);
        if (Double.isNaN(top) || Math.abs(top - pos.y) > 0.6) {
            return;
        }
        double[][] shape = new double[4][];
        for (int i = 0; i < 4; i++) {
            double across = i == 0 || i == 3 ? -0.5 : 0.5;
            double along = i < 2 ? 0.5 : -0.5;
            // The right foot is the left one in a mirror
            double u = left ? 0.5 - across : 0.5 + across;
            shape[i] = new double[] {leftX * across * WIDTH + aheadX * along * LENGTH,
                    leftZ * across * WIDTH + aheadZ * along * LENGTH, u, 0.5 - along};
        }
        double[][][] pieces = cut(shape, x, z, block, top);
        if (pieces.length > 0) {
            PRINTS[next] = new Print(new Vec3(x, top + LIFT, z), block, pieces);
            next = (next + 1) % MOST;
        }
    }

    /** Keeps only the parts of the print that lie on soft ground of the same height. */
    private static double[][][] cut(double[][] shape, double x, double z, BlockPos block, double top) {
        List<double[][]> pieces = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos cell = block.offset(dx, 0, dz);
                if (top(cell) != top) {
                    continue;
                }
                double[][] piece = shape;
                piece = clip(piece, 0, cell.getX() - x, 1.0);
                piece = clip(piece, 0, cell.getX() + 1 - x, -1.0);
                piece = clip(piece, 1, cell.getZ() - z, 1.0);
                piece = clip(piece, 1, cell.getZ() + 1 - z, -1.0);
                if (piece.length > 2) {
                    pieces.add(piece);
                }
            }
        }
        return pieces.toArray(new double[0][][]);
    }

    /** Cuts a polygon at one line, texture coordinates are cut along. */
    private static double[][] clip(double[][] shape, int axis, double edge, double sign) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < shape.length; i++) {
            double[] a = shape[i];
            double[] b = shape[(i + 1) % shape.length];
            double da = (a[axis] - edge) * sign;
            double db = (b[axis] - edge) * sign;
            if (da >= 0.0) {
                out.add(a);
            }
            if (da >= 0.0 != db >= 0.0) {
                double t = da / (da - db);
                double[] c = new double[4];
                for (int k = 0; k < 4; k++) {
                    c[k] = Num.lerp(t, a[k], b[k]);
                }
                out.add(c);
            }
        }
        return out.toArray(new double[0][]);
    }

    /** Snow layers lie in the cell of the feet, everything else below it. */
    private static BlockPos ground(double x, double y, double z) {
        BlockPos feet = Compat.pos(x, y + 0.01, z);
        if (!Double.isNaN(top(feet))) {
            return feet;
        }
        return Double.isNaN(top(feet.below())) ? null : feet.below();
    }

    /** Height of the visible top of soft ground, NaN for anything else or when something covers it. */
    private static double top(BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        boolean soft = SOFT.contains(Compat.name(state));
        if (!soft) {
            return Double.NaN;
        }
        VoxelShape shape = state.getShape(world, pos);
        if (shape.isEmpty()) {
            return Double.NaN;
        }
        BlockPos above = pos.above();
        BlockState cover = world.getBlockState(above);
        boolean hidden = cover.getBlock() == Blocks.SNOW || !cover.getCollisionShape(world, above).isEmpty();
        return hidden ? Double.NaN : pos.getY() + shape.max(Direction.Axis.Y);
    }

    private static void age() {
        float step = 1.0F / (20.0F * Config.Dial.PRINTS.get());
        for (int i = 0; i < MOST; i++) {
            Print print = PRINTS[i];
            if (print == null) {
                continue;
            }
            if ((ticks + i) % CHECK_TICKS == 0) {
                if (top(print.block) != print.at.y - LIFT) {
                    PRINTS[i] = null;
                    continue;
                }
                print.pace = pace(print.block.above());
            }
            print.age += step * print.pace;
            if (print.age >= 1.0F) {
                PRINTS[i] = null;
            }
        }
    }

    /** Water washes a print away, rain and fresh snow take a little longer. */
    private static float pace(BlockPos above) {
        if (!world.getFluidState(above).isEmpty()) {
            return QUICK;
        }
        if (!world.isRaining() || world.getHeight(Heightmap.Types.MOTION_BLOCKING, above.getX(), above.getZ()) > above.getY()) {
            return 1.0F;
        }
        int weather = Compat.weather(world, above);
        return weather == 1 ? 3.0F : weather == 2 ? 1.8F : 1.0F;
    }

    /** True when at least one print is close enough to be drawn. */
    private static boolean visible(Vec3 eye) {
        if (world == null || !Config.Toggle.FOOTPRINTS.on()) {
            return false;
        }
        for (Print print : PRINTS) {
            if (print != null && print.at.distanceToSqr(eye) <= 4.0 * RANGE * RANGE && eye.y >= print.at.y) {
                return true;
            }
        }
        return false;
    }

    //? if >=1.15
    private static void drawAll(VertexConsumer out, PoseStack.Pose pose, Vec3 eye) {
        for (Print print : PRINTS) {
            if (print != null && print.at.distanceToSqr(eye) <= 4.0 * RANGE * RANGE && eye.y >= print.at.y) {
                draw(out, pose, print, print.at.subtract(eye));
            }
        }
    }

    //? if >=26.1
    //~ /** Called where the game hands in the cracks of blocks being broken. */
    //~ public static void submit(PoseStack stack, SubmitNodeCollector collector) {
    //~     Vec3 eye = Compat.eye();
    //~     if (stack != null && collector != null && visible(eye)) {
    //~         collector.submitCustomGeometry(stack, RenderTypes.crumbling(ATLAS), (pose, out) -> drawAll(out, pose, eye));
    //~     }
    //~ }
    //? else
    /** Called where the game draws the cracks of blocks being broken, or its debug shapes. */
    public static void render(PoseStack stack, MultiBufferSource buffers) {
        Vec3 eye = Compat.eye();
        if (stack == null || buffers == null || !visible(eye)) {
            return;
        }
        //? if >=1.21.11
        //~ RenderType type = RenderTypes.crumbling(ATLAS);
        //? else
        RenderType type = RenderType.crumbling(ATLAS);
        //? end
        drawAll(buffers.getBuffer(type), stack.last(), eye);
        if (buffers instanceof MultiBufferSource.BufferSource) {
            ((MultiBufferSource.BufferSource) buffers).endBatch(type);
        }
    }
    //? end

    private static void draw(VertexConsumer out, PoseStack.Pose pose, Print print, Vec3 at) {
        // Clear for the first third of its life, then weaker and weaker
        float fade = Num.clamp((print.age - 0.3F) / 0.7F, 0.0F, 1.0F);
        int stage = Math.min((int) (fade * STAGES), STAGES - 1);
        for (double[][] piece : print.pieces) {
            // A fan of quads, the last corner stands twice when their number is odd
            for (int i = 1; i + 1 < piece.length; i += 2) {
                corner(out, pose, piece[0], at, stage);
                corner(out, pose, piece[i], at, stage);
                corner(out, pose, piece[i + 1], at, stage);
                corner(out, pose, piece[Math.min(i + 2, piece.length - 1)], at, stage);
            }
        }
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, double[] p, Vec3 at, int stage) {
        float x = (float) (at.x + p[0]);
        float y = (float) at.y;
        float z = (float) (at.z + p[1]);
        float u = (float) ((stage + p[2]) / STAGES);
        float v = (float) p[3];
        //? if >=1.21
        out.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setLight(FULL_BRIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
        //? elif >=1.20.5
        //~ out.vertex(pose.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).uv2(FULL_BRIGHT)
        //~         .normal(pose, 0.0F, 1.0F, 0.0F).endVertex();
        //? else
        //~ out.vertex(pose.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).uv2(FULL_BRIGHT)
        //~         .normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
        //? end
    }
    //? end
}
