/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.utils.player;

import dev.eniock.systems.modules.Module;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import static dev.eniock.Eniock.mc;

public final class ChatUtils {
    private static final int ACCENT = 0x8B7CFF;

    private ChatUtils() {
    }

    private static MutableComponent prefix(String title) {
        MutableComponent p = Component.literal("").append(Component.literal("Eniock").withColor(ACCENT)).append(Component.literal(" » ").withStyle(ChatFormatting.DARK_GRAY));
        if (title != null) p.append(Component.literal(title + " ").withStyle(ChatFormatting.GRAY));
        return p;
    }

    public static void send(Component message) {
        if (mc.gui == null || mc.gui.hud == null) return;
        mc.execute(() -> mc.gui.hud.getChat().addClientSystemMessage(message));
    }

    public static void info(String title, Component message) {
        send(prefix(title).append(message.copy().withStyle(ChatFormatting.WHITE)));
    }

    public static void info(String title, String message) {
        send(prefix(title).append(Component.literal(message).withStyle(ChatFormatting.WHITE)));
    }

    public static void info(String message, Object... args) {
        info(null, String.format(message, args));
    }

    public static void warning(String title, String message) {
        send(prefix(title).append(Component.literal(message).withStyle(ChatFormatting.YELLOW)));
    }

    public static void warning(String message, Object... args) {
        warning(null, String.format(message, args));
    }

    public static void error(String title, String message) {
        send(prefix(title).append(Component.literal(message).withStyle(ChatFormatting.RED)));
    }

    public static void error(String message, Object... args) {
        error(null, String.format(message, args));
    }

    public static void sendToggled(Module module, boolean on) {
        send(prefix(null).append(Component.literal(module.title + " ").withStyle(ChatFormatting.WHITE))
            .append(on ? Component.literal("yoqildi").withStyle(ChatFormatting.GREEN) : Component.literal("o'chirildi").withStyle(ChatFormatting.RED)));
    }

    /** Sends a chat message or command as the player. */
    public static void sendPlayerMsg(String message) {
        if (mc.getConnection() == null) return;
        if (message.startsWith("/")) mc.getConnection().sendCommand(message.substring(1));
        else mc.getConnection().sendChat(message);
    }
}
