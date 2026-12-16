/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 * The builder API mirrors Meteor Client's settings so modules ported from it keep working.
 */

package dev.eniock.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.eniock.utils.render.color.RainbowColors;
import dev.eniock.utils.render.color.SettingColor;

import java.util.function.Consumer;

public class ColorSetting extends Setting<SettingColor> {
    private ColorSetting(String name, String description, SettingColor defaultValue, Consumer<SettingColor> onChanged, Consumer<Setting<SettingColor>> onModuleActivated, IVisible visible) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible);
        RainbowColors.addSetting(this);
    }

    @Override
    protected void resetImpl() {
        if (value == null) value = new SettingColor(defaultValue);
        else value.set(defaultValue);
        value.rainbow = defaultValue.rainbow;
    }

    @Override
    public boolean wasChanged() {
        return !value.equals(defaultValue);
    }

    @Override
    public String display() {
        return String.format("#%02X%02X%02X", value.r, value.g, value.b);
    }

    @Override
    public JsonElement toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("rgba", value.getPacked());
        o.addProperty("rainbow", value.rainbow);
        return o;
    }

    @Override
    public void fromJson(JsonElement json) {
        JsonObject o = json.getAsJsonObject();
        int c = o.get("rgba").getAsInt();
        value.set((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255);
        value.rainbow = o.has("rainbow") && o.get("rainbow").getAsBoolean();
        onChanged();
    }

    public static class Builder extends SettingBuilder<Builder, SettingColor, ColorSetting> {
        public Builder() {
            super(new SettingColor());
        }

        public Builder defaultValue(dev.eniock.utils.render.color.Color color) {
            this.defaultValue = color instanceof SettingColor sc ? sc : new SettingColor(color.r, color.g, color.b, color.a);
            return this;
        }

        @Override
        public ColorSetting build() {
            return new ColorSetting(name, description, defaultValue, onChanged, onModuleActivated, visible);
        }
    }
}
