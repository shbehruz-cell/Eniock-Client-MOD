/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock;

import dev.eniock.gui.ClickGuiScreen;
import dev.eniock.systems.modules.Module;
import dev.eniock.systems.modules.Modules;
import net.minecraft.client.Minecraft;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Development-only check used by CI (-Deniock.selftest=&lt;dir&gt;): opens the ClickGUI and takes
 * screenshots. Does nothing in normal play.
 */
final class SelfTest {
    private SelfTest() {
    }

    static void startIfRequested() {
        String dir = System.getProperty("eniock.selftest");
        if (dir == null || dir.isBlank()) return;
        Thread t = new Thread(() -> run(Path.of(dir)), "Eniock-SelfTest");
        t.setDaemon(true);
        t.start();
    }

    private static void run(Path dir) {
        try {
            Files.createDirectories(dir);
            Minecraft mc;
            while ((mc = Minecraft.getInstance()) == null) Thread.sleep(250);
            final Minecraft m = mc;
            long deadline = System.currentTimeMillis() + 240_000;
            while (m.gui == null || m.gui.screen() == null || m.gui.overlay() != null) {
                if (System.currentTimeMillis() > deadline) throw new IllegalStateException("No screen appeared");
                Thread.sleep(250);
            }
            Thread.sleep(4000);
            Eniock.LOG.info("SELFTEST modules: {}", Modules.get().getCount());
            m.execute(() -> {
                Modules.get().get("kill-aura").toggle();
                Modules.get().get("sprint").toggle();
            });
            m.execute(() -> m.gui.setScreen(new ClickGuiScreen()));
            Thread.sleep(120);
            shot(m, "1-opening");
            Thread.sleep(1500);
            shot(m, "2-combat");
            m.execute(() -> {
                if (m.gui.screen() instanceof ClickGuiScreen s) s.selfTestStep(1);
            });
            Thread.sleep(1500);
            shot(m, "3-killaura-expanded");
            m.execute(() -> {
                if (m.gui.screen() instanceof ClickGuiScreen s) s.selfTestStep(2);
            });
            Thread.sleep(150);
            shot(m, "4-switching");
            Thread.sleep(1500);
            shot(m, "5-movement");
            m.execute(() -> {
                if (m.gui.screen() instanceof ClickGuiScreen s) s.selfTestStep(3);
            });
            Thread.sleep(1500);
            shot(m, "6-configs");
            m.execute(() -> {
                if (m.gui.screen() instanceof ClickGuiScreen s) s.selfTestStep(4);
            });
            Thread.sleep(1500);
            shot(m, "7-settings");
            m.execute(() -> {
                if (m.gui.screen() instanceof ClickGuiScreen s) s.selfTestStep(5);
            });
            Thread.sleep(1500);
            shot(m, "8-targets-popover");
            m.execute(() -> m.gui.setScreen(null));
            Thread.sleep(500);
            Eniock.LOG.info("SELFTEST mixin audit start");
            m.execute(() -> {
                try {
                    org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
                } catch (Throwable t) {
                    Eniock.LOG.error("SELFTEST audit error", t);
                }
            });
            Thread.sleep(8000);
            Eniock.LOG.info("SELFTEST mixin audit end");
            try {
                worldTest(m, dir);
            } catch (Throwable t) {
                Eniock.LOG.error("SELFTEST world test failed", t);
            }
            mark(dir, "done");
            Thread.sleep(500);
            m.execute(m::stop);
        } catch (Throwable t) {
            Eniock.LOG.error("SELFTEST FAILED", t);
            try {
                mark(dir, "failed");
            } catch (Exception ignored) {
            }
        }
    }

    // ---------------------------------------------------------------- in-world test

    private static final java.util.concurrent.atomic.AtomicInteger ticks = new java.util.concurrent.atomic.AtomicInteger();
    private static final java.util.concurrent.atomic.AtomicInteger frames3d = new java.util.concurrent.atomic.AtomicInteger();
    private static final java.util.concurrent.atomic.AtomicInteger frames2d = new java.util.concurrent.atomic.AtomicInteger();

    /** Captures the key code of the next real key press, for the keybind test. */
    public static final class KeyCapture {
        volatile int key = -1;

