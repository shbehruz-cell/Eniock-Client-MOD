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

/** Client-wide options shown on the "Sozlamalar" page. */
public class ClientSettings {
    private static final ClientSettings INSTANCE = new ClientSettings();

    public enum Accent {
        Binafsha(0x8B7CFF),
        Firuza(0x4FD1C5),
        Olov(0xFF7A59),
        Moviy(0x5B9DFF),
        Pushti(0xF472B6),
        Yashil(0x4ADE80);

        public final int rgb;

        Accent(int rgb) {
            this.rgb = rgb;
        }
    }

    public final Settings settings = new Settings();

    private final SettingGroup sgGui = settings.createGroup("Menyu");
    private final SettingGroup sgHud = settings.createGroup("HUD");
    private final SettingGroup sgChat = settings.createGroup("Chat");

    public final Setting<Keybind> guiKey = sgGui.add(new KeybindSetting.Builder()
        .name("gui-key")
        .description("Menyuni ochish tugmasi.")
        .defaultValue(Keybind.fromKey(GLFW.GLFW_KEY_INSERT))
        .build()
    );

    public final Setting<Accent> accent = sgGui.add(new EnumSetting.Builder<Accent>()
        .name("accent")
        .description("Menyuning asosiy rangi.")
        .defaultValue(Accent.Binafsha)
        .build()
    );

    public final Setting<Boolean> animations = sgGui.add(new BoolSetting.Builder()
        .name("animations")
        .description("Ochilish, o'tish va ro'yxat animatsiyalari.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Double> animationSpeed = sgGui.add(new DoubleSetting.Builder()
        .name("animation-speed")
        .description("Animatsiyalar tezligi.")
        .defaultValue(1)
        .range(0.3, 3)
        .sliderRange(0.3, 3)
        .decimalPlaces(1)
        .visible(animations::get)
        .build()
    );

    public final Setting<Integer> opacity = sgGui.add(new IntSetting.Builder()
        .name("opacity")
        .description("Menyu foni shaffofligi (%).")
        .defaultValue(88)
        .range(40, 100)
        .sliderRange(40, 100)
        .build()
    );

    public final Setting<Boolean> blur = sgGui.add(new BoolSetting.Builder()
        .name("blur")
        .description("Menyu ortidagi o'yinni xiralashtiradi (kuchsiz kompyuterlarda o'chiq qoldiring).")
        .defaultValue(false)
        .build()
    );

    public final Setting<Boolean> customFont = sgGui.add(new BoolSetting.Builder()
        .name("custom-font")
        .description("Menyuda Inter shriftidan foydalanadi.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> moduleList = sgHud.add(new BoolSetting.Builder()
        .name("module-list")
        .description("Yoqilgan modullar ro'yxatini ekranda ko'rsatadi.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> watermark = sgHud.add(new BoolSetting.Builder()
        .name("watermark")
        .description("Chap yuqorida Eniock yozuvi.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> chatToggleMessages = sgChat.add(new BoolSetting.Builder()
        .name("toggle-messages")
        .description("Modul tugma bilan yoqilganda chatga xabar yozadi.")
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
