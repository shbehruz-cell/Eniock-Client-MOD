/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock;

import dev.eniock.gui.ClickGuiScreen;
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

    private static void shot(Minecraft mc, String name) {
        Eniock.LOG.info("SELFTEST shot {}", name);
        mc.execute(() -> net.minecraft.client.Screenshot.grab(mc, false));
    }

    private static void mark(Path dir, String name) throws Exception {
        Files.writeString(dir.resolve(name), Long.toString(System.currentTimeMillis()));
    }
}
