/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui.hud;

import dev.eniock.Eniock;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.render.Render2DEvent;
import dev.eniock.gui.Anim;
import dev.eniock.gui.render.Draw;
import dev.eniock.gui.render.Draw.F;
import dev.eniock.systems.config.ClientSettings;
import dev.eniock.systems.modules.Module;
import dev.eniock.systems.modules.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.*;

/** Watermark (top-left) and the list of enabled modules (top-right), with slide-in animations. */
public final class Hud {
    private static final Map<Module, Anim> slide = new IdentityHashMap<>();
    private static final List<Module> shown = new ArrayList<>();
    private static long last;

    private Hud() {
    }

    public static void init() {
        Eniock.EVENT_BUS.subscribe(Hud.class);
    }

    @EventHandler
    private static void onRender(Render2DEvent event) {
        ClientSettings cs = ClientSettings.get();
        if (cs == null) return;
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        GuiGraphicsExtractor g = event.graphics;
        int accent = cs.accentColor();

        if (cs.watermark.get()) {
            String fps = Eniock.mc.getFps() + " FPS";
            float w = Draw.width("Eniock", F.BOLD, 10) + Draw.width(fps, F.REGULAR, 8) + 30;
            Draw.round(g, 4, 4, w, 18, 6, 0xB00D0D14);
            Draw.circle(g, 12, 13, 3, accent);
            Draw.text(g, "Eniock", 19, 8, F.BOLD, 10, 0xFFE8E8F0);
            Draw.text(g, fps, 25 + Draw.width("Eniock", F.BOLD, 10), 9.5f, F.REGULAR, 8, 0xFF8A8AA0);
        }

        if (!cs.moduleList.get()) return;
        for (Module m : Modules.get().getAll()) {
            Anim a = slide.get(m);
            if (m.isActive()) {
                if (a == null) slide.put(m, a = new Anim(0));
                a.to(1);
                if (!shown.contains(m)) shown.add(m);
            } else if (a != null) a.to(0);
        }
        shown.sort(Comparator.comparingDouble(m -> -Draw.width(m.title, F.SEMIBOLD, 9)));
        float y = 4;
        int sw = event.screenWidth;
        Iterator<Module> it = shown.iterator();
        while (it.hasNext()) {
            Module m = it.next();
            Anim a = slide.get(m);
            float t = a.update(dt, 12);
            if (!m.isActive() && t < 0.01f) {
                it.remove();
                continue;
            }
            float tw = Draw.width(m.title, F.SEMIBOLD, 9);
            float x = sw - 4 - (tw + 12) * t;
            float h = 14 * t;
            Draw.rect(g, x, y, tw + 12, h, Draw.alpha(0xB00D0D14, t));
            Draw.rect(g, sw - 5, y, 1.5f, h, Draw.alpha(accent, t));
            Draw.text(g, m.title, x + 5, y + 3, F.SEMIBOLD, 9, Draw.alpha(0xFFE8E8F0, t));
            y += h;
        }
    }
}
