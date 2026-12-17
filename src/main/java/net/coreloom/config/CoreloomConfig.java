package net.coreloom.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.coreloom.Coreloom;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CoreloomConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("coreloom.json");

    public boolean occlusionCulling = true;
    public boolean entityCulling = true;
    public boolean blockEntityCulling = true;
    public boolean particleCulling = true;
    public int maxParticles = 1500;
    public int entityRenderDistance = 64;
    public int particleTickDistance = 96;
    public int hudMode = 1;
    public int hudCorner;

    public boolean blockCache = true;
    public boolean stringIntern = true;
    public int cacheTtl = 200;

    public boolean entityThrottle = true;
    public int throttleDistance = 32;
    public int nearDistance = 24;
    public boolean protectBosses = true;

    public static CoreloomConfig load() {
        CoreloomConfig c = null;
        if (Files.isRegularFile(FILE)) {
            try {
                String json = Files.readString(FILE, StandardCharsets.UTF_8);
                c = GSON.fromJson(json, CoreloomConfig.class);
            } catch (IOException | RuntimeException e) {
                Coreloom.LOG.warn("config unreadable, using defaults", e);
            }
        }
        if (c == null) {
            c = new CoreloomConfig();
        }
        c.sanitize();
        c.save();
        return c;
    }

    public void sanitize() {
        cacheTtl = clamp(cacheTtl, 20, 2400);
        throttleDistance = clamp(throttleDistance, 24, 128);
        nearDistance = clamp(nearDistance, 8, 48);
        hudMode = clamp(hudMode, 0, 2);
        hudCorner = clamp(hudCorner, 0, 3);
        maxParticles = clamp(maxParticles, 0, 20000);
        entityRenderDistance = clamp(entityRenderDistance, 0, 128);
        particleTickDistance = clamp(particleTickDistance, 0, 256);
        if (nearDistance > throttleDistance) {
            nearDistance = throttleDistance;
        }
    }

    public CoreloomConfig copy() {
        return GSON.fromJson(GSON.toJson(this), CoreloomConfig.class);
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Coreloom.LOG.warn("could not write config", e);
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
