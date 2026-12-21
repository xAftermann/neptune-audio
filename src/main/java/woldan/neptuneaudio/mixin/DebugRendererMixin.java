/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;
//? only >=1.15 && <1.21.9

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.neptuneaudio.Footprints;
import woldan.neptuneaudio.Glow;
//? if >=1.21.3
//~ import net.minecraft.client.renderer.culling.Frustum;
//? end

/**
 * Footprints are drawn when the debug shapes are, where the world is finished but the outlines are not yet. The game
 * calls this every frame, also when no debug shape is on.
 */
@Mixin(DebugRenderer.class)
abstract class DebugRendererMixin {
    //? if >=1.21.3
    //~ @Inject(method = "render", at = @At("HEAD"))
    //~ private void neptune$footprints(PoseStack stack, Frustum frustum, MultiBufferSource.BufferSource buffers, double x,
    //~         double y, double z, CallbackInfo ci) {
    //~     Footprints.render(stack, buffers);
    //~     Glow.render(stack, buffers);
    //~ }
    //? else
    @Inject(method = "render", at = @At("HEAD"))
    private void neptune$footprints(PoseStack stack, MultiBufferSource.BufferSource buffers, double x, double y, double z,
            CallbackInfo ci) {
        Footprints.render(stack, buffers);
        Glow.render(stack, buffers);
    }
    //? end
}
