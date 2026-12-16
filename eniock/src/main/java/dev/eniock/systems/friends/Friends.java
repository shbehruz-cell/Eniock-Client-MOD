/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.friends;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import dev.eniock.systems.config.ConfigManager;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Players that combat modules never target. Toggle with middle click on a player (MiddleClickFriend in Misc). */
public class Friends {
    private static final Friends INSTANCE = new Friends();
    private final List<String> names = new ArrayList<>();

    public static Friends get() {
        return INSTANCE;
    }

    public boolean isFriend(Player player) {
        return player != null && isFriend(player.getGameProfile().name());
    }

    public boolean isFriend(String name) {
        return names.contains(name.toLowerCase(Locale.ROOT));
    }

    public boolean shouldAttack(Player player) {
        return !isFriend(player);
    }

    public boolean add(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (names.contains(n)) return false;
        names.add(n);
        ConfigManager.markDirty();
        return true;
    }

    public boolean remove(String name) {
        boolean r = names.remove(name.toLowerCase(Locale.ROOT));
        if (r) ConfigManager.markDirty();
        return r;
    }

    public List<String> all() {
        return names;
    }

    public JsonArray toJson() {
        JsonArray a = new JsonArray();
        names.forEach(a::add);
        return a;
    }

    public void fromJson(JsonArray a) {
        names.clear();
        for (JsonElement e : a) names.add(e.getAsString().toLowerCase(Locale.ROOT));
    }
}
