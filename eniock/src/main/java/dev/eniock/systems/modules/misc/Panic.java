/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.misc;

import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.systems.modules.Modules;

/** Turns every module off at once (including itself). */
public class Panic extends Module {
    public Panic() {
        super(Categories.Misc, "panic", "Disables all modules instantly.");
        chatFeedback = false;
        serialize = false;
    }

    @Override
    public void onActivate() {
        Modules.get().disableAll();
        info("Barcha modullar o'chirildi.");
    }
}
