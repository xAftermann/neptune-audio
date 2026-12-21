/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import java.util.ArrayList;
import java.util.List;
//? if >=1.15
import com.mojang.blaze3d.vertex.PoseStack;
//? end
//? if >=1.15 && <1.19.3
//~ import com.mojang.math.Vector3f;
//? elif <1.15
//~ import com.mojang.blaze3d.platform.GlStateManager;
//? end

/**
 * A short shake of the view that only this client sees: close bolts, blasts, hard landings, the dragon and the warden.
 * It turns the picture, never the aim of the player, so it changes nothing that a server could see.
 */
public final class Shake {
    private static final float MOST_DEGREES = 1.1F;
    private static final double FADE = 4.5;
    private static final List<float[]> LATER = new ArrayList<>();
    private static float power;
    private static long last = System.nanoTime();

    private Shake() {
    }

    /** strength runs from 0 to 1, a stronger shake takes over and a weaker one is lost in it. */
    static void add(float strength, int delay) {
        if (!Config.Toggle.SHAKE.on() || strength <= 0.01F) {
            return;
        }
        if (delay > 0) {
            LATER.add(new float[] {strength, delay});
        } else {
            power = Math.max(power, Math.min(strength, 1.0F));
        }
    }

    /** 1 right next to the source, 0 at the given distance. */
    static float near(double distance, double reach) {
        return (float) Math.max(1.0 - distance / reach, 0.0);
    }

    static void tick() {
        for (int i = LATER.size() - 1; i >= 0; i--) {
            float[] wait = LATER.get(i);
            if (--wait[1] <= 0) {
                LATER.remove(i);
                add(wait[0], 0);
            }
        }
    }

    static void clear() {
        LATER.clear();
        power = 0.0F;
    }

    // Pitch, yaw and roll in degrees. Three uneven waves never repeat in a way that the eye notices.
    private static float[] angles() {
        long now = System.nanoTime();
        double seconds = Math.min((now - last) / 1.0e9, 0.1);
        last = now;
        power *= (float) Math.exp(-FADE * seconds);
        if (power < 0.004F || !Config.Toggle.SHAKE.on()) {
            power = 0.0F;
            return null;
        }
        double t = now / 1.0e9;
        float size = power * power * MOST_DEGREES * Config.Dial.SHAKE.get();
        return new float[] {
            size * (float) (Math.sin(t * 61.0) * 0.6 + Math.sin(t * 37.0 + 1.3) * 0.4),
            size * (float) (Math.sin(t * 53.0 + 2.1) * 0.5 + Math.sin(t * 29.0 + 0.4) * 0.5) * 0.6F,
            size * (float) (Math.sin(t * 47.0 + 4.2) * 0.7 + Math.sin(t * 23.0 + 2.9) * 0.3) * 0.8F};
    }

    //? if >=1.15
    /** Called right before the game tilts the view of a hurt player. */
    public static void apply(PoseStack stack) {
        float[] a = angles();
        if (a == null) {
            return;
        }
        //? if >=1.19.3
        stack.last().pose().rotateX((float) Math.toRadians(a[0])).rotateY((float) Math.toRadians(a[1]))
                .rotateZ((float) Math.toRadians(a[2]));
        //? else
        //~ stack.mulPose(Vector3f.XP.rotationDegrees(a[0]));
        //~ stack.mulPose(Vector3f.YP.rotationDegrees(a[1]));
        //~ stack.mulPose(Vector3f.ZP.rotationDegrees(a[2]));
        //? end
    }
    //? else
    //~ /** 1.14 still turns the view with the old matrix stack of OpenGL. */
    //~ public static void apply() {
    //~     float[] a = angles();
    //~     if (a != null) {
    //~         GlStateManager.rotatef(a[0], 1.0F, 0.0F, 0.0F);
    //~         GlStateManager.rotatef(a[1], 0.0F, 1.0F, 0.0F);
    //~         GlStateManager.rotatef(a[2], 0.0F, 0.0F, 1.0F);
    //~     }
    //~ }
    //? end
}
