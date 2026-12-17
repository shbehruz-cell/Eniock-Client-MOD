/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.utils.misc.input;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Minecraft 26.4 no longer exposes GLFW to mods; this maps the GLFW-style names used by the
 * ported code onto the game's own {@link InputConstants}.
 */
public final class GLFW {
    private GLFW() {
    }

    public static final int GLFW_PRESS = InputConstants.PRESS, GLFW_RELEASE = InputConstants.RELEASE, GLFW_REPEAT = InputConstants.REPEAT;
    public static final int GLFW_MOD_CONTROL = InputConstants.MOD_CONTROL, GLFW_MOD_SHIFT = InputConstants.MOD_SHIFT, GLFW_MOD_ALT = InputConstants.MOD_ALT;
    public static final int GLFW_MOUSE_BUTTON_LEFT = InputConstants.MOUSE_BUTTON_LEFT, GLFW_MOUSE_BUTTON_RIGHT = InputConstants.MOUSE_BUTTON_RIGHT,
        GLFW_MOUSE_BUTTON_MIDDLE = InputConstants.MOUSE_BUTTON_MIDDLE;
    public static final int GLFW_KEY_ESCAPE = InputConstants.KEY_ESCAPE, GLFW_KEY_BACKSPACE = InputConstants.KEY_BACKSPACE,
        GLFW_KEY_INSERT = InputConstants.KEY_INSERT, GLFW_KEY_DELETE = InputConstants.KEY_DELETE, GLFW_KEY_HOME = InputConstants.KEY_HOME,
        GLFW_KEY_END = InputConstants.KEY_END, GLFW_KEY_PAGE_UP = InputConstants.KEY_PAGEUP, GLFW_KEY_PAGE_DOWN = InputConstants.KEY_PAGEDOWN,
        GLFW_KEY_ENTER = InputConstants.KEY_RETURN, GLFW_KEY_KP_ENTER = InputConstants.KEY_NUMPADENTER, GLFW_KEY_TAB = InputConstants.KEY_TAB,
        GLFW_KEY_SPACE = InputConstants.KEY_SPACE, GLFW_KEY_CAPS_LOCK = InputConstants.KEY_CAPSLOCK, GLFW_KEY_GRAVE_ACCENT = InputConstants.KEY_GRAVE,
        GLFW_KEY_UP = InputConstants.KEY_UP, GLFW_KEY_DOWN = InputConstants.KEY_DOWN, GLFW_KEY_LEFT = InputConstants.KEY_LEFT, GLFW_KEY_RIGHT = InputConstants.KEY_RIGHT,
        GLFW_KEY_LEFT_SHIFT = InputConstants.KEY_LSHIFT, GLFW_KEY_RIGHT_SHIFT = InputConstants.KEY_RSHIFT,
        GLFW_KEY_LEFT_CONTROL = InputConstants.KEY_LCONTROL, GLFW_KEY_RIGHT_CONTROL = InputConstants.KEY_RCONTROL,
        GLFW_KEY_LEFT_ALT = InputConstants.KEY_LALT, GLFW_KEY_RIGHT_ALT = InputConstants.KEY_RALT,
        GLFW_KEY_A = InputConstants.KEY_A, GLFW_KEY_F = InputConstants.KEY_F, GLFW_KEY_V = InputConstants.KEY_V;

    /** Human readable key name, as the game shows it in Controls. */
    public static String keyName(int key) {
        return InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString();
    }
}
