/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;
//? only <1.17

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Before 1.17 the speed of a particle could not be set from outside. */
@Mixin(Particle.class)
public interface ParticleMixin {
    @Accessor("xd")
    void neptune$xd(double speed);

    @Accessor("yd")
    void neptune$yd(double speed);

    @Accessor("zd")
    void neptune$zd(double speed);
}
