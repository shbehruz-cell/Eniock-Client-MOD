/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 *
 * Eniock is an open-source Minecraft utility client. Many modules and helpers are ported from
 * Meteor Client (https://github.com/MeteorDevelopment/meteor-client, GPL-3.0) and ideas from
 * LiquidBounce (https://github.com/CCBlueX/LiquidBounce, GPL-3.0). Their copyright headers are kept.
 */

package dev.eniock;

import dev.eniock.events.bus.EventBus;
import dev.eniock.gui.GuiManager;
import dev.eniock.gui.hud.Hud;
import dev.eniock.systems.config.ConfigManager;
import dev.eniock.systems.modules.Modules;
import dev.eniock.utils.Utils;
import dev.eniock.utils.player.Rotations;
import dev.eniock.utils.render.RenderUtils;
import dev.eniock.utils.render.color.RainbowColors;
import dev.eniock.utils.world.TickRate;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Eniock implements ClientModInitializer {
    /** True only in the CI self test; turns on input trace logging. */
    public static final boolean TRACE = System.getProperty("eniock.selftest") != null;

    public static final String MOD_ID = "eniock";
    public static final Logger LOG = LoggerFactory.getLogger("Eniock");
    public static final EventBus EVENT_BUS = new EventBus();
    public static Minecraft mc;
    public static String VERSION = "0.1.0";

    @Override
    public void onInitializeClient() {
        mc = Minecraft.getInstance();
        FabricLoader.getInstance().getModContainer(MOD_ID).ifPresent(c -> VERSION = c.getMetadata().getVersion().getFriendlyString().split("\\+")[0]);
        LOG.info("Starting Eniock {}", VERSION);

        EVENT_BUS.subscribe(Utils.class);
        RainbowColors.init();
        RenderUtils.init();
        Rotations.init();
        dev.eniock.utils.world.BlockIterator.init();
        dev.eniock.utils.world.BlockUtils.init();
        TickRate.INSTANCE.getClass();

        Modules.init();
        ConfigManager.init();
        GuiManager.init();
        Hud.init();

        Runtime.getRuntime().addShutdownHook(new Thread(ConfigManager::saveNow, "Eniock-Save"));
        SelfTest.startIfRequested();
        LOG.info("Eniock ready: {} modules", Modules.get().getCount());
    }
}
