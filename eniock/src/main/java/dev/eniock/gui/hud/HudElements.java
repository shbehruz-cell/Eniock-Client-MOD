/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.gui.hud;

import dev.eniock.Eniock;
import dev.eniock.gui.render.Draw;
import dev.eniock.gui.render.Draw.F;
import dev.eniock.systems.modules.Module;
import dev.eniock.systems.modules.Modules;
import dev.eniock.systems.modules.combat.KillAura;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** All built-in HUD elements. */
public final class HudElements {
    private HudElements() {
    }

    public static List<HudElement> defaults() {
        List<HudElement> l = new ArrayList<>();
        l.add(new Watermark());
        l.add(new ActiveModules());
        l.add(new Coordinates());
        l.add(new Fps());
        l.add(new Bps());
        l.add(new Ping());
        l.add(new Direction());
        l.add(new Potions());
        l.add(new TargetInfo());
        l.add(new PlayerName());
        l.add(new Clock());
        return l;
    }

    // ----------------------------------------------------------- simple text elements

    /** A background box with one or more lines of "Label: value" text. */
    private abstract static class TextElement extends HudElement {
        private static final float SIZE = 9;
        private static final float LINE = 11;
        private List<String> lines = List.of();

        TextElement(String id, String name, boolean enabled, int x, int y) {
            super(id, name, enabled, x, y);
        }

        abstract List<String> lines(boolean editor);

        @Override
        public void update(boolean editor) {
            lines = lines(editor);
            if (lines.isEmpty()) {
                w = 0;
                h = 0;
                return;
            }
            float max = 0;
            for (String s : lines) max = Math.max(max, Draw.width(s, F.SEMIBOLD, SIZE));
            w = (int) Math.ceil(max);
            h = (int) Math.ceil(lines.size() * LINE);
        }

        @Override
        public void draw(GuiGraphicsExtractor g) {
            if (lines.isEmpty()) return;
            bg(g);
            for (int i = 0; i < lines.size(); i++) {
                Draw.text(g, lines.get(i), 0, i * LINE + 1, F.SEMIBOLD, SIZE, TEXT);
            }
        }
    }

    public static final class Coordinates extends TextElement {
        public Coordinates() {
            super("coordinates", "Coordinates", true, 6, 150);
        }

        @Override
        List<String> lines(boolean editor) {
            if (mc.player == null || mc.level == null) {
                return editor ? List.of("XYZ: 0 64 0", "overworld") : List.of();
            }
            String dim = mc.level.dimension().identifier().getPath();
            return List.of(
                String.format("XYZ: %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()),
                dim
            );
        }
    }

    public static final class Fps extends TextElement {
        public Fps() {
            super("fps", "FPS", true, 6, 180);
        }

        @Override
        List<String> lines(boolean editor) {
            if (!editor && mc.player == null) return List.of();
            return List.of("FPS: " + Eniock.mc.getFps());
        }
    }

    public static final class Bps extends TextElement {
        private double lastX, lastZ;
        private long lastTime;
        private double bps;

        public Bps() {
            super("bps", "Speed (BPS)", false, 6, 194);
        }

        @Override
        List<String> lines(boolean editor) {
            if (mc.player == null) return editor ? List.of("BPS: 0.0") : List.of();
            long now = System.currentTimeMillis();
            double dt = (now - lastTime) / 1000.0;
            if (lastTime != 0 && dt > 0) {
                double dx = mc.player.getX() - lastX, dz = mc.player.getZ() - lastZ;
                double inst = Math.sqrt(dx * dx + dz * dz) / dt;
                bps += (inst - bps) * 0.25; // smooth
            }
            lastX = mc.player.getX();
            lastZ = mc.player.getZ();
            lastTime = now;
            return List.of(String.format("BPS: %.1f", bps));
        }
    }

    public static final class Ping extends TextElement {
        public Ping() {
            super("ping", "Ping", false, 6, 208);
        }

