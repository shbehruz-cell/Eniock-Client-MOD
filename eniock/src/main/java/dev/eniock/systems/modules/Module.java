/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules;

import com.google.gson.JsonObject;
import dev.eniock.Eniock;
import dev.eniock.settings.Settings;
import dev.eniock.systems.config.ConfigManager;
import dev.eniock.utils.misc.Keybind;
import dev.eniock.utils.misc.Lang;
import dev.eniock.utils.player.ChatUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Base class of every feature. API shape follows Meteor Client's Module so modules ported from it
 * (GPL-3.0) keep their structure.
 */
public abstract class Module implements Comparable<Module> {
    protected final Minecraft mc;

    public final Category category;
    /** Internal id, e.g. "kill-aura" (used in configs). */
    public final String name;
    /** Display name, e.g. "KillAura". */
    public final String title;
    public final String description;
    public final String[] aliases;
    public final Settings settings = new Settings(this);

    public final Keybind keybind = Keybind.none();
    /** Hold mode: the module only runs while its key is held. */
    public boolean toggleOnBindRelease = false;
    public boolean chatFeedback = true;
    public boolean serialize = true;
    public boolean runInMainMenu = false;
    public boolean autoSubscribe = true;
    public boolean favorite = false;

    private boolean active;

    public Module(Category category, String name, String description, String... aliases) {
        this.mc = Minecraft.getInstance();
        this.category = category;
        this.name = name;
        this.title = Lang.moduleTitle(name);
        this.description = description;
        this.aliases = aliases;
    }

    /** Uzbek description shown in the ClickGUI (falls back to the English one). */
    public String displayDescription() {
        return Lang.moduleDescription(name, description);
    }

    public void onActivate() {
    }

    public void onDeactivate() {
    }

    public void toggle() {
        if (!active) {
            active = true;
            Modules.get().addActive(this);
            settings.onActivated();
            if (runInMainMenu || dev.eniock.utils.Utils.canUpdate()) {
                if (autoSubscribe) Eniock.EVENT_BUS.subscribe(this);
                onActivate();
            }
        } else {
            if (runInMainMenu || dev.eniock.utils.Utils.canUpdate()) {
                if (autoSubscribe) Eniock.EVENT_BUS.unsubscribe(this);
                onDeactivate();
            }
            active = false;
            Modules.get().removeActive(this);
        }
        ConfigManager.markDirty();
    }

    /** Called when joining a world: re-run activation for modules that stayed on. */
    void onWorldJoin() {
        if (active && !runInMainMenu) {
            if (autoSubscribe) Eniock.EVENT_BUS.subscribe(this);
            onActivate();
        }
    }

    void onWorldLeave() {
        if (active && !runInMainMenu) {
            if (autoSubscribe) Eniock.EVENT_BUS.unsubscribe(this);
            onDeactivate();
        }
    }

    public void enable() {
        if (!isActive()) toggle();
    }

    public void disable() {
        if (isActive()) toggle();
    }

    public void sendToggledMsg() {
        if (chatFeedback && dev.eniock.systems.config.ClientSettings.get().chatToggleMessages.get()) {
            ChatUtils.sendToggled(this, isActive());
        }
    }

    public void info(Component message) {
        ChatUtils.info(title, message);
    }

    public void info(String message, Object... args) {
        ChatUtils.info(title, String.format(message, args));
    }

    public void warning(String message, Object... args) {
        ChatUtils.warning(title, String.format(message, args));
    }

    public void error(String message, Object... args) {
        ChatUtils.error(title, String.format(message, args));
    }

    public boolean isActive() {
        return active;
    }

    /** Short status shown next to the module name in the HUD list. */
    public String getInfoString() {
        return null;
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("active", active);
        o.add("keybind", keybind.toJson());
        o.addProperty("hold", toggleOnBindRelease);
        o.addProperty("chatFeedback", chatFeedback);
        o.addProperty("favorite", favorite);
        o.add("settings", settings.toJson());
        return o;
    }

    public void fromJson(JsonObject o) {
        if (o.has("keybind")) keybind.fromJson(o.get("keybind"));
        else keybind.reset();
        toggleOnBindRelease = o.has("hold") && o.get("hold").getAsBoolean();
        chatFeedback = !o.has("chatFeedback") || o.get("chatFeedback").getAsBoolean();
        favorite = o.has("favorite") && o.get("favorite").getAsBoolean();
        if (o.has("settings")) settings.fromJson(o.getAsJsonObject("settings"));
        boolean shouldBeActive = o.has("active") && o.get("active").getAsBoolean();
        if (shouldBeActive != active) toggle();
    }

    @Override
    public boolean equals(Object o) {
        return this == o;
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public int compareTo(Module o) {
        return title.compareToIgnoreCase(o.title);
    }
}
