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
import java.util.List;
import java.util.Random;
import net.minecraft.world.phys.Vec3;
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

/**
 * Light drawn into the world: the branching arcs of a bolt and the ring of air that a blast pushes out. Both go through
 * the render type of the lightning of the game, so a shader pack lights them up as lightning and lets them bloom.
 */
public final class Glow {
    private static final Random RANDOM = new Random();
    private static final int MOST = 8;
    private static final double REACH = 512.0;
    private static final float ARC_SECONDS = 0.55F;
    private static final float RING_SECONDS = 0.6F;
    private static final List<Arc> ARCS = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();

    /** A bolt: lines of points from the clouds down, each with its width. */
    private static final class Arc {
        private final List<double[]> lines = new ArrayList<>();
        private final List<Float> widths = new ArrayList<>();
        private final long born = System.nanoTime();
    }

    private static final class Ring {
        private final double x;
        private final double y;
        private final double z;
        private final float power;
        private final long born = System.nanoTime();

        private Ring(double x, double y, double z, float power) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.power = power;
        }
    }

    private Glow() {
    }

    /** A bolt that ends at this spot on the ground. */
    static void bolt(double x, double y, double z) {
        if (!Config.Toggle.LIGHTNING.on() || Compat.eye().distanceToSqr(x, y, z) > REACH * REACH) {
            return;
        }
        Random r = RANDOM;
        Arc arc = new Arc();
        double top = y + 70.0 + 30.0 * r.nextDouble();
        double[] main = zigzag(x + r.nextGaussian() * 8.0, top, z + r.nextGaussian() * 8.0, x, y, z, 6, 0.22);
        arc.lines.add(main);
        arc.widths.add(1.0F);
        int branches = 3 + r.nextInt(4);
        int points = main.length / 3;
        for (int i = 0; i < branches; i++) {
            int k = (int) (points * (0.12 + 0.6 * r.nextDouble()));
            double sx = main[3 * k];
            double sy = main[3 * k + 1];
            double sz = main[3 * k + 2];
            double turn = r.nextDouble() * Num.TWO_PI;
            double out = 6.0 + 14.0 * r.nextDouble();
            double down = Math.min(8.0 + 22.0 * r.nextDouble(), sy - y);
            double[] branch = zigzag(sx, sy, sz, sx + Math.cos(turn) * out, sy - down, sz + Math.sin(turn) * out, 4, 0.25);
            arc.lines.add(branch);
            arc.widths.add(0.45F);
            // A twig on every second branch
            if (r.nextBoolean()) {
                int j = branch.length / 6;
                double[] twig = zigzag(branch[3 * j], branch[3 * j + 1], branch[3 * j + 2],
                        branch[3 * j] + r.nextGaussian() * 5.0, branch[3 * j + 1] - 4.0 - 6.0 * r.nextDouble(),
                        branch[3 * j + 2] + r.nextGaussian() * 5.0, 3, 0.28);
                arc.lines.add(twig);
                arc.widths.add(0.25F);
            }
        }
        if (ARCS.size() >= MOST) {
            ARCS.remove(0);
        }
        ARCS.add(arc);
    }

    /** A blast at this spot, power runs from 0 to 1. */
    static void ring(double x, double y, double z, float power) {
        if (RINGS.size() >= MOST) {
            RINGS.remove(0);
        }
        RINGS.add(new Ring(x, y, z, power));
    }

    static void clear() {
        ARCS.clear();
        RINGS.clear();
    }

    // Halves every piece again and again and pushes the new middle aside, the way a spark finds its path
    private static double[] zigzag(double ax, double ay, double az, double bx, double by, double bz, int steps,
            double rough) {
        List<double[]> points = new ArrayList<>();
        points.add(new double[] {ax, ay, az});
        points.add(new double[] {bx, by, bz});
        for (int s = 0; s < steps; s++) {
            List<double[]> next = new ArrayList<>();
            for (int i = 0; i + 1 < points.size(); i++) {
                double[] a = points.get(i);
                double[] b = points.get(i + 1);
                double length = Math.sqrt(sq(b[0] - a[0]) + sq(b[1] - a[1]) + sq(b[2] - a[2]));
                double push = length * rough;
                next.add(a);
                next.add(new double[] {(a[0] + b[0]) * 0.5 + RANDOM.nextGaussian() * push,
                    (a[1] + b[1]) * 0.5 + RANDOM.nextGaussian() * push * 0.3,
                    (a[2] + b[2]) * 0.5 + RANDOM.nextGaussian() * push});
            }
            next.add(points.get(points.size() - 1));
            points = next;
        }
        double[] flat = new double[points.size() * 3];
        for (int i = 0; i < points.size(); i++) {
            System.arraycopy(points.get(i), 0, flat, 3 * i, 3);
        }
        return flat;
    }

    private static double sq(double x) {
        return x * x;
    }

    // A bolt strikes two or three times along the same path within half a second
    private static float flicker(float t) {
        if (t < 0.08F) {
            return 1.0F;
        } else if (t < 0.14F) {
            return 0.15F;
        } else if (t < 0.22F) {
            return 0.85F;
        } else if (t < 0.30F) {
            return 0.10F;
        } else if (t < 0.36F) {
            return 0.60F;
        }
        return Math.max(0.24F * (1.0F - (t - 0.36F) / (ARC_SECONDS - 0.36F)), 0.0F);
    }

    private static boolean visible() {
        long now = System.nanoTime();
        ARCS.removeIf(a -> (now - a.born) / 1.0e9 > ARC_SECONDS);
        RINGS.removeIf(r -> (now - r.born) / 1.0e9 > RING_SECONDS);
        return !ARCS.isEmpty() || !RINGS.isEmpty();
    }

    //? if >=1.15
    private static void drawAll(VertexConsumer out, PoseStack.Pose pose, Vec3 eye) {
        long now = System.nanoTime();
        for (Arc arc : ARCS) {
            float shine = flicker((float) ((now - arc.born) / 1.0e9));
            if (shine <= 0.0F) {
                continue;
            }
            for (int i = 0; i < arc.lines.size(); i++) {
                double[] line = arc.lines.get(i);
                float wide = arc.widths.get(i);
                // A wide violet blue halo, then the white core on top
                ribbon(out, pose, line, eye, 0.55 * wide, 0.50F, 0.42F, 1.0F, 0.22F * shine);
                ribbon(out, pose, line, eye, 0.10 * wide, 1.0F, 1.0F, 1.0F, 0.85F * shine);
            }
        }
        for (Ring ring : RINGS) {
            float t = (float) ((now - ring.born) / 1.0e9) / RING_SECONDS;
            float left = 1.0F - t;
            double radius = (2.0 + 22.0 * ring.power) * (1.0 - left * left * left);
            double band = 0.5 + 2.0 * t;
            float alpha = 0.12F * left * left * (0.4F + 0.6F * ring.power);
            Vec3 at = new Vec3(ring.x - eye.x, ring.y - eye.y + 0.3, ring.z - eye.z);
            // Flat on the ground and once more facing the eye, together they read as a ball of pushed air
            circle(out, pose, at, new Vec3(1.0, 0.0, 0.0), new Vec3(0.0, 0.0, 1.0), radius, band, 0.85F, 0.90F, 1.0F, alpha);
            Vec3 view = at.normalize();
            Vec3 side = view.cross(new Vec3(0.0, 1.0, 0.0));
            side = side.lengthSqr() < 1.0e-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
            Vec3 up = side.cross(view).normalize();
            circle(out, pose, at, side, up, radius, band, 0.85F, 0.90F, 1.0F, alpha * 0.7F);
            // The heat of the first moment
            float heat = Math.max(1.0F - t / 0.25F, 0.0F);
            if (heat > 0.0F) {
                circle(out, pose, at, side, up, 1.5 + 5.0 * ring.power * t, 1.5 + 5.0 * ring.power * t, 1.0F, 0.6F, 0.25F,
                        0.5F * heat * ring.power);
            }
        }
    }

    // Quads along the line that always face the eye, both windings so that no culling hides them
    private static void ribbon(VertexConsumer out, PoseStack.Pose pose, double[] line, Vec3 eye, double wide, float red,
            float green, float blue, float alpha) {
        for (int i = 0; i + 5 < line.length; i += 3) {
            Vec3 a = new Vec3(line[i] - eye.x, line[i + 1] - eye.y, line[i + 2] - eye.z);
            Vec3 b = new Vec3(line[i + 3] - eye.x, line[i + 4] - eye.y, line[i + 5] - eye.z);
            Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5));
            if (side.lengthSqr() < 1.0e-8) {
                continue;
            }
            side = side.normalize().scale(wide);
            quad(out, pose, a.subtract(side), a.add(side), b.add(side), b.subtract(side), red, green, blue, alpha);
        }
    }

    // A flat ring around the middle in the plane of u and v, band is its width
    private static void circle(VertexConsumer out, PoseStack.Pose pose, Vec3 middle, Vec3 u, Vec3 v, double radius,
            double band, float red, float green, float blue, float alpha) {
        int pieces = 40;
        double inner = Math.max(radius - band, 0.0);
        for (int i = 0; i < pieces; i++) {
            double a0 = Num.TWO_PI * i / pieces;
            double a1 = Num.TWO_PI * (i + 1) / pieces;
            Vec3 d0 = u.scale(Math.cos(a0)).add(v.scale(Math.sin(a0)));
            Vec3 d1 = u.scale(Math.cos(a1)).add(v.scale(Math.sin(a1)));
            quad(out, pose, middle.add(d0.scale(inner)), middle.add(d0.scale(radius)), middle.add(d1.scale(radius)),
                    middle.add(d1.scale(inner)), red, green, blue, alpha);
        }
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float red,
            float green, float blue, float alpha) {
        corner(out, pose, a, red, green, blue, alpha);
        corner(out, pose, b, red, green, blue, alpha);
        corner(out, pose, c, red, green, blue, alpha);
        corner(out, pose, d, red, green, blue, alpha);
        corner(out, pose, d, red, green, blue, alpha);
        corner(out, pose, c, red, green, blue, alpha);
        corner(out, pose, b, red, green, blue, alpha);
        corner(out, pose, a, red, green, blue, alpha);
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, Vec3 p, float red, float green, float blue,
            float alpha) {
        //? if >=1.21
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(red, green, blue, alpha);
        //? else
        //~ out.vertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z).color(red, green, blue, alpha).endVertex();
        //? end
    }

    //? if >=26.1
    //~ /** Called next to the footprints. */
    //~ public static void submit(PoseStack stack, SubmitNodeCollector collector) {
    //~     if (stack != null && collector != null && visible()) {
    //~         Vec3 eye = Compat.eye();
    //~         collector.submitCustomGeometry(stack, RenderTypes.lightning(), (pose, out) -> drawAll(out, pose, eye));
    //~     }
    //~ }
    //? else
    /** Called next to the footprints. */
    public static void render(PoseStack stack, MultiBufferSource buffers) {
        if (stack == null || buffers == null || !visible()) {
            return;
        }
        //? if >=1.21.11
        //~ RenderType type = RenderTypes.lightning();
        //? else
        RenderType type = RenderType.lightning();
        //? end
        drawAll(buffers.getBuffer(type), stack.last(), Compat.eye());
        if (buffers instanceof MultiBufferSource.BufferSource) {
            ((MultiBufferSource.BufferSource) buffers).endBatch(type);
        }
    }
    //? end
    //? end
}
