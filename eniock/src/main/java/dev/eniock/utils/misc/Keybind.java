/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.utils.misc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.eniock.utils.misc.input.Input;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** A keyboard key or mouse button. Mouse buttons are stored as negative numbers (-1 - button). */
public class Keybind {
    public static final int NONE = InputConstants.UNKNOWN.getValue();

    private boolean isKey = true;
    private int value = NONE;

    private Keybind() {
    }

    public static Keybind none() {
        return new Keybind();
    }

    public static Keybind fromKey(int key) {
        Keybind k = new Keybind();
        k.isKey = true;
        k.value = key;
        return k;
    }

    public static Keybind fromButton(int button) {
        Keybind k = new Keybind();
        k.isKey = false;
        k.value = button;
        return k;
    }

    public boolean isSet() {
        return value != NONE;
    }

    public boolean isKey() {
        return isKey;
    }

    public int getValue() {
        return value;
    }

    public void set(boolean isKey, int value) {
        this.isKey = isKey;
        this.value = value;
    }

    public void set(Keybind other) {
        this.isKey = other.isKey;
        this.value = other.value;
    }

    public void reset() {
        isKey = true;
        value = NONE;
    }

    public boolean matches(boolean isKey, int value) {
        return isSet() && this.isKey == isKey && this.value == value;
    }

    public boolean isPressed() {
        if (!isSet()) return false;
        return isKey ? Input.isKeyPressed(value) : Input.isButtonPressed(value);
    }

    public Keybind copy() {
        Keybind k = new Keybind();
        k.set(this);
        return k;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Keybind k && k.isKey == isKey && k.value == value;
    }

    @Override
    public int hashCode() {
        return (isKey ? 1 : 31) * 17 + value;
    }

    @Override
    public String toString() {
        if (!isSet()) return "—";
        if (!isKey) {
            return switch (value) {
                case GLFW.GLFW_MOUSE_BUTTON_LEFT -> "LMB";
                case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> "RMB";
                case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> "MMB";
                default -> "Mouse " + (value + 1);
            };
        }
        return keyName(value);
    }

    public static String keyName(int key) {
        return switch (key) {
            case GLFW.GLFW_KEY_INSERT -> "Insert";
            case GLFW.GLFW_KEY_DELETE -> "Delete";
            case GLFW.GLFW_KEY_HOME -> "Home";
            case GLFW.GLFW_KEY_END -> "End";
            case GLFW.GLFW_KEY_PAGE_UP -> "PgUp";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PgDn";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RShift";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LShift";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCtrl";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCtrl";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RAlt";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LAlt";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
            case GLFW.GLFW_KEY_SPACE -> "Space";
            case GLFW.GLFW_KEY_ENTER -> "Enter";
            case GLFW.GLFW_KEY_BACKSPACE -> "Backspace";
            case GLFW.GLFW_KEY_UP -> "Up";
            case GLFW.GLFW_KEY_DOWN -> "Down";
            case GLFW.GLFW_KEY_LEFT -> "Left";
            case GLFW.GLFW_KEY_RIGHT -> "Right";
            case GLFW.GLFW_KEY_GRAVE_ACCENT -> "`";
            default -> {
                if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) yield "F" + (key - GLFW.GLFW_KEY_F1 + 1);
                if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) yield "Num" + (key - GLFW.GLFW_KEY_KP_0);
                String name = GLFW.glfwGetKeyName(key, 0);
                yield name == null ? "Key " + key : name.toUpperCase(Locale.ROOT);
            }
        };
    }

    public JsonElement toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("key", isKey);
        o.addProperty("value", value);
        return o;
    }

    public void fromJson(JsonElement json) {
        JsonObject o = json.getAsJsonObject();
        isKey = o.get("key").getAsBoolean();
        value = o.get("value").getAsInt();
    }
}
