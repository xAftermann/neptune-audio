/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

/** One line in the own chat when there is a newer version, once per start of the game. Nobody else sees it. */
final class UpdateNotice {
    /** Lets the messages of the server go first. */
    private static final int WAIT_TICKS = 80;

    private static boolean asked;
    private static boolean done;
    private static int inside;

    private UpdateNotice() {
    }

    static void tick(Minecraft game) {
        if (done || !Config.Toggle.UPDATES.on()) {
            return;
        }
        if (!asked) {
            asked = true;
            NeptuneUpdateChecker.start(game.gameDirectory.toPath());
        }
        if (game.player == null) {
            inside = 0;
            return;
        }
        if (++inside < WAIT_TICKS || !NeptuneUpdateChecker.ready()) {
            return;
        }
        done = true;
        List<NeptuneUpdateChecker.Update> updates = NeptuneUpdateChecker.found();
        if (!updates.isEmpty()) {
            Compat.tellUpdates(game.player, I18n.get("neptuneaudio.update"), updates);
        }
    }
}
