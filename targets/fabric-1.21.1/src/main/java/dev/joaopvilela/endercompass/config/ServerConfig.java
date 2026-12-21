package dev.joaopvilela.endercompass.config;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.Files;
import java.util.Properties;

public final class ServerConfig {
    public static final int DEFAULT_COMPASS_DURABILITY = 128;
    public static final int DEFAULT_RECOVERY_DURABILITY = 192;
    public static final IntValue MAX_ANCHORS = new IntValue(8, 1, 64);
    public static final IntValue BANNER_RADIUS = new IntValue(2, 1, 8);
    public static final class IntValue {
        private final int fallback, min, max;
        private int value;
        private IntValue(int fallback, int min, int max) { this.fallback = fallback; this.min = min; this.max = max; value = fallback; }
        public int get() { return value; }
        private void load(String text) {
            try { value = Math.clamp(Integer.parseInt(text), min, max); }
            catch (NumberFormatException e) { value = fallback; }
        }
    }
    public static void load(MinecraftServer server) {
        var file = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig/endercompass.properties");
        var properties = new Properties();
        try {
            if (Files.exists(file)) try (var in = Files.newInputStream(file)) { properties.load(in); }
            else {
                Files.createDirectories(file.getParent());
                properties.setProperty("memory.maxAnchors", "8");
                properties.setProperty("memory.bannerRadius", "2");
                try (var out = Files.newOutputStream(file)) { properties.store(out, "Ender Compass server settings"); }
            }
        } catch (java.io.IOException e) { org.slf4j.LoggerFactory.getLogger("endercompass").warn("Could not read server settings", e); }
        MAX_ANCHORS.load(properties.getProperty("memory.maxAnchors", "8"));
        BANNER_RADIUS.load(properties.getProperty("memory.bannerRadius", "2"));
    }
    private ServerConfig() {}
}
