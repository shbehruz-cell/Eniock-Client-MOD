/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eniock.gui.render.Draw;
import dev.eniock.gui.render.Draw.F;
import dev.eniock.systems.config.ClientSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Drag-and-drop HUD editor. Move elements around, toggle them on/off, scale them. Elements snap to
 * the screen edges and centre with alignment guides. Everything is saved on close.
 */
public final class HudEditorScreen extends Screen {
    private static final int PANEL_X = 10, PANEL_Y = 10, PANEL_W = 190;
    private static final int ROW_H = 18, LIST_Y = 78;
    private static final float SNAP = 6;

    private HudElement dragging;
    private HudElement selected;
    private float grabDX, grabDY;
    private final List<float[]> guides = new ArrayList<>(); // {x1,y1,x2,y2}

    public HudEditorScreen() {
        super(Component.literal("Eniock HUD"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int accent = ClientSettings.get().accentColor();
        g.fill(0, 0, width, height, 0x99000000);

        // faint centre guides
        Draw.rect(g, width / 2f, 0, 1, height, 0x14FFFFFF);
        Draw.rect(g, 0, height / 2f, width, 1, 0x14FFFFFF);

        // elements
        for (HudElement el : Hud.elements()) {
            el.update(true);
            if (el.w <= 0 || el.h <= 0) continue;
            if (!el.userMoved) {
                int dx = el.defaultX(width);
                if (dx >= 0) el.x = dx;
                int dy = el.defaultY(height);
                if (dy >= 0) el.y = dy;
            }
            el.x = Math.max(0, Math.min(el.x, width - el.sw()));
            el.y = Math.max(0, Math.min(el.y, height - el.sh()));

            g.pose().pushMatrix();
            g.pose().translate(el.x, el.y);
            if (el.scale != 1.0) g.pose().scale((float) el.scale, (float) el.scale);
            el.draw(g);
            g.pose().popMatrix();

            boolean hov = over(el, g.mouseX(), g.mouseY());
            int outline = !el.enabled ? 0x66FF6B6B : (el == selected ? accent : (hov ? accent : 0x40FFFFFF));
            Draw.roundBorder(g, el.x - 2, el.y - 2, el.sw() + 4, el.sh() + 4, 4, 1, outline, 0);
            if (!el.enabled) Draw.text(g, "off", el.x, el.y - 10, F.REGULAR, 7, 0xFFFF6B6B);
            else if (el == selected) Draw.text(g, String.format("x%.1f", el.scale), el.x, el.y - 10, F.REGULAR, 7, accent);
        }

        // alignment guides while dragging
        for (float[] gl : guides) Draw.rect(g, gl[0], gl[1], Math.max(1, gl[2] - gl[0]), Math.max(1, gl[3] - gl[1]), accent);

        renderPanel(g, accent);
    }

    private void renderPanel(GuiGraphicsExtractor g, int accent) {
        List<HudElement> els = Hud.elements();
        int panelH = LIST_Y + els.size() * ROW_H + 44;
        Draw.round(g, PANEL_X, PANEL_Y, PANEL_W, panelH, 8, 0xE60D0D14);
        Draw.text(g, "HUD Editor", PANEL_X + 14, PANEL_Y + 12, F.BOLD, 14, 0xFFE8E8F0);
        Draw.text(g, "Drag to place · right-click: toggle", PANEL_X + 14, PANEL_Y + 32, F.REGULAR, 8, 0xFF9AA0B5);
        Draw.text(g, "scroll: scale · Esc: save & exit", PANEL_X + 14, PANEL_Y + 44, F.REGULAR, 8, 0xFF9AA0B5);

        float y = PANEL_Y + LIST_Y;
        for (HudElement el : els) {
            boolean hov = inRect(g.mouseX(), g.mouseY(), PANEL_X + 8, y, PANEL_W - 16, ROW_H - 2);
            if (el == selected) Draw.round(g, PANEL_X + 8, y, PANEL_W - 16, ROW_H - 2, 4, 0x22FFFFFF);
            else if (hov) Draw.round(g, PANEL_X + 8, y, PANEL_W - 16, ROW_H - 2, 4, 0x14FFFFFF);
            // checkbox
            int box = el.enabled ? accent : 0xFF3A3A48;
            Draw.round(g, PANEL_X + 14, y + 3, 10, 10, 3, box);
            if (el.enabled) Draw.icon(g, "check", PANEL_X + 15, y + 4, 8, 0xFF0D0D14);
            Draw.text(g, el.name, PANEL_X + 32, y + 4, F.SEMIBOLD, 9, el.enabled ? 0xFFE8E8F0 : 0xFF8A8AA0);
            y += ROW_H;
        }

        // reset button
        float by = PANEL_Y + panelH - 32;
        boolean rh = inRect(g.mouseX(), g.mouseY(), PANEL_X + 14, by, PANEL_W - 28, 22);
        Draw.round(g, PANEL_X + 14, by, PANEL_W - 28, 22, 6, rh ? 0x33FF6B6B : 0x22FF6B6B);
        Draw.textCentered(g, "Reset all", PANEL_X + PANEL_W / 2f, by + 7, F.SEMIBOLD, 9, 0xFFFF9A9A);
    }

    // ------------------------------------------------------------------ hit testing

    private boolean over(HudElement el, double mx, double my) {
        return inRect(mx, my, el.x - 2, el.y - 2, el.sw() + 4, el.sh() + 4);
    }

    private boolean inRect(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private HudElement topElementAt(double mx, double my) {
        List<HudElement> els = Hud.elements();
        for (int i = els.size() - 1; i >= 0; i--) {
            HudElement el = els.get(i);
            if (el.w > 0 && over(el, mx, my)) return el;
        }
        return null;
    }

    private boolean inPanel(double mx, double my) {
        int panelH = LIST_Y + Hud.elements().size() * ROW_H + 44;
        return inRect(mx, my, PANEL_X, PANEL_Y, PANEL_W, panelH);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int btn = event.button();

        if (inPanel(mx, my)) {
            handlePanelClick(mx, my);
            return true;
        }

        HudElement el = topElementAt(mx, my);
        if (el == null) {
            selected = null;
            return true;
        }
        selected = el;
        if (btn == GLFW_RIGHT()) {
            el.enabled = !el.enabled;
            Hud.save();
            return true;
        }
        if (btn == InputConstants.MOUSE_BUTTON_LEFT) {
            dragging = el;
            grabDX = (float) (mx - el.x);
            grabDY = (float) (my - el.y);
        }
        return true;
    }

    private int GLFW_RIGHT() {
        return InputConstants.MOUSE_BUTTON_RIGHT;
    }

    private void handlePanelClick(double mx, double my) {
        List<HudElement> els = Hud.elements();
        float y = PANEL_Y + LIST_Y;
        for (HudElement el : els) {
            if (inRect(mx, my, PANEL_X + 8, y, PANEL_W - 16, ROW_H - 2)) {
                // click on the checkbox toggles, elsewhere on the row selects
                if (inRect(mx, my, PANEL_X + 14, y + 3, 16, 12)) {
                    el.enabled = !el.enabled;
                    Hud.save();
                } else {
                    selected = el;
                }
                return;
            }
            y += ROW_H;
        }
        int panelH = LIST_Y + els.size() * ROW_H + 44;
        float by = PANEL_Y + panelH - 32;
        if (inRect(mx, my, PANEL_X + 14, by, PANEL_W - 28, 22)) resetAll();
    }

    private void resetAll() {
        List<HudElement> fresh = HudElements.defaults();
        List<HudElement> cur = Hud.elements();
        for (int i = 0; i < cur.size() && i < fresh.size(); i++) {
            HudElement c = cur.get(i), f = fresh.get(i);
            c.enabled = f.enabled;
            c.background = f.background;
            c.x = f.x;
            c.y = f.y;
            c.scale = f.scale;
            c.userMoved = f.userMoved;
        }
        selected = null;
        Hud.save();
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) {
            dragging = null;
            guides.clear();
            Hud.save();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return false;
        int nx = (int) Math.round(event.x() - grabDX);
        int ny = (int) Math.round(event.y() - grabDY);
        guides.clear();

        int sw = dragging.sw(), sh = dragging.sh();
        // snap X to left / centre / right
        nx = snap(nx, 0, true);
        nx = snap(nx, (width - sw) / 2, true);
        nx = snap(nx, width - sw, true);
        // snap Y to top / centre / bottom
        ny = snap(ny, 0, false);
        ny = snap(ny, (height - sh) / 2, false);
        ny = snap(ny, height - sh, false);

        dragging.x = Math.max(0, Math.min(nx, width - sw));
        dragging.y = Math.max(0, Math.min(ny, height - sh));
        dragging.userMoved = true;
        return true;
    }

    private int snap(int value, int target, boolean vertical) {
        if (Math.abs(value - target) <= SNAP) {
            if (vertical) guides.add(new float[]{target, 0, target + 1, height});
            else guides.add(new float[]{0, target, width, target + 1});
            return target;
        }
        return value;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        HudElement el = topElementAt(mouseX, mouseY);
        if (el == null) el = selected;
        if (el != null && scrollY != 0) {
            el.scale = Math.max(0.5, Math.min(2.0, el.scale + (scrollY > 0 ? 0.1 : -0.1)));
            Hud.save();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Hud.save();
        minecraft.gui.setScreen(null);
    }
}
