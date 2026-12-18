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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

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
            super("coordinates", "Koordinatalar", true, 6, 150);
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
            super("bps", "Tezlik (BPS)", false, 6, 194);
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
            super("direction", "Yo'nalish", false, 6, 222);
        }

        @Override
        List<String> lines(boolean editor) {
            if (mc.player == null) return editor ? List.of("Qarash: North") : List.of();
            String d = mc.player.getDirection().getName();
            return List.of("Qarash: " + Character.toUpperCase(d.charAt(0)) + d.substring(1));
        }
    }

    public static final class Clock extends TextElement {
        private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

        public Clock() {
            super("clock", "Soat", false, 6, 236);
        }

        @Override
        List<String> lines(boolean editor) {
            return List.of(LocalTime.now().format(FMT));
        }
    }

    public static final class PlayerName extends TextElement {
        public PlayerName() {
            super("player-name", "O'yinchi ismi", false, 6, 250);
        }

        @Override
        List<String> lines(boolean editor) {
            if (mc.player == null) return editor ? List.of("Player") : List.of();
            return List.of(mc.player.getName().getString());
        }
    }

    public static final class Potions extends TextElement {
        public Potions() {
            super("potions", "Effektlar", false, 6, 270);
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
        private String fps = "0 FPS";

        public Watermark() {
            super("watermark", "Eniock yozuvi", true, 4, 4);
        }

        @Override
        public void update(boolean editor) {
            fps = Eniock.mc.getFps() + " FPS";
            w = (int) Math.ceil(Draw.width("Eniock", F.BOLD, 10) + Draw.width(fps, F.REGULAR, 8) + 30);
            h = 18;
        }

        @Override
        public void draw(GuiGraphicsExtractor g) {
            Draw.round(g, 0, 0, w, h, 6, BG);
            Draw.circle(g, 12, 9, 3, accent());
            Draw.text(g, "Eniock", 19, 4, F.BOLD, 10, TEXT);
            Draw.text(g, fps, 25 + Draw.width("Eniock", F.BOLD, 10), 5.5f, F.REGULAR, 8, MUTED);
        }
    }

    public static final class ActiveModules extends HudElement {
        private final List<Module> shown = new ArrayList<>();

        public ActiveModules() {
            super("active-modules", "Modullar ro'yxati", true, 0, 4);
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
                Draw.text(g, "Modullar", 6, 9, F.SEMIBOLD, 9, MUTED);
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
        private String tName = "";
        private float hp, max;
        private boolean has;

        public TargetInfo() {
            super("target-info", "Nishon ma'lumoti", false, 6, 300);
        }

        @Override
        public void update(boolean editor) {
            has = false;
            Entity t = Modules.get().get(KillAura.class).getTarget();
            if (t instanceof LivingEntity le) {
                tName = le.getName().getString();
                hp = le.getHealth();
                max = Math.max(1, le.getMaxHealth());
                has = true;
            } else if (editor) {
                tName = "Steve";
                hp = 14;
                max = 20;
                has = true;
            }
            if (!has) {
                w = 0;
                h = 0;
                return;
            }
            w = (int) Math.max(100, Draw.width(tName, F.SEMIBOLD, 9) + 20);
            h = 26;
        }

        @Override
        public void draw(GuiGraphicsExtractor g) {
            if (!has) return;
            bg(g);
            Draw.text(g, tName, 2, 2, F.SEMIBOLD, 9, TEXT);
            Draw.textRight(g, String.format("%.0f", hp), w - 2, 2, F.REGULAR, 8, MUTED);
            // health bar
            float bw = w - 4;
            Draw.round(g, 2, 15, bw, 6, 3, 0xFF2A2A38);
            float frac = Math.max(0, Math.min(1, hp / max));
            int col = Draw.lerp(0xFFE24B4B, 0xFF4ADE80, frac);
            Draw.round(g, 2, 15, Math.max(2, bw * frac), 6, 3, col);
        }
    }
}
