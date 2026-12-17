/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 * The builder API mirrors Meteor Client's settings so modules ported from it keep working.
 */

package dev.eniock.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.eniock.Eniock;
import dev.eniock.systems.modules.Module;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Settings implements Iterable<SettingGroup> {
    public final List<SettingGroup> groups = new ArrayList<>();
    Module module;
    private SettingGroup defaultGroup;

    public Settings() {
    }

    public Settings(Module module) {
        this.module = module;
    }

    public SettingGroup getDefaultGroup() {
        if (defaultGroup == null) defaultGroup = createGroup("General");
        return defaultGroup;
    }

    public SettingGroup createGroup(String name) {
        SettingGroup group = new SettingGroup(this, name);
        groups.add(group);
        return group;
    }

    public Setting<?> get(String name) {
        for (SettingGroup g : groups) {
            Setting<?> s = g.get(name);
            if (s != null) return s;
        }
        return null;
    }

    public int count() {
        int n = 0;
        for (SettingGroup g : groups) n += g.settings.size();
        return n;
    }

    public void onActivated() {
        for (SettingGroup g : groups) for (Setting<?> s : g) s.onActivated();
    }

    public void reset() {
        for (SettingGroup g : groups) for (Setting<?> s : g) s.reset();
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        for (SettingGroup g : groups) for (Setting<?> s : g) {
            try {
                o.add(s.name, s.toJson());
            } catch (Exception e) {
                Eniock.LOG.warn("Could not save setting {}", s.name, e);
            }
        }
        return o;
    }

    public void fromJson(JsonObject o) {
        for (SettingGroup g : groups) for (Setting<?> s : g) {
            JsonElement e = o.get(s.name);
            if (e == null) continue;
            try {
                s.fromJson(e);
            } catch (Exception ex) {
                Eniock.LOG.warn("Could not load setting {}", s.name, ex);
            }
        }
    }

    @Override
    public Iterator<SettingGroup> iterator() {
        return groups.iterator();
    }
}
