/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.config;

import dev.eniock.settings.BoolSetting;
import dev.eniock.settings.DoubleSetting;
import dev.eniock.settings.EnumSetting;
import dev.eniock.settings.IntSetting;
import dev.eniock.settings.KeybindSetting;
import dev.eniock.settings.Setting;
import dev.eniock.settings.SettingGroup;
import dev.eniock.settings.Settings;
import dev.eniock.utils.misc.Keybind;
import dev.eniock.utils.misc.input.GLFW;

/** Client-wide options shown on the "Settings" page. */
public class ClientSettings {
    private static final ClientSettings INSTANCE = new ClientSettings();

    public enum Accent {
        Purple(0x8B7CFF),
        Teal(0x4FD1C5),
        Orange(0xFF7A59),
        Blue(0x5B9DFF),
        Pink(0xF472B6),
        Green(0x4ADE80);

        public final int rgb;

        Accent(int rgb) {
            this.rgb = rgb;
        }
    }

    public final Settings settings = new Settings();

    private final SettingGroup sgGui = settings.createGroup("Menu");
    private final SettingGroup sgHud = settings.createGroup("HUD");
    private final SettingGroup sgChat = settings.createGroup("Chat");

    public final Setting<Keybind> guiKey = sgGui.add(new KeybindSetting.Builder()
        .name("gui-key")
        .description("Key to open the menu.")
        .defaultValue(Keybind.fromKey(GLFW.GLFW_KEY_INSERT))
        .build()
    );

    public final Setting<Accent> accent = sgGui.add(new EnumSetting.Builder<Accent>()
        .name("accent")
        .description("Accent colour of the menu.")
        .defaultValue(Accent.Purple)
        .build()
    );

    public final Setting<Boolean> animations = sgGui.add(new BoolSetting.Builder()
        .name("animations")
        .description("Opening, switching and list animations.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Double> animationSpeed = sgGui.add(new DoubleSetting.Builder()
        .name("animation-speed")
        .description("Animation speed.")
        .defaultValue(1)
        .range(0.3, 3)
        .sliderRange(0.3, 3)
        .decimalPlaces(1)
        .visible(animations::get)
        .build()
    );

    public final Setting<Integer> opacity = sgGui.add(new IntSetting.Builder()
        .name("opacity")
        .description("Menu background opacity (%).")
        .defaultValue(88)
        .range(40, 100)
        .sliderRange(40, 100)
        .build()
    );

    public final Setting<Boolean> blur = sgGui.add(new BoolSetting.Builder()
        .name("blur")
        .description("Blurs the game behind the menu (leave off on weak PCs).")
        .defaultValue(false)
        .build()
    );

    public final Setting<Boolean> customFont = sgGui.add(new BoolSetting.Builder()
        .name("custom-font")
        .description("Uses the Inter font in the menu.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Keybind> hudKey = sgHud.add(new KeybindSetting.Builder()
        .name("hud-key")
        .description("Key to open the HUD editor, where you drag elements into place.")
        .defaultValue(Keybind.none())
        .build()
    );

    public final Setting<Boolean> chatToggleMessages = sgChat.add(new BoolSetting.Builder()
        .name("toggle-messages")
        .description("Prints a chat message when a module is toggled with its key.")
        .defaultValue(true)
        .build()
    );

    public static ClientSettings get() {
        return INSTANCE;
    }

    public int accentColor() {
        return 0xFF000000 | accent.get().rgb;
    }
}
