package dev.smoothmenus;

import dev.smoothmenus.config.SmoothMenusConfig;
import dev.smoothmenus.gui.SmoothMenusScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Development-only automated check used by CI (-Dsmoothmenus.selftest=&lt;dir&gt;).
 * Opens a few menus and writes marker files so the CI script can take screenshots.
 * Does nothing in normal play.
 */
final class SelfTest {
    private SelfTest() {
    }

    static void startIfRequested() {
        String dir = System.getProperty("smoothmenus.selftest");
        if (dir == null || dir.isBlank()) return;
        Thread thread = new Thread(() -> run(Path.of(dir)), "SmoothMenus-SelfTest");
        thread.setDaemon(true);
        thread.start();
    }

    private static void run(Path dir) {
        try {
            Files.createDirectories(dir);
            SmoothMenusConfig.get().durationMs = 1000;
            Minecraft mc = waitForMinecraft();
            long deadline = System.currentTimeMillis() + 240_000;
            while (currentScreen(mc) == null || mc.gui.overlay() != null) {
                if (System.currentTimeMillis() > deadline) throw new IllegalStateException("No screen appeared");
                Thread.sleep(250);
            }
            Thread.sleep(3000);
            SmoothMenus.LOG.info("SELFTEST first screen: {}", currentScreen(mc).getClass().getName());
            if (!(currentScreen(mc) instanceof TitleScreen)) {
                shot(mc, "0-first");
                Thread.sleep(1500);
                mc.execute(() -> mc.gui.setScreen(new TitleScreen()));
            }
            Thread.sleep(6000);
            shot(mc, "1-title");
            Thread.sleep(2000);

            mc.execute(() -> mc.gui.setScreen(new SmoothMenusScreen(mc.gui.screen())));
            Thread.sleep(250);
            shot(mc, "2-settings-mid");
            Thread.sleep(1500);
            shot(mc, "3-settings-end");
            Thread.sleep(1000);

            SmoothMenusConfig.get().motion = dev.smoothmenus.anim.MotionStyle.ZOOM_IN;
            mc.execute(() -> mc.gui.setScreen(new SmoothMenusScreen(new TitleScreen())));
            Thread.sleep(250);
            shot(mc, "4-zoom-mid");
            Thread.sleep(1500);
            shot(mc, "5-zoom-end");
            Thread.sleep(1000);

            mark(dir, "done");
            Thread.sleep(500);
            mc.execute(mc::stop);
        } catch (Throwable t) {
            SmoothMenus.LOG.error("SELFTEST FAILED", t);
            try {
                mark(dir, "failed");
            } catch (Exception ignored) {
            }
        }
    }

    private static Minecraft waitForMinecraft() throws InterruptedException {
        Minecraft mc;
        while ((mc = Minecraft.getInstance()) == null) Thread.sleep(250);
        return mc;
    }

    private static Screen currentScreen(Minecraft mc) {
        return mc.gui == null ? null : mc.gui.screen();
    }

    private static void shot(Minecraft mc, String name) {
        SmoothMenus.LOG.info("SELFTEST shot {}", name);
        mc.execute(() -> net.minecraft.client.Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), 1, c -> { }));
    }

    private static void mark(Path dir, String name) throws Exception {
        SmoothMenus.LOG.info("SELFTEST step {}", name);
        Files.writeString(dir.resolve(name), Long.toString(System.currentTimeMillis()));
    }
}
