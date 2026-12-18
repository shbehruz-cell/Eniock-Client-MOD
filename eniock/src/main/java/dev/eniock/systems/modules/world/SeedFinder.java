/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.world;

import dev.eniock.settings.*;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import net.minecraft.client.server.IntegratedServer;

/**
 * Reports the world seed. In singleplayer it reads the real seed directly. On a server it runs the
 * /seed command (the reply shows in chat if the server allows it). A full terrain-based seed
 * cracker (SeedcrackerX-style) is a separate, much larger feature and is not included here.
 *
 * <p>This is a one-shot module: enable it (or bind it to a key) and it reports once, then turns off.
 */
public class SeedFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> trySeedCommand = sgGeneral.add(new BoolSetting.Builder()
        .name("try-seed-command")
        .description("On a server, run /seed to ask the server for its seed.")
        .defaultValue(true)
        .build()
    );

    public SeedFinder() {
        super(Categories.World, "seed-finder", "Shows the world seed (singleplayer directly, server via /seed).");
    }

    @Override
    public void onActivate() {
        if (mc.player == null || mc.level == null) {
            error("Avval dunyoga kir.");
            toggle();
            return;
        }

        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null && server.overworld() != null) {
            long seed = server.overworld().getSeed();
            info("Dunyo seed: %d", seed);
        } else if (trySeedCommand.get()) {
            mc.player.connection.sendCommand("seed");
            info("Serverga /seed yuborildi — javob chatda ko'rinadi (server ruxsat bersa).");
        } else {
            warning("Serverda seedni to'g'ridan-to'g'ri o'qib bo'lmaydi. /seed ni yoqib ko'r.");
        }

        toggle(); // one-shot
    }
}
