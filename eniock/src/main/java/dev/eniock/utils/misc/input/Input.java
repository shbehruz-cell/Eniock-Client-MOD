/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 * Modified for Eniock.
 */

package dev.eniock.utils.misc.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** Tracks which keys / mouse buttons are currently held. */
public class Input {
    private static final boolean[] keys = new boolean[512];
    private static final boolean[] buttons = new boolean[16];

    private Input() {
    }

    public static void setKeyState(int key, boolean pressed) {
        if (key >= 0 && key < keys.length) keys[key] = pressed;
    }

    public static void setButtonState(int button, boolean pressed) {
        if (button >= 0 && button < buttons.length) buttons[button] = pressed;
    }

    public static boolean isKeyPressed(int key) {
        if (key == InputConstants.UNKNOWN.getValue()) return false;
        return key >= 0 && key < keys.length && keys[key];
    }

    public static boolean isButtonPressed(int button) {
        if (button == InputConstants.UNKNOWN.getValue()) return false;
        return button >= 0 && button < buttons.length && buttons[button];
    }

    public static int getKey(KeyMapping bind) {
        return ((dev.eniock.mixin.KeyMappingAccessor) bind).meteor$getKey().getValue();
    }

    public static boolean isPressed(KeyMapping bind) {
        return bind.isDown();
    }
}
