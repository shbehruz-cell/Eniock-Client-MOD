/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.settings;

import com.google.gson.JsonElement;
import dev.eniock.utils.misc.Keybind;

import java.util.function.Consumer;

public class KeybindSetting extends Setting<Keybind> {
    public final Runnable action;

    private KeybindSetting(String name, String description, Keybind defaultValue, Consumer<Keybind> onChanged, Consumer<Setting<Keybind>> onModuleActivated, IVisible visible, Runnable action) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible);
        this.action = action;
    }

    @Override
    protected void resetImpl() {
        if (value == null) value = defaultValue.copy();
        else value.set(defaultValue);
    }

    @Override
    public boolean wasChanged() {
        return !value.equals(defaultValue);
    }

    @Override
    public JsonElement toJson() {
        return value.toJson();
    }

    @Override
    public void fromJson(JsonElement json) {
        value.fromJson(json);
        onChanged();
    }

    public static class Builder extends SettingBuilder<Builder, Keybind, KeybindSetting> {
        private Runnable action;

        public Builder() {
            super(Keybind.none());
        }

        public Builder action(Runnable action) {
            this.action = action;
            return this;
        }

        @Override
        public KeybindSetting build() {
            return new KeybindSetting(name, description, defaultValue, onChanged, onModuleActivated, visible, action);
        }
    }
}
