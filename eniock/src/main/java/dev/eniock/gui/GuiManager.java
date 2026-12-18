/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eniock.Eniock;
import dev.eniock.systems.config.ClientSettings;

/** Opens the ClickGUI with its keybind (Insert by default, changeable in Sozlamalar). */
public final class GuiManager {
    private GuiManager() {
    }

    public static void init() {
    }

    public static void open() {
        Eniock.mc.gui.setScreen(new ClickGuiScreen());
    }

    /** @return true when the key was consumed */
    public static boolean onKey(int key, int action) {
        if (action != InputConstants.PRESS) return false;
        if (Eniock.mc.gui.screen() != null) return false;
        ClientSettings cs = ClientSettings.get();
        if (cs == null) return false;
        if (cs.guiKey.get().matches(true, key)) {
            open();
            return true;
        }
        if (cs.hudKey.get().matches(true, key)) {
            dev.eniock.gui.hud.Hud.openEditor();
            return true;
        }
        return false;
    }
}
