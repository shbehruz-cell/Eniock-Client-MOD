/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules;

/** A module category shown in the ClickGUI sidebar. */
public final class Category {
    public final String name;
    /** Icon texture name in assets/eniock/textures/gui/icons. */
    public final String icon;

    Category(String name, String icon) {
        this.name = name;
        this.icon = icon;
    }

    @Override
    public String toString() {
        return name;
    }
}