        @Override
        List<String> lines(boolean editor) {
            if (mc.player == null || mc.getConnection() == null) return editor ? List.of("Ping: 0 ms") : List.of();
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            int ping = info != null ? info.getLatency() : 0;
            return List.of("Ping: " + ping + " ms");
        }
    }

    public static final class Direction extends TextElement {
        public Direction() {
            super("direction", "Direction", false, 6, 222);
        }

        @Override
        List<String> lines(boolean editor) {
            if (mc.player == null) return editor ? List.of("Facing: North") : List.of();
            String d = mc.player.getDirection().getName();
            return List.of("Facing: " + Character.toUpperCase(d.charAt(0)) + d.substring(1));
        }
    }

    public static final class Clock extends TextElement {
        private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

        public Clock() {
            super("clock", "Clock", false, 6, 236);
        }

        @Override
        List<String> lines(boolean editor) {
            return List.of(LocalTime.now().format(FMT));
        }
    }

    public static final class PlayerName extends TextElement {
        public PlayerName() {
            super("player-name", "Player name", false, 6, 250);
        }

        @Override
        List<String> lines(boolean editor) {
            if (mc.player == null) return editor ? List.of("Player") : List.of();
            return List.of(mc.player.getName().getString());
        }
    }

    public static final class Potions extends TextElement {
        public Potions() {
            super("potions", "Effects", false, 6, 270);
        }

        @Override
        List<String> lines(boolean editor) {
            if (mc.player == null) return editor ? List.of("Speed II 1:30", "Strength 0:45") : List.of();
            List<String> out = new ArrayList<>();
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                out.add(effectName(e) + amp(e) + " " + time(e.getDuration()));
            }
            return out;
        }

        private static String effectName(MobEffectInstance e) {
            String id = e.getDescriptionId();          // "effect.minecraft.speed"
            String last = id.substring(id.lastIndexOf('.') + 1).replace('_', ' ');
            return last.isEmpty() ? id : Character.toUpperCase(last.charAt(0)) + last.substring(1);
        }

        private static String amp(MobEffectInstance e) {
            int a = e.getAmplifier();
            return a > 0 ? " " + (a + 1) : "";
        }

        private static String time(int ticks) {
            int s = Math.max(0, ticks / 20);
            return String.format("%d:%02d", s / 60, s % 60);
        }
    }

    // ----------------------------------------------------------- custom elements

    public static final class Watermark extends HudElement {
        private static final int PILL = 0xE6121219, GREEN = 0xFF78D28C, SEP_COL = 0xFF4A4E5C;
        private static final float PAD_L = 11, LOGO = 13, GAP = 7, NAME = 12, MID = 22, PAD_R = 13;
        private static final float HEIGHT = 21, STAT_NUM = 12, STAT_LBL = 9;
        private static final String SEP = " · ";

        private int fps, ping, cpu;
        private boolean online;

        public Watermark() {
            super("watermark", "Watermark", true, 4, 4);
        }

        @Override
        public int defaultX(int screenW) {
            return Math.max(0, (screenW - sw()) / 2); // top-centre
        }

        @Override
        public int defaultY(int screenH) {
            return 4;
        }

        @Override
        public void update(boolean editor) {
            fps = Eniock.mc.getFps();
            cpu = dev.eniock.utils.misc.SystemStats.cpuPercent();
            online = mc.player != null && mc.getConnection() != null;
            if (online) {
                var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                ping = info != null ? info.getLatency() : 0;
            } else {
                ping = 0;
            }
            w = (int) Math.ceil(PAD_L + LOGO + GAP + Draw.width("Eniock", F.BOLD, NAME) + MID + statsWidth() + PAD_R);
            h = (int) HEIGHT;
        }

        /** Right-hand stats as {number, numberColor, label} triples. */
        private List<Object[]> segments() {
            List<Object[]> l = new ArrayList<>();
            l.add(new Object[]{Integer.toString(fps), accent(), " FPS"});
            if (online) l.add(new Object[]{Integer.toString(ping), GREEN, " ms"});
            l.add(new Object[]{Integer.toString(cpu), accent(), "% CPU"});
            return l;
        }

