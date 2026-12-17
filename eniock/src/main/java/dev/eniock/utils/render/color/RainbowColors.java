/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 * Modified for Eniock.
 */

package dev.eniock.utils.render.color;

import dev.eniock.Eniock;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.world.TickEvent;
import dev.eniock.settings.Setting;

import java.util.ArrayList;
import java.util.List;

public class RainbowColors {
    private static final List<Setting<SettingColor>> colorSettings = new ArrayList<>();
    private static final List<SettingColor> colors = new ArrayList<>();
    public static final RainbowColor GLOBAL = new RainbowColor();
    public static double speed = 0.5;

    private RainbowColors() {
    }

    public static void init() {
        Eniock.EVENT_BUS.subscribe(RainbowColors.class);
    }

    public static void addSetting(Setting<SettingColor> setting) {
        colorSettings.add(setting);
    }

    public static void add(SettingColor color) {
        colors.add(color);
    }

    @EventHandler
    private static void onTick(TickEvent.Post event) {
        GLOBAL.setSpeed(speed / 100);
        GLOBAL.getNext();
        for (Setting<SettingColor> setting : colorSettings) {
            SettingColor c = setting.get();
            if (c.rainbow && (setting.module == null || setting.module.isActive())) c.update();
        }
        for (SettingColor color : colors) color.update();
    }
}
