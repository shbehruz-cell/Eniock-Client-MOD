/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eniock.Eniock;
import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.world.TickEvent;
import dev.eniock.systems.friends.Friends;
import dev.eniock.systems.modules.Module;
import dev.eniock.systems.modules.Modules;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Saves everything as JSON under config/eniock/. Module setups live in named configs
 * (config/eniock/configs/&lt;name&gt;.json); client options and friends in client.json.
 * Changes are written at most once a second, off the hot path.
 */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("eniock");
    private static final Path CONFIGS = DIR.resolve("configs");
    private static final Path CLIENT = DIR.resolve("client.json");

    private static String active = "default";
    private static boolean dirty;
    private static boolean loading;
    private static long lastSave;

    private ConfigManager() {
    }

    public static void init() {
        Eniock.EVENT_BUS.subscribe(ConfigManager.class);
        loading = true;
        try {
            Files.createDirectories(CONFIGS);
            if (Files.exists(CLIENT)) {
                JsonObject o = JsonParser.parseString(Files.readString(CLIENT)).getAsJsonObject();
                if (o.has("active")) active = sanitize(o.get("active").getAsString());
                if (o.has("client")) ClientSettings.get().settings.fromJson(o.getAsJsonObject("client"));
                if (o.has("friends")) Friends.get().fromJson(o.getAsJsonArray("friends"));
            }
        } catch (Exception e) {
            Eniock.LOG.warn("Could not read {}", CLIENT, e);
        } finally {
            loading = false;
        }
        if (Files.exists(file(active))) load(active);
        else save(active);
    }

    public static void markDirty() {
        if (!loading) dirty = true;
    }

    public static boolean isLoading() {
        return loading;
    }

    public static String active() {
        return active;
    }

    public static String sanitize(String name) {
        String n = name.trim().replaceAll("[^A-Za-z0-9_\\-]", "_");
        if (n.isEmpty()) n = "config";
        return n.length() > 32 ? n.substring(0, 32) : n;
    }

    private static Path file(String name) {
        return CONFIGS.resolve(name + ".json");
    }

    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(CONFIGS)) {
            s.filter(p -> p.getFileName().toString().endsWith(".json")).forEach(p -> {
                String f = p.getFileName().toString();
                out.add(f.substring(0, f.length() - 5));
            });
        } catch (IOException ignored) {
        }
        out.sort(String.CASE_INSENSITIVE_ORDER);
        if (!out.contains(active)) out.add(0, active);
        return out;
    }

    public static long lastModified(String name) {
        try {
            return Files.getLastModifiedTime(file(name)).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }

    /** Writes the current module setup into the named config. */
    public static void save(String name) {
        name = sanitize(name);
        JsonObject root = new JsonObject();
        JsonObject modules = new JsonObject();
        for (Module m : Modules.get().getAll()) if (m.serialize) modules.add(m.name, m.toJson());
        root.addProperty("version", 1);
        root.add("modules", modules);
        try {
            Files.createDirectories(CONFIGS);
            Files.writeString(file(name), GSON.toJson(root));
        } catch (IOException e) {
            Eniock.LOG.warn("Could not save config {}", name, e);
        }
        saveClient();
    }

    public static void saveClient() {
        JsonObject o = new JsonObject();
        o.addProperty("active", active);
        o.add("client", ClientSettings.get().settings.toJson());
        o.add("friends", Friends.get().toJson());
        try {
            Files.createDirectories(DIR);
            Files.writeString(CLIENT, GSON.toJson(o));
        } catch (IOException e) {
            Eniock.LOG.warn("Could not save {}", CLIENT, e);
        }
    }

    /** Loads a config and makes it the active one. */
    public static boolean load(String name) {
        name = sanitize(name);
        Path f = file(name);
        if (!Files.exists(f)) return false;
        loading = true;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            JsonObject modules = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : Modules.get().getAll()) {
                if (!m.serialize) continue;
                JsonObject mo = modules.has(m.name) ? modules.getAsJsonObject(m.name) : null;
                if (mo != null) m.fromJson(mo);
                else {
                    if (m.isActive()) m.toggle();
                    m.settings.reset();
                    m.keybind.reset();
                }
            }
            active = name;
        } catch (Exception e) {
            Eniock.LOG.warn("Could not load config {}", name, e);
            return false;
        } finally {
            loading = false;
        }
        saveClient();
        dirty = false;
        return true;
    }

    /** Creates a new config. When {@code copyCurrent} is false it starts from defaults. */
    public static void create(String name, boolean copyCurrent) {
        name = sanitize(name);
        if (!copyCurrent) {
            loading = true;
            try {
                for (Module m : Modules.get().getAll()) {
                    if (m.isActive()) m.toggle();
                    m.settings.reset();
                    m.keybind.reset();
                    m.toggleOnBindRelease = false;
                }
            } finally {
                loading = false;
            }
        }
        save(active);
        active = name;
        save(name);
    }

    public static boolean delete(String name) {
        name = sanitize(name);
        if (name.equals(active)) return false;
        try {
            return Files.deleteIfExists(file(name));
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean exists(String name) {
        return Files.exists(file(sanitize(name)));
    }

    public static Path folder() {
        return CONFIGS;
    }

    public static void saveNow() {
        save(active);
        dirty = false;
        lastSave = System.currentTimeMillis();
    }

    @EventHandler
    private static void onTick(TickEvent.Post event) {
        if (dirty && System.currentTimeMillis() - lastSave > 1000) saveNow();
    }

    /** The tick event does not run on the title screen, so the GUI calls this too. */
    public static void flushIfDirty() {
        if (dirty && System.currentTimeMillis() - lastSave > 1000) saveNow();
    }

    static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}
