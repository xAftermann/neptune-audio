/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;

//? if >=1.19.4
import net.minecraft.world.damagesource.DamageSource;
//? end
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.neptuneaudio.HurtSounds;

/** Runs when the client hears of a hit, the only place where it knows the cause. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    //? if >=1.19.4
    @Inject(method = "handleDamageEvent", at = @At("HEAD"))
    private void neptune$begin(DamageSource source, CallbackInfo ci) {
        HurtSounds.begin(this, source);
    }

    @Inject(method = "handleDamageEvent", at = @At("RETURN"))
    private void neptune$end(DamageSource source, CallbackInfo ci) {
        HurtSounds.end();
    }
    //? else
    //~ // Before 1.19.4 the server only sends a number for a hit, the cause has to be guessed
    //~ @Inject(method = "handleEntityEvent", at = @At("HEAD"))
    //~ private void neptune$begin(byte event, CallbackInfo ci) {
    //~     HurtSounds.begin(this, null);
    //~ }
    //~
    //~ @Inject(method = "handleEntityEvent", at = @At("RETURN"))
    //~ private void neptune$end(byte event, CallbackInfo ci) {
    //~     HurtSounds.end();
    //~ }
    //? end
}
