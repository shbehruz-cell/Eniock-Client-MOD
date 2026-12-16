/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.render;

import dev.eniock.settings.BoolSetting;
import dev.eniock.settings.Setting;
import dev.eniock.settings.SettingGroup;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;

public class NoRender extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> portal = sgGeneral.add(new BoolSetting.Builder()
        .name("portal-overlay").description("Hide the nether portal overlay.").defaultValue(true).build());
    private final Setting<Boolean> pumpkin = sgGeneral.add(new BoolSetting.Builder()
        .name("pumpkin-overlay").description("Hide the carved pumpkin overlay.").defaultValue(true).build());
    private final Setting<Boolean> vignette = sgGeneral.add(new BoolSetting.Builder()
        .name("vignette").description("Hide the dark screen edges.").defaultValue(true).build());
    private final Setting<Boolean> nausea = sgGeneral.add(new BoolSetting.Builder()
        .name("nausea").description("Hide the nausea wobble overlay.").defaultValue(true).build());

    public NoRender() {
        super(Categories.Render, "no-render", "Hides distracting overlays.");
    }

    public boolean noPortalOverlay() { return isActive() && portal.get(); }
    public boolean noPumpkinOverlay() { return isActive() && pumpkin.get(); }
    public boolean noVignette() { return isActive() && vignette.get(); }
    public boolean noNausea() { return isActive() && nausea.get(); }
}
