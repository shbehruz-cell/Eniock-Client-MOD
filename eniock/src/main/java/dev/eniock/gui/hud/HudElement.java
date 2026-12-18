/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui.hud;

import com.google.gson.JsonObject;
import dev.eniock.Eniock;
import dev.eniock.gui.render.Draw;
import dev.eniock.systems.config.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * One movable thing on the HUD (watermark, coordinates, module list, ...). Position is stored in
 * screen pixels; the HUD manager clamps it on screen and applies the scale transform before calling
 * {@link #draw}. {@link #update} recomputes the content and sets {@link #w}/{@link #h} each frame.
 */
public abstract class HudElement {
    protected static final int TEXT = 0xFFE8E8F0, MUTED = 0xFF9AA0B5, BG = 0xB00D0D14;

    protected final Minecraft mc = Eniock.mc;

    /** Internal id (used in hud.json). */
    public final String id;
    /** Display name shown in the editor. */
    public final String name;

    public boolean enabled;
    public boolean background = true;
    public int x, y;
    public double scale = 1.0;
    /** True once the user has dragged this element; until then it may snap to a default anchor. */
    public boolean userMoved = false;

    /** Current size in unscaled pixels, set by {@link #update}. */
    public int w, h;

    protected HudElement(String id, String name, boolean enabled, int x, int y) {
        this.id = id;
        this.name = name;
        this.enabled = enabled;
        this.x = x;
        this.y = y;
    }

    /** Recompute content and set {@link #w}/{@link #h}. {@code editor} is true inside the HUD editor. */
    public abstract void update(boolean editor);

    /** Draw the element at the origin (the manager has already translated + scaled). */
    public abstract void draw(GuiGraphicsExtractor g);

    /**
     * Preferred anchor on screen before the user has moved the element. Return -1 to keep the stored
     * position. The manager applies these each frame while {@link #userMoved} is false.
     */
    public int defaultX(int screenW) {
        return -1;
    }

    public int defaultY(int screenH) {
        return -1;
    }

    /** Scaled width/height, for layout and the editor's hit box. */
    public int sw() {
        return (int) Math.ceil(w * scale);
    }

    public int sh() {
        return (int) Math.ceil(h * scale);
    }

    protected int accent() {
        return ClientSettings.get().accentColor();
    }

    /** Draws the standard rounded background behind the element when enabled. */
    protected void bg(GuiGraphicsExtractor g) {
        if (background) Draw.round(g, -3, -2, w + 6, h + 4, 4, BG);
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("enabled", enabled);
        o.addProperty("background", background);
        o.addProperty("x", x);
        o.addProperty("y", y);
        o.addProperty("scale", scale);
        o.addProperty("userMoved", userMoved);
        return o;
    }

    public void fromJson(JsonObject o) {
        if (o.has("enabled")) enabled = o.get("enabled").getAsBoolean();
        if (o.has("background")) background = o.get("background").getAsBoolean();
        if (o.has("x")) x = o.get("x").getAsInt();
        if (o.has("y")) y = o.get("y").getAsInt();
        if (o.has("scale")) scale = o.get("scale").getAsDouble();
        if (o.has("userMoved")) userMoved = o.get("userMoved").getAsBoolean();
    }
}
