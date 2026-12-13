package com.vladik.visuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.mixin.MinecraftClientAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.vladik.visuals.config.AltManager;

public final class AltManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final List<String> alts = new ArrayList<>();
    public static String activeAlt = "";

    private AltManager() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("vladikvisuals").resolve("alts.json");
    }

    public static String cleanNick(String s) {
        String t = s == null ? "" : s.trim().replaceAll("[^A-Za-z0-9_]", "");
        return t.length() > 16 ? t.substring(0, 16) : t;
    }

    public static String currentUsername() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    public static void load() {
        alts.clear();
        Path p = file();
        if (!Files.exists(p)) return;
        try {
            JsonObject root = GSON.fromJson(Files.readString(p), JsonObject.class);
            if (root == null) return;
            if (root.has("activeAlt")) activeAlt = root.get("activeAlt").getAsString();
            if (root.has("alts")) {
                for (JsonElement el : root.getAsJsonArray("alts")) {
                    String n = cleanNick(el.getAsString());
                    if (n.length() >= 3 && !alts.contains(n)) alts.add(n);
                }
            }
            if (!activeAlt.isEmpty()) {
                loginOffline(activeAlt);
            }
        } catch (Exception e) {
            VladikVisuals.LOGGER.warn("[AltManager] Помилка читання alts.json", e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            JsonObject root = new JsonObject();
            root.addProperty("activeAlt", activeAlt);
            JsonArray arr = new JsonArray();
            for (String n : alts) arr.add(n);
            root.add("alts", arr);
            Files.writeString(file(), GSON.toJson(root));
        } catch (Exception e) {
            VladikVisuals.LOGGER.warn("[AltManager] Помилка збереження alts.json", e);
        }
    }

    /** Встановлює нік для гри та входу на піратські (offline) сервери. */
    public static boolean loginOffline(String rawName) {
        String name = cleanNick(rawName);
        if (!name.matches("[A-Za-z0-9_]{3,16}")) return false;
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!(mc instanceof MinecraftClientAccessor accessor)) {
                VladikVisuals.LOGGER.warn("[AltManager] MinecraftClientAccessor не активний!");
                return false;
            }

            UUID offlineUuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
            Class<?> sessionClass = accessor.vladik$getSession().getClass();

            Constructor<?> target = null;
            for (Constructor<?> ctor : sessionClass.getDeclaredConstructors()) {
                Class<?>[] p = ctor.getParameterTypes();
                if (p.length >= 3 && p[0] == String.class && p[1] == UUID.class && p[2] == String.class) {
                    if (target == null || p.length > target.getParameterCount()) target = ctor;
                }
            }
            if (target == null) return false;
            target.setAccessible(true);

            Class<?>[] paramTypes = target.getParameterTypes();
            Object[] args = new Object[paramTypes.length];
            for (int i = 0; i < paramTypes.length; i++) {
                Class<?> t = paramTypes[i];
                if (i == 0) args[i] = name;
                else if (i == 1) args[i] = offlineUuid;
                else if (i == 2) args[i] = "0";
                else if (t == Optional.class) args[i] = Optional.empty();
                else if (t.isEnum()) {
                    Object[] constants = t.getEnumConstants();
                    args[i] = (constants != null && constants.length > 0) ? constants[0] : null;
                } else {
                    args[i] = null;
                }
            }

            Session fresh = (Session) target.newInstance(args);
            accessor.vladik$setSession(fresh);

            if (!alts.contains(name)) alts.add(name);
            activeAlt = name;
            save();
            VladikVisuals.LOGGER.info("[AltManager] Активний нік: {}", mc.getSession().getUsername());
            return true;
        } catch (Throwable t) {
            VladikVisuals.LOGGER.warn("[AltManager] Не вдалося змінити нік", t);
            return false;
        }
    }

    public static void remove(String name) {
        alts.remove(name);
        if (name.equals(activeAlt)) activeAlt = "";
        save();
    }
}