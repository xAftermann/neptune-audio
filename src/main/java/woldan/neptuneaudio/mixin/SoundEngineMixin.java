/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;

import java.util.Map;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.neptuneaudio.SoundSwap;
import woldan.neptuneaudio.WaterAcoustics;

@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Shadow
    @Final
    private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

    @Shadow
    private int tickCount;

    // From 1.21.6 play tells whether the sound started, a swapped sound counts as not started
    //? if >=1.21.6
    //~ @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    //~ private void neptune$replace(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> ci) {
    //~     if (SoundSwap.replace(sound)) {
    //~         ci.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    //~     }
    //~ }
    //? else
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void neptune$replace(SoundInstance sound, CallbackInfo ci) {
        if (SoundSwap.replace(sound)) {
            ci.cancel();
        }
    }
    //? end

    // Before the game fills the channel, so the very first sample is already muffled
    @Inject(method = "play", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/sounds/ChannelAccess$ChannelHandle;execute(Ljava/util/function/Consumer;)V"))
    //? if >=1.21.6
    //~ private void neptune$start(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> ci) {
    //? else
    private void neptune$start(SoundInstance sound, CallbackInfo ci) {
    //? end
        WaterAcoustics.update(sound, instanceToChannel.get(sound), true);
    }

    //? if >=1.21.6
    //~ @Inject(method = "tickInGameSound", at = @At("TAIL"))
    //? else
    @Inject(method = "tickNonPaused", at = @At("TAIL"))
    //? end
    private void neptune$follow(CallbackInfo ci) {
        if (tickCount % 2 == 0) {
            instanceToChannel.forEach((sound, handle) -> WaterAcoustics.update(sound, handle, false));
        }
    }
}
