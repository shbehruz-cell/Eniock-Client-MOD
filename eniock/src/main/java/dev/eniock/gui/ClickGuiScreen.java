/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui;

import net.minecraft.world.entity.EntityTypes;
import com.mojang.blaze3d.platform.InputConstants;
import dev.eniock.Eniock;
import dev.eniock.gui.render.Draw;
import dev.eniock.gui.render.Draw.F;
import dev.eniock.settings.*;
import dev.eniock.systems.config.ClientSettings;
import dev.eniock.systems.config.ConfigManager;
import dev.eniock.systems.friends.Friends;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Category;
import dev.eniock.systems.modules.Module;
import dev.eniock.systems.modules.Modules;
import dev.eniock.utils.misc.Keybind;
import dev.eniock.utils.render.color.SettingColor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import dev.eniock.utils.misc.input.GLFW;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The Eniock ClickGUI. Immediate-mode: every frame lays out and draws the whole menu in a fixed
 * 1300x800 design space (scaled to the window, never full screen) and records clickable regions.
 * All motion is time-based easing, so it looks the same at 30 or 300 FPS and costs almost nothing.
 */
public class ClickGuiScreen extends Screen {
    // ------------------------------------------------------------------ palette (from the Figma design)
    private static final int BG = 0x0D0D14, SIDEBAR = 0x0A0A10, CARD = 0x11111A, CARD_SEL = 0x16151F, FIELD = 0x13131C,
        BORDER = 0x1F1F2B, BORDER2 = 0x23232F, TEXT = 0xE8E8F0, TEXT2 = 0xC8C8D8, MUTED = 0x8A8AA0, MUTED2 = 0x9A9AB0,
        DIM = 0x6B6B80, LABEL = 0x7A7A90, TRACK = 0x2A2A38, CHIP = 0x1C1C28, SIDE_SEL = 0x1C1A2E, SEG_BG = 0x0B0B11,
        GREEN = 0x4ADE80, RED = 0xFF5C6C;

    private static final float W = 1300, H = 800, RADIUS = 30;
    private static final float SIDE_W = 244, PAD = 28, NEWS_W = 300;
    private static final float LIST_X = SIDE_W + PAD, LIST_R = W - PAD - NEWS_W - 20, LIST_W = LIST_R - LIST_X;
    private static final float BODY_Y = 112, BODY_B = H - 24;

    private enum Page { MODULES, CONFIGS, SETTINGS }

    // remembered between openings
    private static Category lastCategory = Categories.Combat;
    private static Page lastPage = Page.MODULES;
    private static final Set<String> expanded = new HashSet<>();
    private static final Map<String, Float> scrollMemory = new HashMap<>();

    private Category category = lastCategory;
    private Page page = lastPage;

    // ------------------------------------------------------------------ frame state
    private float S = 1, ox, oy;
    private float alpha = 1;
    private long lastNanos;
    private float dt;
    private float mx, my;
    private int accent;

    private final Anim open = new Anim(0);
    private final Anim indicator = new Anim(-1);
    private final Anim content = new Anim(1);
    private final Anim scroll = new Anim(0);
    private float scrollTarget, scrollMax;
    private boolean closing;

    private final Map<String, Anim> expandAnim = new HashMap<>();
    private final Map<String, Float> expandHeight = new HashMap<>();
    private final Map<Object, Anim> toggleAnim = new IdentityHashMap<>();
    private final Map<Object, Anim> hoverAnim = new IdentityHashMap<>();
    private final Set<Object> openColors = Collections.newSetFromMap(new IdentityHashMap<>());

    // interaction
    private record Hit(float x, float y, float w, float h, Runnable click, Drag drag, Runnable right) {
    }

    private interface Drag {
        void at(float x, float y);
    }

    private final List<Hit> hits = new ArrayList<>();
    private final ArrayDeque<float[]> clips = new ArrayDeque<>();
    private Drag dragging;
    private TextField focused;
    private final TextField search = new TextField("Search modules…", 40);
    private final TextField newConfig = new TextField("New config name…", 24);
    private final TextField newFriend = new TextField("Player name…", 16);
    private final Map<Object, TextField> fields = new IdentityHashMap<>();
    /** What is waiting for a key: a Keybind instance plus a callback. */
    private Keybind listening;
    private Runnable listeningDone;
    private ListPopover popover;
    private String tooltip;
    private String toast;
    private final Anim toastAnim = new Anim(0);
    private long toastUntil;
    private String confirmDelete;

    public ClickGuiScreen() {
        super(Component.literal("Eniock"));
        indicator.snap(indicatorTarget());
        scrollTarget = scrollMemory.getOrDefault(scrollKey(), 0f);
        scroll.snap(scrollTarget);
    }

    /** CI self test: window pixel position of the first module's toggle on the current page. */
    public int[] selfTestFirstTogglePos() {
        float x = LIST_X + LIST_W - 16 - 20, y = BODY_Y + 32;
        double sc = minecraft.getWindow().getGuiScale();
        var win = minecraft.getWindow();
        dev.eniock.Eniock.LOG.info("TRACE window x={} y={} w={} h={} scale={}", win.getX(), win.getY(), win.getWidth(), win.getHeight(), sc);
        return new int[]{win.getX() + (int) ((ox + x * S) * sc), win.getY() + (int) ((oy + y * S) * sc)};
    }

    /** CI self test: window pixel position of a sidebar category. */
    public int[] selfTestCategoryPos(int index) {
        float x = 100, y = 124 + index * 48 + 22;
        double sc = minecraft.getWindow().getGuiScale();
        var win = minecraft.getWindow();
        dev.eniock.Eniock.LOG.info("TRACE window x={} y={} w={} h={} scale={}", win.getX(), win.getY(), win.getWidth(), win.getHeight(), sc);
        return new int[]{win.getX() + (int) ((ox + x * S) * sc), win.getY() + (int) ((oy + y * S) * sc)};
    }

    public Category selfTestCategory() {
        return category;
    }

    /** CI self test: true if the search box currently has keyboard focus. */
    public boolean selfTestSearchFocused() {
        return focused == search;
    }

    /** CI self test: feed a string through the real charTyped path (as if typed). */
    public void selfTestType(String text) {
        for (int cp : text.codePoints().toArray()) charTyped(new net.minecraft.client.input.CharacterEvent(cp));
    }

    /** CI self test: number of modules currently shown (after search filter). */
    public int selfTestVisibleCount() {
        return visibleModules().size();
    }

    /** CI self test: pixel position of the search box. */
    public int[] selfTestSearchPos() {
        float x = W - PAD - 280 + 140, y = PAD + 8 + 21;
        double sc = minecraft.getWindow().getGuiScale();
        var win = minecraft.getWindow();
        return new int[]{win.getX() + (int) ((ox + x * S) * sc), win.getY() + (int) ((oy + y * S) * sc)};
    }

    /** Used by the CI self test only. */
    public void selfTestStep(int step) {
        switch (step) {
            case 1 -> {
                expanded.add("kill-aura");
                search.set("kill");
            }
            case 2 -> {
                search.clear();
                switchTo(Page.MODULES, Categories.Movement);
            }
            case 3 -> switchTo(Page.CONFIGS, category);
            case 4 -> switchTo(Page.SETTINGS, category);
            case 5 -> {
                switchTo(Page.MODULES, Categories.Combat);
                Module ka = Modules.get().get("kill-aura");
                for (SettingGroup sg : ka.settings.groups)
                    for (Setting<?> st : sg.settings)
                        if (st instanceof EntityTypeListSetting e && popover == null) openEntityPopover(e);
            }
            default -> {
            }
        }
    }

