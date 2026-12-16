/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 * The builder API mirrors Meteor Client's settings so modules ported from it keep working.
 */

package dev.eniock.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Base for settings holding a collection of registry entries (entities, blocks, items...). */
public abstract class RegistryListSetting<T, C extends Collection<T>> extends Setting<C> {
    public final Predicate<T> filter;
    private final Supplier<C> factory;
    private List<T> all;

    protected RegistryListSetting(String name, String description, C defaultValue, Consumer<C> onChanged, Consumer<Setting<C>> onModuleActivated, IVisible visible, Predicate<T> filter, Supplier<C> factory) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible);
        this.filter = filter;
        this.factory = factory;
        resetImpl();
    }

    public abstract Registry<T> registry();

    @Override
    protected void resetImpl() {
        if (factory == null) {
            value = defaultValue;
            return;
        }
        C c = factory.get();
        c.addAll(defaultValue);
        value = c;
    }

    /** Every entry the user may pick, in registry order. */
    public List<T> allValues() {
        if (all == null) {
            all = new ArrayList<>();
            for (T t : registry()) if (filter == null || filter.test(t)) all.add(t);
        }
        return all;
    }

    public String id(T t) {
        Identifier id = registry().getKey(t);
        return id == null ? "?" : id.toString();
    }

    public void toggle(T t) {
        if (!get().remove(t)) get().add(t);
        onChanged();
    }

    @Override
    public boolean wasChanged() {
        return !(get().containsAll(defaultValue) && defaultValue.containsAll(get()));
    }

    @Override
    public String display() {
        return get().size() + " ta";
    }

    @Override
    public JsonElement toJson() {
        JsonArray a = new JsonArray();
        for (T t : get()) a.add(id(t));
        return a;
    }

    @Override
    public void fromJson(JsonElement json) {
        get().clear();
        for (JsonElement e : json.getAsJsonArray()) {
            Identifier id = Identifier.tryParse(e.getAsString());
            if (id == null) continue;
            registry().getOptional(id).ifPresent(t -> {
                if (filter == null || filter.test(t)) get().add(t);
            });
        }
        onChanged();
    }
}
