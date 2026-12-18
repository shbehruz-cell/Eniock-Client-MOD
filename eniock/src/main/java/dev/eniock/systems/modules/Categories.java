/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules;

import java.util.List;

public final class Categories {
    public static final Category Combat = new Category("Combat", "combat");
    public static final Category Movement = new Category("Movement", "movement");
    public static final Category Render = new Category("Render", "render");
    public static final Category Player = new Category("Player", "player");
    public static final Category World = new Category("World", "world");
    public static final Category DonutPlus = new Category("Donut+", "donutplus");
    public static final Category Misc = new Category("Misc", "misc");

    public static final List<Category> ALL = List.of(Combat, Movement, Render, Player, World, DonutPlus, Misc);

    private Categories() {
    }
}
