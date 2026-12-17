/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules;

import dev.eniock.Eniock;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.bus.EventPriority;
import dev.eniock.events.game.GameJoinedEvent;
import dev.eniock.events.game.GameLeftEvent;
import dev.eniock.events.meteor.KeyInputEvent;
import dev.eniock.events.meteor.MouseClickEvent;
import dev.eniock.utils.misc.input.KeyAction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dev.eniock.Eniock.mc;

public class Modules {
    private static Modules INSTANCE;

    private final Map<Class<? extends Module>, Module> byClass = new LinkedHashMap<>();
    private final Map<String, Module> byName = new HashMap<>();
    private final Map<Category, List<Module>> byCategory = new LinkedHashMap<>();
    private final List<Module> active = new ArrayList<>();
    private boolean inWorld;

    public static Modules get() {
        return INSTANCE;
    }

    public static void init() {
        INSTANCE = new Modules();
        for (Category c : Categories.ALL) INSTANCE.byCategory.put(c, new ArrayList<>());
        ModuleRegistry.registerAll(INSTANCE);
        for (List<Module> list : INSTANCE.byCategory.values()) Collections.sort(list);
        Eniock.EVENT_BUS.subscribe(INSTANCE);
    }

    public void add(Module module) {
        byClass.put(module.getClass(), module);
        byName.put(module.name, module);
        byCategory.get(module.category).add(module);
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> klass) {
        return (T) byClass.get(klass);
    }

    public Module get(String name) {
        return byName.get(name);
    }

    public boolean isActive(Class<? extends Module> klass) {
        Module m = get(klass);
        return m != null && m.isActive();
    }

    public List<Module> getAll() {
        return new ArrayList<>(byClass.values());
    }

    public int getCount() {
        return byClass.size();
    }

    public List<Module> getGroup(Category category) {
        return byCategory.get(category);
    }

    public List<Module> getActive() {
        return active;
    }

    void addActive(Module m) {
        if (!active.contains(m)) active.add(m);
    }

    void removeActive(Module m) {
        active.remove(m);
    }

    /** Turns every module off (Panic). */
    public void disableAll() {
        for (Module m : new ArrayList<>(active)) m.toggle();
    }

    // ---- keybinds -----------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST)
    private void onKey(KeyInputEvent event) {
        if (dev.eniock.Eniock.TRACE) dev.eniock.Eniock.LOG.info("TRACE modules.onKey {} {}", event.key(), event.action);
        if (event.action == KeyAction.Repeat) return;
        onBind(true, event.key(), event.action == KeyAction.Press);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private void onMouse(MouseClickEvent event) {
        if (event.action == KeyAction.Repeat) return;
        onBind(false, event.button(), event.action == KeyAction.Press);
    }

    private void onBind(boolean isKey, int value, boolean pressed) {
        if (mc.gui.screen() != null) return;
        for (Module module : byClass.values()) {
            if (!module.keybind.matches(isKey, value)) continue;
            if (pressed) {
                if (module.toggleOnBindRelease) {
                    if (!module.isActive()) {
                        module.toggle();
                        module.sendToggledMsg();
                    }
                } else {
                    module.toggle();
                    module.sendToggledMsg();
                }
            } else if (module.toggleOnBindRelease && module.isActive()) {
                module.toggle();
                module.sendToggledMsg();
            }
        }
    }

    // ---- world join / leave -------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST)
    private void onGameJoined(GameJoinedEvent event) {
        if (inWorld) for (Module m : new ArrayList<>(active)) m.onWorldLeave();
        inWorld = true;
        for (Module m : new ArrayList<>(active)) m.onWorldJoin();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private void onGameLeft(GameLeftEvent event) {
        if (!inWorld) return;
        inWorld = false;
        for (Module m : new ArrayList<>(active)) m.onWorldLeave();
    }
}
