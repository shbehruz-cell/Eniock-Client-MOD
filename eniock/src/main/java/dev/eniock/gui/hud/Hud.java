/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eniock.Eniock;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.render.Render2DEvent;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Manages the on-screen HUD: a list of movable {@link HudElement}s rendered every frame. Positions,
 * sizes and on/off state are edited in {@link HudEditorScreen} and saved to config/eniock/hud.json.
 */
public final class Hud {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("eniock").resolve("hud.json");

    private static final List<HudElement> ELEMENTS = HudElements.defaults();

    private Hud() {
    }

    public static void init() {
        load();
        Eniock.EVENT_BUS.subscribe(Hud.class);
    }

    public static List<HudElement> elements() {
        return ELEMENTS;
    }

    @EventHandler
    private static void onRender(Render2DEvent event) {
        // the editor renders the HUD itself (with handles), so stay quiet while it is open
        if (Eniock.mc.gui.screen() instanceof HudEditorScreen) return;
        for (HudElement el : ELEMENTS) {
            if (!el.enabled) continue;
            renderElement(event.graphics, el, false, event.screenWidth, event.screenHeight);
        }
    }

    /** Clamps the element on screen, applies its scale and draws it. */
    public static void renderElement(GuiGraphicsExtractor g, HudElement el, boolean editor, int sw, int sh) {
        el.update(editor);
        if (el.w <= 0 || el.h <= 0) return;
        if (!el.userMoved) {
            int dx = el.defaultX(sw);
            if (dx >= 0) el.x = dx;
            int dy = el.defaultY(sh);
            if (dy >= 0) el.y = dy;
        }
        el.x = Math.max(0, Math.min(el.x, sw - el.sw()));
        el.y = Math.max(0, Math.min(el.y, sh - el.sh()));
        g.pose().pushMatrix();
        g.pose().translate(el.x, el.y);
        if (el.scale != 1.0) g.pose().scale((float) el.scale, (float) el.scale);
        el.draw(g);
        g.pose().popMatrix();
    }

    public static void openEditor() {
        Eniock.mc.gui.setScreen(new HudEditorScreen());
    }

    // ----------------------------------------------------------------- persistence

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            for (HudElement el : ELEMENTS) {
                if (root.has(el.id)) el.fromJson(root.getAsJsonObject(el.id));
            }
        } catch (Exception e) {
            Eniock.LOG.warn("Could not read {}", FILE, e);
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (HudElement el : ELEMENTS) root.add(el.id, el.toJson());
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(root));
        } catch (Exception e) {
            Eniock.LOG.warn("Could not save {}", FILE, e);
        }
    }

    static boolean isEditorOpen() {
        Screen s = Eniock.mc.gui.screen();
        return s instanceof HudEditorScreen;
    }
}
