package dev.joaopvilela.endercompass.config;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.Files;
import java.util.Properties;
import java.io.IOException;

public final class ServerConfig {
    public static final int DEFAULT_COMPASS_DURABILITY = 128;
    public static final int DEFAULT_RECOVERY_DURABILITY = 192;
    public static final IntValue MAX_ANCHORS = new IntValue(8);
    public static final IntValue BANNER_RADIUS = new IntValue(2);
    public static final class IntValue {
        private volatile int value;
        private IntValue(int defaultValue) { value = defaultValue; }
        public int get() { return value; }
    }
    public static void load(MinecraftServer server) {
        var dir = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig");
        var file = dir.resolve("endercompass-server.properties");
        Properties config = new Properties();
        try {
            if (Files.exists(file)) try (var reader = Files.newBufferedReader(file)) { config.load(reader); }
            MAX_ANCHORS.value = value(config, "memory.maxAnchors", 8, 1, 64);
            BANNER_RADIUS.value = value(config, "memory.bannerRadius", 2, 1, 8);
            config.setProperty("memory.maxAnchors", Integer.toString(MAX_ANCHORS.get()));
            config.setProperty("memory.bannerRadius", Integer.toString(BANNER_RADIUS.get()));
            Files.createDirectories(dir);
            try (var writer = Files.newBufferedWriter(file)) { config.store(writer, "Ender Compass"); }
        } catch (IOException error) {
            MAX_ANCHORS.value = 8;
            BANNER_RADIUS.value = 2;
            org.apache.logging.log4j.LogManager.getLogger("Ender Compass").warn("Could not load server configuration", error);
        }
    }
    private static int value(Properties config, String key, int def, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(config.getProperty(key, Integer.toString(def))))); }
        catch (NumberFormatException e) { return def; }
    }
    private ServerConfig() {}
}
