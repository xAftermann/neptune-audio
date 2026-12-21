/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import java.nio.file.Path;
//? if fabric
import net.fabricmc.loader.api.FabricLoader;
//? elif neoforge
//~ import net.neoforged.fml.ModList;
//~ import net.neoforged.fml.loading.FMLPaths;
//? else
//~ import net.minecraftforge.fml.ModList;
//~ import net.minecraftforge.fml.loading.FMLPaths;
//? end

/** The little the mod needs from its loader, so the rest of the code does not care which one runs it. */
final class Platform {
    private Platform() {
    }

    static Path configDir() {
        //? if fabric
        return FabricLoader.getInstance().getConfigDir();
        //? else
        //~ return FMLPaths.CONFIGDIR.get();
        //? end
    }

    static boolean loaded(String mod) {
        //? if fabric
        return FabricLoader.getInstance().isModLoaded(mod);
        //? elif forge && >=26.1
        //~ return ModList.isLoaded(mod);
        //? else
        //~ ModList list = ModList.get();
        //~ return list != null && list.isLoaded(mod);
        //? end
    }
}
