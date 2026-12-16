package dev.smoothmenus.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.smoothmenus.SmoothMenus;
import dev.smoothmenus.anim.Easing;
import dev.smoothmenus.anim.MotionStyle;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** All user settings. Saved to config/smoothmenus.json. */
public final class SmoothMenusConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("smoothmenus.json");
    private static SmoothMenusConfig instance = new SmoothMenusConfig();

    public boolean enabled = true;
    public MotionStyle motion = MotionStyle.SLIDE_UP;
    public Easing easing = Easing.EASE_OUT_CUBIC;
    public int durationMs = 300;
    public boolean fadeWidgets = true;
    public boolean fadeBackground = true;
    public boolean smoothScrolling = true;
    public int scrollSmoothness = 50; // 0..100
    public boolean animateInGameMenus = true;
    public boolean titleScreenButton = true;

    public static SmoothMenusConfig get() {
        return instance;
    }

    public static void load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                SmoothMenusConfig loaded = GSON.fromJson(reader, SmoothMenusConfig.class);
                if (loaded != null) instance = loaded.sanitize();
            } catch (Exception e) {
                SmoothMenus.LOG.warn("Could not read {}, using defaults", FILE, e);
            }
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(instance, writer);
            }
        } catch (Exception e) {
            SmoothMenus.LOG.warn("Could not save {}", FILE, e);
        }
    }

    public static void reset() {
        instance = new SmoothMenusConfig();
        save();
    }

    private SmoothMenusConfig sanitize() {
        if (motion == null) motion = MotionStyle.SLIDE_UP;
        if (easing == null) easing = Easing.EASE_OUT_CUBIC;
        durationMs = Math.clamp(durationMs, 50, 1500);
        scrollSmoothness = Math.clamp(scrollSmoothness, 0, 100);
        return this;
    }
}
