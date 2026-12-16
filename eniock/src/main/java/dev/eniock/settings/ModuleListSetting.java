/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import dev.eniock.systems.modules.Module;
import dev.eniock.systems.modules.Modules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ModuleListSetting extends Setting<List<Module>> {
    private final List<Class<? extends Module>> defaults;

    private ModuleListSetting(String name, String description, List<Class<? extends Module>> defaults, Consumer<List<Module>> onChanged, Consumer<Setting<List<Module>>> onModuleActivated, IVisible visible) {
        super(name, description, new ArrayList<>(), onChanged, onModuleActivated, visible);
        this.defaults = defaults;
    }

    @Override
    protected void resetImpl() {
        value = new ArrayList<>();
        if (defaults != null && Modules.get() != null) {
            for (Class<? extends Module> c : defaults) {
                Module m = Modules.get().get(c);
                if (m != null) value.add(m);
            }
        }
    }

    @Override
    public String display() {
        return get().size() + " ta";
    }

    @Override
    public JsonElement toJson() {
        JsonArray a = new JsonArray();
        for (Module m : get()) a.add(m.name);
        return a;
    }

    @Override
    public void fromJson(JsonElement json) {
        get().clear();
        for (JsonElement e : json.getAsJsonArray()) {
            Module m = Modules.get().get(e.getAsString());
            if (m != null) get().add(m);
        }
        onChanged();
    }

    public static class Builder extends SettingBuilder<Builder, List<Module>, ModuleListSetting> {
        private List<Class<? extends Module>> defaults = new ArrayList<>();

        public Builder() {
            super(new ArrayList<>());
        }

        @SafeVarargs
        public final Builder defaultValue(Class<? extends Module>... modules) {
            defaults = new ArrayList<>(List.of(modules));
            return this;
        }

        @Override
        public ModuleListSetting build() {
            return new ModuleListSetting(name, description, defaults, onChanged, onModuleActivated, visible);
        }
    }
}
