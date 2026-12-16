/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 * The builder API mirrors Meteor Client's settings so modules ported from it keep working.
 */

package dev.eniock.settings;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class SettingGroup implements Iterable<Setting<?>> {
    public final String name;
    public final List<Setting<?>> settings = new ArrayList<>();
    final Settings owner;

    SettingGroup(Settings owner, String name) {
        this.owner = owner;
        this.name = name;
    }

    public <T> Setting<T> add(Setting<T> setting) {
        setting.module = owner.module;
        settings.add(setting);
        return setting;
    }

    public Setting<?> get(String name) {
        for (Setting<?> s : settings) if (s.name.equals(name)) return s;
        return null;
    }

    @Override
    public Iterator<Setting<?>> iterator() {
        return settings.iterator();
    }
}
