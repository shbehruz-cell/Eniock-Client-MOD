/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui.render;

import dev.eniock.systems.config.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Small, allocation-light drawing helpers for the ClickGUI. Rounded shapes are built from one
 * anti-aliased circle texture (corners) plus plain fills, so they cost a handful of quads and no shaders.
 */
public final class Draw {
    private Draw() {
    }

    public static final Identifier CIRCLE = tex("circle");
    private static final int CIRCLE_SIZE = 256;

    public enum F {
        REGULAR("regular"), SEMIBOLD("semibold"), BOLD("bold");

        final Style style;

        F(String id) {
            style = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("eniock", id)));
        }
    }

    /** Base size of the TTF fonts in design units (see assets/eniock/font/*.json). */
    private static final float BASE = 13f;

    public static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath("eniock", "textures/gui/" + name + ".png");
    }

    public static Identifier icon(String name) {
        return tex("icon_" + name);
    }

    // ------------------------------------------------------------------ colors

    public static int alpha(int color, float a) {
        int al = (int) (((color >>> 24) & 0xFF) * Math.max(0, Math.min(1, a)));
        return (al << 24) | (color & 0xFFFFFF);
    }

    public static int withAlpha(int rgb, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0, Math.min(1, t));
        int a = (int) (((c1 >>> 24) & 0xFF) + ((((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t));
        int r = (int) (((c1 >> 16) & 0xFF) + ((((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t));
        int g = (int) (((c1 >> 8) & 0xFF) + ((((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t));
        int b = (int) ((c1 & 0xFF) + (((c2 & 0xFF) - (c1 & 0xFF)) * t));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ shapes

    public static void rect(GuiGraphicsExtractor g, float x, float y, float w, float h, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        g.fill(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), color);
    }

    public static void round(GuiGraphicsExtractor g, float x, float y, float w, float h, float r, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        int ix = Math.round(x), iy = Math.round(y), iw = Math.round(x + w) - ix, ih = Math.round(y + h) - iy;
        int ir = Math.round(Math.min(r, Math.min(iw, ih) / 2f));
        if (ir <= 0) {
            g.fill(ix, iy, ix + iw, iy + ih, color);
            return;
        }
        int half = CIRCLE_SIZE / 2;
        g.blit(GuiPipeline.TEXTURED, CIRCLE, ix, iy, 0, 0, ir, ir, half, half, CIRCLE_SIZE, CIRCLE_SIZE, color);
        g.blit(GuiPipeline.TEXTURED, CIRCLE, ix + iw - ir, iy, half, 0, ir, ir, half, half, CIRCLE_SIZE, CIRCLE_SIZE, color);
        g.blit(GuiPipeline.TEXTURED, CIRCLE, ix, iy + ih - ir, 0, half, ir, ir, half, half, CIRCLE_SIZE, CIRCLE_SIZE, color);
        g.blit(GuiPipeline.TEXTURED, CIRCLE, ix + iw - ir, iy + ih - ir, half, half, ir, ir, half, half, CIRCLE_SIZE, CIRCLE_SIZE, color);
        g.fill(ix + ir, iy, ix + iw - ir, iy + ir, color);
        g.fill(ix, iy + ir, ix + iw, iy + ih - ir, color);
        g.fill(ix + ir, iy + ih - ir, ix + iw - ir, iy + ih, color);
    }

    /** Rounded rectangle with only the left corners rounded. */
    public static void roundLeft(GuiGraphicsExtractor g, float x, float y, float w, float h, float r, int color) {
        int ix = Math.round(x), iy = Math.round(y), iw = Math.round(x + w) - ix, ih = Math.round(y + h) - iy;
        int ir = Math.round(Math.min(r, Math.min(iw, ih) / 2f));
        int half = CIRCLE_SIZE / 2;
        g.blit(GuiPipeline.TEXTURED, CIRCLE, ix, iy, 0, 0, ir, ir, half, half, CIRCLE_SIZE, CIRCLE_SIZE, color);
        g.blit(GuiPipeline.TEXTURED, CIRCLE, ix, iy + ih - ir, 0, half, ir, ir, half, half, CIRCLE_SIZE, CIRCLE_SIZE, color);
        g.fill(ix + ir, iy, ix + iw, iy + ir, color);
        g.fill(ix, iy + ir, ix + iw, iy + ih - ir, color);
        g.fill(ix + ir, iy + ih - ir, ix + iw, iy + ih, color);
    }

    /** Rounded outline drawn as an outer shape minus an inner one; only valid over an opaque-ish fill. */
    public static void roundBorder(GuiGraphicsExtractor g, float x, float y, float w, float h, float r, float t, int border, int fill) {
        round(g, x, y, w, h, r, border);
        round(g, x + t, y + t, w - 2 * t, h - 2 * t, Math.max(0, r - t), fill);
    }

    public static void circle(GuiGraphicsExtractor g, float cx, float cy, float radius, int color) {
        int d = Math.max(1, Math.round(radius * 2));
        int x = Math.round(cx - radius), y = Math.round(cy - radius);
        g.blit(GuiPipeline.TEXTURED, CIRCLE, x, y, 0, 0, d, d, CIRCLE_SIZE, CIRCLE_SIZE, CIRCLE_SIZE, CIRCLE_SIZE, color);
    }

    public static void image(GuiGraphicsExtractor g, Identifier id, float x, float y, float w, float h, int texW, int texH, int color) {
        g.blit(GuiPipeline.TEXTURED, id, Math.round(x), Math.round(y), 0, 0, Math.round(w), Math.round(h), texW, texH, texW, texH, color);
    }

    public static void icon(GuiGraphicsExtractor g, String name, float x, float y, float size, int color) {
        image(g, icon(name), x, y, size, size, 64, 64, color);
    }

    // ------------------------------------------------------------------ text

    private static final Map<String, Component> CACHE = new LinkedHashMap<>(512, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Component> eldest) {
            return size() > 1024;
        }
    };

    private static boolean custom() {
        ClientSettings cs = ClientSettings.get();
        return cs == null || cs.customFont.get();
    }

    public static Component comp(String s, F f) {
        boolean c = custom();
        String key = (c ? f.ordinal() : 9) + "\u0000" + s;
        Component comp = CACHE.get(key);
        if (comp == null) {
            MutableComponent m = Component.literal(s);
            if (c) m.setStyle(f.style);
            else if (f != F.REGULAR) m.setStyle(Style.EMPTY.withBold(true));
            comp = m;
            CACHE.put(key, comp);
        }
        return comp;
    }

    private static float unit(float size) {
        return custom() ? size / BASE : size / 9.5f;
    }

    public static float width(String s, F f, float size) {
        Font font = Minecraft.getInstance().font;
        return font.width(comp(s, f)) * unit(size);
    }

    /** Draws text whose top-left is (x, y) in the current pose; size is the CSS-like pixel size. */
    public static void text(GuiGraphicsExtractor g, String s, float x, float y, F f, float size, int color) {
        if (s == null || s.isEmpty() || (color >>> 24) < 4) return;
        float u = unit(size);
        g.pose().pushMatrix();
        g.pose().translate(x, y + (custom() ? -size * 0.12f : size * 0.05f));
        g.pose().scale(u, u);
        g.text(Minecraft.getInstance().font, comp(s, f), 0, 0, color, false);
        g.pose().popMatrix();
    }

    public static void textCentered(GuiGraphicsExtractor g, String s, float cx, float y, F f, float size, int color) {
        text(g, s, cx - width(s, f, size) / 2, y, f, size, color);
    }

    public static void textRight(GuiGraphicsExtractor g, String s, float rx, float y, F f, float size, int color) {
        text(g, s, rx - width(s, f, size), y, f, size, color);
    }

    /** Cuts the string with an ellipsis so it fits into maxW. */
    public static String fit(String s, F f, float size, float maxW) {
        if (width(s, f, size) <= maxW) return s;
        String e = "…";
        int lo = 0, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (width(s.substring(0, mid) + e, f, size) <= maxW) lo = mid;
            else hi = mid - 1;
        }
        return s.substring(0, lo) + e;
    }
}
