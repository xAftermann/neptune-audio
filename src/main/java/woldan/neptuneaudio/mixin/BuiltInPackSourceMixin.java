/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;
//? only fabric

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.resources.ClientPackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.neptuneaudio.Compat;
import woldan.neptuneaudio.NeptuneAudio;
//? if >=1.19.3
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
//? elif >=1.16
//~ import net.minecraft.server.packs.FilePackResources;
//~ import net.minecraft.server.packs.FolderPackResources;
//~ import net.minecraft.server.packs.repository.Pack;
//~ import net.minecraft.server.packs.repository.PackSource;
//? else
//~ import java.util.Map;
//~ import net.minecraft.server.packs.FileResourcePack;
//~ import net.minecraft.server.packs.FolderResourcePack;
//~ import net.minecraft.server.packs.repository.UnopenedPack;
//? end
//? if >=1.20.5
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
//? end

/**
 * Without Fabric API nobody hands the sounds, texts and the footprint texture of the jar to the game. They come as a
 * built in pack that is always on. With Fabric API its own loader does it, so this one stays out.
 */
//? if >=1.19.3
@Mixin(BuiltInPackSource.class)
//? else
//~ @Mixin(ClientPackSource.class)
//? end
abstract class BuiltInPackSourceMixin {
    private static final String NAME = "NeptuneAudio";

    /** The folder or jar the mod was loaded from, empty when Fabric API loads the pack itself. */
    private Optional<ModContainer> neptune$mod() {
        FabricLoader loader = FabricLoader.getInstance();
        if (!((Object) this instanceof ClientPackSource) || loader.isModLoaded("fabric-resource-loader-v0")) {
            return Optional.empty();
        }
        return loader.getModContainer(NeptuneAudio.ID);
    }

    //? if >=1.19.3
    @Inject(method = "loadPacks", at = @At("TAIL"))
    private void neptune$pack(Consumer<Pack> out, CallbackInfo ci) {
        Optional<ModContainer> mod = neptune$mod();
        if (!mod.isPresent()) {
            return;
        }
        Path root = mod.get().getRootPaths().get(0);
        //? if >=1.20.5
        PackLocationInfo info = new PackLocationInfo(NeptuneAudio.ID, Compat.title(NAME), PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(root), PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        //? elif >=1.20.2
        //~ Pack pack = Pack.readMetaAndCreate(NeptuneAudio.ID, Compat.title(NAME), true, new PathPackResources.PathResourcesSupplier(root, true),
        //~         PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
        //? else
        //~ Pack pack = Pack.readMetaAndCreate(NeptuneAudio.ID, Compat.title(NAME), true, id -> new PathPackResources(id, root, true),
        //~         PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
        //? end
        if (pack != null) {
            out.accept(pack);
        } else {
            NeptuneAudio.LOG.warn("Sounds could not be loaded, pack.mcmeta is missing");
        }
    }
    //? elif >=1.16
    //~ @Inject(method = "loadPacks", at = @At("TAIL"))
    //~ private void neptune$pack(Consumer<Pack> out, Pack.PackConstructor make, CallbackInfo ci) {
    //~     Optional<ModContainer> mod = neptune$mod();
    //~     if (!mod.isPresent()) {
    //~         return;
    //~     }
    //~     File file = mod.get().getOrigin().getPaths().get(0).toFile();
    //~     Pack pack = Pack.create(NeptuneAudio.ID, true, () -> file.isDirectory() ? new FolderPackResources(file) : new FilePackResources(file),
    //~             make, Pack.Position.TOP, PackSource.BUILT_IN);
    //~     if (pack != null) {
    //~         out.accept(pack);
    //~     }
    //~ }
    //? else
    //~ @Inject(method = "loadPacks", at = @At("TAIL"))
    //~ private <T extends UnopenedPack> void neptune$pack(Map<String, T> out, UnopenedPack.UnopenedPackConstructor<T> make, CallbackInfo ci) {
    //~     Optional<ModContainer> mod = neptune$mod();
    //~     if (!mod.isPresent()) {
    //~         return;
    //~     }
    //~     File file = mod.get().getOrigin().getPaths().get(0).toFile();
    //~     T pack = UnopenedPack.create(NeptuneAudio.ID, true, () -> file.isDirectory() ? new FolderResourcePack(file) : new FileResourcePack(file),
    //~             make, UnopenedPack.Position.TOP);
    //~     if (pack != null) {
    //~         out.put(NeptuneAudio.ID, pack);
    //~     }
    //~ }
    //? end
}
