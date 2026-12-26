package dev.joaopvilela.endercompass.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ServerConfig {
    public static final int DEFAULT_COMPASS_DURABILITY = 128;
    public static final int DEFAULT_RECOVERY_DURABILITY = 192;
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MAX_ANCHORS;
    public static final ForgeConfigSpec.IntValue BANNER_RADIUS;

    static {
        var b = new ForgeConfigSpec.Builder();
        b.push("memory");
        MAX_ANCHORS = b.defineInRange("maxAnchors", 8, 1, 64);
        BANNER_RADIUS = b.defineInRange("bannerRadius", 2, 1, 8);
        b.pop();
        SPEC = b.build();
    }
    private ServerConfig() {}
}
