/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.neptuneaudio.NeptuneAudio;

/** The end of every client tick, the same moment that Fabric API calls END_CLIENT_TICK. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void neptune$tick(CallbackInfo ci) {
        NeptuneAudio.tick((Minecraft) (Object) this);
    }
}
