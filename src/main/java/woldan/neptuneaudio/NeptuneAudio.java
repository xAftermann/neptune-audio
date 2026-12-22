/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

//? if fabric
import net.fabricmc.api.ClientModInitializer;
//? end
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
//? if >=1.18
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//? else
//~ import org.apache.logging.log4j.LogManager;
//~ import org.apache.logging.log4j.Logger;
//? end

//? if fabric
public final class NeptuneAudio implements ClientModInitializer {
//? else
//~ public final class NeptuneAudio {
//? end
    public static final String ID = "neptuneaudio";
    //? if >=1.18
    public static final Logger LOG = LoggerFactory.getLogger("NeptuneAudio");
    //? else
    //~ public static final Logger LOG = LogManager.getLogger("NeptuneAudio");
    //? end

    private static Level world;

    private static boolean started;

    //? if fabric
    @Override
    public void onInitializeClient() {
        start();
    }
    //? end

    /** Runs once, from Fabric right away and from Forge and NeoForge on the first tick of the client. */
    private static void start() {
        if (started) {
            return;
        }
        started = true;
        Config.load();
        LOG.info("Water acoustics {}", WaterAcoustics.describe());
    }

    /** Called by MinecraftMixin at the end of every client tick. */
    public static void tick(Minecraft game) {
        start();
        Config.tick();
        UpdateNotice.tick(game);
        HurtSounds.tick(game);
        WaterImpacts.tick(game);
        Dive.tick(game);
        SeaAmbience.tick(game);
        Nearby.tick(game);
        Footprints.tick(game);
        if (game.level != world) {
            world = game.level;
            Foam.clear();
            Glow.clear();
            Shake.clear();
            Storm.clear();
            Atmosphere.clear();
            Combat.clear();
        }
        Combat.tick(game);
        Atmosphere.tick(game);
        if (world != null && !game.isPaused()) {
            Foam.tick(world);
            Shake.tick();
        }
    }
}