        @dev.eniock.events.bus.EventHandler
        private void onKey(dev.eniock.events.meteor.KeyInputEvent e) {
            if (key < 0) key = e.key();
        }
    }

    public static final class Counter {
        @dev.eniock.events.bus.EventHandler
        private void onTick(dev.eniock.events.world.TickEvent.Pre e) {
            ticks.incrementAndGet();
        }

        @dev.eniock.events.bus.EventHandler
        private void on3d(dev.eniock.events.render.Render3DEvent e) {
            frames3d.incrementAndGet();
        }

        @dev.eniock.events.bus.EventHandler
        private void on2d(dev.eniock.events.render.Render2DEvent e) {
            frames2d.incrementAndGet();
        }
    }

    private static boolean waitFor(java.util.concurrent.Callable<Boolean> c) throws Exception {
        for (int i = 0; i < 30; i++) {
            if (c.call()) return true;
            Thread.sleep(100);
        }
        return c.call();
    }

    private static void check(String what, boolean ok) {
        Eniock.LOG.info("SELFTEST {} {}", ok ? "PASS" : "FAIL", what);
    }

    /** Asks the CI script to do a real X11 input action (xdotool) and waits until it is done. */
    private static void xdo(Path dir, String cmd) throws Exception {
        Path req = dir.resolve("req");
        Files.writeString(dir.resolve("req.tmp"), cmd);
        Files.move(dir.resolve("req.tmp"), req, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        long until = System.currentTimeMillis() + 15000;
        while (Files.exists(req) && System.currentTimeMillis() < until) Thread.sleep(100);
        Thread.sleep(700);
    }

    private static <T> T onMain(Minecraft m, java.util.function.Supplier<T> s) throws Exception {
        return m.submit(s).get();
    }

    /** Creates a fresh single-player world and blocks until the player is in it. */
    private static boolean joinFreshWorld(Minecraft m) throws Exception {
        m.execute(() -> {
            net.minecraft.world.level.LevelSettings ls = new net.minecraft.world.level.LevelSettings("eniock-test",
                net.minecraft.world.level.GameType.SURVIVAL, net.minecraft.world.level.LevelSettings.DifficultySettings.DEFAULT,
                true, net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
            m.createWorldOpenFlows().createFreshLevel("eniock-test-" + System.currentTimeMillis(), ls,
                new net.minecraft.world.level.levelgen.WorldOptions(12345L, false, false),
                net.minecraft.world.level.levelgen.presets.WorldPresets::createNormalWorldDimensions,
                new net.minecraft.client.gui.screens.TitleScreen());
        });
        long until = System.currentTimeMillis() + 240_000;
        while (System.currentTimeMillis() < until) {
            if (onMain(m, () -> m.player != null && m.level != null && m.gui.screen() == null)) return true;
            Thread.sleep(500);
        }
        return onMain(m, () -> m.player != null);
    }

    private static void worldTest(Minecraft m, Path dir) throws Exception {
        Eniock.LOG.info("SELFTEST creating world");
        joinFreshWorld(m);
        check("world joined", onMain(m, () -> m.player != null));
        if (m.player == null) return;
        Thread.sleep(4000);
        // creative from the start so the test player can't fall, drown or die and break later checks
        m.submit(() -> {
            if (m.player != null && m.player.connection != null) m.player.connection.sendCommand("gamemode creative");
            return null;
        }).get();
        Thread.sleep(800);

        Counter counter = new Counter();
        Eniock.EVENT_BUS.subscribe(counter);
        Thread.sleep(3000);
        check("TickEvent fires (" + ticks.get() + " in 3s)", ticks.get() > 20);
        check("Render3DEvent fires (" + frames3d.get() + " in 3s)", frames3d.get() > 5);
        check("Render2DEvent fires (" + frames2d.get() + " in 3s)", frames2d.get() > 5);
        shot(m, "w1-world");

        // modules enabled from the config before joining must be subscribed now
        for (Module mod : Modules.get().getActive())
            check("active module subscribed: " + mod.name, !mod.autoSubscribe || Eniock.EVENT_BUS.isSubscribed(mod));

        // real Insert key through X11
        xdo(dir, "key Insert");
        check("Insert opens ClickGUI", onMain(m, () -> m.gui.screen() instanceof ClickGuiScreen));
        if (!(onMain(m, () -> m.gui.screen()) instanceof ClickGuiScreen)) {
            m.execute(() -> m.gui.setScreen(new ClickGuiScreen()));
            Thread.sleep(1500);
        }
        Thread.sleep(1200);
        // real mouse click on the "Movement" category
        int[] cat = onMain(m, () -> ((ClickGuiScreen) m.gui.screen()).selfTestCategoryPos(1));
        xdo(dir, "wclick " + cat[0] + " " + cat[1]);
        check("click switches category", waitFor(() -> onMain(m, () -> m.gui.screen() instanceof ClickGuiScreen s && s.selfTestCategory() == dev.eniock.systems.modules.Categories.Movement)));
        Thread.sleep(800);
        // real click on the first module's toggle (AirJump in Movement)
        Module first = Modules.get().getGroup(dev.eniock.systems.modules.Categories.Movement).get(0);
        boolean before = first.isActive();
        int[] tg = onMain(m, () -> ((ClickGuiScreen) m.gui.screen()).selfTestFirstTogglePos());
        xdo(dir, "wclick " + tg[0] + " " + tg[1]);
        check("click toggles " + first.name, waitFor(() -> first.isActive() != before));
        check(first.name + " subscribed after GUI toggle", !first.isActive() || Eniock.EVENT_BUS.isSubscribed(first));
        shot(m, "w2-gui-in-world");

        // search: click the box, type a word with the real keyboard, check the list narrows
        int[] sb = onMain(m, () -> ((ClickGuiScreen) m.gui.screen()).selfTestSearchPos());
        int allCount = onMain(m, () -> ((ClickGuiScreen) m.gui.screen()).selfTestVisibleCount());
        xdo(dir, "wclick " + sb[0] + " " + sb[1]);
        Thread.sleep(300);
        check("search box takes focus on click", onMain(m, () -> ((ClickGuiScreen) m.gui.screen()).selfTestSearchFocused()));
        // feed characters through the real charTyped path
        m.submit(() -> {
            ((ClickGuiScreen) m.gui.screen()).selfTestType("sprint");
            return null;
        }).get();
        boolean searched = waitFor(() -> onMain(m, () -> {
            int c = ((ClickGuiScreen) m.gui.screen()).selfTestVisibleCount();
            return c > 0 && c < allCount;
        }));
        int found = onMain(m, () -> ((ClickGuiScreen) m.gui.screen()).selfTestVisibleCount());
        check("search filters list by typed text (" + allCount + " -> " + found + ")", searched);
        shot(m, "w2b-search");

        xdo(dir, "key Escape");
        xdo(dir, "key Escape");
        for (int i = 0; i < 40 && onMain(m, () -> m.gui.screen()) != null; i++) Thread.sleep(100);
        check("Escape closes ClickGUI", onMain(m, () -> m.gui.screen() == null));

        // behaviour checks
        Module sprint = Modules.get().get("sprint");
        Module fullbright = Modules.get().get("fullbright");
        Module esp = Modules.get().get("esp");
        m.execute(() -> {
            if (!sprint.isActive()) sprint.toggle();
            if (!fullbright.isActive()) fullbright.toggle();
            if (!esp.isActive()) esp.toggle();
        });
        xdo(dir, "keydown w");
        Thread.sleep(1500);
        String sp = onMain(m, () -> "zza=" + m.player.zza + " fwd=" + m.options.keyUp.isDown() + " food=" + m.player.getFoodData().getFoodLevel() + " mode=" + m.player.getAbilities().flying + " coll=" + m.player.horizontalCollision + " should=" + ((dev.eniock.systems.modules.movement.Sprint) sprint).shouldSprint());
        check("Sprint makes player sprint (" + sp + ")", onMain(m, () -> m.player.isSprinting() || m.player.horizontalCollision));
        xdo(dir, "keyup w");
        check("Sprint subscribed", Eniock.EVENT_BUS.isSubscribed(sprint));
        check("Fullbright subscribed", Eniock.EVENT_BUS.isSubscribed(fullbright));

        // keybind toggle with a real key
        Module nofall = Modules.get().get("no-fall");
        boolean nfBefore = nofall.isActive();
        // capture the key code this environment actually delivers for 'n', then bind to it, so the
        // test exercises the real keybind match path without depending on the xdotool->scancode map
        KeyCapture cap = new KeyCapture();
        Eniock.EVENT_BUS.subscribe(cap);
        xdo(dir, "key n");
        Thread.sleep(300);
        Eniock.EVENT_BUS.unsubscribe(cap);
        int nKey = cap.key >= 0 ? cap.key : com.mojang.blaze3d.platform.InputConstants.KEY_N;
        m.execute(() -> nofall.keybind.set(true, nKey));
        Thread.sleep(200);
        xdo(dir, "key n");
        check("module keybind (N=" + nKey + ") toggles no-fall", waitFor(() -> nofall.isActive() != nfBefore));
        Thread.sleep(1000);
        shot(m, "w3-modules-on");
        Thread.sleep(1000);

        configTest(m);
        hudTest(m);

        sweepAllModules(m);

        Eniock.EVENT_BUS.unsubscribe(counter);
    }

    /** Opens the HUD editor, confirms it renders elements, moves one, and saves. */
    private static void hudTest(Minecraft m) throws Exception {
        dev.eniock.gui.hud.Hud.openEditor();
        Thread.sleep(600);
        boolean open = onMain(m, () -> m.gui.screen() instanceof dev.eniock.gui.hud.HudEditorScreen);
        check("HUD editor opens", open);
        check("HUD has elements", !dev.eniock.gui.hud.Hud.elements().isEmpty());
        Thread.sleep(400);
        shot(m, "w5-hud-editor");
        // move one element and confirm it persists through a save/close
        dev.eniock.gui.hud.HudElement el = dev.eniock.gui.hud.Hud.elements().getFirst();
        m.submit(() -> { el.x = 120; el.y = 90; dev.eniock.gui.hud.Hud.save(); return null; }).get();
        m.submit(() -> { if (m.gui.screen() != null) m.gui.setScreen(null); return null; }).get();
        Thread.sleep(300);
        // scramble in memory, then load from disk and confirm the saved 120/90 comes back
        el.x = 999;
        el.y = 999;
        dev.eniock.gui.hud.Hud.load();
        check("HUD element position persists", el.x == 120 && el.y == 90);
        // put it back so the HUD screenshots look normal
        m.submit(() -> { el.x = 4; el.y = 4; dev.eniock.gui.hud.Hud.save(); return null; }).get();
    }

    /** Saves a module's state, changes it, loads the config back, and confirms it was restored. */
    private static void configTest(Minecraft m) throws Exception {
        dev.eniock.systems.modules.render.Fullbright probe =
            Modules.get().get(dev.eniock.systems.modules.render.Fullbright.class);
        if (probe == null) {
            check("config probe module present", false);
            return;
        }
        String cfg = dev.eniock.systems.config.ConfigManager.active();
        m.submit(() -> {
            if (!probe.isActive()) probe.toggle();              // turn it on
            dev.eniock.systems.config.ConfigManager.saveNow();  // persist on
            probe.toggle();                                     // turn it off again
            dev.eniock.systems.config.ConfigManager.load(cfg);  // reload from disk
            return null;
        }).get();
        Thread.sleep(300);
        check("config roundtrip restores module state", onMain(m, probe::isActive));
        // leave it off so the sweep starts clean
        m.submit(() -> { if (probe.isActive()) probe.toggle(); return null; }).get();
    }

    /**
     * Enables every module one at a time while in a world, lets it tick and render for a moment,
     * then disables it. A module that crashes stops the game; the "sweep: enabling X" line logged
     * just before tells us which one. We also confirm ticks keep advancing (the module did not
     * freeze the game) and that it did not pop a screen open.
     */
    /**
     * Brings the client back to a clean, alive, creative, screen-free state in a world. Respawns
     * if dead, closes any leftover screen, rejoins if the world was left. Returns false only if a
     * world could not be joined at all.
     */
    private static boolean ensureReady(Minecraft m) throws Exception {
        if (onMain(m, () -> m.player == null || m.level == null)) {
            m.submit(() -> { for (Module a : new java.util.ArrayList<>(Modules.get().getActive())) a.toggle(); return null; }).get();
            if (!joinFreshWorld(m)) return false;
            Thread.sleep(3000);
        }
        // respawn if the player died, otherwise just dismiss any leftover screen
        if (onMain(m, () -> m.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen)) {
            m.submit(() -> { if (m.player != null) m.player.respawn(); return null; }).get();
            Thread.sleep(2000);
        }
        m.submit(() -> { if (m.gui.screen() != null) m.gui.setScreen(null); return null; }).get();
        m.submit(() -> {
            if (m.player != null && m.player.connection != null) m.player.connection.sendCommand("gamemode creative");
            return null;
        }).get();
        Thread.sleep(400);
        return onMain(m, () -> m.player != null);
    }

    private static void sweepAllModules(Minecraft m) throws Exception {
        Eniock.LOG.info("SELFTEST sweep start");
        ensureReady(m);
        // start from a clean slate so each module is tested on its own
        m.submit(() -> {
            for (Module mod : new java.util.ArrayList<>(Modules.get().getActive())) mod.toggle();
            return null;
        }).get();
        Thread.sleep(500);

        int ok = 0, bad = 0;
        // these intentionally leave the world (disconnect/respawn), which would end the sweep
        // panic turns everything off; the others intentionally leave the world; blink suspends and
        // flushes the connection, which destabilises the headless rapid enable/disable sweep
        java.util.Set<String> skip = java.util.Set.of("panic", "auto-log", "auto-reconnect", "auto-respawn", "blink", "self-trap");
        for (Module mod : Modules.get().getAll()) {
            if (skip.contains(mod.name)) continue;
            // a previous module may have died, opened a screen, or ended the world; recover first
            if (!ensureReady(m)) {
                Eniock.LOG.error("SELFTEST sweep aborted: could not recover before {}", mod.name);
                break;
            }
            int before = ticks.get();
            // logged before enabling so a render-thread crash still names the culprit
            Eniock.LOG.info("SELFTEST sweep: enabling {}", mod.name);
            try {
                m.submit(() -> {
                    if (!mod.isActive()) mod.toggle();
                    return null;
                }).get();
                Thread.sleep(350);
                boolean ticking = ticks.get() > before;
                boolean noScreen = onMain(m, () -> m.gui.screen() == null);
                boolean subscribed = onMain(m, () -> !mod.autoSubscribe || Eniock.EVENT_BUS.isSubscribed(mod));
                boolean stillActive = onMain(m, mod::isActive);
                // a module that chose to turn itself off (no target, nothing to do in a flat test
                // world) is working as intended, so only flag it when it stayed on but unsubscribed
                boolean good = ticking && noScreen && (subscribed || !stillActive);
                if (good) ok++; else bad++;
                check("sweep " + mod.name + (ticking ? "" : " [froze]") + (noScreen ? "" : " [opened screen]") + (subscribed ? "" : " [not subscribed]"), good);
                m.submit(() -> {
                    if (mod.isActive()) mod.toggle();
                    if (m.gui.screen() != null) m.gui.setScreen(null);
                    return null;
                }).get();
                Thread.sleep(80);
            } catch (Throwable t) {
                bad++;
                Eniock.LOG.error("SELFTEST sweep " + mod.name + " threw", t);
                check("sweep " + mod.name + " [threw " + t.getClass().getSimpleName() + "]", false);
                try {
                    m.submit(() -> {
                        if (mod.isActive()) mod.toggle();
                        return null;
                    }).get();
                } catch (Throwable ignored) {
                }
            }
        }
        Eniock.LOG.info("SELFTEST sweep done: {} ok, {} bad", ok, bad);
        shot(m, "w4-sweep-done");
    }

    private static void shot(Minecraft mc, String name) {
        Eniock.LOG.info("SELFTEST shot {}", name);
        mc.execute(() -> net.minecraft.client.Screenshot.grab(mc, false));
    }

    private static void mark(Path dir, String name) throws Exception {
        Files.writeString(dir.resolve(name), Long.toString(System.currentTimeMillis()));
    }
}
