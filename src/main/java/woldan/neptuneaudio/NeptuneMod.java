/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;
//? only forge || neoforge

//? if neoforge
//~ import net.neoforged.fml.common.Mod;
//? else
//~ import net.minecraftforge.fml.common.Mod;
//? end

/**
 * What Forge and NeoForge load. Everything else starts with the first tick of the client, so a server that has the
 * jar by mistake never touches the client classes.
 */
@Mod(NeptuneAudio.ID)
public final class NeptuneMod {
    public NeptuneMod() {
    }
}
