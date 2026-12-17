/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui;

/** False while the user is typing into a text field of the ClickGUI, so keybinds don't fire. */
public final class GuiKeyEvents {
    public static boolean canUseKeys = true;

    private GuiKeyEvents() {
    }
}
