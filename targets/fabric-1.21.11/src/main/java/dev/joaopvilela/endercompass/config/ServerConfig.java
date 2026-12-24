package dev.joaopvilela.endercompass.config;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.util.Properties;
import java.util.function.IntSupplier;
public final class ServerConfig {
    public static final int DEFAULT_COMPASS_DURABILITY = 128, DEFAULT_RECOVERY_DURABILITY = 192;
    private static int maxAnchors = 8, bannerRadius = 2;
    public record Value(IntSupplier supplier) { public int get() { return supplier.getAsInt(); } }
    public static final Value MAX_ANCHORS = new Value(() -> maxAnchors);
    public static final Value BANNER_RADIUS = new Value(() -> bannerRadius);
    public static void load() {
        var file = FabricLoader.getInstance().getConfigDir().resolve("endercompass.properties");
        Properties properties = new Properties();
        try {
            if (Files.exists(file)) {
                try (var in = Files.newInputStream(file)) { properties.load(in); }
                maxAnchors = number(properties.getProperty("maxAnchors"), 8, 1, 64);
                bannerRadius = number(properties.getProperty("bannerRadius"), 2, 1, 8);
            } else {
                Files.createDirectories(file.getParent());
                properties.setProperty("maxAnchors", "8"); properties.setProperty("bannerRadius", "2");
                try (var out = Files.newOutputStream(file)) { properties.store(out, "Ender Compass server settings"); }
            }
        } catch (java.io.IOException e) { org.slf4j.LoggerFactory.getLogger("endercompass").warn("Unable to load {}", file, e); }
    }
    private static int number(String value, int fallback, int min, int max) {
        try { return Math.clamp(Integer.parseInt(value), min, max); }
        catch (NumberFormatException e) { return fallback; }
    }
    private ServerConfig() {}
}
