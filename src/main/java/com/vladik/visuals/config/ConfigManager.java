package com.vladik.visuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.ModuleManager;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.ColorSetting;
import com.vladik.visuals.module.setting.KeyBindSetting;
import com.vladik.visuals.module.setting.ModeSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import com.vladik.visuals.module.setting.Setting;
import com.vladik.visuals.module.setting.StringSetting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Активний конфіг (автозавантажується при старті). */
    public static String active = "";

    /** Якщо true — автозбереження вимкнене, потрібно зберігати вручну кнопкою Save. */
    public static boolean manualSaveMode = false;

    private ConfigManager() {}

    private static Path root() { return FabricLoader.getInstance().getConfigDir().resolve("vladikvisuals"); }
    private static Path configs() { return root().resolve("configs"); }

    /** Повертає кореневу папку конфігурацій мода. */
    public static Path getConfigDir() { return root(); }

    public static String sanitize(String s) {
        if (s == null) return "";
        String t = s.trim().replaceAll("[^A-Za-z0-9_\\-]", "");
        return t.length() > 24 ? t.substring(0, 24) : t;
    }

    /** Старт: завантажуються альти та стан, усе вимкнено, потім завантажується останній активний конфіг. */
    public static void init(ModuleManager mm) {
        AltManager.load();
        try {
            Files.createDirectories(configs());
        } catch (IOException e) {
            VladikVisuals.LOGGER.warn("[Config] Не вдалося створити папку конфігів", e);
        }
        loadState();
        for (Module m : mm.getModules()) {
            if (!m.getName().equals("Interface")) m.loadState(false);
        }
        if (!active.isEmpty() && !load(active, mm)) active = "";
    }

    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try (var s = Files.list(configs())) {
            s.filter(p -> p.getFileName().toString().endsWith(".json")).forEach(p -> {
                String n = p.getFileName().toString();
                out.add(n.substring(0, n.length() - 5));
            });
        } catch (IOException ignored) {
        }
        Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static boolean save(String name, ModuleManager mm) {
        name = sanitize(name);
        if (name.isEmpty()) return false;
        try {
            Files.createDirectories(configs());
            JsonObject data = serialize(mm);
            Files.writeString(configs().resolve(name + ".json"), GSON.toJson(data));
            VladikVisuals.LOGGER.info("[Config] Збережено {} ({} модулів)", name, data.size());
            return true;
        } catch (IOException e) {
            VladikVisuals.LOGGER.warn("[Config] Помилка збереження", e);
            return false;
        }
    }

    public static boolean load(String name, ModuleManager mm) {
        name = sanitize(name);
        Path p = configs().resolve(name + ".json");
        if (!Files.exists(p)) return false;
        try {
            JsonObject root = GSON.fromJson(Files.readString(p), JsonObject.class);
            if (root == null) return false;
            for (Module m : mm.getModules()) {
                if (!m.getName().equals("Interface")) m.loadState(false);
            }
            apply(root, mm);
            active = name;
            manualSaveMode = true; // увімкнути режим ручного збереження після завантаження
            saveState();
            VladikVisuals.LOGGER.info("[Config] Завантажено {} ({} записів)", name, root.size());
            return true;
        } catch (Exception e) {
            VladikVisuals.LOGGER.warn("[Config] Помилка завантаження", e);
            return false;
        }
    }

    public static boolean delete(String name) {
        try {
            return Files.deleteIfExists(configs().resolve(sanitize(name) + ".json"));
        } catch (IOException e) {
            return false;
        }
    }

    /** Зберігає активний конфіг (викликається при закритті меню та виході з гри). */
    public static void autoSave(ModuleManager mm) {
        if (!active.isEmpty()) save(active, mm);
    }

    /** Зберігає конфіг лише якщо є активний конфіг (для автозбереження при зміні налаштувань). */
    public static void autoSaveIfActive(ModuleManager mm) {
        if (!active.isEmpty() && !manualSaveMode) save(active, mm);
    }

    // ---------- серіалізація ----------

    private static JsonObject serialize(ModuleManager mm) {
        JsonObject root = new JsonObject();
        for (Module m : mm.getModules()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled());
            o.addProperty("key", m.getKey());
            o.addProperty("x", m.hudOffX);
            o.addProperty("y", m.hudOffY);
            JsonObject s = new JsonObject();
            for (Setting<?> st : m.getSettings()) {
                if (st instanceof BooleanSetting b) s.addProperty(st.getName(), b.isEnabled());
                else if (st instanceof NumberSetting n) s.addProperty(st.getName(), n.getValue());
                else if (st instanceof ModeSetting md) s.addProperty(st.getName(), md.getValue());
                else if (st instanceof KeyBindSetting k) s.addProperty(st.getName(), k.getKey());
                else if (st instanceof ColorSetting c) c.getValue();
                else if (st instanceof StringSetting str) s.addProperty(st.getName(), str.getValue());
            }
            o.add("settings", s);
            root.add(m.getName(), o);
        }
        return root;
    }

    private static void apply(JsonObject root, ModuleManager mm) {
        for (Map.Entry<String, JsonElement> me : root.entrySet()) {
            Module m = mm.getByName(me.getKey());
            if (m == null || !me.getValue().isJsonObject()) continue;
            JsonObject o = me.getValue().getAsJsonObject();

            if (o.has("key")) m.setKey(o.get("key").getAsInt());
            if (o.has("x")) m.hudOffX = o.get("x").getAsInt();
            if (o.has("y")) m.hudOffY = o.get("y").getAsInt();

            if (o.has("settings") && o.get("settings").isJsonObject()) {
                JsonObject s = o.getAsJsonObject("settings");
                for (Setting<?> st : m.getSettings()) {
                    JsonElement e = s.get(st.getName());
                    if (e == null || e.isJsonNull()) continue;
                    try {
                        if (st instanceof BooleanSetting b) b.setValue(e.getAsBoolean());
                        else if (st instanceof NumberSetting n) n.setValue(e.getAsDouble());
                        else if (st instanceof ModeSetting md) md.setMode(e.getAsString());
                        else if (st instanceof KeyBindSetting k) k.setKey(e.getAsInt());
                        else if (st instanceof ColorSetting c) c.setValue(e.getAsInt());
                        else if (st instanceof StringSetting str) str.setValue(e.getAsString());
                    } catch (Exception ignored) {
                    }
                }
            }
            if (o.has("enabled")) {
                m.loadState(o.get("enabled").getAsBoolean());
            }
        }
    }

    // ---------- стан (активний конфіг) ----------

    public static void saveState() {
        JsonObject o = new JsonObject();
        o.addProperty("active", active);
        try {
            Files.createDirectories(root());
            Files.writeString(root().resolve("state.json"), GSON.toJson(o));
        } catch (IOException e) {
            VladikVisuals.LOGGER.warn("[Config] Не вдалося зберегти стан", e);
        }
    }

    private static void loadState() {
        Path p = root().resolve("state.json");
        if (!Files.exists(p)) return;
        try {
            JsonObject o = GSON.fromJson(Files.readString(p), JsonObject.class);
            if (o == null) return;
            if (o.has("active")) active = o.get("active").getAsString();
        } catch (Exception e) {
            VladikVisuals.LOGGER.warn("[Config] Не вдалося прочитати стан", e);
        }
    }
}