/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;
//? only >=1.21.9

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.neptuneaudio.Footprints;
import woldan.neptuneaudio.Glow;
//? if >=26.1
//~ import net.minecraft.client.renderer.SubmitNodeCollector;
//~ import net.minecraft.client.renderer.state.level.LevelRenderState;
//? else
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.state.LevelRenderState;
//? end

/** From 1.21.9 on the debug shapes left this spot, so the footprints go in right before the cracks of broken blocks. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    //? if >=26.1
    //~ @Inject(method = "submitBlockDestroyAnimation", at = @At("HEAD"))
    //~ private void neptune$footprints(PoseStack stack, SubmitNodeCollector collector, LevelRenderState state, CallbackInfo ci) {
    //~     Footprints.submit(stack, collector);
    //~     Glow.submit(stack, collector);
    //~ }
    //? else
    @Inject(method = "renderBlockDestroyAnimation", at = @At("HEAD"))
    private void neptune$footprints(PoseStack stack, MultiBufferSource.BufferSource buffers, LevelRenderState state, CallbackInfo ci) {
        Footprints.render(stack, buffers);
        Glow.render(stack, buffers);
    }
    //? end
}