        private float statsWidth() {
            List<Object[]> segs = segments();
            float total = 0;
            for (int i = 0; i < segs.size(); i++) {
                total += Draw.width((String) segs.get(i)[0], F.BOLD, STAT_NUM)
                    + Draw.width((String) segs.get(i)[2], F.SEMIBOLD, STAT_LBL);
                if (i < segs.size() - 1) total += Draw.width(SEP, F.SEMIBOLD, STAT_LBL);
            }
            return total;
        }

        @Override
        public void draw(GuiGraphicsExtractor g) {
            Draw.round(g, 0, 0, w, h, h / 2f, PILL); // fully rounded pill
            float cy = h / 2f;
            Draw.icon(g, "logo", PAD_L, (h - LOGO) / 2f, LOGO, accent());
            Draw.text(g, "Eniock", PAD_L + LOGO + GAP, cy - NAME / 2f, F.BOLD, NAME, TEXT);

            float sx = w - PAD_R - statsWidth();
            List<Object[]> segs = segments();
            for (int i = 0; i < segs.size(); i++) {
                String num = (String) segs.get(i)[0];
                int col = (Integer) segs.get(i)[1];
                String lbl = (String) segs.get(i)[2];
                Draw.text(g, num, sx, cy - STAT_NUM / 2f, F.BOLD, STAT_NUM, col);
                sx += Draw.width(num, F.BOLD, STAT_NUM);
                Draw.text(g, lbl, sx, cy - STAT_LBL / 2f + 0.5f, F.SEMIBOLD, STAT_LBL, MUTED);
                sx += Draw.width(lbl, F.SEMIBOLD, STAT_LBL);
                if (i < segs.size() - 1) {
                    Draw.text(g, SEP, sx, cy - STAT_LBL / 2f + 0.5f, F.SEMIBOLD, STAT_LBL, SEP_COL);
                    sx += Draw.width(SEP, F.SEMIBOLD, STAT_LBL);
                }
            }
        }
    }

    public static final class ActiveModules extends HudElement {
        private final List<Module> shown = new ArrayList<>();

        public ActiveModules() {
            super("active-modules", "Module list", true, 0, 4);
        }

        @Override
        public void update(boolean editor) {
            shown.clear();
            for (Module m : Modules.get().getAll()) if (m.isActive()) shown.add(m);
            if (shown.isEmpty() && editor) {
                // nothing active: show a small placeholder box so it can still be placed
                w = 90;
                h = 28;
                return;
            }
            shown.sort(Comparator.comparingDouble(m -> -Draw.width(m.title, F.SEMIBOLD, 9)));
            float max = 0;
            for (Module m : shown) max = Math.max(max, Draw.width(m.title, F.SEMIBOLD, 9));
            w = (int) Math.ceil(max + 12);
            h = Math.max(14, shown.size() * 14);
        }

        @Override
        public void draw(GuiGraphicsExtractor g) {
            if (shown.isEmpty()) {
                Draw.round(g, 0, 0, w, h, 4, BG);
                Draw.text(g, "Modules", 6, 9, F.SEMIBOLD, 9, MUTED);
                return;
            }
            float y = 0;
            for (Module m : shown) {
                float tw = Draw.width(m.title, F.SEMIBOLD, 9);
                float x = w - (tw + 12);
                Draw.rect(g, x, y, tw + 12, 14, BG);
                Draw.rect(g, w, y, 1.5f, 14, accent());
                Draw.text(g, m.title, x + 5, y + 3, F.SEMIBOLD, 9, TEXT);
                y += 14;
            }
        }
    }

    public static final class TargetInfo extends HudElement {
        private static final int PAD = 8, HEAD = 36, HEAD_GAP = 10;
        private static final int ITEM = 16, ITEM_GAP = 2, SEP_W = 8, PANEL_H = 46;
        private static final int SEP_COL = 0x55FFFFFF;
        private static final Identifier HEART = Identifier.fromNamespaceAndPath("minecraft", "hud/heart/full");