    // ================================================================== screen plumbing

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        if (ClientSettings.get().blur.get()) extractBlurredBackground(g);
    }

    @Override
    public void onClose() {
        if (!closing) {
            closing = true;
            open.to(0);
            focused = null;
            listening = null;
            GuiKeyEvents.canUseKeys = true;
        }
    }

    @Override
    public void removed() {
        lastCategory = category;
        lastPage = page;
        scrollMemory.put(scrollKey(), scrollTarget);
        GuiKeyEvents.canUseKeys = true;
        ConfigManager.flushIfDirty();
    }

    private String scrollKey() {
        return page == Page.MODULES ? "m:" + category.name : page.name();
    }

    // ================================================================== render

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        g0 = g;
        long now = System.nanoTime();
        dt = lastNanos == 0 ? 0 : Math.min(0.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;

        if (!closing) open.to(1);
        float o = open.update(dt, 11);
        if (closing && o < 0.02f) {
            minecraft.gui.setScreen(null);
            return;
        }
        float ease = 1 - (1 - o) * (1 - o);
        alpha = Math.min(1, o * 1.4f);

        ClientSettings cs = ClientSettings.get();
        accent = cs.accentColor();
        float base = Math.min(width * 0.84f / W, height * 0.88f / H);
        S = base * (0.94f + 0.06f * ease);
        ox = (width - W * S) / 2;
        oy = (height - H * S) / 2 + (1 - ease) * 10;
        mx = (g.mouseX() - ox) / S;
        my = (g.mouseY() - oy) / S;

        hits.clear();
        clips.clear();
        tooltip = null;

        // dim the world a little outside the panel
        g.fill(0, 0, width, height, Draw.withAlpha(0, (int) (60 * alpha)));

        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(S, S);

        int panelAlpha = (int) (255 * cs.opacity.get() / 100f);
        Draw.round(g, 0, 0, W, H, RADIUS, c(Draw.withAlpha(BG, panelAlpha)));
        renderSidebar(g, panelAlpha);

        content.update(dt, 9);
        float ce = content.value;
        float slide = (1 - ce) * 18;
        float savedAlpha = alpha;
        alpha *= Math.min(1, 0.15f + ce);
        g.pose().pushMatrix();
        g.pose().translate(0, slide);
        switch (page) {
            case MODULES -> renderModulesPage(g);
            case CONFIGS -> renderConfigsPage(g);
            case SETTINGS -> renderSettingsPage(g);
        }
        g.pose().popMatrix();
        alpha = savedAlpha;

        if (popover != null) popover.render(g);
        renderToast(g);
        g.pose().popMatrix();

        if (tooltip != null && popover == null && dragging == null) renderTooltip(g);
        GuiKeyEvents.canUseKeys = focused == null && listening == null;
    }

    private int c(int argb) {
        return Draw.alpha(argb, alpha);
    }

    private int c(int rgb, int a) {
        return Draw.alpha(Draw.withAlpha(rgb, a), alpha);
    }

    private int ca(int rgb) {
        return c(rgb, 255);
    }

    // ------------------------------------------------------------------ sidebar

    private float indicatorTarget() {
        if (page == Page.CONFIGS) return clientItemY(0);
        if (page == Page.SETTINGS) return clientItemY(1);
        return 124 + Categories.ALL.indexOf(category) * 48;
    }

    private float clientItemY(int i) {
        return 124 + Categories.ALL.size() * 48 + 32 + i * 48;
    }

    private void renderSidebar(GuiGraphicsExtractor g, int panelAlpha) {
        Draw.roundLeft(g, 0, 0, SIDE_W, H, RADIUS, c(Draw.withAlpha(SIDEBAR, panelAlpha)));
        Draw.rect(g, SIDE_W - 1, 0, 1, H, c(BORDER, panelAlpha));

        // logo
        Draw.round(g, 24, 28, 44, 44, 12, ca(accent));
        Draw.icon(g, "logo", 34, 38, 24, ca(BG));
        Draw.text(g, "Eniock", 80, 32, F.BOLD, 21, ca(TEXT));
        Draw.text(g, "v" + Eniock.VERSION + " · Fabric 26.4", 80, 58, F.REGULAR, 11, ca(MUTED));

        Draw.text(g, "MODULES", 28, 104, F.SEMIBOLD, 11, ca(LABEL));

        indicator.to(indicatorTarget());
        float iy = indicator.update(dt, 14);
        Draw.round(g, 18, iy, SIDE_W - 36, 44, 10, ca(SIDE_SEL));
        Draw.round(g, 18, iy + 13, 3, 18, 1.5f, ca(accent));

        float y = 124;
        for (Category cat : Categories.ALL) {
            boolean sel = page == Page.MODULES && cat == category && search.isEmpty();
            boolean hov = hover(18, y, SIDE_W - 36, 44);
            float h = hoverAnim(cat, hov && !sel);
            if (h > 0.01f) Draw.round(g, 18, y, SIDE_W - 36, 44, 10, c(SIDE_SEL, (int) (110 * h)));
            int fg = sel ? 0xFFFFFF : Draw.lerp(0xFFA0A0B4, 0xFFE0E0EA, h) & 0xFFFFFF;
            Draw.icon(g, cat.icon, 32, y + 13, 18, ca(fg));
            Draw.text(g, cat.name, 62, y + 14, F.SEMIBOLD, 14, ca(fg));
            String count = String.valueOf(Modules.get().getGroup(cat).size());
            Draw.textRight(g, count, SIDE_W - 32, y + 15, F.REGULAR, 12, ca(sel ? accent : DIM));
            final Category cc = cat;
            hit(18, y, SIDE_W - 36, 44, () -> switchTo(Page.MODULES, cc));
            y += 48;
        }

        y += 8;
        Draw.text(g, "KLIENT", 28, y + 4, F.SEMIBOLD, 11, ca(LABEL));
        y += 24;
        String[][] items = {{"configs", "Configs"}, {"settings", "Settings"}};
        for (int i = 0; i < 2; i++) {
            Page p = i == 0 ? Page.CONFIGS : Page.SETTINGS;
            boolean sel = page == p;
            boolean hov = hover(18, y, SIDE_W - 36, 44);
            float h = hoverAnim(items[i][0], hov && !sel);
            if (h > 0.01f) Draw.round(g, 18, y, SIDE_W - 36, 44, 10, c(SIDE_SEL, (int) (110 * h)));
            int fg = sel ? 0xFFFFFF : Draw.lerp(0xFFA0A0B4, 0xFFE0E0EA, h) & 0xFFFFFF;
            Draw.icon(g, items[i][0], 32, y + 13, 18, ca(fg));
            Draw.text(g, items[i][1], 62, y + 14, F.SEMIBOLD, 14, ca(fg));
            hit(18, y, SIDE_W - 36, 44, () -> switchTo(p, category));
            y += 48;
        }

        // profile card (player name at the bottom, as in the design)
        float py = H - 18 - 62;
        Draw.roundBorder(g, 18, py, SIDE_W - 36, 62, 12, 1, ca(BORDER), ca(FIELD));
        Draw.round(g, 30, py + 13, 36, 36, 9, ca(0x2A2540));
        PlayerSkin skin = minecraft.player != null ? minecraft.player.getSkin() : DefaultPlayerSkin.get(minecraft.getUser().getProfileId());
        if (alpha > 0.6f) PlayerFaceExtractor.extractRenderState(g, skin, 32, (int) py + 15, 32);
        String name = minecraft.getUser().getName();
        Draw.text(g, Draw.fit(name, F.SEMIBOLD, 13, 120), 76, py + 15, F.SEMIBOLD, 13, ca(TEXT));
        Draw.text(g, Draw.fit("Config: " + ConfigManager.active(), F.REGULAR, 11, 120), 76, py + 35, F.REGULAR, 11, ca(MUTED));
        Draw.circle(g, SIDE_W - 36, py + 31, 4, ca(GREEN));
    }

    private void switchTo(Page p, Category cat) {
        if (p == page && cat == category && search.isEmpty()) return;
        scrollMemory.put(scrollKey(), scrollTarget);
        page = p;
        category = cat;
        search.clear();
        if (focused == search) focused = null;
        popover = null;
        confirmDelete = null;
        scrollTarget = scrollMemory.getOrDefault(scrollKey(), 0f);
        scroll.snap(scrollTarget);
        content.snap(0);
        content.to(1);
    }

    // ------------------------------------------------------------------ header

    private void renderHeader(GuiGraphicsExtractor g, String title, String subtitle, boolean withSearch) {
        Draw.text(g, title, LIST_X, PAD + 2, F.BOLD, 28, ca(TEXT));
        Draw.text(g, subtitle, LIST_X, PAD + 42, F.REGULAR, 13, ca(MUTED));
        if (!withSearch) return;
        float sx = W - PAD - 280, sy = PAD + 8, sw = 280, sh = 42;
        boolean f = focused == search;
        Draw.roundBorder(g, sx, sy, sw, sh, 10, 1, ca(f ? accent : BORDER2), ca(FIELD));
        Draw.icon(g, "search", sx + 14, sy + 13, 16, ca(MUTED));
        search.render(g, sx + 38, sy + 14, sw - 100, 13);
        Draw.roundBorder(g, sx + sw - 56, sy + 11, 44, 20, 5, 1, ca(TRACK), ca(FIELD));
        Draw.textCentered(g, "Ctrl F", sx + sw - 34, sy + 15, F.REGULAR, 11, ca(DIM));
        hit(sx, sy, sw, sh, () -> focus(search));
    }

    // ------------------------------------------------------------------ modules page

    private List<Module> visibleModules() {
        if (search.isEmpty()) return Modules.get().getGroup(category);
        String q = search.text().toLowerCase(Locale.ROOT);
        List<Module> out = new ArrayList<>();
        for (Module m : Modules.get().getAll()) {
            if (m.title.toLowerCase(Locale.ROOT).contains(q) || m.name.contains(q)
                || m.displayDescription().toLowerCase(Locale.ROOT).contains(q)) out.add(m);
        }
        return out;
    }

    private void renderModulesPage(GuiGraphicsExtractor g) {
        List<Module> mods = visibleModules();
        int on = 0;
        for (Module m : mods) if (m.isActive()) on++;
        if (search.isEmpty()) renderHeader(g, category.name, on + " / " + mods.size() + " enabled", true);
        else renderHeader(g, "Search", mods.size() + " results", true);

        float vy = BODY_Y, vh = BODY_B - BODY_Y;
        float y = vy - scroll.update(dt, 16);
        pushClip(g, LIST_X - 4, vy, LIST_W + 8, vh);
        float start = y;
        for (Module m : mods) {
            y += renderModule(g, m, LIST_X, y, LIST_W) + 10;
        }
        if (mods.isEmpty()) Draw.textCentered(g, "Hech narsa topilmadi", LIST_X + LIST_W / 2, vy + 40, F.REGULAR, 13, ca(DIM));
        popClip(g);
        setScrollBounds(y - start - 10, vh, LIST_X, vy, LIST_W, vh);

        renderNews(g);
    }

    private float renderModule(GuiGraphicsExtractor g, Module m, float x, float y, float w) {
        String key = m.name;
        Anim ex = expandAnim.computeIfAbsent(key, k -> new Anim(expanded.contains(k) ? 1 : 0));
        ex.to(expanded.contains(key) ? 1 : 0);
        float e = ex.update(dt, 13);
        float sh = expandHeight.getOrDefault(key, 0f);
        float total = 64 + sh * e;

        // skip work for rows fully outside the viewport
        float[] clip = clips.peek();
        if (clip != null && (y > clip[1] + clip[3] || y + total < clip[1])) return total;

        boolean hov = hover(x, y, w, 64);
        float h = hoverAnim(m, hov);
        int bg = Draw.lerp(0xFF000000 | CARD, 0xFF000000 | CARD_SEL, Math.max(h * 0.7f, e));
        Draw.roundBorder(g, x, y, w, total, 12, 1, ca(e > 0.02f ? Draw.lerp(0xFF000000 | BORDER, accent, e * 0.6f) & 0xFFFFFF : BORDER), ca(bg & 0xFFFFFF));

        Draw.text(g, m.title, x + 16, y + 14, F.SEMIBOLD, 15, ca(TEXT));
        float rightX = x + w - 16;
        // toggle
        float tx = rightX - 40;
        renderSwitch(g, m, tx, y + 21, 40, 22, m.isActive());
        // chevron
        float chx = tx - 30;
        g.pose().pushMatrix();
        g.pose().translate(chx + 8, y + 32);
        g.pose().rotate((float) Math.PI * e);
        Draw.icon(g, "chevron", -8, -8, 16, ca(Draw.lerp(0xFF6B6B80, 0xFFE8E8F0, Math.max(h, e)) & 0xFFFFFF));
        g.pose().popMatrix();
        // keybind chip
        float descMax = chx - 12 - (x + 16);
        if (m.keybind.isSet()) {
            String k = m.keybind.toString() + (m.toggleOnBindRelease ? " · Hold" : "");
            float kw = Draw.width(k, F.SEMIBOLD, 11) + 16;
            float kx = chx - 12 - kw;
            Draw.roundBorder(g, kx, y + 22, kw, 20, 6, 1, ca(TRACK), ca(CHIP));
            Draw.text(g, k, kx + 8, y + 26, F.SEMIBOLD, 11, ca(0xB8B8CC));
            descMax = kx - 12 - (x + 16);
        }
        float titleW = Draw.width(m.title, F.SEMIBOLD, 15);
        Draw.text(g, Draw.fit(m.displayDescription(), F.REGULAR, 12.5f, descMax), x + 16, y + 38, F.REGULAR, 12.5f, ca(MUTED2));
        if (m.settings.count() > 0 && e < 0.5f) {
            Draw.text(g, m.settings.count() + " settings", x + 24 + titleW, y + 17, F.REGULAR, 11, c(LABEL, (int) (255 * (1 - e * 2))));
        }

        // row first, toggle last: clicks test the newest region first
        hit(x, y, w, 64, () -> {
            if (!expanded.remove(key)) expanded.add(key);
        });
        hit(tx - 4, y + 16, 48, 32, m::toggle);

        if (e > 0.001f) {
            pushClip(g, x, y + 64, w, sh * e);
            float sy = y + 64;
            float used = renderModuleKeybind(g, m, x + 16, sy, w - 32);
            used += renderSettings(g, m.settings, x + 16, sy + used, w - 32, false);
            used += 12;
            popClip(g);
            expandHeight.put(key, used);
        }
        return total;
    }

    private float renderModuleKeybind(GuiGraphicsExtractor g, Module m, float x, float y, float w) {
        Draw.rect(g, x, y, w, 1, ca(BORDER));
        float ry = y + 12;
        Draw.text(g, "Bind", x, ry + 9, F.REGULAR, 13, ca(TEXT2));
        boolean lis = listening == m.keybind;
        String label = lis ? "Press a key…" : (m.keybind.isSet() ? m.keybind.toString() : "None");
        float kw = Math.max(64, Draw.width(label, F.SEMIBOLD, 12) + 24);
        float kx = x + 64;
        Draw.roundBorder(g, kx, ry, kw, 30, 8, 1, ca(lis ? accent : TRACK), ca(CHIP));
        Draw.textCentered(g, label, kx + kw / 2, ry + 9, F.SEMIBOLD, 12, ca(lis ? accent : TEXT));
        hit(kx, ry, kw, 30, () -> listen(m.keybind, ConfigManager::markDirty));

        // Toggle / Hold segmented control
        float sx = kx + kw + 12;
        segmented(g, new String[]{"Toggle", "Hold"}, m.toggleOnBindRelease ? 1 : 0, sx, ry, 140, 30, i -> {
            m.toggleOnBindRelease = i == 1;
            ConfigManager.markDirty();
        }, m.keybind);

        // Tozalash
        float cx = sx + 152;
        boolean hv = hover(cx, ry, 84, 30);
        Draw.round(g, cx, ry, 84, 30, 8, ca(hv ? 0x24243A : CHIP));
        Draw.textCentered(g, "Tozalash", cx + 42, ry + 9, F.SEMIBOLD, 12, ca(TEXT2));
        hit(cx, ry, 84, 30, () -> {
            m.keybind.reset();
            if (listening == m.keybind) listening = null;
            ConfigManager.markDirty();
        });
        return 54;
    }

    // ------------------------------------------------------------------ news

    private static final String[][] NEWS = {
        {"news_release", "Eniock v0.1 released", "New menu, 80+ modules and configs."},
        {"news_crystal", "Crystal PvP pack", "CrystalAura, AnchorAura, BedAura, Surround."},
        {"news_configs", "Configs section", "Save and switch your setups."},
    };

    private void renderNews(GuiGraphicsExtractor g) {
        float x = W - PAD - NEWS_W, y = BODY_Y;
        Draw.text(g, "NEWS", x, y - 2, F.SEMIBOLD, 11, ca(accent));
        y += 22;
        pushClip(g, x, y, NEWS_W, BODY_B - y);
        float ih = NEWS_W * 9 / 16f;
        for (String[] n : NEWS) {
            Draw.image(g, Draw.tex(n[0]), x, y, NEWS_W, ih, 640, 360, ca(0xFFFFFF));
            Draw.text(g, n[1], x + 2, y + ih + 10, F.SEMIBOLD, 14, ca(TEXT));
            Draw.text(g, Draw.fit(n[2], F.REGULAR, 12, NEWS_W - 4), x + 2, y + ih + 30, F.REGULAR, 12, ca(MUTED2));
            y += ih + 62;
        }
        popClip(g);
    }

    // ------------------------------------------------------------------ settings widgets

    private static final Map<String, String> GROUP_NAMES = Map.of(
        "__none__", "__none__");

    private float renderSettings(GuiGraphicsExtractor g, Settings settings, float x, float y, float w, boolean headers) {
        float start = y;
        boolean multi = settings.groups.size() > 1;
        for (SettingGroup group : settings.groups) {
            boolean any = false;
            for (Setting<?> s : group.settings) if (s.isVisible()) { any = true; break; }
            if (!any) continue;
            if (multi || headers) {
                y += 8;
                Draw.text(g, GROUP_NAMES.getOrDefault(group.name, group.name).toUpperCase(Locale.ROOT), x, y + 4, F.SEMIBOLD, 11, ca(accent));
                y += 22;
            }
            for (Setting<?> s : group.settings) {
                if (!s.isVisible()) continue;
                y += renderSetting(g, s, x, y, w);
            }
        }
        return y - start;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private float renderSetting(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w) {
        float[] clip = clips.peek();
        boolean visible = clip == null || (y < clip[1] + clip[3] + 60 && y + 200 > clip[1]);
        if (hover(x, y, w, 30) && !s.description.isEmpty()) tooltip = s.description;

        if (s instanceof BoolSetting b) {
            if (visible) {
                label(g, s, x, y + 8);
                renderSwitch(g, b, x + w - 34, y + 6, 34, 18, b.get());
            }
            hit(x, y, w, 30, () -> b.set(!b.get()));
            return 32;
        }
        if (s instanceof IntSetting is) {
            if (visible) {
                double min = is.sliderMin, max = Math.max(is.sliderMax, is.sliderMin + 1);
                slider(g, s, x, y, w, String.valueOf(is.get()), (is.get() - min) / (max - min), f -> {
                    int v = (int) Math.round(min + f * (max - min));
                    is.set(Math.max(is.min, Math.min(is.max, v)));
                });
            }
            return 46;
        }
        if (s instanceof DoubleSetting ds) {
            if (visible) {
                double min = ds.sliderMin, max = Math.max(ds.sliderMax, ds.sliderMin + 0.001);
                slider(g, s, x, y, w, ds.display(), (ds.get() - min) / (max - min), f -> {
                    double v = min + f * (max - min);
                    double p = Math.pow(10, ds.decimalPlaces);
                    v = Math.round(v * p) / p;
                    ds.set(Math.max(ds.min, Math.min(ds.max, v)));
                });
            }
            return 46;
        }
        if (s instanceof RangeSetting rs) {
            if (visible) rangeSlider(g, rs, x, y, w);
            return 46;
        }
        if (s instanceof EnumSetting<?> es) {
            Enum<?>[] values = es.getValues();
            String[] names = new String[values.length];
            float total = 0;
            for (int i = 0; i < values.length; i++) {
                names[i] = EnumSetting.prettyName(values[i]);
                total += Draw.width(names[i], F.SEMIBOLD, 12) + 20;
            }
            int idx = Arrays.asList(values).indexOf(es.get());
            Setting<Enum<?>> raw = (Setting<Enum<?>>) (Setting) es;
            if (values.length <= 5 && total <= w) {
                if (visible) label(g, s, x, y + 2);
                segmented(g, names, idx, x, y + 22, w, 30, i -> raw.set(values[i]), s);
                return 62;
            }
            if (visible) label(g, s, x, y + 8);
            float pw = Math.min(220, Math.max(120, Draw.width(names[Math.max(0, idx)], F.SEMIBOLD, 12) + 56));
            float px = x + w - pw;
            if (visible) {
                Draw.roundBorder(g, px, y + 1, pw, 28, 8, 1, ca(BORDER), ca(SEG_BG));
                Draw.textCentered(g, "‹", px + 12, y + 7, F.SEMIBOLD, 13, ca(MUTED));
                Draw.textCentered(g, "›", px + pw - 12, y + 7, F.SEMIBOLD, 13, ca(MUTED));
                Draw.textCentered(g, Draw.fit(names[Math.max(0, idx)], F.SEMIBOLD, 12, pw - 44), px + pw / 2, y + 8, F.SEMIBOLD, 12, ca(TEXT));
            }
            hit(px, y, pw / 2, 30, () -> es.cycle(true));
            hit(px + pw / 2, y, pw / 2, 30, () -> es.cycle(false));
            return 34;
        }
        if (s instanceof ColorSetting cs) {
            SettingColor col = cs.get();
            if (visible) {
                label(g, s, x, y + 8);
                Draw.roundBorder(g, x + w - 40, y + 5, 40, 20, 6, 1, ca(TRACK), 0xFF000000 | (col.getPacked() & 0xFFFFFF));
            }
            hit(x, y, w, 30, () -> {
                if (!openColors.remove(cs)) openColors.add(cs);
            });
            if (!openColors.contains(cs)) return 32;
            float yy = y + 34;
            String[] ch = {"R", "G", "B", "A"};
            for (int i = 0; i < 4; i++) {
                final int ci = i;
                int v = i == 0 ? col.r : i == 1 ? col.g : i == 2 ? col.b : col.a;
                int tint = i == 0 ? 0xFF5C6C : i == 1 ? 0x4ADE80 : i == 2 ? 0x5B9DFF : 0xC8C8D8;
                miniSlider(g, ch[i], cs, ci, x + 12, yy, w - 12, v, tint, val -> {
                    if (ci == 0) col.r = val;
                    else if (ci == 1) col.g = val;
                    else if (ci == 2) col.b = val;
                    else col.a = val;
                    cs.onChanged();
                });
                yy += 26;
            }
            Draw.text(g, "Kamalak (rainbow)", x + 12, yy + 6, F.REGULAR, 12, ca(TEXT2));
            renderSwitch(g, col, x + w - 34, yy + 3, 34, 18, col.rainbow);
            hit(x, yy, w, 26, () -> {
                col.rainbow = !col.rainbow;
                cs.onChanged();
            });
            return yy + 30 - y;
        }
        if (s instanceof KeybindSetting ks) {
            Keybind kb = ks.get();
            boolean lis = listening == kb;
            String lab = lis ? "Press a key…" : (kb.isSet() ? kb.toString() : "None");
            float kw = Math.max(64, Draw.width(lab, F.SEMIBOLD, 12) + 24);
            if (visible) {
                label(g, s, x, y + 8);
                Draw.roundBorder(g, x + w - kw, y + 1, kw, 28, 8, 1, ca(lis ? accent : TRACK), ca(CHIP));
                Draw.textCentered(g, lab, x + w - kw / 2, y + 9, F.SEMIBOLD, 12, ca(lis ? accent : TEXT));
            }
            hit(x + w - kw, y, kw, 30, () -> listen(kb, ks::onChanged));
            return 34;
        }
        if (s instanceof StringSetting ss) {
            TextField tf = fields.computeIfAbsent(ss, k -> {
                TextField t = new TextField("", 256);
                t.set(ss.get());
                t.onChange = ss::set;
                return t;
            });
            if (focused != tf && !tf.text().equals(ss.get())) tf.set(ss.get());
            float fw = Math.min(w * 0.6f, 320);
            if (visible) {
                label(g, s, x, y + 8);
                Draw.roundBorder(g, x + w - fw, y + 1, fw, 28, 8, 1, ca(focused == tf ? accent : BORDER), ca(FIELD));
                tf.render(g, x + w - fw + 10, y + 8, fw - 20, 12);
            }
            hit(x + w - fw, y, fw, 30, () -> focus(tf));
            return 34;
        }
        if (s instanceof StringListSetting sls) {
            List<String> list = sls.get();
            if (visible) label(g, s, x, y + 4);
            float yy = y + 24;
            for (int i = 0; i < list.size(); i++) {
                final int idx = i;
                Draw.round(g, x, yy, w, 26, 7, ca(SEG_BG));
                Draw.text(g, Draw.fit(list.get(i), F.REGULAR, 12, w - 40), x + 10, yy + 7, F.REGULAR, 12, ca(TEXT2));
                Draw.icon(g, "close", x + w - 22, yy + 6, 14, ca(hover(x + w - 26, yy, 26, 26) ? RED : DIM));
                hit(x + w - 26, yy, 26, 26, () -> {
                    list.remove(idx);
                    sls.onChanged();
                });
                yy += 30;
            }
            TextField tf = fields.computeIfAbsent(sls, k -> {
                TextField t = new TextField("+ add (Enter)", 256);
                t.onEnter = v -> {
                    if (!v.isBlank()) {
                        list.add(v);
                        sls.onChanged();
                    }
                    t.clear();
                };
                return t;
            });
            Draw.roundBorder(g, x, yy, w, 26, 7, 1, ca(focused == tf ? accent : BORDER), ca(FIELD));
            tf.render(g, x + 10, yy + 7, w - 20, 12);
            hit(x, yy, w, 26, () -> focus(tf));
            return yy + 30 - y;
        }
        if (s instanceof EntityTypeListSetting ets) {
            return entityListSetting(g, ets, x, y, w, visible);
        }
        if (s instanceof RegistryListSetting<?, ?> rls) {
            Function<Object, String> nm = o -> o instanceof Block bl ? bl.getName().getString()
                : o instanceof Item it ? it.getDefaultInstance().getHoverName().getString() : String.valueOf(o);
            return listSetting(g, s, x, y, w, visible, rls.get().size(), () -> {
                RegistryListSetting<Object, Collection<Object>> r = (RegistryListSetting<Object, Collection<Object>>) (RegistryListSetting) rls;
                popover = new ListPopover(s.title, new ArrayList<>(r.allValues()), nm, new LinkedHashSet<>(r.get()), null, sel -> {
                    r.get().clear();
                    r.get().addAll(sel);
                    r.onChanged();
                });
            });
        }
        if (s instanceof ModuleListSetting mls) {
            return listSetting(g, s, x, y, w, visible, mls.get().size(), () ->
                popover = new ListPopover(s.title, new ArrayList<>(Modules.get().getAll()), o -> ((Module) o).title,
                    new LinkedHashSet<>(mls.get()), null, sel -> {
                    mls.get().clear();
                    for (Object o : sel) mls.get().add((Module) o);
                    mls.onChanged();
                }));
        }
        // fallback
        if (visible) {
            label(g, s, x, y + 8);
            Draw.textRight(g, s.display(), x + w, y + 8, F.SEMIBOLD, 12, ca(TEXT));
        }
        return 32;
    }

    private void label(GuiGraphicsExtractor g, Setting<?> s, float x, float y) {
        Draw.text(g, s.title, x, y, F.REGULAR, 13, ca(TEXT2));
    }

    private float listSetting(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w, boolean visible, int count, Runnable edit) {
        float bw = 92;
        if (visible) {
            label(g, s, x, y + 8);
            Draw.textRight(g, count + " selected", x + w - bw - 12, y + 9, F.REGULAR, 12, ca(MUTED));
            boolean hv = hover(x + w - bw, y + 1, bw, 28);
            Draw.round(g, x + w - bw, y + 1, bw, 28, 8, ca(hv ? 0x24243A : CHIP));
            Draw.textCentered(g, "Tahrirlash", x + w - bw / 2, y + 8, F.SEMIBOLD, 12, ca(TEXT));
        }
        hit(x + w - bw, y, bw, 30, edit);
        return 34;
    }

    private float entityListSetting(GuiGraphicsExtractor g, EntityTypeListSetting s, float x, float y, float w, boolean visible) {
        Set<EntityType<?>> sel = s.get();
        float bw = 92;
        if (visible) {
            label(g, s, x, y + 8);
            Draw.textRight(g, sel.size() + " selected", x + w - bw - 12, y + 9, F.REGULAR, 12, ca(MUTED));
            boolean hv = hover(x + w - bw, y + 1, bw, 28);
            Draw.round(g, x + w - bw, y + 1, bw, 28, 8, ca(hv ? 0x24243A : CHIP));
            Draw.textCentered(g, "Tahrirlash", x + w - bw / 2, y + 8, F.SEMIBOLD, 12, ca(TEXT));
        }
        hit(x + w - bw, y, bw, 30, () -> openEntityPopover(s));

        // chips: groups that are (mostly) included, then +X extra entries and -Y excluded entries
        List<String> chips = new ArrayList<>();
        int plus = 0, minus = 0;
        for (Map.Entry<EntityTypeListSetting.Group, List<EntityType<?>>> e : s.grouped().entrySet()) {
            int n = 0;
            for (EntityType<?> t : e.getValue()) if (sel.contains(t)) n++;
            int size = e.getValue().size();
            if (size == 0) continue;
            if (n * 2 >= size && n > 0) {
                chips.add(e.getKey().title);
                minus += size - n;
            } else plus += n;
        }
        if (!visible) return chips.isEmpty() && plus == 0 && minus == 0 ? 34 : 66;
        float cx = x, cy = y + 34;
        boolean anyChip = false;
        for (String ch : chips) {
            float cw = Draw.width(ch, F.SEMIBOLD, 12) + 20;
            Draw.round(g, cx, cy, cw, 24, 12, c(accent & 0xFFFFFF, 46));
            Draw.text(g, ch, cx + 10, cy + 6, F.SEMIBOLD, 12, ca(accent));
            cx += cw + 6;
            anyChip = true;
        }
        if (plus > 0) {
            String t = "+" + plus;
            float cw = Draw.width(t, F.SEMIBOLD, 12) + 20;
            Draw.round(g, cx, cy, cw, 24, 12, ca(CHIP));
            Draw.text(g, t, cx + 10, cy + 6, F.SEMIBOLD, 12, ca(TEXT2));
            cx += cw + 6;
            anyChip = true;
        }
        if (minus > 0) {
            String t = "−" + minus;
            float tw = Draw.width(t, F.SEMIBOLD, 12);
            float cw = tw + 20;
            Draw.round(g, cx, cy, cw, 24, 12, ca(CHIP));
            Draw.text(g, t, cx + 10, cy + 6, F.SEMIBOLD, 12, ca(DIM));
            Draw.rect(g, cx + 9, cy + 12, tw + 2, 1, ca(DIM));
            anyChip = true;
        }
        if (!anyChip) {
            Draw.text(g, "Hech narsa tanlanmagan", x, cy + 6, F.REGULAR, 12, ca(DIM));
        }
        return 66;
    }

    private void openEntityPopover(EntityTypeListSetting s) {
        Map<String, List<Object>> groups = new LinkedHashMap<>();
        for (Map.Entry<EntityTypeListSetting.Group, List<EntityType<?>>> e : s.grouped().entrySet()) {
            if (!e.getValue().isEmpty()) groups.put(e.getKey().title, new ArrayList<>(e.getValue()));
        }
        List<Object> all = new ArrayList<>(s.allValues());
        popover = new ListPopover(s.title, all, o -> ((EntityType<?>) o).getDescription().getString(),
            new LinkedHashSet<>(s.get()), groups, sel -> {
            s.get().clear();
            for (Object o : sel) s.get().add((EntityType<?>) o);
            s.onChanged();
        });
        popover.presets.put("Players", work -> work.add(EntityTypes.PLAYER));
        List<Object> monsters = groups.get(EntityTypeListSetting.Group.MONSTERS.title);
        if (monsters != null) popover.presets.put("Monsters", work -> work.addAll(monsters));
    }

    private void renderSwitch(GuiGraphicsExtractor g, Object key, float x, float y, float w, float h, boolean on) {
        Anim a = toggleAnim.computeIfAbsent(key, k -> new Anim(on ? 1 : 0));
        a.to(on ? 1 : 0);
        float t = a.update(dt, 16);
        Draw.round(g, x, y, w, h, h / 2, ca(Draw.lerp(0xFF000000 | TRACK, accent, t) & 0xFFFFFF));
        float k = h - 6;
        Draw.circle(g, x + 3 + k / 2 + (w - 6 - k) * t, y + h / 2, k / 2, ca(0xFFFFFF));
    }

    private void segmented(GuiGraphicsExtractor g, String[] names, int sel, float x, float y, float w, float h, java.util.function.IntConsumer pick, Object key) {
        Draw.roundBorder(g, x, y, w, h, 9, 1, ca(BORDER), ca(SEG_BG));
        int n = names.length;
        float iw = (w - 8) / n;
        Anim a = toggleAnim.computeIfAbsent(names, k -> new Anim(sel));
        // keyed by the owning object so the highlight slides between options
        Anim slide = toggleAnim.computeIfAbsent(key == null ? names : key, k -> new Anim(sel));
        slide.to(sel);
        float pos = slide.update(dt, 16);
        if (sel >= 0) Draw.round(g, x + 4 + iw * pos, y + 4, iw, h - 8, 7, ca(accent));
        for (int i = 0; i < n; i++) {
            float ix = x + 4 + iw * i;
            boolean s = i == sel;
            Draw.textCentered(g, Draw.fit(names[i], F.SEMIBOLD, 12, iw - 6), ix + iw / 2, y + (h - 12) / 2, s ? F.SEMIBOLD : F.REGULAR, 12, ca(s ? BG : 0xA0A0B4));
            final int idx = i;
            hit(ix, y, iw, h, () -> pick.accept(idx));
        }
    }

    private void slider(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w, String value, double frac, java.util.function.DoubleConsumer set) {
        label(g, s, x, y + 2);
        Draw.textRight(g, value, x + w, y + 2, F.SEMIBOLD, 12, ca(TEXT));
        float ty = y + 26;
        float f = (float) Math.max(0, Math.min(1, frac));
        Anim a = toggleAnim.computeIfAbsent(s, k -> new Anim(f));
        a.to(f);
        float af = dragging != null ? f : a.update(dt, 20);
        if (dragging != null) a.snap(f);
        Draw.round(g, x, ty, w, 6, 3, ca(BORDER));
        Draw.round(g, x, ty, w * af, 6, 3, ca(accent));
        Draw.circle(g, x + w * af, ty + 3, 8, ca(0xFFFFFF));
        drag(x - 6, ty - 10, w + 12, 26, (px, py) -> set.accept(Math.max(0, Math.min(1, (px - x) / w))));
    }

    private void rangeSlider(GuiGraphicsExtractor g, RangeSetting rs, float x, float y, float w) {
        label(g, rs, x, y + 2);
        Draw.textRight(g, rs.display(), x + w, y + 2, F.SEMIBOLD, 12, ca(TEXT));
        float ty = y + 26;
        double min = rs.getMin(), max = Math.max(rs.getMax(), min + 0.001);
        float lo = (float) ((rs.get()[0] - min) / (max - min)), hi = (float) ((rs.get()[1] - min) / (max - min));
        Draw.round(g, x, ty, w, 6, 3, ca(BORDER));
        Draw.rect(g, x + w * lo, ty, w * (hi - lo), 6, ca(accent));
        Draw.circle(g, x + w * lo, ty + 3, 8, ca(0xFFFFFF));
        Draw.circle(g, x + w * hi, ty + 3, 8, ca(0xFFFFFF));
        double p = Math.pow(10, rs.decimalPlaces);
        final boolean[] lowKnob = {true};
        drag(x - 6, ty - 10, w + 12, 26, (px, py) -> {
            float f = Math.max(0, Math.min(1, (px - x) / w));
            double v = Math.round((min + f * (max - min)) * p) / p;
            if (dragStart) lowKnob[0] = Math.abs(f - lo) <= Math.abs(f - hi);
            if (lowKnob[0]) rs.setLow(Math.min(v, rs.get()[1]));
            else rs.setHigh(Math.max(v, rs.get()[0]));
        });
    }

    private void miniSlider(GuiGraphicsExtractor g, String name, Object owner, int idx, float x, float y, float w, int v, int tint, java.util.function.IntConsumer set) {
        Draw.text(g, name, x, y + 5, F.SEMIBOLD, 12, ca(tint));
        float tx = x + 20, tw = w - 64;
        Draw.round(g, tx, y + 9, tw, 5, 2.5f, ca(BORDER));
        Draw.round(g, tx, y + 9, tw * v / 255f, 5, 2.5f, ca(tint));
        Draw.circle(g, tx + tw * v / 255f, y + 11.5f, 6, ca(0xFFFFFF));
        Draw.textRight(g, String.valueOf(v), x + w, y + 5, F.REGULAR, 12, ca(TEXT2));
        drag(tx - 6, y, tw + 12, 24, (px, py) -> set.accept(Math.round(Math.max(0, Math.min(1, (px - tx) / tw)) * 255)));
    }

    // ------------------------------------------------------------------ configs page

    private void renderConfigsPage(GuiGraphicsExtractor g) {
        List<String> list = ConfigManager.list();
        renderHeader(g, "Configs", "Active: " + ConfigManager.active() + " · " + list.size() + " configs", false);
        float x = LIST_X, w = W - PAD - LIST_X;
        float y = BODY_Y;

        // create row
        float bw = 110, fw = w - bw * 2 - 20;
        Draw.roundBorder(g, x, y, fw, 40, 10, 1, ca(focused == newConfig ? accent : BORDER2), ca(FIELD));
        Draw.icon(g, "plus", x + 13, y + 12, 16, ca(MUTED));
        newConfig.render(g, x + 38, y + 13, fw - 50, 13);
        hit(x, y, fw, 40, () -> focus(newConfig));
        newConfig.onEnter = v -> createConfig();
        button(g, "Yaratish", x + fw + 10, y, bw, 40, true, this::createConfig);
        button(g, "Open folder", x + fw + 20 + bw, y, bw, 40, false, () -> com.mojang.blaze3d.Blaze3D.openPath(ConfigManager.folder()));
        y += 56;

        float vy = y, vh = BODY_B - y;
        float yy = vy - scroll.update(dt, 16);
        pushClip(g, x - 4, vy, w + 8, vh);
        float start = yy;
        SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        for (String name : list) {
            boolean active = name.equals(ConfigManager.active());
            boolean hov = hover(x, yy, w, 68);
            float h = hoverAnim("cfg:" + name, hov);
            int bg = Draw.lerp(0xFF000000 | CARD, 0xFF000000 | CARD_SEL, Math.max(h * 0.7f, active ? 1 : 0)) & 0xFFFFFF;
            Draw.roundBorder(g, x, yy, w, 68, 12, 1, ca(active ? Draw.lerp(0xFF000000 | BORDER, accent, 0.6f) & 0xFFFFFF : BORDER), ca(bg));
            Draw.icon(g, "configs", x + 18, yy + 25, 18, ca(active ? accent : MUTED));
            Draw.text(g, name, x + 48, yy + 16, F.SEMIBOLD, 15, ca(TEXT));
            float nw = Draw.width(name, F.SEMIBOLD, 15);
            if (active) {
                Draw.round(g, x + 58 + nw, yy + 15, 46, 20, 10, c(GREEN, 40));
                Draw.textCentered(g, "Faol", x + 81 + nw, yy + 19, F.SEMIBOLD, 11, ca(GREEN));
            }
            long lm = ConfigManager.lastModified(name);
            Draw.text(g, lm > 0 ? "Last change: " + fmt.format(new Date(lm)) : "Not saved yet", x + 48, yy + 40, F.REGULAR, 12, ca(MUTED2));

            float bx = x + w - 16;
            boolean confirm = name.equals(confirmDelete);
            float dw = confirm ? 110 : 40;
            bx -= dw;
            final float fbx = bx;
            boolean dh = hover(fbx, yy + 16, dw, 36);
            Draw.round(g, fbx, yy + 16, dw, 36, 9, confirm ? c(RED, 60) : ca(dh ? 0x2A1A22 : CHIP));
            if (confirm) Draw.textCentered(g, "Tasdiqlash", fbx + dw / 2, yy + 27, F.SEMIBOLD, 12, ca(RED));
            else Draw.icon(g, "trash", fbx + 12, yy + 26, 16, ca(dh ? RED : MUTED));
            hit(fbx, yy + 16, dw, 36, () -> {
                if (name.equals(confirmDelete)) {
                    if (ConfigManager.delete(name)) showToast("\"" + name + "\" deleted");
                    confirmDelete = null;
                } else confirmDelete = name;
            });
            bx -= 98;
            button(g, "Save", bx, yy + 16, 90, 36, false, () -> {
                ConfigManager.save(name);
                showToast("\"" + name + "\" saved");
            });
            if (!active) {
                bx -= 98;
                button(g, "Load", bx, yy + 16, 90, 36, true, () -> {
                    if (ConfigManager.load(name)) showToast("\"" + name + "\" loaded");
                });
            }
            yy += 78;
        }
        popClip(g);
        setScrollBounds(yy - start - 10, vh, x, vy, w, vh);
    }

    private void createConfig() {
        String n = ConfigManager.sanitize(newConfig.text());
        if (n.isEmpty()) {
            showToast("Enter a config name");
            return;
        }
        if (ConfigManager.exists(n)) {
            showToast("\"" + n + "\" allaqachon bor");
            return;
        }
        ConfigManager.create(n, true);
        newConfig.clear();
        focused = null;
        showToast("\"" + n + "\" yaratildi");
    }

    private void button(GuiGraphicsExtractor g, String text, float x, float y, float w, float h, boolean primary, Runnable click) {
        boolean hv = hover(x, y, w, h);
        int bg = primary ? (hv ? Draw.lerp(accent, 0xFFFFFFFF, 0.12f) : accent) & 0xFFFFFF : (hv ? 0x24243A : CHIP);
        Draw.round(g, x, y, w, h, 9, ca(bg));
        Draw.textCentered(g, text, x + w / 2, y + (h - 13) / 2, F.SEMIBOLD, 13, ca(primary ? BG : TEXT));
        hit(x, y, w, h, click);
    }

    // ------------------------------------------------------------------ settings page

    private void renderSettingsPage(GuiGraphicsExtractor g) {
        renderHeader(g, "Settings", "Menu, HUD and client options", false);
        float x = LIST_X, w = W - PAD - LIST_X;
        float vy = BODY_Y, vh = BODY_B - vy;
        float y = vy - scroll.update(dt, 16);
        pushClip(g, x - 4, vy, w + 8, vh);
        float start = y;

        float colW = (w - 16) / 2;
        // left column: client settings
        float ly = y;
        float lh = expandHeight.getOrDefault("settings:client", 200f);
        Draw.roundBorder(g, x, ly, colW, lh, 14, 1, ca(BORDER), ca(CARD));
        float used = renderSettings(g, ClientSettings.get().settings, x + 20, ly + 12, colW - 40, true) + 24;
        expandHeight.put("settings:client", used);

        // right column: HUD elements, HUD editor button, friends + about
        float rx = x + colW + 16, ry = y;
        float hh = expandHeight.getOrDefault("settings:hud", 260f);
        Draw.roundBorder(g, rx, ry, colW, hh, 14, 1, ca(BORDER), ca(CARD));
        expandHeight.put("settings:hud", renderHudElements(g, rx + 20, ry + 20, colW - 40) + 36);
        ry += hh + 16;
        button(g, "Open HUD Editor", rx, ry, colW, 40, true, dev.eniock.gui.hud.Hud::openEditor);
        ry += 52;
        float fh = expandHeight.getOrDefault("settings:friends", 160f);
        Draw.roundBorder(g, rx, ry, colW, fh, 14, 1, ca(BORDER), ca(CARD));
        expandHeight.put("settings:friends", renderFriends(g, rx + 20, ry + 20, colW - 40) + 36);
        ry += fh + 16;
        float ah = expandHeight.getOrDefault("settings:about", 260f);
        Draw.roundBorder(g, rx, ry, colW, ah, 14, 1, ca(BORDER), ca(CARD));
        expandHeight.put("settings:about", renderAbout(g, rx + 20, ry + 20, colW - 40) + 36);
        ry += ah;

        popClip(g);
        setScrollBounds(Math.max(lh, ry - y), vh, x, vy, w, vh);
    }

    private float renderFriends(GuiGraphicsExtractor g, float x, float y, float w) {
        float start = y;
        Draw.text(g, "FRIENDS", x, y, F.SEMIBOLD, 11, ca(accent));
        Draw.textRight(g, Friends.get().all().size() + " total", x + w, y, F.REGULAR, 11, ca(MUTED));
        y += 22;
        Draw.text(g, "Friends are never attacked. You can also add with middle-click.", x, y, F.REGULAR, 12, ca(MUTED2));
        y += 24;
        for (String f : Friends.get().all()) {
            Draw.round(g, x, y, w, 28, 7, ca(SEG_BG));
            Draw.circle(g, x + 14, y + 14, 4, ca(GREEN));
            Draw.text(g, f, x + 26, y + 8, F.REGULAR, 12, ca(TEXT2));
            Draw.icon(g, "close", x + w - 22, y + 7, 14, ca(hover(x + w - 28, y, 28, 28) ? RED : DIM));
            hit(x + w - 28, y, 28, 28, () -> {
                Friends.get().remove(f);
                ConfigManager.markDirty();
            });
            y += 32;
        }
        newFriend.onEnter = v -> {
            if (!v.isBlank() && Friends.get().add(v.trim())) ConfigManager.markDirty();
            newFriend.clear();
        };
        Draw.roundBorder(g, x, y, w, 28, 7, 1, ca(focused == newFriend ? accent : BORDER), ca(FIELD));
        newFriend.render(g, x + 10, y + 8, w - 20, 12);
        hit(x, y, w, 28, () -> focus(newFriend));
        y += 28;
        return y - start;
    }

    private float renderAbout(GuiGraphicsExtractor g, float x, float y, float w) {
        float start = y;
        Draw.text(g, "ABOUT", x, y, F.SEMIBOLD, 11, ca(accent));
        y += 22;
        Draw.round(g, x, y, 40, 40, 11, ca(accent));
        Draw.icon(g, "logo", x + 9, y + 9, 22, ca(BG));
        Draw.text(g, "Eniock " + Eniock.VERSION, x + 52, y + 4, F.BOLD, 16, ca(TEXT));
        Draw.text(g, "Open source, licensed under GPL-3.0.", x + 52, y + 25, F.REGULAR, 12, ca(MUTED2));
        y += 56;
        Draw.text(g, "This project is based on these open-source clients:", x, y, F.REGULAR, 12, ca(TEXT2));
        y += 24;
        y = credit(g, "credit_meteor", "Meteor Client", "MeteorDevelopment · GPL-3.0", x, y, w);
        y = credit(g, "credit_liquidbounce", "LiquidBounce", "CCBlueX · GPL-3.0", x, y, w);
        y += 4;
        Draw.text(g, "Logos belong to their respective owners.", x, y, F.REGULAR, 11, ca(DIM));
        y += 16;
        return y - start;
    }

    private float renderHudElements(GuiGraphicsExtractor g, float x, float y, float w) {
        float start = y;
        java.util.List<dev.eniock.gui.hud.HudElement> els = dev.eniock.gui.hud.Hud.elements();
        int on = 0;
        for (dev.eniock.gui.hud.HudElement el : els) if (el.enabled) on++;
        Draw.text(g, "HUD ELEMENTS", x, y, F.SEMIBOLD, 11, ca(accent));
        Draw.textRight(g, on + " / " + els.size() + " on", x + w, y, F.REGULAR, 11, ca(MUTED));
        y += 22;
        Draw.text(g, "What shows on your screen. Open the editor to move them.", x, y, F.REGULAR, 12, ca(MUTED2));
        y += 24;
        for (dev.eniock.gui.hud.HudElement el : els) {
            boolean hov = hover(x, y, w, 26);
            Draw.round(g, x, y, w, 26, 7, ca(hov ? CARD_SEL : SEG_BG));
            Draw.text(g, el.name, x + 12, y + 8, F.REGULAR, 12, ca(el.enabled ? TEXT2 : DIM));
            float swW = 34, swH = 18;
            renderSwitch(g, el, x + w - swW - 10, y + (26 - swH) / 2, swW, swH, el.enabled);
            hit(x, y, w, 26, () -> {
                el.enabled = !el.enabled;
                dev.eniock.gui.hud.Hud.save();
            });
            y += 30;
        }
        return y - start;
    }

    private float credit(GuiGraphicsExtractor g, String tex, String name, String sub, float x, float y, float w) {
        Draw.round(g, x, y, w, 52, 10, ca(SEG_BG));
        Draw.image(g, Draw.tex(tex), x + 10, y + 10, 32, 32, 64, 64, ca(0xFFFFFF));
        Draw.text(g, name, x + 54, y + 10, F.SEMIBOLD, 14, ca(TEXT));
        Draw.text(g, sub, x + 54, y + 30, F.REGULAR, 11, ca(MUTED));
        return y + 60;
    }

    // ------------------------------------------------------------------ toast / tooltip

    private void showToast(String text) {
        toast = text;
        toastUntil = System.currentTimeMillis() + 2200;
        toastAnim.to(1);
    }

    private void renderToast(GuiGraphicsExtractor g) {
        if (toast == null) return;
        if (System.currentTimeMillis() > toastUntil) toastAnim.to(0);
        float t = toastAnim.update(dt, 10);
        if (t <= 0.01f && toastAnim.target == 0) {
            toast = null;
            return;
        }
        float tw = Draw.width(toast, F.SEMIBOLD, 13) + 40;
        float x = (W - tw) / 2, y = H - 64 + (1 - t) * 16;
        float sa = alpha;
        alpha *= t;
        Draw.roundBorder(g, x, y, tw, 40, 20, 1, ca(Draw.lerp(0xFF000000 | BORDER, accent, 0.5f) & 0xFFFFFF), ca(CARD_SEL));
        Draw.textCentered(g, toast, W / 2, y + 13, F.SEMIBOLD, 13, ca(TEXT));
        alpha = sa;
    }

    private void renderTooltip(GuiGraphicsExtractor g) {
        float tw = Draw.width(tooltip, F.REGULAR, 12) + 20;
        float s = S;
        float x = g.mouseX() + 12, y = g.mouseY() + 12;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        if (x + tw * s > width) g.pose().translate(-(tw + 24), 0);
        Draw.roundBorder(g, 0, 0, tw, 28, 8, 1, ca(TRACK), ca(CHIP));
        Draw.text(g, tooltip, 10, 8, F.REGULAR, 12, ca(TEXT2));
        g.pose().popMatrix();
    }

    // ================================================================== interaction helpers

    private boolean blocked() {
        return popover != null && !inPopover;
    }

    private boolean inPopover;
    private boolean dragStart;

    private boolean hover(float x, float y, float w, float h) {
        if (blocked() || closing) return false;
        float[] cl = clips.peek();
        if (cl != null && (mx < cl[0] || my < cl[1] || mx >= cl[0] + cl[2] || my >= cl[1] + cl[3])) return false;
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private float hoverAnim(Object key, boolean hov) {
        Anim a = hoverAnim.computeIfAbsent(key, k -> new Anim(0));
        a.to(hov ? 1 : 0);
        return a.update(dt, 14);
    }

    private void hit(float x, float y, float w, float h, Runnable click) {
        addHit(x, y, w, h, click, null);
    }

    private void drag(float x, float y, float w, float h, Drag d) {
        addHit(x, y, w, h, null, d);
    }

    private void addHit(float x, float y, float w, float h, Runnable click, Drag d) {
        if (blocked()) return;
        float[] cl = clips.peek();
        if (cl != null) {
            float x2 = Math.min(x + w, cl[0] + cl[2]), y2 = Math.min(y + h, cl[1] + cl[3]);
            x = Math.max(x, cl[0]);
            y = Math.max(y, cl[1]);
            w = x2 - x;
            h = y2 - y;
            if (w <= 0 || h <= 0) return;
        }
        // regions are stored in screen-independent design space, including the current content slide
        float slide = page != null && !inPopover ? (1 - content.value) * 18 : 0;
        hits.add(new Hit(x, y + slide, w, h, click, d, null));
    }

    private void pushClip(GuiGraphicsExtractor g, float x, float y, float w, float h) {
        float[] parent = clips.peek();
        float[] r = {x, y, Math.max(0, w), Math.max(0, h)};
        if (parent != null) {
            float x2 = Math.min(x + w, parent[0] + parent[2]), y2 = Math.min(y + h, parent[1] + parent[3]);
            r[0] = Math.max(x, parent[0]);
            r[1] = Math.max(y, parent[1]);
            r[2] = Math.max(0, x2 - r[0]);
            r[3] = Math.max(0, y2 - r[1]);
        }
        clips.push(r);
        g.enableScissor((int) Math.floor(r[0]), (int) Math.floor(r[1]), (int) Math.ceil(r[0] + r[2]), (int) Math.ceil(r[1] + r[3]));
    }

    private void popClip(GuiGraphicsExtractor g) {
        clips.pop();
        g.disableScissor();
    }

    private float listX, listY, listW, listH;

    private void setScrollBounds(float contentH, float viewH, float x, float y, float w, float h) {
        scrollMax = Math.max(0, contentH - viewH + 8);
        if (scrollTarget > scrollMax) scrollTarget = scrollMax;
        if (scrollTarget < 0) scrollTarget = 0;
        scroll.to(scrollTarget);
        listX = x;
        listY = y;
        listW = w;
        listH = h;
        if (scrollMax > 0) {
            float trackH = h - 8;
            float thumb = Math.max(30, trackH * viewH / contentH);
            float t = scroll.value / scrollMax;
            Draw.round(g0, x + w + 6, y + 4 + (trackH - thumb) * Math.max(0, Math.min(1, t)), 3, thumb, 1.5f, c(TRACK, 200));
        }
    }

    // the scrollbar needs the graphics object; it's set at the start of each page render
    private GuiGraphicsExtractor g0;

    private void focus(TextField tf) {
        focused = tf;
        listening = null;
    }

    private void listen(Keybind kb, Runnable done) {
        listening = kb;
        listeningDone = done;
        focused = null;
    }

    private void finishListening() {
        if (listeningDone != null) listeningDone.run();
        listening = null;
        listeningDone = null;
    }

    // ================================================================== input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (dev.eniock.Eniock.TRACE) dev.eniock.Eniock.LOG.info("TRACE gui.mouseClicked {} {} btn={} hits={}", event.x(), event.y(), event.button(), hits.size());
        if (closing) return true;
        float x = (float) ((event.x() - ox) / S), y = (float) ((event.y() - oy) / S);
        if (listening != null) {
            if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT && event.button() != GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                listening.set(false, event.button());
                finishListening();
                return true;
            }
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                listening = null;
                return true;
            }
        }
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return true;
        boolean wasListening = listening != null;
        TextField before = focused;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x >= h.x && y >= h.y && x < h.x + h.w && y < h.y + h.h) {
                if (h.drag != null) {
                    dragging = h.drag;
                    dragStart = true;
                    h.drag.at(x, y);
                    dragStart = false;
                } else if (h.click != null) h.click.run();
                if (focused == before && before != null && !isField(h)) focused = null;
                if (wasListening && listening != null && listening == lastListening) listening = null;
                lastListening = listening;
                return true;
            }
        }
        focused = null;
        listening = null;
        lastListening = null;
        if (x < 0 || y < 0 || x > W || y > H) {
            if (popover != null) popover = null;
        }
        return true;
    }

    private Keybind lastListening;

    private boolean isField(Hit h) {
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            dragging.at((float) ((event.x() - ox) / S), (float) ((event.y() - oy) / S));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (popover != null) {
            popover.scrollTarget -= (float) scrollY * 60;
            return true;
        }
        scrollTarget = Math.max(0, Math.min(scrollMax, scrollTarget - (float) scrollY * 70));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (dev.eniock.Eniock.TRACE) dev.eniock.Eniock.LOG.info("TRACE gui.keyPressed {}", event.key());
        int key = event.key();
        if (closing) return true;
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) listening = null;
            else {
                if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) listening.reset();
                else listening.set(true, key);
                finishListening();
            }
            return true;
        }
        if (focused != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                focused = null;
                return true;
            }
            focused.key(event);
            return true;
        }
        boolean ctrl = (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
        if (ctrl && key == GLFW.GLFW_KEY_F && popover == null) {
            if (page != Page.MODULES) switchTo(Page.MODULES, category);
            focus(search);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (popover != null) popover = null;
            else onClose();
            return true;
        }
        if (ClientSettings.get().guiKey.get().matches(true, key)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (dev.eniock.Eniock.TRACE) dev.eniock.Eniock.LOG.info("TRACE gui.charTyped cp={} allowed={} focused={}", event.codepoint(), event.isAllowedChatCharacter(), focused != null);
        if (focused != null && event.isAllowedChatCharacter()) {
            focused.type(event.codepointAsString());
            return true;
        }
        return false;
    }

    // ================================================================== text field

    private final class TextField {
        private final StringBuilder sb = new StringBuilder();
        private final String placeholder;
        private final int max;
        Consumer<String> onEnter;
        Consumer<String> onChange;

        TextField(String placeholder, int max) {
            this.placeholder = placeholder;
            this.max = max;
        }

        String text() {
            return sb.toString();
        }

        boolean isEmpty() {
            return sb.isEmpty();
        }

        void clear() {
            sb.setLength(0);
            if (onChange != null) onChange.accept("");
            if (this == search) resetScroll();
        }

        void set(String s) {
            sb.setLength(0);
            sb.append(s);
        }

        void type(String s) {
            if (sb.length() + s.length() > max) return;
            sb.append(s);
            changed();
        }

        private void changed() {
            if (onChange != null) onChange.accept(sb.toString());
            if (this == search) resetScroll();
        }

        void key(KeyEvent e) {
            int k = e.key();
            boolean ctrl = (e.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
            if (k == GLFW.GLFW_KEY_BACKSPACE && !sb.isEmpty()) {
                if (ctrl) sb.setLength(0);
                else sb.deleteCharAt(sb.length() - 1);
                changed();
            } else if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) {
                if (onEnter != null) onEnter.accept(sb.toString());
                else focused = null;
            } else if (ctrl && k == GLFW.GLFW_KEY_V) {
                String clip = minecraft.keyboardHandler.getClipboard();
                if (clip != null) type(clip.replace("\n", " ").replace("\r", ""));
            } else if (ctrl && k == GLFW.GLFW_KEY_A) {
                sb.setLength(0);
                changed();
            }
        }

        void render(GuiGraphicsExtractor g, float x, float y, float w, float size) {
            boolean f = focused == this;
            if (sb.isEmpty() && !f) {
                Draw.text(g, Draw.fit(placeholder, F.REGULAR, size, w), x, y, F.REGULAR, size, ca(DIM));
                return;
            }
            String t = sb.toString();
            // show the tail when the text is longer than the field
            while (Draw.width(t, F.REGULAR, size) > w - 6 && t.length() > 1) t = t.substring(1);
            Draw.text(g, t, x, y, F.REGULAR, size, ca(TEXT));
            if (f && (System.currentTimeMillis() / 530) % 2 == 0) {
                float cx = x + Draw.width(t, F.REGULAR, size) + 1;
                Draw.rect(g, cx, y - 1, 1, size + 2, ca(accent));
            }
        }
    }

    private void resetScroll() {
        scrollTarget = 0;
        scroll.snap(0);
    }

    // ================================================================== list popover (targets, blocks, items, modules)

    private final class ListPopover {
        final String title;
        final List<Object> all;
        final Function<Object, String> name;
        final Set<Object> work;
        final Map<String, List<Object>> groups;
        final Consumer<Set<Object>> commit;
        final Map<String, Consumer<Set<Object>>> presets = new LinkedHashMap<>();
        final Set<String> openGroups = new HashSet<>();
        final TextField filter = new TextField("Search…", 32);
        final Anim appear = new Anim(0);
        final Anim scrollA = new Anim(0);
        float scrollTarget;
        final Map<Object, String> nameCache = new IdentityHashMap<>();

        ListPopover(String title, List<Object> all, Function<Object, String> name, Set<Object> work, Map<String, List<Object>> groups, Consumer<Set<Object>> commit) {
            this.title = title;
            this.all = all;
            this.name = name;
            this.work = work;
            this.groups = groups;
            this.commit = commit;
            filter.onChange = s -> {
                scrollTarget = 0;
                scrollA.snap(0);
            };
        }

        String nameOf(Object o) {
            return nameCache.computeIfAbsent(o, name);
        }

        void render(GuiGraphicsExtractor g) {
            inPopover = true;
            hits.clear();
            // clicking outside the box closes it
            hit(0, 0, W, H, () -> popover = null);

            float t = appear.to(1).update(dt, 14);
            float sa = alpha;
            alpha *= t;
            Draw.round(g, 0, 0, W, H, RADIUS, c(0x000000, 150));

            float pw = 560, ph = 620;
            float px = (W - pw) / 2, py = (H - ph) / 2 + (1 - t) * 14;
            Draw.roundBorder(g, px, py, pw, ph, 18, 1, ca(BORDER2), ca(CARD));
            hit(px, py, pw, ph, () -> {
            });

            Draw.text(g, title, px + 24, py + 22, F.BOLD, 20, ca(TEXT));
            Draw.textRight(g, work.size() + " selected", px + pw - 24, py + 28, F.REGULAR, 12, ca(MUTED));

            // search
            float sy = py + 62;
            Draw.roundBorder(g, px + 24, sy, pw - 48, 38, 10, 1, ca(focused == filter ? accent : BORDER2), ca(FIELD));
            Draw.icon(g, "search", px + 38, sy + 11, 16, ca(MUTED));
            filter.render(g, px + 62, sy + 12, pw - 110, 13);
            hit(px + 24, sy, pw - 48, 38, () -> focus(filter));

            // presets
            float bx = px + 24, by = sy + 50;
            Map<String, Runnable> chips = new LinkedHashMap<>();
            chips.put("Hammasi", () -> work.addAll(all));
            for (Map.Entry<String, Consumer<Set<Object>>> p : presets.entrySet()) chips.put(p.getKey(), () -> p.getValue().accept(work));
            chips.put("Tozalash", work::clear);
            for (Map.Entry<String, Runnable> ch : chips.entrySet()) {
                float cw = Draw.width(ch.getKey(), F.SEMIBOLD, 12) + 24;
                boolean hv = hover(bx, by, cw, 28);
                Draw.round(g, bx, by, cw, 28, 14, ca(hv ? 0x24243A : CHIP));
                Draw.text(g, ch.getKey(), bx + 12, by + 8, F.SEMIBOLD, 12, ca(TEXT2));
                hit(bx, by, cw, 28, ch.getValue());
                bx += cw + 8;
            }

            // list
            float ly = by + 44, lh = py + ph - 70 - ly;
            float lx = px + 16, lw = pw - 32;
            Draw.rect(g, px + 1, ly - 6, pw - 2, 1, ca(BORDER));
            scrollTarget = Math.max(0, scrollTarget);
            float y = ly - scrollA.to(scrollTarget).update(dt, 16);
            pushClip(g, lx, ly, lw, lh);
            float start = y;
            String q = filter.text().toLowerCase(Locale.ROOT);
            if (groups != null) {
                for (Map.Entry<String, List<Object>> e : groups.entrySet()) {
                    List<Object> items = new ArrayList<>();
                    for (Object o : e.getValue()) if (q.isEmpty() || nameOf(o).toLowerCase(Locale.ROOT).contains(q)) items.add(o);
                    if (items.isEmpty()) continue;
                    int n = 0;
                    for (Object o : e.getValue()) if (work.contains(o)) n++;
                    int state = n == 0 ? 0 : n == e.getValue().size() ? 2 : 1;
                    boolean open = !q.isEmpty() || openGroups.contains(e.getKey());
                    boolean hv = hover(lx, y, lw, 36);
                    if (hv) Draw.round(g, lx, y, lw, 36, 8, ca(CARD_SEL));
                    checkbox(g, lx + 10, y + 9, state);
                    hit(lx, y, 40, 36, () -> {
                        if (state == 2) e.getValue().forEach(work::remove);
                        else work.addAll(e.getValue());
                    });
                    Draw.text(g, e.getKey(), lx + 40, y + 11, F.SEMIBOLD, 13, ca(TEXT));
                    Draw.textRight(g, n + " / " + e.getValue().size(), lx + lw - 40, y + 12, F.REGULAR, 12, ca(MUTED));
                    g.pose().pushMatrix();
                    g.pose().translate(lx + lw - 20, y + 18);
                    if (open) g.pose().rotate((float) Math.PI);
                    Draw.icon(g, "chevron", -7, -7, 14, ca(MUTED));
                    g.pose().popMatrix();
                    hit(lx + 40, y, lw - 40, 36, () -> {
                        if (!openGroups.remove(e.getKey())) openGroups.add(e.getKey());
                    });
                    y += 38;
                    if (open) {
                        for (Object o : items) {
                            y = entry(g, o, lx + 24, y, lw - 24, ly, lh);
                        }
                    }
                }
            } else {
                for (Object o : all) {
                    if (!q.isEmpty() && !nameOf(o).toLowerCase(Locale.ROOT).contains(q)) continue;
                    y = entry(g, o, lx, y, lw, ly, lh);
                }
            }
            popClip(g);
            float contentH = y - start;
            scrollTarget = Math.min(scrollTarget, Math.max(0, contentH - lh));

            // footer
            float fy = py + ph - 56;
            Draw.rect(g, px + 1, fy - 8, pw - 2, 1, ca(BORDER));
            button(g, "Save", px + pw - 24 - 120, fy, 120, 38, true, () -> {
                commit.accept(work);
                popover = null;
            });
            button(g, "Bekor qilish", px + pw - 24 - 120 - 10 - 130, fy, 130, 38, false, () -> popover = null);
            alpha = sa;
            inPopover = false;
        }

        private float entry(GuiGraphicsExtractor g, Object o, float x, float y, float w, float ly, float lh) {
            if (y + 30 >= ly && y <= ly + lh) {
                boolean sel = work.contains(o);
                if (hover(x, y, w, 30)) Draw.round(g, x, y, w, 30, 7, ca(CARD_SEL));
                checkbox(g, x + 10, y + 6, sel ? 2 : 0);
                Draw.text(g, Draw.fit(nameOf(o), F.REGULAR, 13, w - 60), x + 40, y + 8, F.REGULAR, 13, ca(sel ? TEXT : 0xA0A0B4));
                hit(x, y, w, 30, () -> {
                    if (!work.remove(o)) work.add(o);
                });
            }
            return y + 32;
        }

        private void checkbox(GuiGraphicsExtractor g, float x, float y, int state) {
            if (state == 0) {
                Draw.roundBorder(g, x, y, 18, 18, 5, 1.5f, ca(0x55556E), ca(CARD));
                return;
            }
            Draw.round(g, x, y, 18, 18, 5, ca(accent));
            if (state == 2) Draw.icon(g, "check", x + 3, y + 3, 12, ca(BG));
            else Draw.rect(g, x + 4, y + 8, 10, 2, ca(BG));
        }
    }
}
