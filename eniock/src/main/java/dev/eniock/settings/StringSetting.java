/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 * The builder API mirrors Meteor Client's settings so modules ported from it keep working.
 */

package dev.eniock.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.function.Consumer;

public class StringSetting extends Setting<String> {
    private StringSetting(String name, String description, String defaultValue, Consumer<String> onChanged, Consumer<Setting<String>> onModuleActivated, IVisible visible) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement json) {
        value = json.getAsString();
        onChanged();
    }

    public static class Builder extends SettingBuilder<Builder, String, StringSetting> {
        public Builder() {
            super("");
        }

        @Override
        public StringSetting build() {
            return new StringSetting(name, description, defaultValue, onChanged, onModuleActivated, visible);
        }
    }
}