        private LivingEntity target;
        private PlayerSkin skin;
        private String tName = "";
        private float hp;
        private boolean has, isPlayer, demo;

        public TargetInfo() {
            super("target-info", "Target info", false, 6, 300);
        }

        private String hpText() {
            return String.format(java.util.Locale.ROOT, "%.1f", Math.max(0, hp));
        }

        @Override
        public void update(boolean editor) {
            has = false;
            isPlayer = false;
            demo = false;
            target = null;
            skin = null;
            Entity t = Modules.get().get(KillAura.class).getTarget();
            if (t instanceof LivingEntity le) {
                target = le;
                tName = le.getName().getString();
                hp = le.getHealth();
                isPlayer = le instanceof AbstractClientPlayer;
                if (isPlayer) skin = ((AbstractClientPlayer) le).getSkin();
                has = true;
            } else if (editor && mc.player != null) {
                target = mc.player;
                tName = mc.player.getName().getString();
                hp = mc.player.getHealth();
                isPlayer = true;
                skin = mc.player.getSkin();
                has = true;
            } else if (editor) {
                tName = "Target";
                hp = 19.5f;
                demo = true;
                has = true;
            }
            if (!has) {
                w = 0;
                h = 0;
                return;
            }
            float headW = isPlayer ? HEAD + HEAD_GAP : 0;
            float topW = Draw.width(tName, F.BOLD, 12) + 9 + 9 + 3 + Draw.width(hpText(), F.SEMIBOLD, 11);
            float rowW = 4 * ITEM + 3 * ITEM_GAP + SEP_W + ITEM;
            w = (int) Math.ceil(PAD + headW + Math.max(topW, rowW) + PAD);
            h = PANEL_H;
        }

        @Override
        public void draw(GuiGraphicsExtractor g) {
            if (!has) return;
            if (background) Draw.round(g, -4, -3, w + 8, h + 6, 7, BG);

            float cx = PAD;
            if (isPlayer && skin != null) {
                PlayerFaceExtractor.extractRenderState(g, skin, (int) cx, (h - HEAD) / 2, HEAD);
                cx += HEAD + HEAD_GAP;
            }

            // top row: name + real heart + health number
            Draw.text(g, tName, cx, 8, F.BOLD, 12, TEXT);
            float hx = cx + Draw.width(tName, F.BOLD, 12) + 9;
            g.blitSprite(GuiPipeline.TEXTURED, HEART, (int) hx, 8, 9, 9);
            Draw.text(g, hpText(), hx + 12, 8, F.SEMIBOLD, 11, TEXT);

            // bottom row: real armor + held item
            int iy = h - 6 - ITEM;
            int ix = (int) cx;
            if (demo || target == null) {
                // editor placeholder when no live target
                for (int i = 0; i < 4; i++) {
                    Draw.round(g, ix, iy, ITEM, ITEM, 3, 0x22FFFFFF);
                    ix += ITEM + ITEM_GAP;
                }
            } else {
                EquipmentSlot[] armor = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (EquipmentSlot s : armor) {
                    ItemStack st = target.getItemBySlot(s);
                    if (!st.isEmpty()) {
                        g.item(st, ix, iy);
                        g.itemDecorations(mc.font, st, ix, iy);
                    }
                    ix += ITEM + ITEM_GAP;
                }
            }
            // separator + held item
            Draw.rect(g, ix + 2, iy + 1, 1, ITEM - 2, SEP_COL);
            ix += SEP_W;
            if (!demo && target != null) {
                ItemStack hand = target.getItemBySlot(EquipmentSlot.MAINHAND);
                if (!hand.isEmpty()) {
                    g.item(hand, ix, iy);
                    g.itemDecorations(mc.font, hand, ix, iy);
                }
            } else {
                Draw.round(g, ix, iy, ITEM, ITEM, 3, 0x22FFFFFF);
            }
        }
    }
}
