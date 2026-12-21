/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;

//? if >=1.15
import com.mojang.blaze3d.vertex.PoseStack;
//? end
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.neptuneaudio.Shake;
//? if >=26.1
//~ import net.minecraft.client.renderer.state.level.CameraRenderState;
//? end

/** The shake goes in where the game tilts the view of a hurt player, for the world and for the hand. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    //? if >=26.1
    //~ @Inject(method = "bobHurt", at = @At("HEAD"))
    //~ private void neptune$shake(CameraRenderState camera, PoseStack stack, CallbackInfo ci) {
    //~     Shake.apply(stack);
    //~ }
    //? elif >=1.15
    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void neptune$shake(PoseStack stack, float delta, CallbackInfo ci) {
        Shake.apply(stack);
    }
    //? else
    //~ @Inject(method = "bobHurt", at = @At("HEAD"))
    //~ private void neptune$shake(float delta, CallbackInfo ci) {
    //~     Shake.apply();
    //~ }
    //? end
}
