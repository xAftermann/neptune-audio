/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;
//? only >=1.15

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.neptuneaudio.Variety;

/** The light an entity is drawn with, the shader reads the number of the animal out of it. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void neptune$own(Entity entity, float partialTick, CallbackInfoReturnable<Integer> ci) {
        // Players keep their skins as they painted them
        if (entity instanceof LivingEntity && !(entity instanceof Player)) {
            ci.setReturnValue(Variety.mark(ci.getReturnValueI(), entity.getUUID()));
        }
    }
}
