package dev.smoothmenus;

import dev.smoothmenus.config.SmoothMenusConfig;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SmoothMenus implements ClientModInitializer {
    public static final String MOD_ID = "smoothmenus";
    public static final Logger LOG = LoggerFactory.getLogger("Smooth Menus");

    @Override
    public void onInitializeClient() {
        SmoothMenusConfig.load();
        SelfTest.startIfRequested();
        LOG.info("Smooth Menus loaded");
    }
}
